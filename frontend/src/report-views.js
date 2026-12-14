// Report cards, the My reports page and the report details dialog.
import { request } from './reports-api.js'

export const TOKEN_KEY = 'returntrail-access-token'
const cardTemplate = document.querySelector('#report-card-layout')
export const campusDate = new Intl.DateTimeFormat('en-LK', {
  dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Colombo',
})

export function element(tag, text, className) {
  const node = document.createElement(tag)
  if (text) node.textContent = text
  if (className) node.className = className
  return node
}

export function reportCard(report) {
  const card = cardTemplate.content.firstElementChild.cloneNode(true)
  const kind = report.reportType === 'FOUND' ? 'Found' : 'Lost'
  card.dataset.reportKind = kind
  card.dataset.reportId = report.id
  card.tabIndex = 0
  card.setAttribute('role', 'button')
  card.setAttribute('aria-haspopup', 'dialog')
  card.querySelector('[data-status]').dataset.status = kind
  card.querySelector('.report-status-text').textContent = report.status === 'RETURNED' ? 'Returned' : kind
  card.querySelector('[data-item-name]').textContent = report.itemName
  card.querySelector('[data-location]').textContent = report.campusLocation
  const time = card.querySelector('time')
  time.dateTime = report.occurredAt
  time.textContent = campusDate.format(new Date(report.occurredAt))
  return card
}

export function setupMyReports({ onFindMatches }) {
  const section = document.querySelector('#my-reports')
  const list = section.querySelector('.reports')
  const message = section.querySelector('[data-mine-message]')
  const signIn = section.querySelector('[data-mine-sign-in]')
  const retry = section.querySelector('[data-mine-retry]')
  const auth = document.querySelector('#report-auth')
  const filters = [...section.querySelectorAll('[data-mine-filter]')]
  let filter = 'All'
  let pending

  // Hides the cards that do not fit the chosen filter.
  function applyFilter() {
    const cards = [...list.children]
    for (const card of cards) card.hidden = filter !== 'All' && card.dataset.state !== filter
    if (cards.length) show(cards.some(card => !card.hidden) ? '' : `No ${filter.toLowerCase()} reports.`)
  }

  function show(text, { canSignIn = false, canRetry = false } = {}) {
    message.textContent = text
    message.hidden = !text
    signIn.hidden = !canSignIn
    retry.hidden = !canRetry
  }

  async function load() {
    pending?.abort()
    const controller = new AbortController()
    pending = controller
    const token = sessionStorage.getItem(TOKEN_KEY)
    list.replaceChildren()
    if (!token) {
      show('Sign in to see your reports.', { canSignIn: true })
      return
    }
    show('Loading your reports…')
    try {
      const reports = await request('/api/reports/mine', { token, signal: controller.signal })
      if (controller.signal.aborted) return
      for (const report of reports) {
        const card = reportCard(report)
        card.dataset.state = report.status === 'RETURNED' ? 'Returned' : 'Open'
        card.querySelector('time').textContent += ' · ' + card.dataset.state
        if (report.status === 'OPEN' && report.reportType === 'LOST') {
          const find = element('button', 'Find matches', 'find-matches')
          find.type = 'button'
          find.addEventListener('click', event => {
            event.stopPropagation()
            onFindMatches()
          })
          card.append(find)
        }
        list.append(card)
      }
      show(reports.length ? '' : 'No reports yet.')
      applyFilter()
    } catch (error) {
      if (controller.signal.aborted) return
      if (error.status === 401) {
        sessionStorage.removeItem(TOKEN_KEY)
        show('Your session expired. Sign in again.', { canSignIn: true })
      } else {
        show('Could not load your reports.', { canRetry: true })
      }
    }
  }

  for (const option of filters) {
    option.addEventListener('click', () => {
      filter = option.dataset.mineFilter
      for (const other of filters) other.setAttribute('aria-pressed', String(other === option))
      applyFilter()
    })
  }
  signIn.addEventListener('click', () => auth.showModal())
  retry.addEventListener('click', load)
  window.addEventListener('returntrail:signed-in', () => {
    if (!section.hidden) load()
  })

  return { load }
}

export function setupReportDetails(container) {
  const dialog = document.querySelector('#report-details')
  const title = dialog.querySelector('h3')
  const body = dialog.querySelector('[data-details-body]')
  let pending

  async function open(id) {
    pending?.abort()
    const controller = new AbortController()
    pending = controller
    title.textContent = 'Report details'
    body.replaceChildren(element('p', 'Loading…'))
    if (!dialog.open) dialog.showModal()
    try {
      const report = await request('/api/reports/' + encodeURIComponent(id), { signal: controller.signal })
      if (controller.signal.aborted) return
      title.textContent = report.itemName
      const kind = report.reportType === 'FOUND' ? 'Found' : 'Lost'
      const state = report.status === 'RETURNED' ? 'Returned' : 'Open'
      const photos = element('div', '', 'details-photos')
      report.photos.forEach((photo, index) => {
        const image = element('img')
        image.src = photo.url
        image.alt = `Photo ${index + 1} of ${report.itemName}`
        photos.append(image)
      })
      body.replaceChildren(
        element('p', `${kind} · ${state}`, 'details-meta'),
        element('p', `${report.campusLocation} · ${campusDate.format(new Date(report.occurredAt))}`, 'details-meta'),
        element('p', report.description),
        report.photos.length ? photos : element('p', 'No photos were added.', 'details-meta'),
      )
    } catch (error) {
      if (controller.signal.aborted) return
      body.replaceChildren(element('p', error.status === 404 ? 'This report no longer exists.' : 'Could not load this report.'))
    }
  }

  function openFrom(event) {
    const card = event.target.closest('[data-report-id]')
    if (card) open(card.dataset.reportId)
  }

  container.addEventListener('click', openFrom)
  container.addEventListener('keydown', event => {
    if (event.key !== 'Enter' && event.key !== ' ') return
    if (event.target.matches('button')) return
    if (!event.target.matches('[data-report-id]')) return
    event.preventDefault()
    openFrom(event)
  })
  dialog.querySelector('[data-close-details]').addEventListener('click', () => dialog.close())
  dialog.addEventListener('close', () => pending?.abort())

  return { open }
}
