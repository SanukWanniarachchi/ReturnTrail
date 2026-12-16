// Possible matches, contact requests, ownership review and handover.
// Uses only the endpoints in the README contract.
import { useEffect, useRef, useState } from 'react'
import { request } from '../reports-api.js'
import { Icon } from '../icons.jsx'
import { campusDate } from '../format.js'
import { clearSession, getToken, useToken } from '../session.js'
import { saveRequest, savedRequests } from '../requests-store.js'

const STEPS = ['Requested', 'Verified', 'Returned']

function PlaceAndTime({ report }) {
  return (
    <p className="meta">
      <span><Icon name="map-pin" size={16} />{report.campusLocation}</span>
      <span><Icon name="clock" size={16} />{campusDate.format(new Date(report.occurredAt))}</span>
    </p>
  )
}

const DAY = 24 * 60 * 60 * 1000
// Why two reports were suggested. The score is out of 100: up to 30 for the same place, up to 20 for times
// within 24 hours, and the rest (up to 50) for how alike the items are (the AI compares names and
// descriptions; if the AI is off, it is 50 for the same category). Place and time can be checked here
// because both reports are already on screen; the item points are whatever is left of the score.
function matchReasons(mine, other, score) {
  const reasons = []
  let placeAndTime = 0
  if (mine.campusLocation.trim().toLowerCase() === other.campusLocation.trim().toLowerCase()) {
    reasons.push({ points: 30, text: `Same place (${other.campusLocation})` })
    placeAndTime += 30
  }
  if (Math.abs(new Date(mine.occurredAt) - new Date(other.occurredAt)) <= DAY) {
    reasons.push({ points: 20, text: 'Within 24 hours of each other' })
    placeAndTime += 20
  }
  const itemPoints = Math.max(0, Math.min(50, score - placeAndTime))
  if (itemPoints > 0) reasons.unshift({ points: itemPoints, text: 'Item looks alike (name and description)' })
  return reasons
}

function WhyMatched({ mine, other, score }) {
  const reasons = matchReasons(mine, other, score)
  if (!reasons.length) return null
  return (
    <div className="why-matched">
      <span className="why-title">Why it matched</span>
      <ul>
        {reasons.map(reason => <li key={reason.text}><b>+{reason.points}</b> {reason.text}</li>)}
      </ul>
    </div>
  )
}

function ScoreRing({ score }) {
  return (
    <div className="ring" style={{ '--score': score }} role="img" aria-label={`Similarity ${score} out of 100`}>
      <span>{String(score)}</span>
    </div>
  )
}

function Steps({ status }) {
  const reached = ['REQUESTED', 'VERIFIED', 'RETURNED'].indexOf(status)
  return (
    <ol className="steps" style={{ '--done': Math.max(reached, 0) / 2 }}>
      {STEPS.map((name, index) => (
        <li key={name} data-on={String(index <= reached)}>
          <span>{index <= reached ? <Icon name="check" size={16} /> : String(index + 1)}</span>
          {name}
        </li>
      ))}
    </ol>
  )
}

function RequestCard({ entry, data, failed, onReview, onHandover }) {
  if (failed) {
    return (
      <article className="card request-card">
        <strong>{entry.itemName}</strong>
        <p>Could not load this request right now.</p>
      </article>
    )
  }
  // The finder is the one who is shown the private detail.
  const finder = !entry.owner && Boolean(data.ownershipDetail)
  let body
  if (data.status === 'DECLINED') {
    body = <p>Declined. Ownership could not be confirmed, so the report stays open.</p>
  } else if (data.status === 'RETURNED') {
    body = <p>Returned. Both reports are now closed.</p>
  } else if (finder && data.status === 'REQUESTED') {
    body = (
      <>
        <p>Their private detail:</p>
        <blockquote>{data.ownershipDetail}</blockquote>
        <button type="button" className="profile-primary" onClick={() => onReview(entry.id)}>Review request</button>
      </>
    )
  } else if (finder) {
    body = (
      <>
        <p>Ownership verified. Confirm only after you have handed the item over.</p>
        <button type="button" className="profile-primary" onClick={() => onHandover(entry.id)}>Confirm handover</button>
      </>
    )
  } else if (data.status === 'REQUESTED') {
    body = <p>Waiting for the finder to check your detail.</p>
  } else {
    body = (
      <p>
        {data.contactShared && data.contactNumber
          ? `Ownership verified. Contact the finder on ${data.contactNumber}.`
          : 'Ownership verified. The finder chose not to share a number.'}
      </p>
    )
  }
  return (
    <article className="card request-card">
      <strong>{finder ? 'Request to review' : `Your request: ${entry.itemName}`}</strong>
      {data.status !== 'DECLINED' && <Steps status={data.status} />}
      {body}
      {entry.owner && data.status !== 'RETURNED' && data.status !== 'DECLINED' && (
        <p className="hint">Give this request ID to the finder: <code>{entry.id}</code></p>
      )}
    </article>
  )
}

