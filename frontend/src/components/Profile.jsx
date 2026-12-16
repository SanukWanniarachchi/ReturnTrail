import { useRef, useState } from 'react'
import { request } from '../reports-api.js'
import { Icon } from '../icons.jsx'
import { clearSession, getToken, getUser, saveUser, useToken } from '../session.js'

// Account endpoints in the Reports service (added 16 Dec 2026, not yet in the README):
//   PATCH /api/auth/me           { displayName } or { studentEmail }
//   PATCH /api/auth/me/password  { currentPassword, newPassword, confirmPassword }  (8 or more characters)
const ACCOUNT_PATH = '/api/auth/me'

const DONE = { name: 'Name updated.', email: 'Email updated.', password: 'Password changed.' }

// One "change my ..." panel. Saving shows "not available yet" until the auth service has the endpoint.
function Setting({ kind, icon, label, onSaved, onSessionLost, children }) {
  const detailsRef = useRef(null)
  const formRef = useRef(null)
  const [note, setNote] = useState('')
  const [busy, setBusy] = useState(false)

  // A failed save can mean an expired session, or an endpoint that does not exist yet.
  async function explain(error) {
    if (error.status === 400 || error.status === 409) return error.message
    try {
      await request('/api/reports/mine', { token: getToken() })
    } catch (check) {
      if (check.status === 401) {
        onSessionLost()
        return ''
      }
    }
    return 'Saving this is not available yet.'
  }

  function toggled() {
    const form = formRef.current
    form.reset()
    setNote('')
    if (detailsRef.current.open && kind === 'name') form.elements.displayName.value = getUser().displayName ?? ''
  }

  function closePanel() {
    detailsRef.current.open = false
    detailsRef.current.querySelector('summary').focus()
  }

  async function submit(event) {
    event.preventDefault()
    const form = formRef.current
    const data = Object.fromEntries(new FormData(form))
    if (kind === 'password' && data.newPassword !== data.confirmPassword) {
      form.elements.confirmPassword.setCustomValidity('The new passwords must match.')
      form.elements.confirmPassword.reportValidity()
      return
    }
    if (kind === 'name') {
      data.displayName = data.displayName.trim()
      if (!data.displayName) return
    }
    setBusy(true)
    try {
      await request(kind === 'password' ? ACCOUNT_PATH + '/password' : ACCOUNT_PATH, {
        method: 'PATCH', token: getToken(), json: data,
      })
      if (kind === 'name') saveUser({ ...getUser(), displayName: data.displayName })
      detailsRef.current.open = false
      onSaved(DONE[kind])
    } catch (error) {
      setNote(await explain(error))
    } finally {
      setBusy(false)
    }
  }

  return (
    <details className="profile-setting" name="profile-settings" ref={detailsRef} onToggle={toggled}>
      <summary>
        <Icon name={icon} />
        <span>{label}</span>
        <span className="profile-chevron" aria-hidden="true"><Icon name="chevron-right" /></span>
      </summary>
      <form
        className="profile-form"
        data-profile-form={kind}
        ref={formRef}
        onSubmit={submit}
        onInput={() => {
          formRef.current.elements.confirmPassword?.setCustomValidity('')
          setNote('')
          onSaved('')
        }}
      >
        {children}
        <p className="form-status" role="alert" hidden={!note}>{note}</p>
        <div className="profile-actions">
          <button type="submit" className="profile-primary" disabled={busy}>{`Save ${kind}`}</button>
          <button type="button" data-profile-cancel onClick={closePanel}>Cancel</button>
        </div>
      </form>
    </details>
  )
}

export function Profile({ onSignIn }) {
  const token = useToken()
  const [status, setStatus] = useState('')
  const signedIn = Boolean(token)
  const user = signedIn ? getUser() : {}

  function signOut(message) {
    clearSession()
    setStatus(message)
    // Signed out (or the session ran out): go back to the login page.
    window.location.assign('/login.html')
  }

  return (
    <section className="profile-screen" id="profile" aria-labelledby="profile-title">
      <header className="profile-heading">
        <h1 id="profile-title" tabIndex={-1}>Your profile</h1>
      </header>
      <div className="profile-identity">
        <span className="profile-avatar" aria-hidden="true"><Icon name="user-round" /></span>
        <strong data-profile-name>{signedIn ? user.displayName || 'NSBM student' : 'Not signed in'}</strong>
        <small data-profile-id>{user.studentId ? 'Student ID ' + user.studentId : ''}</small>
      </div>
      {signedIn && (
        <div className="profile-settings" aria-label="Account settings">
          <Setting kind="name" icon="user-round" label="Display name" onSaved={setStatus}
            onSessionLost={() => signOut('Your session expired. Sign in again.')}>
            <label htmlFor="profile-name">New display name</label>
            <input id="profile-name" name="displayName" maxLength={60} autoComplete="name" required />
          </Setting>
          <Setting kind="email" icon="mail" label="Change email" onSaved={setStatus}
            onSessionLost={() => signOut('Your session expired. Sign in again.')}>
            <label htmlFor="profile-email">New student email</label>
            <input id="profile-email" name="studentEmail" type="email" maxLength={254} autoComplete="email"
              pattern="[^@\s]+@students\.nsbm\.ac\.lk" title="Use your @students.nsbm.ac.lk address" required />
          </Setting>
          <Setting kind="password" icon="lock-keyhole" label="Change password" onSaved={setStatus}
            onSessionLost={() => signOut('Your session expired. Sign in again.')}>
            <label htmlFor="current-password">Current password</label>
            <input id="current-password" name="currentPassword" type="password" autoComplete="current-password" required />
            <label htmlFor="new-password">New password</label>
            <input id="new-password" name="newPassword" type="password" minLength={8} autoComplete="new-password" required />
            <label htmlFor="confirm-password">Confirm new password</label>
            <input id="confirm-password" name="confirmPassword" type="password" autoComplete="new-password" required />
          </Setting>
        </div>
      )}
      <div className="profile-actions">
        {signedIn
          ? <button type="button" data-profile-sign-out onClick={() => signOut('You are signed out.')}>Sign out</button>
          : <button type="button" className="profile-primary" data-profile-sign-in onClick={() => { setStatus(''); onSignIn() }}>Sign in</button>}
      </div>
      <p className="profile-status" role="status">{status}</p>
    </section>
  )
}
