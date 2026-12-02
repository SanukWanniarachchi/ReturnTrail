import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import Shell from '../components/Shell'
import Icon from '../components/Icon'
import PasswordField from '../components/PasswordField'
import { verifyUser, resetPassword } from '../auth'

const tiles = [
    { icon: 'mail', label: 'Verify', small: 'Confirm your details' },
    { icon: 'lock', label: 'Reset', small: 'Set a new password' },
    { icon: 'shield', label: 'Secure', small: 'Back in safely' },
]

export default function ForgotPassword() {
    const [step, setStep] = useState(1)
    const [studentId, setStudentId] = useState('')
    const [msg, setMsg] = useState({ text: '', ok: false })
    const navigate = useNavigate()

    function onSubmit(e) {
        e.preventDefault()
        const f = new FormData(e.target)

    if (step === 1) {
        const r = verifyUser(f.get('studentId'), f.get('email'))
        if (!r.ok) return setMsg({ ok: false, text: r.error })
        setStudentId(f.get('studentId').trim())
        setMsg({ text: '', ok: false })
        return setStep(2)
    }

    if (f.get('password') !== f.get('confirm'))
        return setMsg({ ok: false, text: 'Passwords do not match.' })
    const r = resetPassword(studentId, f.get('password'))
    if (!r.ok) return setMsg({ ok: false, text: r.error })
    setMsg({ ok: true, text: 'Password updated. Taking you to login…' })
    setTimeout(() => navigate('/'), 1400)
    }

    return (
    <Shell
        heading={<>Forgot Your<br /><b>Password?</b></>}
        sub="No worries. Confirm your details and set a new password to get back to your belongings."
        tiles={tiles}
        onSubmit={onSubmit}
    >
        <div className="badge"><Icon n="lock" className="" /></div>
        <h2>{step === 1 ? 'Reset Password' : 'Set New Password'}</h2>
        <div className="divider">
        {step === 1 ? 'Confirm your account' : 'Choose a new password'}
        </div>

        {step === 1 ? (
        <>
            <label className="field"><Icon n="cap" />
            <input name="studentId" placeholder="NSBM Student ID" required /></label>
            <label className="field"><Icon n="mail" />
            <input name="email" type="email" placeholder="Student Email Address" autoComplete="email" required /></label>
        </>
        ) : (
        <>
            <PasswordField name="password" placeholder="New Password" autoComplete="new-password" />
            <PasswordField name="confirm" placeholder="Confirm New Password" autoComplete="new-password" />
        </>
        )}

        <button className="btn primary" type="submit">
        {step === 1 ? 'Continue' : 'Update Password'} <Icon n="arrow" />
        </button>
        <div className={`msg ${msg.ok ? 'ok' : 'err'}`} role="status">{msg.text}</div>
        <Link className="btn ghost" to="/">Back to Login</Link>
    </Shell>
    )
}