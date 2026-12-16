import { useEffect, useRef, useState } from 'react'
import { request } from '../reports-api.js'
import { SIGNED_IN, clearSession, getToken } from '../session.js'

const CATEGORIES = [
  ['ELECTRONICS', 'Electronics'],
  ['STUDENT_ID', 'Student ID'],
  ['CLOTHING', 'Clothing'],
  ['PERSONAL_ITEMS', 'Personal items'],
  ['OTHER', 'Other'],
]

// Suggested places. Students can still type any place; a typed place that matches one of these
// (ignoring capitals) is saved with the suggested spelling, so "library" and "Library" are one place.
const PLACES = [
  'Student Centre', 'Library', 'Canteen', 'Computing Lab', 'Lecture Hall 1', 'Lecture Hall 2',
  'Lecture Hall 3', 'Auditorium', 'Main Gate', 'Car Park', 'Sports Complex', 'Study Area',
]
const canonicalPlace = text => PLACES.find(place => place.toLowerCase() === text.toLowerCase()) ?? text

const reduceMotion = matchMedia('(prefers-reduced-motion: reduce)')

// The lost / found report form. It grows out of the button that opened it.
// `report` is { kind: 'lost' | 'found', trigger: the button } while it is open, otherwise null.
export function ReportDialog({ report, onClose, onSaved, onNeedSignIn }) {
  const dialogRef = useRef(null)
  const contentRef = useRef(null)
  const formRef = useRef(null)
  const submitRef = useRef(null)
  const photosRef = useRef(null)
  const uploaded = useRef([])
  const motion = useRef({ animations: [], closing: false })
  const busyRef = useRef(false)
  const [busy, setBusy] = useState(false)
  const [status, setStatus] = useState('')
  const [previews, setPreviews] = useState([])
  const previewUrls = useRef([])
  const kind = report?.kind
  const found = kind === 'found'
  const badCount = found && previews.length > 0 && (previews.length < 2 || previews.length > 3)

  // Small pictures of the chosen files, so students can check them before submitting.
  function showPreviews(files) {
    previewUrls.current.forEach(url => URL.revokeObjectURL(url))
    previewUrls.current = [...files].map(file => URL.createObjectURL(file))
    setPreviews(previewUrls.current.map((url, index) => ({ url, name: files[index].name })))
  }
  useEffect(() => () => previewUrls.current.forEach(url => URL.revokeObjectURL(url)), [])

  function animateOpen(trigger) {
    const dialog = dialogRef.current
    const content = contentRef.current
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
    motion.current.animations = [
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

  // Open: start with an empty form every time.
  useEffect(() => {
    if (!report) return
    const dialog = dialogRef.current
    const form = formRef.current
    form.reset()
    setStatus('')
    uploaded.current = []
    showPreviews([])
    photosRef.current.setCustomValidity('')
    // Nothing can be lost or found in the future. The value is Sri Lanka time (+05:30).
    form.elements.occurredAt.max = new Date(Date.now() + 330 * 60000).toISOString().slice(0, 16)
    if (!dialog.open) dialog.showModal()
    animateOpen(report.trigger)
  }, [report])

  // Signing in from the pop-up while the form is open.
  useEffect(() => {
    function signedIn() {
      if (!dialogRef.current?.open) return
      setStatus('Signed in. Select Submit report to save your report.')
      submitRef.current?.focus()
    }
    window.addEventListener(SIGNED_IN, signedIn)
    return () => window.removeEventListener(SIGNED_IN, signedIn)
  }, [])

  function closeWithMotion(event) {
    event?.preventDefault()
    const dialog = dialogRef.current
    const state = motion.current
    if (busyRef.current || state.closing) return
    if (reduceMotion.matches || !state.animations.length) {
      dialog.close()
      return
    }
    state.closing = true
    delete dialog.dataset.expanded
    for (const animation of state.animations) animation.reverse()
    Promise.all(state.animations.map(animation => animation.finished))
      .then(() => { if (dialog.open) dialog.close() })
      .catch(() => {})
  }

  function handleClosed() {
    const dialog = dialogRef.current
    for (const animation of motion.current.animations) animation.cancel()
    motion.current = { animations: [], closing: false }
    delete dialog.dataset.expanded
    onClose()
  }

  async function submit(event) {
    event.preventDefault()
    if (busyRef.current) return
    const form = formRef.current
    const photos = [...form.elements.photos.files]
    if (found && (photos.length < 2 || photos.length > 3)) {
      photosRef.current.setCustomValidity('Choose two or three photos for a found report.')
      photosRef.current.reportValidity()
      return
    }
    const token = getToken()
    if (!token) {
      onNeedSignIn('')
      return
    }

    const data = new FormData(form)
    const json = {
      itemName: data.get('itemName').trim(),
      category: data.get('category'),
      campusLocation: canonicalPlace(data.get('campusLocation').trim()),
      occurredAt: data.get('occurredAt') + ':00+05:30',
      description: data.get('description').trim(),
      reportType: kind.toUpperCase(),
      photoIds: uploaded.current,
    }
    busyRef.current = true
    setBusy(true)
    setStatus('Saving report…')
    try {
      for (const photo of photos.slice(json.photoIds.length)) {
        const body = new FormData()
        body.append('file', photo)
        const { photoId } = await request('/api/reports/photos', { method: 'POST', body, token })
        json.photoIds.push(photoId)
      }
      const saved = await request('/api/reports', { method: 'POST', json, token })
      busyRef.current = false
      setBusy(false)
      const dialog = dialogRef.current
      if (dialog.open) dialog.close()
      history.replaceState(null, '', '/#property-desk-feed')
      onSaved(saved)
    } catch (error) {
      setStatus(error.message)
      if (error.status === 401) {
        clearSession()
        uploaded.current = []
        onNeedSignIn('Your session expired. Sign in again to submit.')
      }
    } finally {
      busyRef.current = false
      setBusy(false)
    }
  }

  return (
    <dialog
      ref={dialogRef}
      className="report-dialog"
      id="report-preview"
      aria-labelledby="property-desk-report-title"
      onCancel={closeWithMotion}
      onClose={handleClosed}
    >
      <div className="report-dialog-content" ref={contentRef}>
        <h3 id="property-desk-report-title" tabIndex={-1}>{kind ? `Report a ${kind} item` : ''}</h3>
        <div>
          <form className="report-form" ref={formRef} onSubmit={submit}>
            <div className="report-form-grid">
              <label>Item name<input name="itemName" required maxLength={150} placeholder="e.g. Black earbuds" disabled={busy} /></label>
              <label>Category<select name="category" required disabled={busy} defaultValue="">
                <option value="">Select a category</option>
                {CATEGORIES.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select></label>
              <label><span>{found ? 'Where did you find it?' : 'Where did you last see it?'}</span>
                <input name="campusLocation" required maxLength={200} placeholder="e.g. Student Centre" list="campus-places"
                  autoComplete="off" disabled={busy} />
                <datalist id="campus-places">{PLACES.map(place => <option key={place} value={place} />)}</datalist></label>
              <label><span>{found ? 'When did you find it?' : 'When did you last see it?'}</span>
                <input name="occurredAt" type="datetime-local" required disabled={busy} /><small>Sri Lanka time</small></label>
            </div>
            <label>Description<textarea name="description" rows={3} required maxLength={2000}
              placeholder="Describe the item and any visible details." disabled={busy} /></label>
            <label>Photos<input
              name="photos"
              ref={photosRef}
              type="file"
              accept="image/jpeg,image/png"
              aria-describedby="photo-hint"
              multiple
              disabled={busy}
              onChange={() => {
                photosRef.current.setCustomValidity('')
                uploaded.current = []
                showPreviews(photosRef.current.files)
              }}
            /><small id="photo-hint">{found ? 'Add 2–3 photos from different angles. JPG or PNG.' : 'Optional. JPG or PNG.'}</small></label>
            {previews.length > 0 && (
              <>
                <p className="photo-count" data-bad={badCount ? '' : undefined} role="status">
                  {previews.length} {previews.length === 1 ? 'photo' : 'photos'} selected{badCount ? '. Choose two or three.' : '.'}
                </p>
                <ul className="photo-previews">
                  {previews.map((photo, index) => (
                    <li key={photo.url}><img src={photo.url} alt={`Selected photo ${index + 1}: ${photo.name}`} /></li>
                  ))}
                </ul>
              </>
            )}
            <p className="form-status" role="status" hidden={!status}>{status}</p>
            <div className="report-form-actions">
              <button type="button" disabled={busy} onClick={closeWithMotion}>Cancel</button>
              <button type="submit" className="profile-primary" ref={submitRef} disabled={busy}>Submit report</button>
            </div>
          </form>
        </div>
      </div>
    </dialog>
  )
}
