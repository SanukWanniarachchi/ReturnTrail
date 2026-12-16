import { Icon } from '../icons.jsx'

export function Hero({ onReport }) {
  return (
    <div className="hero">
      <div className="hero-wash" aria-hidden="true"><div className="hero-ink"><i /><i /><i /><i /></div></div>
      <div className="hero-copy">
        <p className="campus">NSBM campus</p>
        <h1 tabIndex={-1}>Lost something on campus?</h1>
        <p className="intro">Report a lost or found item, or search campus reports.</p>
        <div className="report-action-space">
          <div className="report-actions">
            <button type="button" className="act" aria-haspopup="dialog" aria-controls="report-preview" data-kind="lost"
              onClick={event => onReport('lost', event.currentTarget)}>
              <Icon name="search" /><span className="action-label">I lost something</span>
            </button>
            <button type="button" className="act" aria-haspopup="dialog" aria-controls="report-preview" data-kind="found"
              onClick={event => onReport('found', event.currentTarget)}>
              <Icon name="camera" /><span className="action-label">I found something</span>
            </button>
          </div>
        </div>
      </div>
      <div className="hero-art" aria-hidden="true">
        <div className="property-tiles">
          <span className="property-label">Lost property</span>
          <span className="property-tile">
            <svg aria-hidden="true" focusable="false" viewBox="0 0 32 32">
              <path d="M5.5 21v-6.5a10.5 10.5 0 0 1 21 0V21" />
              <path d="M5.5 19.5h1.9a3 3 0 0 1 3 3v3.2a2.3 2.3 0 0 1-2.3 2.3H7a2.8 2.8 0 0 1-2.8-2.8v-3.9a1.8 1.8 0 0 1 1.3-1.8Zm21 0h-1.9a3 3 0 0 0-3 3v3.2a2.3 2.3 0 0 0 2.3 2.3H25a2.8 2.8 0 0 0 2.8-2.8v-3.9a1.8 1.8 0 0 0-1.3-1.8Z" />
              <path className="property-icon-detail" d="M10.1 10.8a7 7 0 0 1 11.8 0M7.3 22.6v2.2m17.4-2.2v2.2" />
            </svg>
          </span>
          <span className="property-tile">
            <svg aria-hidden="true" focusable="false" viewBox="0 0 32 32">
              <path d="M13.5 13.4a7.7 7.7 0 1 1 5.1 5l-3 3h-3.2v3.3H9.1v3.1H4.8a.8.8 0 0 1-.8-.8v-3.1Z" />
              <circle className="property-icon-detail" cx="22.3" cy="10.2" r="2" />
              <path className="property-icon-detail" d="m6.7 24.1 3.9-3.9" />
            </svg>
          </span>
          <span className="property-tile">
            <svg aria-hidden="true" focusable="false" viewBox="0 0 32 32">
              <path d="M16 4a12 12 0 0 0-11.8 10h23.6A12 12 0 0 0 16 4Zm0 10v10.2a3.8 3.8 0 0 0 7.6 0M16 4V2.8" />
              <path className="property-icon-detail" d="M10.4 14C11 8.7 13.2 5.4 16 4c2.8 1.4 5 4.7 5.6 10" />
            </svg>
          </span>
          <span className="property-tile">
            <svg aria-hidden="true" focusable="false" viewBox="0 0 32 32">
              <path d="M7 14.4a7 7 0 0 1 7-7h4a7 7 0 0 1 7 7v10.8a3 3 0 0 1-3 3H10a3 3 0 0 1-3-3Zm6-7V5.8a1.8 1.8 0 0 1 1.8-1.8h2.4A1.8 1.8 0 0 1 19 5.8v1.6" />
              <path d="M11 21v3.7h10V21a2.2 2.2 0 0 0-2.2-2.2h-5.6A2.2 2.2 0 0 0 11 21Z" />
              <path className="property-icon-detail" d="M10.7 14.2a4.8 4.8 0 0 1 4-2.1h3a4.8 4.8 0 0 1 3.6 1.6M14 21.7h4m-1.9-6.6h2.4" />
            </svg>
          </span>
        </div>
      </div>
    </div>
  )
}
