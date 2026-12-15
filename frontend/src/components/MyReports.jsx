import { useEffect, useState } from 'react'
import { request } from '../reports-api.js'
import { clearSession, useToken } from '../session.js'
import { ReportCard } from './ReportCard.jsx'

const FILTERS = ['All', 'Open', 'Returned']
const stateOf = report => (report.status === 'RETURNED' ? 'Returned' : 'Open')

export function MyReports({ onOpen, onFindMatches, onSignIn }) {
  const token = useToken()
  const [filter, setFilter] = useState('All')
  const [expired, setExpired] = useState(false)
  const [retryKey, setRetryKey] = useState(0)
  const [load, setLoad] = useState({ phase: 'loading', reports: [] })

  useEffect(() => {
    if (token) setExpired(false)
  }, [token])

  useEffect(() => {
    if (!token) return
    const controller = new AbortController()
    setLoad({ phase: 'loading', reports: [] })
    request('/api/reports/mine', { token, signal: controller.signal })
      .then(reports => { if (!controller.signal.aborted) setLoad({ phase: 'ready', reports }) })
      .catch(error => {
        if (controller.signal.aborted) return
        if (error.status === 401) {
          clearSession()
          setExpired(true)
        } else {
          setLoad({ phase: 'error', reports: [] })
        }
      })
    return () => controller.abort()
  }, [token, retryKey])

  const visible = load.reports.filter(report => filter === 'All' || stateOf(report) === filter)
  let message = ''
  let canSignIn = false
  let canRetry = false
  if (!token) {
    message = expired ? 'Your session expired. Sign in again.' : 'Sign in to see your reports.'
    canSignIn = true
  } else if (load.phase === 'loading') {
    message = 'Loading your reports…'
  } else if (load.phase === 'error') {
    message = 'Could not load your reports.'
    canRetry = true
  } else if (!load.reports.length) {
    message = 'No reports yet.'
  } else if (!visible.length) {
    message = `No ${filter.toLowerCase()} reports.`
  }

  return (
    <section className="feed" id="my-reports" aria-labelledby="my-reports-title">
      <h1 id="my-reports-title" tabIndex={-1}>My reports</h1>
      <div className="filters" role="group" aria-label="Report status">
        {FILTERS.map(option => (
          <button key={option} type="button" data-mine-filter={option} aria-pressed={filter === option}
            onClick={() => setFilter(option)}>{option}</button>
        ))}
      </div>
      <p data-mine-message role="status" hidden={!message}>{message}</p>
      <button type="button" className="profile-primary" data-mine-sign-in hidden={!canSignIn} onClick={onSignIn}>Sign in</button>
      <button type="button" data-mine-retry hidden={!canRetry} onClick={() => setRetryKey(key => key + 1)}>Try again</button>
      <div className="reports">
        {token && visible.map(report => (
          <ReportCard key={report.id} report={report} suffix={' · ' + stateOf(report)} onOpen={onOpen}>
            {report.status === 'OPEN' && report.reportType === 'LOST' && (
              <button
                type="button"
                className="find-matches"
                onClick={event => { event.stopPropagation(); onFindMatches() }}
              >Find matches</button>
            )}
          </ReportCard>
        ))}
      </div>
      <a className="demo-browse-link" href="#property-desk-feed">Browse campus reports</a>
    </section>
  )
}
