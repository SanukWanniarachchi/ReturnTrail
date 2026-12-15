import { useEffect, useRef, useState } from 'react'
import { request } from '../reports-api.js'
import { saveSession } from '../session.js'
import { APP_NAME } from '../format.js'

// The sign-in pop-up. `auth` is { notice } while it is open, otherwise null.
export function AuthDialog({ auth, onClose }) {
  const dialogRef = useRef(null)
  const formRef = useRef(null)
  const [status, setStatus] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (!auth) return
    setStatus(auth.notice ?? '')
    if (!dialogRef.current.open) dialogRef.current.showModal()
  }, [auth])

  async function submit(event) {
    event.preventDefault()
    const dialog = dialogRef.current
    const data = Object.fromEntries(new FormData(formRef.current))
    setBusy(true)
    setStatus('')
    try {
      const result = await request('/api/auth/login', { method: 'POST', json: data })
      if (!dialog.open) return
      dialog.close()
      saveSession(result.accessToken, { displayName: result.user?.displayName, studentId: data.studentId })
    } catch (error) {
      setStatus(error.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <dialog
      ref={dialogRef}
      className="report-dialog auth-dialog"
      id="report-auth"
      aria-labelledby="report-auth-title"
      onClose={() => { formRef.current.reset(); onClose() }}
    >
      <h3 id="report-auth-title">Sign in to {APP_NAME}</h3>
      <form className="report-form" ref={formRef} onSubmit={submit}>
        <label>Student ID<input name="studentId" required inputMode="numeric" pattern="[0-9]{5}" autoComplete="username" /></label>
        <label>Password<input name="password" type="password" required autoComplete="current-password" /></label>
        <p className="form-status" role="status" hidden={!status}>{status}</p>
        <div className="report-form-actions">
          <button type="button" onClick={() => dialogRef.current.close()}>Cancel</button>
          <button type="submit" className="profile-primary" disabled={busy}>Sign in</button>
        </div>
      </form>
    </dialog>
  )
}
