import { useEffect, useRef } from 'react'

function NavIcon({ id }) {
  switch (id) {
    case 'overview':
      return (
        <svg viewBox="0 0 24 24" aria-hidden="true" className="nav-icon">
          <rect x="3" y="3" width="8" height="8" rx="2" fill="none" stroke="currentColor" strokeWidth="1.8" />
          <rect x="13" y="3" width="8" height="5" rx="2" fill="none" stroke="currentColor" strokeWidth="1.8" />
          <rect x="13" y="10" width="8" height="11" rx="2" fill="none" stroke="currentColor" strokeWidth="1.8" />
          <rect x="3" y="13" width="8" height="8" rx="2" fill="none" stroke="currentColor" strokeWidth="1.8" />
        </svg>
      )
    case 'findings':
      return (
        <svg viewBox="0 0 24 24" aria-hidden="true" className="nav-icon">
          <path
            d="M12 3l7 3v6c0 4.5-3 7.8-7 9-4-1.2-7-4.5-7-9V6l7-3z"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.8"
            strokeLinejoin="round"
          />
          <path d="M12 8v5" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
          <circle cx="12" cy="16.2" r="1" fill="currentColor" />
        </svg>
      )
    case 'yaml-preview':
      return (
        <svg viewBox="0 0 24 24" aria-hidden="true" className="nav-icon">
          <path
            d="M8 7L3 12l5 5M16 7l5 5-5 5M13.5 5l-3 14"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.8"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
      )
    case 'history-reports':
      return (
        <svg viewBox="0 0 24 24" aria-hidden="true" className="nav-icon">
          <path
            d="M4 12a8 8 0 1 0 2.3-5.6L4 8.7M4 4v4.7h4.7"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.8"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
          <path
            d="M12 7.5V12l3 1.8"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.8"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
      )
    default:
      return null
  }
}

function SidebarContent({
  navItems,
  activePage,
  onSelectPage,
  clusterStatus,
  clusterMessage,
  openFindingsCount,
  onCloseDrawer,
  showCloseButton = false,
  closeButtonRef = null,
}) {
  return (
    <div className="sidebar-inner">
      <div className="sidebar-brand-row">
        <div className="sidebar-brand">
          <div className="brand-mark" aria-hidden="true">
            <svg viewBox="0 0 24 24">
              <path
                d="M12 2.5l8 3.6v5.7c0 5-3.4 9.1-8 10.7-4.6-1.6-8-5.7-8-10.7V6.1l8-3.6z"
                fill="none"
                stroke="currentColor"
                strokeWidth="1.9"
                strokeLinejoin="round"
              />
              <path
                d="M9 12.2l2.1 2.1L15.3 10"
                fill="none"
                stroke="currentColor"
                strokeWidth="1.9"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </div>
          <div>
            <p className="sidebar-eyebrow">CSPM Console</p>
            <strong className="sidebar-title">Kubernetes Posture</strong>
          </div>
        </div>
        {showCloseButton && (
          <button
            ref={closeButtonRef}
            type="button"
            className="drawer-close-button"
            aria-label="Close navigation menu"
            onClick={onCloseDrawer}
          >
            Close
          </button>
        )}
      </div>

      <nav className="sidebar-nav" aria-label="Primary">
        <ul className="sidebar-nav-list">
          {navItems.map((item) => {
            const isActive = activePage === item.id
            return (
              <li key={item.id}>
                <a
                  href={`#/${item.hash}`}
                  className={`sidebar-nav-link ${isActive ? 'is-active' : ''}`}
                  aria-current={isActive ? 'page' : undefined}
                  onClick={(event) => {
                    event.preventDefault()
                    onSelectPage(item.id)
                    if (onCloseDrawer) onCloseDrawer()
                  }}
                >
                  <NavIcon id={item.id} />
                  <span className="sidebar-nav-label">{item.label}</span>
                  {item.id === 'findings' && openFindingsCount > 0 && (
                    <span className="nav-count-badge" aria-label={`${openFindingsCount} open findings`}>
                      {openFindingsCount}
                    </span>
                  )}
                </a>
              </li>
            )
          })}
        </ul>
      </nav>

      <div className="sidebar-footer">
        <div className="sidebar-cluster-card" title={clusterMessage || 'Cluster connectivity'}>
          <div className="sidebar-cluster-label">Local Cluster</div>
          <div className="sidebar-cluster-status">
            <span
              className={`status-dot ${clusterStatus === 'UNAVAILABLE' ? 'status-dot-unavailable' : ''}`}
            />
            <strong>{clusterStatus === 'UNAVAILABLE' ? 'UNAVAILABLE' : 'CONNECTED'}</strong>
          </div>
          <p className="sidebar-cluster-hint">
            {clusterMessage || 'Local Kubernetes CSPM scanner'}
          </p>
        </div>
      </div>
    </div>
  )
}

export default function Sidebar({
  navItems,
  activePage,
  onSelectPage,
  clusterStatus,
  clusterMessage,
  openFindingsCount,
  mobileOpen,
  onCloseMobile,
}) {
  const dialogRef = useRef(null)
  const closeButtonRef = useRef(null)

  useEffect(() => {
    const dialog = dialogRef.current
    if (!dialog) return

    if (mobileOpen && !dialog.open) {
      dialog.showModal()
      closeButtonRef.current?.focus()
    } else if (!mobileOpen && dialog.open) {
      dialog.close()
    }
  }, [mobileOpen])

  return (
    <>
      <aside className="sidebar-desktop" aria-label="Workspace sidebar">
        <SidebarContent
          navItems={navItems}
          activePage={activePage}
          onSelectPage={onSelectPage}
          clusterStatus={clusterStatus}
          clusterMessage={clusterMessage}
          openFindingsCount={openFindingsCount}
        />
      </aside>

      <dialog
        ref={dialogRef}
        id="mobile-nav-drawer"
        className="mobile-nav-dialog"
        aria-label="Navigation menu"
        onCancel={(event) => {
          event.preventDefault()
          onCloseMobile()
        }}
        onClick={(event) => {
          if (event.target === dialogRef.current) {
            onCloseMobile()
          }
        }}
      >
        <div className="mobile-nav-sheet">
          <SidebarContent
            navItems={navItems}
            activePage={activePage}
            onSelectPage={onSelectPage}
            clusterStatus={clusterStatus}
            clusterMessage={clusterMessage}
            openFindingsCount={openFindingsCount}
            onCloseDrawer={onCloseMobile}
            showCloseButton
            closeButtonRef={closeButtonRef}
          />
        </div>
      </dialog>
    </>
  )
}
