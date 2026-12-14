import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import Shell from '../components/Shell'
import Icon from '../components/Icon'
import PasswordField from '../components/PasswordField'
import { forgotPassword, verifyResetOtp, resetPassword, errorText } from '../auth'

const tiles = [
    { icon: 'mail', label: 'Verify', small: 'Confirm your code' },
    { icon: 'lock', label: 'Reset', small: 'Set a new password' },
    { icon: 'shield', label: 'Secure', small: 'Back in safely' },
]
const titles = { 1: 'Reset Password', 2: 'Enter Your Code', 3: 'Set New Password' }

export default function ForgotPassword() {
    const [step, setStep] = useState(1)
    const [studentId, setStudentId] = useState('')
    const [resetToken, setResetToken] = useState('')
    const [msg, setMsg] = useState({ text: '', ok: false })
    const navigate = useNavigate()

    async function onSubmit(e) {
    e.preventDefault()
    const f = new FormData(e.target)
    let r

    if (step === 1) {
        const id = f.get('studentId').trim()
        if (!/^\d{5}$/.test(id))
        return setMsg({ ok: false, text: 'Student ID must be 5 digits.' })
        r = await forgotPassword(id)
        if (r.ok) {
        setStudentId(id)
        setStep(2)
        return setMsg({ ok: true, text: 'We emailed you a code. It expires in 10 minutes.' })
        }
    } else if (step === 2) {
        r = await verifyResetOtp(studentId, f.get('otp').trim())
        if (r.ok) {
        setResetToken(r.data.resetToken)
        setStep(3)
        return setMsg({ ok: true, text: 'Code verified. Choose a new password within 5 minutes.' })
        }
    } else {
        if (f.get('password') !== f.get('confirm'))
        return setMsg({ ok: false, text: 'Passwords do not match.' })
        r = await resetPassword({
        resetToken,
        newPassword: f.get('password'),
        confirmPassword: f.get('confirm'),
        })
        if (r.ok) {
        setMsg({ ok: true, text: 'Password updated. Taking you to login…' })
        return setTimeout(() => navigate('/'), 1400)
        }
    }
    setMsg({ ok: false, text: errorText(r.data) })
    }

    return (
    <Shell
        heading={<>Forgot Your<br /><b>Password?</b></>}
        sub="No worries. Confirm your Student ID and set a new password to get back to your belongings."
        tiles={tiles}
        onSubmit={onSubmit}
    >
        <div className="badge"><Icon n="lock" className="" /></div>
        <h2>{titles[step]}</h2>
        <div className="divider">Step {step} of 3</div>

    {step === 1 && (
        <label className="field"><Icon n="cap" />
        <input name="studentId" inputMode="numeric" placeholder="NSBM Student ID" required /></label>
    )}
        {step === 2 && (
        <label className="field"><Icon n="lock" />
            <input name="otp" inputMode="numeric" placeholder="Code from your email" autoComplete="one-time-code" required /></label>
        )}
        {step === 3 && (
        <>
            <PasswordField name="password" placeholder="New Password" autoComplete="new-password" />
            <PasswordField name="confirm" placeholder="Confirm New Password" autoComplete="new-password" />
        </>
        )}

        <button className="btn primary" type="submit">
        {step === 3 ? 'Update Password' : 'Continue'} <Icon n="arrow" />
        </button>
        <div className={`msg ${msg.ok ? 'ok' : 'err'}`} role="status">{msg.text}</div>
        <Link className="btn ghost" to="/">Back to Login</Link>
    </Shell>
    )
}