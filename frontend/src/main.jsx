import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './homepage.css'
import './report-form.css'
import './screens.css'
import App from './App.jsx'
import { TOKEN_KEY, USER_KEY } from './session.js'

// Demo mode exists only on the development server: open the page with ?demo.
let DemoBar = null
if (import.meta.env.DEV && new URLSearchParams(location.search).has('demo')) {
  ;({ DemoBar } = await import('./demo-mode.jsx'))
} else if (sessionStorage.getItem(TOKEN_KEY)?.startsWith('demo.')) {
  sessionStorage.removeItem(TOKEN_KEY)
  sessionStorage.removeItem(USER_KEY)
}

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App DemoBar={DemoBar} />
  </StrictMode>,
)
