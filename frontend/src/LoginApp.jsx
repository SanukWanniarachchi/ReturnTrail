import { useEffect, useState } from 'react'
import { Routes, Route } from 'react-router-dom'
import Login from './pages/Login'
import Register from './pages/Register'
import ForgotPassword from './pages/ForgotPassword'
import Icon from './components/Icon'

export default function App() {
  // One setting for the whole app: the homepage stores light/dark under 'returntrail-appearance'.
  const [theme, setTheme] = useState(
    () =>
      localStorage.getItem('returntrail-appearance') ||
      localStorage.getItem('rt-theme') ||
      (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light')
  )

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem('returntrail-appearance', theme)
    localStorage.removeItem('rt-theme')
  }, [theme])

  return (
    <>
      <svg width="0" height="0" style={{ position: 'absolute' }} aria-hidden="true">
        <defs>
          <linearGradient id="neon" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stopColor="#39e61a" />
            <stop offset="1" stopColor="#1d6bff" />
          </linearGradient>
        </defs>
      </svg>

      <button
        className="theme"
        type="button"
        aria-label="Toggle theme"
        onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}
      >
        <Icon n="moon" className="i moon" />
        <Icon n="sun" className="i sun" />
      </button>
      <Routes>
        <Route path="/" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/forgot-password" element={<ForgotPassword />} />
      </Routes>
    </>
  )
}