function MatchCard({ item, index, asked, onDetails, onClaim }) {
  const { match, mine, other } = item
  return (
    <article className="card match" style={{ '--i': index }}>
      <ScoreRing score={match.score} />
      <div>
        <span className="dot-label" data-type={other.reportType}>{other.reportType === 'FOUND' ? 'Found' : 'Lost'}</span>
        <strong>{other.itemName}</strong>
        <PlaceAndTime report={other} />
        <p className="hint">{`Matches your ${mine.reportType.toLowerCase()} report: ${mine.itemName}`}</p>
        <WhyMatched mine={mine} other={other} score={match.score} />
        <div className="card-actions">
          <button type="button" onClick={() => onDetails(other.id)}>View details</button>
          {mine.reportType === 'LOST' && (
            <button type="button" className="profile-primary" disabled={asked} onClick={() => onClaim(match, other.itemName)}>
              {asked ? 'Request sent' : 'This is mine'}
            </button>
          )}
        </div>
      </div>
    </article>
  )
}

/* ---------- Dialog with a form ---------- */
function FormBody({ title, submitText, send, onDone, onExpired, onCancel, children }) {
  const [status, setStatus] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event) {
    event.preventDefault()
    const form = event.currentTarget
    setBusy(true)
    setStatus('')
    try {
      await send(new FormData(form))
      onDone()
    } catch (error) {
      if (error.status === 401) {
        onExpired()
        return
      }
      setStatus(error.message)
      setBusy(false)
    }
  }

  return (
    <>
      <h3>{title}</h3>
      <form className="report-form" onSubmit={submit}>
        {children}
        <p className="form-status" role="alert" hidden={!status}>{status}</p>
        <div className="report-form-actions">
          <button type="button" onClick={onCancel}>Cancel</button>
          <button type="submit" className="profile-primary" disabled={busy}>{submitText}</button>
        </div>
      </form>
    </>
  )
}

function ReviewFields() {
  const [share, setShare] = useState(false)
  return (
    <>
      <label className="check"><input type="checkbox" name="verified" />The detail matches the item</label>
      <p className="hint">Leaving the first box empty declines the request.</p>
      <label className="check">
        <input type="checkbox" name="share" checked={share} onChange={event => setShare(event.target.checked)} />
        Share my contact number
      </label>
      <label hidden={!share}>Contact number
        <input name="number" inputMode="tel" maxLength={20} pattern="\+?[0-9 ]{9,15}" placeholder="07X XXX XXXX" required={share} />
      </label>
    </>
  )
}

