import { campusDate } from '../format.js'

// One report in the campus feed or My reports. Opens the details dialog.
export function ReportCard({ report, suffix = '', onOpen, children }) {
  const kind = report.reportType === 'FOUND' ? 'Found' : 'Lost'

  function onKeyDown(event) {
    if (event.key !== 'Enter' && event.key !== ' ') return
    if (event.target !== event.currentTarget) return
    event.preventDefault()
    onOpen(report.id)
  }

  return (
    <article
      className="report"
      data-report-kind={kind}
      data-report-id={report.id}
      tabIndex={0}
      role="button"
      aria-haspopup="dialog"
      onClick={() => onOpen(report.id)}
      onKeyDown={onKeyDown}
    >
      <small data-status={kind}>
        <span className="report-status-text">{report.status === 'RETURNED' ? 'Returned' : kind}</span>
      </small>
      <strong data-item-name>{report.itemName}</strong>
      <small data-location>{report.campusLocation}</small>
      <time dateTime={report.occurredAt} data-occurred>
        {campusDate.format(new Date(report.occurredAt)) + suffix}
      </time>
      {children}
    </article>
  )
}
