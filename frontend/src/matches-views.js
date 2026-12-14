// Possible matches, contact requests, ownership review and handover.
// Uses only the endpoints in the README contract.
import { BadgeCheck, Check, Clock, MapPin, createIcons } from 'lucide'
import { request } from './reports-api.js'
import { campusDate, element, TOKEN_KEY } from './report-views.js'
import './screens.css'

const STEPS = ['Requested', 'Verified', 'Returned']

// The account id is only used to keep each student's saved request list apart.
function accountId(token) {
  try {
    return JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))).sub
  } catch {
    return 'unknown'
  }
}

function savedRequests(token) {
  try {
    return JSON.parse(localStorage.getItem('returntrail-requests:' + accountId(token))) ?? []
  } catch {
    return []
  }
}

function saveRequest(token, entry) {
  const others = savedRequests(token).filter(item => item.id !== entry.id)
  try {
    localStorage.setItem('returntrail-requests:' + accountId(token), JSON.stringify([entry, ...others]))
  } catch {}
}

function button(text, onClick, primary = false) {
  const node = element('button', text, primary ? 'profile-primary' : '')
  node.type = 'button'
  node.addEventListener('click', onClick)
  return node
}

function icon(name, text) {
  const node = element('span')
  const mark = element('i')
  mark.dataset.lucide = name
  node.append(mark, text)
  return node
}

function placeAndTime(report) {
  const row = element('p', '', 'meta')
  row.append(icon('map-pin', report.campusLocation), icon('clock', campusDate.format(new Date(report.occurredAt))))
  return row
}

function scoreRing(score) {
  const ring = element('div', '', 'ring')
  ring.style.setProperty('--score', score)
  ring.setAttribute('role', 'img')
  ring.setAttribute('aria-label', `Similarity ${score} out of 100`)
  ring.append(element('span', String(score)))
  return ring
}

function steps(status) {
  const reached = ['REQUESTED', 'VERIFIED', 'RETURNED'].indexOf(status)
  const list = element('ol', '', 'steps')
  list.style.setProperty('--done', Math.max(reached, 0) / 2)
  STEPS.forEach((name, index) => {
    const item = element('li')
    item.dataset.on = index <= reached
    const dot = element('span', index <= reached ? '' : String(index + 1))
    if (index <= reached) {
      const mark = element('i')
      mark.dataset.lucide = 'check'
      dot.append(mark)
    }
    item.append(dot, name)
    list.append(item)
  })
  return list
}

const drawIcons = () => createIcons({ icons: { BadgeCheck, Check, Clock, MapPin }, attrs: { width: 16, height: 16 } })

