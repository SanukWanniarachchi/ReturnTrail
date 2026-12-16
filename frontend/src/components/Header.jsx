import { Icon } from '../icons.jsx'
import LogoMark from './LogoMark.jsx'

export const NAV = [
  { hash: '#property-desk-home', label: 'Home', icon: 'house' },
  { hash: '#my-reports', label: 'My reports', icon: 'clipboard-list' },
  { hash: '#matches', label: 'Matches', icon: 'sparkles' },
  { hash: '#profile', label: 'Profile', icon: 'user-round', labelClass: 'profile-nav-label' },
]

export function Header({ route, appearance, onToggleAppearance }) {
  const destination = appearance === 'dark' ? 'light' : 'dark'
  return (
    <header className="app-header">
      <div className="brand">
        <span className="brand-icon brand-logo"><LogoMark /></span>
        <span className="wordmark">Return<b>Trail</b><small>NSBM Campus</small></span>
      </div>
      <nav className="top-nav" aria-label="Main navigation">
        {NAV.map(item => (
          <a
            key={item.hash}
            href={item.hash}
            aria-label={item.label}
            aria-current={item.hash === route ? 'page' : undefined}
          >
            <span className="mobile-nav-icon" aria-hidden="true"><Icon name={item.icon} /></span>
            {item.labelClass ? <span className={item.labelClass}>{item.label}</span> : item.label}
          </a>
        ))}
      </nav>
      <button
        className="appearance-toggle"
        type="button"
        aria-label={`Switch to ${destination} mode`}
        onClick={onToggleAppearance}
      >
        <span data-mode-icon="light" aria-hidden="true" hidden={destination !== 'light'}>
          <Icon name="sun" />
        </span>
        <span data-mode-icon="dark" aria-hidden="true" hidden={destination !== 'dark'}>
          <svg className="starry-moon" viewBox="0 0 24 24" focusable="false">
            <path d="M19.2 15.5A8 8 0 0 1 8.5 4.8a8.4 8.4 0 1 0 10.7 10.7Z" />
            <path d="M16 3.5v5m-2.5-2.5h5m2 3v3.5m-1.75-1.75h3.5" />
          </svg>
        </span>
      </button>
    </header>
  )
}
