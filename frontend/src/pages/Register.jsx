
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import Shell from '../components/Shell'
import Icon from '../components/Icon'
import PasswordField from '../components/PasswordField'
import TermsModal from '../components/TermsModal'
import { registerUser, errorText } from '../auth'

const tiles = [
  { icon: 'search', label: 'Search', small: 'Find lost items' },
  { icon: 'shield', label: 'Verify', small: 'Confirm ownership' },
  { icon: 'users', label: 'Recover', small: 'Get reunited' },
]

export default function Register() {
  const [msg, setMsg] = useState({ text: '', ok: false })
  const [agreed, setAgreed] = useState(false)
  const [showTerms, setShowTerms] = useState(false)
  const navigate = useNavigate()

  async function onSubmit(e) {
    e.preventDefault()

    const f = new FormData(e.target)

    if (f.get('password') !== f.get('confirm'))
      return setMsg({ ok: false, text: 'Passwords do not match.' })

    if (!agreed)
      return setMsg({ ok: false, text: 'Accept the Terms & Conditions to continue.' })

    try {
      const r = await registerUser({
        fullName: f.get('fullName'),
        studentId: f.get('studentId'),
        email: f.get('email'),
        password: f.get('password'),
        confirmPassword: f.get('confirm'),
        termsAccepted: agreed,
})

if (!r.ok)
    return setMsg({
        ok: false,
        text: errorText(r.data, 'Registration failed.')
    })

      setMsg({ ok: true, text: 'Account created. Taking you to login…' })
      setTimeout(() => navigate('/'), 1200)

    } catch (error) {
      setMsg({
        ok: false,
        text: error.message || 'Registration failed. Please try again.'
      })
    }
  }

  return (
    <>
      <Shell
        heading={<>Join NSBM’s<br />Lost &amp; <b>Found</b> Community</>}
        sub="Register now to help our community find lost items and get reunited with what matters."
        tiles={tiles}
        onSubmit={onSubmit}
      >
        <div className="badge"><Icon n="user-plus" className="" /></div>
        <h2>Create Your Account</h2>
        <div className="divider">Join NSBM ReturnTrail</div>

        <label className="field"><Icon n="user" />
          <input name="fullName" placeholder="Full Name" autoComplete="name" required /></label>

        <label className="field"><Icon n="cap" />
          <input name="studentId" placeholder="NSBM Student ID" inputMode="numeric" pattern="\d{5}" maxLength={5}
            title="Your 5-digit NSBM student ID" required /></label>

        <label className="field"><Icon n="mail" />
          <input name="email" type="email" placeholder="Student Email (name@students.nsbm.ac.lk)" autoComplete="email"
            pattern="[A-Za-z0-9._%+\-]+@students\.nsbm\.ac\.lk" title="Your NSBM email, like name@students.nsbm.ac.lk" required /></label>

        <PasswordField name="password" placeholder="Password (8 or more characters)" autoComplete="new-password" minLength={8} />
        <PasswordField name="confirm" placeholder="Confirm Password" autoComplete="new-password" minLength={8} />

        <div className="row">
          <label>
            <input type="checkbox" checked={agreed} onChange={(e) => setAgreed(e.target.checked)} />
            I agree to the{' '}
            <button type="button" className="linkbtn" onClick={() => setShowTerms(true)}>
              Terms &amp; Conditions
            </button>
          </label>
        </div>

        <button className="btn primary" type="submit">Register <Icon n="arrow" /></button>
        <div className={`msg ${msg.ok ? 'ok' : 'err'}`} role="status">{msg.text}</div>
        <Link className="btn ghost" to="/">Back to Login</Link>
        <div className="divider">or</div>
        <div className="switch">Already have an Account? <Link to="/">Login here</Link></div>
      </Shell>

      <TermsModal
        open={showTerms}
        onClose={() => setShowTerms(false)}
        onAccept={() => { setAgreed(true); setShowTerms(false) }}
      />
    </>
  )
}