function MatchDialog({ dialog, onClose, onDone, onExpired }) {
  const ref = useRef(null)

  useEffect(() => {
    const element = ref.current
    if (dialog && !element.open) element.showModal()
    if (!dialog && element.open) element.close()
  }, [dialog])

  const cancel = () => ref.current.close()
  let body = null
  if (dialog?.type === 'ask') {
    const send = async data => {
      try {
        const created = await request('/api/recoveries', {
          method: 'POST', token: getToken(), json: { matchId: dialog.match.id, ownershipDetail: data.get('detail').trim() },
        })
        saveRequest(getToken(), { id: created.id ?? created.recoveryId, matchId: dialog.match.id, itemName: dialog.itemName, owner: true })
      } catch (error) {
        if (error.status === 409) throw new Error('A request for this match already exists.')
        throw error
      }
    }
    body = (
      <FormBody title="Request contact" submitText="Send request" send={send} onDone={onDone} onExpired={onExpired} onCancel={cancel}>
        <label>Tell the finder something only the owner knows
          <textarea name="detail" rows={3} required maxLength={1000} placeholder="For example, a scratch on the left side of the case" />
          <small>Only the finder can read this.</small>
        </label>
      </FormBody>
    )
  } else if (dialog?.type === 'review') {
    const send = data => {
      const ownershipVerified = data.has('verified')
      const shareContact = ownershipVerified && data.has('share')
      return request(`/api/recoveries/${encodeURIComponent(dialog.id)}/review`, {
        method: 'PATCH',
        token: getToken(),
        json: { ownershipVerified, shareContact, ...(shareContact && { contactNumber: data.get('number').trim() }) },
      })
    }
    body = (
      <FormBody title="Review request" submitText="Submit review" send={send} onDone={onDone} onExpired={onExpired} onCancel={cancel}>
        <ReviewFields />
      </FormBody>
    )
  } else if (dialog?.type === 'handover') {
    const send = () => request(`/api/recoveries/${encodeURIComponent(dialog.id)}/handover`, { method: 'POST', token: getToken() })
    body = (
      <FormBody title="Confirm handover" submitText="Yes, it's returned" send={send} onDone={onDone} onExpired={onExpired} onCancel={cancel}>
        <p>Have you given the item to its owner? Both reports will be marked returned.</p>
      </FormBody>
    )
  }

  return (
    <dialog
      ref={ref}
      className="report-dialog"
      id="match-dialog"
      onClose={onClose}
      onClick={event => { if (event.target === event.currentTarget) event.currentTarget.close() }}
    >
      {body}
    </dialog>
  )
}

/* ---------- Loading ---------- */
async function loadRequests(token, signal) {
  const items = []
  for (const entry of savedRequests(token)) {
    try {
      const data = await request('/api/recoveries/' + encodeURIComponent(entry.id), { token, signal })
      items.push({ entry, data })
    } catch (error) {
      if (error.status === 401 || signal.aborted) throw error
      items.push({ entry, failed: true })
    }
  }
  return items
}

async function loadMatches(token, signal) {
  const all = await request('/api/reports/mine', { token, signal })
  const reports = all.filter(report => report.status === 'OPEN')
  if (!reports.length) {
    return { items: [], note: all.length ? 'You have no open reports to match.' : 'Report a lost or found item first. Matches appear here.' }
  }
  const items = []
  try {
    for (const mine of reports) {
      const matches = await request('/api/matches?reportId=' + encodeURIComponent(mine.id), { token, signal })
      for (const match of matches) {
        const otherId = mine.reportType === 'LOST' ? match.foundReportId : match.lostReportId
        const other = await request('/api/reports/' + encodeURIComponent(otherId), { signal })
        items.push({ match, mine, other })
      }
    }
  } catch (error) {
    if (error.status === 401 || signal.aborted) throw error
    return { items: [], note: 'Matching is not available yet. Please try again later.', canRetry: true }
  }
  items.sort((a, b) => b.match.score - a.match.score)
  return { items, note: items.length ? '' : 'No possible matches yet.' }
}