export function setupMatches({ openDetails }) {
  const section = document.querySelector('#matches')
  const message = section.querySelector('[data-matches-message]')
  const signIn = section.querySelector('[data-matches-sign-in]')
  const retry = section.querySelector('[data-matches-retry]')
  const requestList = section.querySelector('[data-requests]')
  const matchList = section.querySelector('[data-match-list]')
  const opener = section.querySelector('[data-open-request]')
  const dialog = document.querySelector('#match-dialog')
  let pending

  const token = () => sessionStorage.getItem(TOKEN_KEY)

  function show(text, { canSignIn = false, canRetry = false } = {}) {
    message.textContent = text
    message.hidden = !text
    signIn.hidden = !canSignIn
    retry.hidden = !canRetry
  }

  function sessionExpired() {
    sessionStorage.removeItem(TOKEN_KEY)
    requestList.replaceChildren()
    matchList.replaceChildren()
    opener.hidden = true
    show('Your session expired. Sign in again.', { canSignIn: true })
  }

  /* ---------- Dialog with a form ---------- */
  function openForm(title, fields, submitText, send) {
    const form = element('form', '', 'report-form')
    const status = element('p', '', 'form-status')
    status.setAttribute('role', 'alert')
    status.hidden = true
    const actions = element('div', '', 'report-form-actions')
    const submit = element('button', submitText, 'profile-primary')
    submit.type = 'submit'
    actions.append(button('Cancel', () => dialog.close()), submit)
    form.append(...fields, status, actions)
    form.addEventListener('submit', async event => {
      event.preventDefault()
      submit.disabled = true
      status.hidden = true
      try {
        await send(new FormData(form))
        dialog.close()
        load()
      } catch (error) {
        if (error.status === 401) {
          dialog.close()
          sessionExpired()
          return
        }
        status.textContent = error.message
        status.hidden = false
        submit.disabled = false
      }
    })
    dialog.replaceChildren(element('h3', title), form)
    dialog.showModal()
  }

  function labelled(text, control, hint) {
    const label = element('label', text)
    label.append(control)
    if (hint) label.append(element('small', hint))
    return label
  }

  function askForContact(match, itemName) {
    const detail = element('textarea')
    detail.name = 'detail'
    detail.rows = 3
    detail.required = true
    detail.maxLength = 1000
    detail.placeholder = 'For example, a scratch on the left side of the case'
    openForm('Request contact', [labelled('Tell the finder something only the owner knows', detail, 'Only the finder can read this.')], 'Send request', async data => {
      try {
        const created = await request('/api/recoveries', {
          method: 'POST', token: token(), json: { matchId: match.id, ownershipDetail: data.get('detail').trim() },
        })
        saveRequest(token(), { id: created.id ?? created.recoveryId, matchId: match.id, itemName, owner: true })
      } catch (error) {
        if (error.status === 409) throw new Error('A request for this match already exists.')
        throw error
      }
    })
  }

  function review(recoveryId) {
    const check = (name, text) => {
      const label = element('label', '', 'check')
      const box = element('input')
      box.type = 'checkbox'
      box.name = name
      label.append(box, text)
      return [label, box]
    }
    const [verified] = check('verified', 'The detail matches the item')
    const [share, shareBox] = check('share', 'Share my contact number')
    const number = element('input')
    number.name = 'number'
    number.inputMode = 'tel'
    number.maxLength = 20
    number.pattern = '\\+?[0-9 ]{9,15}'
    number.placeholder = '07X XXX XXXX'
    const numberField = labelled('Contact number', number)
    numberField.hidden = true
    shareBox.addEventListener('change', () => {
      numberField.hidden = !shareBox.checked
      number.required = shareBox.checked
    })
    const warning = element('p', 'Leaving the first box empty declines the request.', 'hint')
    openForm('Review request', [verified, warning, share, numberField], 'Submit review', data => {
      const ownershipVerified = data.has('verified')
      const shareContact = ownershipVerified && data.has('share')
      return request(`/api/recoveries/${encodeURIComponent(recoveryId)}/review`, {
        method: 'PATCH',
        token: token(),
        json: { ownershipVerified, shareContact, ...(shareContact && { contactNumber: data.get('number').trim() }) },
      })
    })
  }

  function confirmHandover(recoveryId) {
    const question = element('p', 'Have you given the item to its owner? Both reports will be marked returned.')
    openForm('Confirm handover', [question], "Yes, it's returned", () =>
      request(`/api/recoveries/${encodeURIComponent(recoveryId)}/handover`, { method: 'POST', token: token() }))
  }

  /* ---------- Cards ---------- */
  function requestCard(entry, data) {
    const card = element('article', '', 'card request-card')
    // The finder is the one who is shown the private detail.
    const finder = !entry.owner && Boolean(data.ownershipDetail)
    card.append(element('strong', finder ? 'Request to review' : `Your request: ${entry.itemName}`))
    if (data.status !== 'DECLINED') card.append(steps(data.status))

    if (data.status === 'DECLINED') {
      card.append(element('p', 'Declined. Ownership could not be confirmed, so the report stays open.'))
    } else if (data.status === 'RETURNED') {
      card.append(element('p', 'Returned. Both reports are now closed.'))
    } else if (finder && data.status === 'REQUESTED') {
      card.append(element('p', 'Their private detail:'), element('blockquote', data.ownershipDetail))
      card.append(button('Review request', () => review(entry.id), true))
    } else if (finder) {
      card.append(element('p', 'Ownership verified. Confirm only after you have handed the item over.'))
      card.append(button('Confirm handover', () => confirmHandover(entry.id), true))
    } else if (data.status === 'REQUESTED') {
      card.append(element('p', 'Waiting for the finder to check your detail.'))
    } else {
      const note = data.contactShared && data.contactNumber
        ? `Ownership verified. Contact the finder on ${data.contactNumber}.`
        : 'Ownership verified. The finder chose not to share a number.'
      card.append(element('p', note))
    }

    if (entry.owner && data.status !== 'RETURNED' && data.status !== 'DECLINED') {
      const share = element('p', 'Give this request ID to the finder: ', 'hint')
      share.append(element('code', entry.id))
      card.append(share)
    }
    return card
  }

  function matchCard(match, mine, other, index) {
    const card = element('article', '', 'card match')
    card.style.setProperty('--i', index)
    const body = element('div')
    const kind = other.reportType === 'FOUND' ? 'Found' : 'Lost'
    const label = element('span', kind, 'dot-label')
    label.dataset.type = other.reportType
    const actions = element('div', '', 'card-actions')
    actions.append(button('View details', () => openDetails(other.id)))
    if (mine.reportType === 'LOST') {
      const asked = savedRequests(token()).some(item => item.matchId === match.id)
      const claim = button(asked ? 'Request sent' : 'This is mine', () => askForContact(match, other.itemName), true)
      claim.disabled = asked
      actions.append(claim)
    }
    body.append(label, element('strong', other.itemName), placeAndTime(other),
      element('p', `Matches your ${mine.reportType.toLowerCase()} report: ${mine.itemName}`, 'hint'), actions)
    card.append(scoreRing(match.score), body)
    return card
  }

  /* ---------- Loading ---------- */
  async function loadRequests(signal) {
    const cards = []
    for (const entry of savedRequests(token())) {
      try {
        const data = await request('/api/recoveries/' + encodeURIComponent(entry.id), { token: token(), signal })
        cards.push(requestCard(entry, data))
      } catch (error) {
        if (error.status === 401 || signal.aborted) throw error
        const card = element('article', '', 'card request-card')
        card.append(element('strong', entry.itemName), element('p', 'Could not load this request right now.'))
        cards.push(card)
      }
    }
    return cards
  }

  async function loadMatches(signal) {
    const all = await request('/api/reports/mine', { token: token(), signal })
    const reports = all.filter(report => report.status === 'OPEN')
    if (!reports.length) {
      return { cards: [], note: all.length ? 'You have no open reports to match.' : 'Report a lost or found item first. Matches appear here.' }
    }
    const cards = []
    try {
      for (const mine of reports) {
        const matches = await request('/api/matches?reportId=' + encodeURIComponent(mine.id), { token: token(), signal })
        for (const match of matches) {
          const otherId = mine.reportType === 'LOST' ? match.foundReportId : match.lostReportId
          const other = await request('/api/reports/' + encodeURIComponent(otherId), { signal })
          cards.push({ match, mine, other })
        }
      }
    } catch (error) {
      if (error.status === 401 || signal.aborted) throw error
      return { cards: [], note: 'Matching is not available yet. Please try again later.', canRetry: true }
    }
    cards.sort((a, b) => b.match.score - a.match.score)
    return {
      cards: cards.map((item, index) => matchCard(item.match, item.mine, item.other, index)),
      note: cards.length ? '' : 'No possible matches yet.',
    }
  }

  async function load() {
    pending?.abort()
    const controller = new AbortController()
    pending = controller
    const { signal } = controller
    requestList.replaceChildren()
    matchList.replaceChildren()
    opener.hidden = !token()
    if (!token()) {
      show('Sign in to see your matches.', { canSignIn: true })
      return
    }
    show('Looking for matches…')
    try {
      const requests = await loadRequests(signal)
      if (signal.aborted) return
      requestList.replaceChildren(...requests)
      drawIcons()
      const { cards, note, canRetry } = await loadMatches(signal)
      if (signal.aborted) return
      matchList.replaceChildren(...cards)
      drawIcons()
      show(note, { canRetry })
    } catch (error) {
      if (signal.aborted) return
      if (error.status === 401) sessionExpired()
      else show('Could not load your matches.', { canRetry: true })
    }
  }

  // A finder opens a request with the ID the owner gave them.
  const openerForm = opener.querySelector('form')
  const openerStatus = opener.querySelector('[data-opener-status]')
  openerForm.addEventListener('submit', async event => {
    event.preventDefault()
    const id = openerForm.elements.recoveryId.value.trim()
    openerStatus.textContent = ''
    try {
      const data = await request('/api/recoveries/' + encodeURIComponent(id), { token: token() })
      saveRequest(token(), { id, matchId: data.matchId, itemName: 'item you found', owner: false })
      openerForm.reset()
      opener.open = false
      load()
    } catch (error) {
      if (error.status === 401) sessionExpired()
      else openerStatus.textContent = error.status === 403 ? 'That request is not yours.' : 'No request found with that ID.'
    }
  })

  signIn.addEventListener('click', () => document.querySelector('#report-auth').showModal())
  retry.addEventListener('click', load)
  dialog.addEventListener('click', event => { if (event.target === dialog) dialog.close() })
  window.addEventListener('returntrail:signed-in', () => {
    if (!section.hidden) load()
  })

  return { load }
}
