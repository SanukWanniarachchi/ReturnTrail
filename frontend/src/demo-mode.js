// DEMO MODE: development only, opened with ?demo. Every /api call is answered with
// made-up data in the README's shapes. Nothing reaches a server and nothing is saved.
import { TOKEN_KEY } from './report-views.js'

const report = (id, itemName, reportType, campusLocation, occurredAt, description) =>
  ({ id, itemName, reportType, category: 'ELECTRONICS', campusLocation, occurredAt, status: 'OPEN', description, photos: [] })

const reports = [
  report('lost-1', 'Black earbuds', 'LOST', 'Student Centre', '2026-12-11T13:30:00+05:30', 'Black earbuds in a small case.'),
  report('found-1', 'Wireless earphones', 'FOUND', 'Student Centre', '2026-12-11T15:05:00+05:30', 'Dark earphones found by the entrance.'),
  report('found-2', 'Earbud case', 'FOUND', 'Lecture Hall 3', '2026-12-11T17:20:00+05:30', 'White charging case left on a seat.'),
]
const owners = { 'lost-1': 'owner', 'found-1': 'finder', 'found-2': 'other' }
const matches = [
  { id: 'match-1', lostReportId: 'lost-1', foundReportId: 'found-1', score: 100 },
  { id: 'match-2', lostReportId: 'lost-1', foundReportId: 'found-2', score: 70 },
]
const recoveries = []

const token = role => `demo.${btoa(JSON.stringify({ sub: 'demo-' + role }))}.demo`
const role = () => sessionStorage.getItem(TOKEN_KEY) === token('finder') ? 'finder' : 'owner'

const reply = (body, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
const summary = ({ photos, description, ...rest }) => rest

function view(recovery) {
  return {
    id: recovery.id,
    matchId: recovery.matchId,
    status: recovery.status,
    contactShared: recovery.contactShared,
    ...(role() === 'finder' && { ownershipDetail: recovery.ownershipDetail }),
    ...(role() === 'owner' && recovery.contactShared && { contactNumber: recovery.contactNumber }),
  }
}

const realFetch = window.fetch.bind(window)
window.fetch = async (input, options = {}) => {
  const url = new URL(typeof input === 'string' ? input : input.url, location.origin)
  if (!url.pathname.startsWith('/api/')) return realFetch(input, options)
  const method = options.method ?? 'GET'
  const path = url.pathname
  const body = typeof options.body === 'string' ? JSON.parse(options.body) : null

  if (path === '/api/auth/login') return reply({ accessToken: token('owner'), user: { displayName: 'Demo Owner' } })
  if (path.startsWith('/api/auth/me')) return reply({})
  if (path === '/api/reports' && method === 'GET') {
    const q = (url.searchParams.get('q') ?? '').toLowerCase()
    const type = url.searchParams.get('reportType')
    return reply(reports.filter(item => (!type || item.reportType === type) &&
      `${item.itemName} ${item.campusLocation}`.toLowerCase().includes(q)).map(summary))
  }
  if (path === '/api/reports/mine') return reply(reports.filter(item => owners[item.id] === role()).map(summary))
  if (path === '/api/matches') {
    const id = url.searchParams.get('reportId')
    return reply(matches.filter(match => match.lostReportId === id || match.foundReportId === id))
  }
  if (path === '/api/recoveries' && method === 'POST') {
    if (recoveries.some(item => item.matchId === body.matchId)) return reply({ message: 'Already requested.' }, 409)
    const recovery = { id: `demo-request-${recoveries.length + 1}`, ...body, status: 'REQUESTED', contactShared: false }
    recoveries.push(recovery)
    return reply(view(recovery), 201)
  }
  const [, id, action] = path.match(/^\/api\/recoveries\/([^/]+)(?:\/(review|handover))?$/) ?? []
  if (id) {
    const recovery = recoveries.find(item => item.id === id)
    if (!recovery) return reply({ message: 'Not found.' }, 404)
    if (action === 'review') {
      recovery.status = body.ownershipVerified ? 'VERIFIED' : 'DECLINED'
      recovery.contactShared = body.shareContact
      recovery.contactNumber = body.contactNumber
    } else if (action === 'handover') {
      recovery.status = 'RETURNED'
      const match = matches.find(item => item.id === recovery.matchId)
      for (const item of reports) {
        if (item.id === match.lostReportId || item.id === match.foundReportId) item.status = 'RETURNED'
      }
    }
    return reply(view(recovery))
  }
  const found = reports.find(item => path === '/api/reports/' + item.id)
  if (found) return reply(found)
  return reply({ message: 'This is demo mode, so nothing is saved.' }, 503)
}

// Saved request lists from an earlier demo would point at requests that no longer exist.
for (const who of ['owner', 'finder']) localStorage.removeItem('returntrail-requests:demo-' + who)
sessionStorage.setItem(TOKEN_KEY, token('owner'))
sessionStorage.setItem('returntrail-user', JSON.stringify({ displayName: 'Demo Owner', studentId: '00000' }))

const bar = document.createElement('div')
bar.className = 'demo-bar'
bar.append('Demo mode: made-up data, nothing is saved. Viewing as')
for (const who of ['owner', 'finder']) {
  const choice = document.createElement('button')
  choice.type = 'button'
  choice.textContent = who === 'owner' ? 'Owner' : 'Finder'
  choice.setAttribute('aria-pressed', String(who === 'owner'))
  choice.addEventListener('click', () => {
    // The finder opens the owner's requests by ID in the real app; demo mode does it for you.
    sessionStorage.setItem(TOKEN_KEY, token(who))
    if (who === 'finder') {
      const list = recoveries.map(item => ({ id: item.id, matchId: item.matchId, itemName: 'Wireless earphones', owner: false }))
        .filter(item => item.matchId === 'match-1')
      localStorage.setItem('returntrail-requests:demo-finder', JSON.stringify(list))
    }
    for (const other of bar.querySelectorAll('button')) other.setAttribute('aria-pressed', String(other === choice))
    window.dispatchEvent(new CustomEvent('returntrail:signed-in'))
  })
  bar.append(choice)
}
document.querySelector('#property-desk-home .app-header').after(bar)
