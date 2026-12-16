
import { useState } from 'react'
import { Link } from 'react-router-dom'
import Shell from '../components/Shell'
import Icon from '../components/Icon'
import PasswordField from '../components/PasswordField'
import { loginUser, errorText } from '../auth'

const tiles = [
    { icon: 'search', label: 'Search Matches' },
    { icon: 'shield', label: 'Verify Items' },
    { icon: 'users', label: 'Recover Together' },
]

export default function Login() {
    const [msg, setMsg] = useState({ text: '', ok: false })

    async function onSubmit(e) {
        e.preventDefault()

        const f = new FormData(e.target)

        try {
            const r = await loginUser(
                f.get('studentId'),
                f.get('password')
            )

            if (r.ok) {
                window.location.assign('/')
            } else {
                setMsg({
                    ok: false,
                    text: errorText(r.data, 'Login failed.')
                })
            }
        } catch (error) {
            setMsg({
                ok: false,
                text: error.message || 'Login failed. Please try again.'
            })
        }
    }

    return (
        <Shell
            heading={<>Lost Something?<br /><b>Found</b> Something?</>}
            sub="A smarter way to reconnect with your lost belongings at NSBM."
            tiles={tiles}
            onSubmit={onSubmit}
        >
            <div className="badge">
                <Icon n="logo" className="" />
            </div>

            <h2>NSBM ReturnTrail</h2>

            <div className="divider">Sign in to continue</div>

            <label className="field">
                <Icon n="user" />
                <input
                    name="studentId"
                    placeholder="NSBM Student ID"
                    autoComplete="username"
                    inputMode="numeric"
                    pattern="\d{5}"
                    maxLength={5}
                    title="Your 5-digit NSBM student ID"
                    required
                />
            </label>

            <PasswordField
                name="password"
                placeholder="Password"
                autoComplete="current-password"
            />

            <div className="row">
                <label>
                    <input type="checkbox" defaultChecked />
                    Remember Me
                </label>
                {/* "Forgot Password?" is future work: it needs an email server. Students can change their
                    password from Profile while signed in. pages/ForgotPassword.jsx is kept for later. */}
            </div>

            <button className="btn primary" type="submit">
                Login <Icon n="arrow" />
            </button>

            <div className={`msg ${msg.ok ? 'ok' : 'err'}`} role="status">
                {msg.text}
            </div>

            <div className="divider">or</div>

            <Link className="btn ghost" to="/register">
                <Icon n="user-plus" />
                Create New Account
            </Link>

            <div className="note">
                <Icon n="shield" />
                Your data is secure with NSBM
            </div>
        </Shell>
    )
}
