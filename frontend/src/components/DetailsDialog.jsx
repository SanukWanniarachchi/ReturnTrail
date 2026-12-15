import { useEffect, useRef, useState } from 'react'
import { request } from '../reports-api.js'
import { campusDate } from '../format.js'

// The report details pop-up. `id` is the report to show, or null when closed.
export function DetailsDialog({ id, onClose }) {
  const dialogRef = useRef(null)
  const [view, setView] = useState({ phase: 'loading' })

  useEffect(() => {
    if (!id) return
    const controller = new AbortController()
    setView({ phase: 'loading' })
    if (!dialogRef.current.open) dialogRef.current.showModal()
    request('/api/reports/' + encodeURIComponent(id), { signal: controller.signal })
      .then(report => { if (!controller.signal.aborted) setView({ phase: 'ready', report }) })
      .catch(error => { if (!controller.signal.aborted) setView({ phase: 'error', missing: error.status === 404 }) })
    return () => controller.abort()
  }, [id])

  const { report } = view
  let body
  if (view.phase === 'loading') body = <p>Loading…</p>
  else if (view.phase === 'error') body = <p>{view.missing ? 'This report no longer exists.' : 'Could not load this report.'}</p>
  else {
    const kind = report.reportType === 'FOUND' ? 'Found' : 'Lost'
    const state = report.status === 'RETURNED' ? 'Returned' : 'Open'
    body = (
      <>
        <p className="details-meta">{`${kind} · ${state}`}</p>
        <p className="details-meta">{`${report.campusLocation} · ${campusDate.format(new Date(report.occurredAt))}`}</p>
        <p>{report.description}</p>
        {report.photos.length ? (
          <div className="details-photos">
            {report.photos.map((photo, index) => (
              <img key={photo.id ?? index} src={photo.url} alt={`Photo ${index + 1} of ${report.itemName}`} />
            ))}
          </div>
        ) : <p className="details-meta">No photos were added.</p>}
      </>
    )
  }

  return (
    <dialog ref={dialogRef} className="report-dialog" id="report-details" aria-labelledby="report-details-title" onClose={onClose}>
      <h3 id="report-details-title">{view.phase === 'ready' ? report.itemName : 'Report details'}</h3>
      <div data-details-body>{body}</div>
      <div className="report-form-actions"><button type="button" onClick={() => dialogRef.current.close()}>Close</button></div>
    </dialog>
  )
}
