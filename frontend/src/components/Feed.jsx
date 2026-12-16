import { useEffect, useState } from 'react'
import { request } from '../reports-api.js'
import { Icon } from '../icons.jsx'
import { ReportCard } from './ReportCard.jsx'

const FILTERS = ['All', 'Lost', 'Found']

// The campus feed: search, the All/Lost/Found filter, and the newest reports first.
export function Feed({ confirmation, reloadKey, onOpen, onReset }) {
  const [query, setQuery] = useState('')
  const [searched, setSearched] = useState('')
  const [filter, setFilter] = useState('All')
  const [retryKey, setRetryKey] = useState(0)
  const [feed, setFeed] = useState({ reports: [], message: 'Loading campus reports…', canRetry: false, busy: true })

  // Wait a moment after typing before asking the server.
  useEffect(() => {
    const timer = setTimeout(() => setSearched(query.trim()), 250)
    return () => clearTimeout(timer)
  }, [query])

  // A new report resets the search and filter, then reloads.
  useEffect(() => {
    if (!onReset) return
    setQuery('')
    setSearched('')
    setFilter('All')
  }, [onReset])

  useEffect(() => {
    const controller = new AbortController()
    const params = new URLSearchParams()
    if (searched) params.set('q', searched)
    if (filter !== 'All') params.set('reportType', filter.toUpperCase())
    setFeed(current => ({ ...current, busy: true }))
    request('/api/reports?' + params, { signal: controller.signal })
      .then(reports => {
        if (controller.signal.aborted) return
        setFeed({
          reports,
          message: reports.length ? '' : searched || filter !== 'All' ? 'No matching reports.' : 'No campus reports yet.',
          canRetry: false,
          busy: false,
        })
      })
      .catch(() => {
        if (controller.signal.aborted) return
        setFeed({ reports: [], message: 'Could not load campus reports.', canRetry: true, busy: false })
      })
    return () => controller.abort()
  }, [searched, filter, reloadKey, retryKey])

  return (
    <section className="feed" id="property-desk-feed" aria-labelledby="property-desk-feed-title">
      <div className="campus-feed-lead">
        <div className="feed-title-row">
          <span className="feed-mark" aria-hidden="true"><Icon name="clipboard-list" /></span>
          <h3 id="property-desk-feed-title" tabIndex={-1}>Campus reports</h3>
        </div>
      </div>
      <p id="report-confirmation" className="report-confirmation" role="status" hidden={!confirmation}>{confirmation}</p>
      <div className="campus-feed-panel">
        <div className="feed-controls">
          <label className="search-box">
            <Icon name="search" />
            <input
              type="search"
              aria-label="Search campus reports"
              placeholder="Search items or locations"
              value={query}
              onChange={event => setQuery(event.target.value)}
            />
          </label>
          <div className="filters" role="group" aria-label="Report type">
            {FILTERS.map(option => (
              <button key={option} type="button" data-filter={option} aria-pressed={filter === option}
                onClick={() => setFilter(option)}>{option}</button>
            ))}
          </div>
        </div>
        <div className="reports" aria-live="polite" aria-busy={feed.busy || undefined}>
          <div className="empty-notice" hidden={!feed.message}>
            <span className="empty-notice-icon" aria-hidden="true"><Icon name="package-open" /></span>
            <p data-empty>{feed.message}</p>
            <button type="button" data-retry-feed hidden={!feed.canRetry} onClick={() => setRetryKey(key => key + 1)}>
              Try again
            </button>
          </div>
          {feed.reports.map(report => <ReportCard key={report.id} report={report} onOpen={onOpen} />)}
        </div>
      </div>
    </section>
  )
}
