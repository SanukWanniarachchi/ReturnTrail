import { useState } from 'react'
import Icon from './Icon'

export default function PasswordField({ name, placeholder, autoComplete, minLength }) {
    const [show, setShow] = useState(false)
    return (
    <label className="field">
    <Icon n="lock" />
    <input
        name={name}
        type={show ? 'text' : 'password'}
        placeholder={placeholder}
        autoComplete={autoComplete}
        minLength={minLength}
        required
    />
    <button
        type="button"
        aria-label={show ? 'Hide password' : 'Show password'}
        onClick={() => setShow(!show)}
    >
        <Icon n={show ? 'eye' : 'eye-off'} />
    </button>
    </label>
    )
}