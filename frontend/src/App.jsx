import { useEffect, useState } from 'react'
import { Routes, Route } from 'react-router-dom'
import Login from './pages/Login'
import Register from './pages/Register'
import Icon from './components/Icon'

export default function App() {
  const [theme, setTheme] = useState(
    () =>
      localStorage.getItem('rt-theme') ||
      (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light')
  )

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem('rt-theme', theme)
  }, [theme])

  return (
    <>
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
      </Routes>
    </>
  )
}