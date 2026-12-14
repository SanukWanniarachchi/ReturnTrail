import { request } from './reports-api.js'
import { USER_KEY } from './profile-view.js'

export function setupReportForm({ onSaved, onNavigate }) {
  const dialog = document.querySelector('#report-preview')
  const content = dialog.querySelector('.report-dialog-content')
  const reduceMotion = matchMedia('(prefers-reduced-motion: reduce)')
  const auth = document.querySelector('#report-auth')
  const login = auth.querySelector('form')
  const form = document.querySelector('#report-fields').content.firstElementChild.cloneNode(true)
  const fields = form.elements
  const submit = form.querySelector('[type="submit"]')
  let kind
  let token = sessionStorage.getItem('returntrail-access-token')
  let uploadedPhotos = []
  let busy = false
  let animations = []
  let closing = false
  content.querySelector('[data-report-host]').append(form)

  function showStatus(target, text) {
    const status = target.querySelector('.form-status')
    status.textContent = text
    status.hidden = !text
  }

  function showForm(type) {
    form.reset()
    showStatus(form, '')
    // Nothing can be lost or found in the future. The value is Sri Lanka time (+05:30).
    fields.occurredAt.max = new Date(Date.now() + 330 * 60000).toISOString().slice(0, 16)
    fields.photos.setCustomValidity('')
    uploadedPhotos = []
    kind = type
    const found = type === 'found'
    dialog.querySelector('h3').textContent = 'Report a ' + type + ' item'
    form.querySelector('[data-location-label]').textContent = found ? 'Where did you find it?' : 'Where did you last see it?'
    form.querySelector('[data-time-label]').textContent = found ? 'When did you find it?' : 'When did you last see it?'
    form.querySelector('#photo-hint').textContent = found ? 'Add 2–3 photos from different angles. JPG or PNG.' : 'Optional. JPG or PNG.'
  }

  function animateOpen(trigger) {
    if (reduceMotion.matches || !dialog.animate) {
      dialog.dataset.expanded = ''
      return
    }

    const button = trigger.getBoundingClientRect()
    const panel = dialog.getBoundingClientRect()
    const insetX = Math.max(0, (panel.width - button.width) / 2)
    const insetY = Math.max(0, (panel.height - button.height) / 2)
    const x = button.left + button.width / 2 - (panel.left + panel.width / 2)
    const y = button.top + button.height / 2 - (panel.top + panel.height / 2)
    const fullRadius = getComputedStyle(dialog).borderTopLeftRadius
    const buttonRadius = getComputedStyle(trigger).borderTopLeftRadius
    const compact = {
      transform: `translate(${x}px, ${y}px)`,
      clipPath: `inset(${insetY}px ${insetX}px round ${buttonRadius})`,
    }
    const expanded = {
      transform: 'translate(0, 0)',
      clipPath: `inset(0 round ${fullRadius})`,
    }
    const timing = { duration: 520, fill: 'both' }
    animations = [
      dialog.animate([
        { ...compact, offset: 0 },
        { ...compact, offset: 0.06, easing: 'cubic-bezier(.42, 0, .24, 1)' },
        { ...expanded, offset: 0.94 },
        { ...expanded, offset: 1 },
      ], timing),
      content.animate([
        { opacity: 0, offset: 0 },
        { opacity: 0, offset: 0.32, easing: 'ease-out' },
        { opacity: 1, offset: 0.86 },
        { opacity: 1, offset: 1 },
      ], timing),
    ]
    dialog.dataset.expanded = ''
  }

  function closeWithMotion(event) {
    event.preventDefault()
    if (busy || closing) return
    if (reduceMotion.matches || !animations.length) {
      dialog.close()
      return
    }

    closing = true
    delete dialog.dataset.expanded
    for (const animation of animations) animation.reverse()
    Promise.all(animations.map(animation => animation.finished))
      .then(() => { if (dialog.open) dialog.close() })
      .catch(() => {})
  }

  dialog.addEventListener('close', () => {
    for (const animation of animations) animation.cancel()
    animations = []
    closing = false
    delete dialog.dataset.expanded
  })

  const reportActions = [...document.querySelectorAll('.hero [data-kind]')]
  for (const action of reportActions) {
    action.addEventListener('click', () => {
      if (busy || closing || dialog.open) return
      showForm(action.dataset.kind)
      dialog.showModal()
      animateOpen(action)
    })
  }
  form.querySelector('[data-cancel-report]').addEventListener('click', closeWithMotion)
  dialog.addEventListener('cancel', closeWithMotion)

  if (location.pathname === '/reports/new') {
    const kind = new URLSearchParams(location.search).get('type') === 'LOST' ? 'lost' : 'found'
    history.replaceState(null, '', '/')
    requestAnimationFrame(() => reportActions.find(action => action.dataset.kind === kind).click())
  }

  auth.querySelector('[data-close-auth]').addEventListener('click', () => auth.close())
  auth.addEventListener('close', () => login.reset())

  fields.photos.addEventListener('change', () => {
    fields.photos.setCustomValidity('')
    uploadedPhotos = []
  })

  login.addEventListener('submit', async event => {
    event.preventDefault()
    const button = login.querySelector('[type="submit"]')
    button.disabled = true
    showStatus(login, '')
    try {
      const result = await request('/api/auth/login', {
        method: 'POST',
        json: Object.fromEntries(new FormData(login)),
      })
      if (!auth.open) return
      token = result.accessToken
      sessionStorage.setItem('returntrail-access-token', token)
      sessionStorage.setItem(USER_KEY, JSON.stringify({
        displayName: result.user?.displayName,
        studentId: new FormData(login).get('studentId'),
      }))
      auth.close()
      window.dispatchEvent(new CustomEvent('returntrail:signed-in'))
      if (dialog.open) {
        showStatus(form, 'Signed in. Select Submit report to save your report.')
        submit.focus()
      }
    } catch (error) {
      showStatus(login, error.message)
    } finally {
      button.disabled = false
    }
  })

  form.addEventListener('submit', async event => {
    event.preventDefault()
    if (busy) return
    const photos = [...fields.photos.files]
    const reportKind = kind
    if (reportKind === 'found' && (photos.length < 2 || photos.length > 3)) {
      fields.photos.setCustomValidity('Choose two or three photos for a found report.')
      fields.photos.reportValidity()
      return
    }
    token = sessionStorage.getItem('returntrail-access-token')
    if (!token) {
      showStatus(login, '')
      auth.showModal()
      return
    }

    const data = new FormData(form)
    const json = {
      itemName: data.get('itemName').trim(),
      category: data.get('category'),
      campusLocation: data.get('campusLocation').trim(),
      occurredAt: data.get('occurredAt') + ':00+05:30',
      description: data.get('description').trim(),
      reportType: reportKind.toUpperCase(),
      photoIds: uploadedPhotos,
    }
    busy = true
    for (const field of fields) field.disabled = true
    showStatus(form, 'Saving report…')
    try {
      for (const photo of photos.slice(json.photoIds.length)) {
        const body = new FormData()
        body.append('file', photo)
        const { photoId } = await request('/api/reports/photos', { method: 'POST', body, token })
        json.photoIds.push(photoId)
      }
      const saved = await request('/api/reports', { method: 'POST', json, token })
      if (dialog.open) dialog.close()
      history.replaceState(null, '', '/#property-desk-feed')
      kind = undefined
      onSaved(saved)
      onNavigate()
    } catch (error) {
      showStatus(form, error.message)
      if (error.status === 401) {
        token = null
        sessionStorage.removeItem('returntrail-access-token')
        uploadedPhotos = []
        showStatus(login, 'Your session expired. Sign in again to submit.')
        auth.showModal()
      }
    } finally {
      busy = false
      for (const field of fields) field.disabled = false
    }
  })

}