export function Matches({ onOpenDetails, onSignIn }) {
  const token = useToken()
  const [expired, setExpired] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)
  const [dialog, setDialog] = useState(null)
  const [data, setData] = useState({ phase: 'loading', requests: [], matches: [], note: '', canRetry: false })
  const [openerStatus, setOpenerStatus] = useState('')
  const openerRef = useRef(null)
  const reload = () => setReloadKey(key => key + 1)

  useEffect(() => {
    if (token) setExpired(false)
  }, [token])

  useEffect(() => {
    if (!token) return
    const controller = new AbortController()
    const { signal } = controller
    setData({ phase: 'loading', requests: [], matches: [], note: '', canRetry: false })
    ;(async () => {
      try {
        const requests = await loadRequests(token, signal)
        if (signal.aborted) return
        setData({ phase: 'loading', requests, matches: [], note: '', canRetry: false })
        const { items, note, canRetry } = await loadMatches(token, signal)
        if (signal.aborted) return
        setData({ phase: 'ready', requests, matches: items, note, canRetry: Boolean(canRetry) })
      } catch (error) {
        if (signal.aborted) return
        if (error.status === 401) {
          clearSession()
          setExpired(true)
        } else {
          setData({ phase: 'error', requests: [], matches: [], note: '', canRetry: true })
        }
      }
    })()
    return () => controller.abort()
  }, [token, reloadKey])

  function sessionExpired() {
    setDialog(null)
    clearSession()
    setExpired(true)
  }

  // A finder opens a request with the ID the owner gave them.
  async function openRequest(event) {
    event.preventDefault()
    const form = event.currentTarget
    const id = form.elements.recoveryId.value.trim()
    setOpenerStatus('')
    try {
      const found = await request('/api/recoveries/' + encodeURIComponent(id), { token: getToken() })
      saveRequest(getToken(), { id, matchId: found.matchId, itemName: 'item you found', owner: false })
      form.reset()
      openerRef.current.open = false
      reload()
    } catch (error) {
      if (error.status === 401) sessionExpired()
      else setOpenerStatus(error.status === 403 ? 'That request is not yours.' : 'No request found with that ID.')
    }
  }

  let message = data.note
  let canSignIn = false
  let canRetry = data.canRetry
  if (!token) {
    message = expired ? 'Your session expired. Sign in again.' : 'Sign in to see your matches.'
    canSignIn = true
    canRetry = false
  } else if (data.phase === 'loading') {
    message = 'Looking for matches…'
  } else if (data.phase === 'error') {
    message = 'Could not load your matches.'
  }
  const saved = token ? savedRequests(token) : []

  return (
    <section className="screen" id="matches" aria-labelledby="matches-title">
      <div className="screen-head"><h1 id="matches-title" tabIndex={-1}>Possible matches</h1></div>
      <div className="stack" data-requests>
        {token && data.requests.map(item => (
          <RequestCard
            key={item.entry.id}
            {...item}
            onReview={id => setDialog({ type: 'review', id })}
            onHandover={id => setDialog({ type: 'handover', id })}
          />
        ))}
      </div>
      <p data-matches-message role="status" hidden={!message}>{message}</p>
      <button type="button" className="profile-primary" data-matches-sign-in hidden={!canSignIn} onClick={onSignIn}>Sign in</button>
      <button type="button" data-matches-retry hidden={!canRetry} onClick={reload}>Try again</button>
      <div className="stack" data-match-list>
        {token && data.matches.map((item, index) => (
          <MatchCard
            key={item.match.id}
            item={item}
            index={index}
            asked={saved.some(entry => entry.matchId === item.match.id)}
            onDetails={onOpenDetails}
            onClaim={(match, itemName) => setDialog({ type: 'ask', match, itemName })}
          />
        ))}
      </div>
      <p className="hint">The score shows how closely the details agree. It is not proof of ownership.</p>
      <details className="opener" data-open-request hidden={!token} ref={openerRef}>
        <summary>Are you the finder? Open a request</summary>
        <form onSubmit={openRequest}>
          <input name="recoveryId" required aria-label="Request ID" placeholder="Request ID" />
          <button type="submit" className="profile-primary">Open</button>
        </form>
        <p className="hint" role="alert" data-opener-status>{openerStatus}</p>
      </details>
      <MatchDialog
        dialog={dialog}
        onClose={() => setDialog(null)}
        onDone={() => { setDialog(null); reload() }}
        onExpired={sessionExpired}
      />
    </section>
  )
}
