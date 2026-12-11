export default function Topbar({
  eyebrow,
  title,
  subtitle,
  lastUpdated,
  refreshing,
  onRefresh,
  clusterStatus,
  clusterMessage,
  mobileNavOpen,
  onOpenMobileNav,
}) {
  return (
    <header className="topbar">
      <div className="topbar-title-group">
        <button
          type="button"
          className="mobile-menu-button"
          aria-label="Open navigation menu"
          aria-controls="mobile-nav-drawer"
          aria-expanded={mobileNavOpen}
          onClick={onOpenMobileNav}
        >
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path
              d="M4 7h16M4 12h16M4 17h16"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
            />
          </svg>
          <span>Menu</span>
        </button>

        <div className="topbar-headings">
          <p className="eyebrow">{eyebrow}</p>
          <h1>{title}</h1>
          {subtitle && <p className="topbar-subtitle">{subtitle}</p>}
        </div>
      </div>

      <div className="topbar-actions">
        <div className="header-status-group">
          <span className="header-update-time">Last updated: {lastUpdated || '—'}</span>
          <button
            type="button"
            className="refresh-button"
            onClick={onRefresh}
            disabled={refreshing}
          >
            {refreshing ? 'Refreshing...' : 'Refresh'}
          </button>
          <div
            className={`status-pill ${clusterStatus === 'UNAVAILABLE' ? 'status-pill-unavailable' : ''}`}
            title={clusterMessage || 'Cluster status'}
          >
            <span
              className={`status-dot ${clusterStatus === 'UNAVAILABLE' ? 'status-dot-unavailable' : ''}`}
            />
            {clusterStatus === 'UNAVAILABLE' ? 'UNAVAILABLE' : 'CONNECTED'}
          </div>
        </div>
      </div>
    </header>
  )
}
