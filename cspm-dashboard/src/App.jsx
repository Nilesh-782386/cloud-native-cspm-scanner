import { useEffect, useState } from 'react'

const emptySummary = {
  securityScore: 0,
  openFindings: 0,
  criticalOpen: 0,
  highOpen: 0,
  mediumOpen: 0,
  lowOpen: 0,
  resolvedFindings: 0,
}

const severityOrder = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW']

const numberFrom = (value, fallback = 0) => {
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : fallback
}

const mapSummary = (payload = {}) => {
  const source = payload.summary ?? payload

  return {
    securityScore: numberFrom(source.securityScore),
    openFindings:
      numberFrom(
        source.openFindings ??
          source.open ??
          source.openCount ??
          source.totalOpen ??
          source.opening ??
          source.findingsOpen,
      ),
    criticalOpen: numberFrom(source.criticalOpen ?? source.critical ?? source.criticalCount ?? source.criticalTotal),
    highOpen: numberFrom(source.highOpen ?? source.high ?? source.highCount ?? source.highTotal),
    mediumOpen: numberFrom(source.mediumOpen ?? source.medium ?? source.mediumCount ?? source.mediumTotal),
    lowOpen: numberFrom(source.lowOpen ?? source.low ?? source.lowCount ?? source.lowTotal),
    resolvedFindings: numberFrom(
      source.resolvedFindings ?? source.resolved ?? source.resolvedCount ?? source.resolvedTotal,
    ),
  }
}

const mapFindings = (payload = []) =>
  (Array.isArray(payload) ? payload : []).map((finding) => ({
    id: finding.id ?? `${finding.ruleId ?? 'rule'}-${finding.podName ?? 'pod'}-${finding.containerName ?? 'container'}`,
    fingerprint: finding.fingerprint ?? `${finding.ruleId ?? 'rule'}-${finding.namespace ?? 'ns'}-${finding.podName ?? 'pod'}-${finding.containerName ?? 'container'}`,
    ruleId: finding.ruleId ?? 'N/A',
    severity: (finding.severity ?? 'LOW').toUpperCase(),
    namespace: finding.namespace ?? 'default',
    podName: finding.podName ?? finding.pod ?? 'Unknown',
    containerName: finding.containerName ?? '<unknown>',
    status: finding.status ?? 'OPEN',
    evidence: finding.evidence ?? 'No evidence available.',
    recommendation: finding.recommendation ?? 'No recommendation provided.',
    workloadKey: finding.workloadKey ?? finding.workload ?? finding.podName ?? '-',
    firstDetectedAt: finding.firstDetectedAt ?? null,
    lastObservedAt: finding.lastObservedAt ?? null,
    resolvedAt: finding.resolvedAt ?? null,
  }))

const mapHistory = (payload = []) =>
  (Array.isArray(payload) ? payload : []).map((entry) => ({
    id: entry.id ?? `${entry.startedAt ?? 'scan'}-${entry.status ?? 'status'}`,
    status: entry.status ?? 'COMPLETED',
    findingsDetected: numberFrom(entry.findingsDetected ?? entry.detected ?? entry.totalFindings),
    findingsOpened: numberFrom(entry.findingsOpened ?? entry.opened ?? 0),
    findingsResolved: numberFrom(entry.findingsResolved ?? entry.resolved ?? 0),
    startedAt: entry.startedAt ?? entry.createdAt ?? null,
  }))

const mapAuditEvents = (payload = []) =>
  (Array.isArray(payload) ? payload : []).map((event) => ({
    id: event.id ?? `${event.ruleId ?? 'rule'}-${event.eventType ?? 'event'}-${event.occurredAt ?? 'time'}`,
    fingerprint: event.fingerprint ?? null,
    ruleId: event.ruleId ?? 'N/A',
    eventType: (event.eventType ?? 'UNKNOWN').toUpperCase(),
    occurredAt: event.occurredAt ?? null,
    message: event.message ?? 'No message provided.',
  }))

const formatDate = (value) => {
  if (!value) return '—'

  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return value

  return parsed.toLocaleString([], {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

const getSeverityClass = (severity = 'LOW') => `severity-badge ${String(severity).toUpperCase()}`

function App() {
  const [summary, setSummary] = useState(emptySummary)
  const [findings, setFindings] = useState([])
  const [history, setHistory] = useState([])
  const [auditEvents, setAuditEvents] = useState([])
  const [clusterStatus, setClusterStatus] = useState('UNKNOWN')
  const [clusterMessage, setClusterMessage] = useState('')
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [scanLoading, setScanLoading] = useState(false)
  const [error, setError] = useState('')
  const [searchQuery, setSearchQuery] = useState('')
  const [severityFilter, setSeverityFilter] = useState('ALL')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [lastUpdated, setLastUpdated] = useState('')
  const [selectedFinding, setSelectedFinding] = useState(null)

  const loadDashboardData = async (isRefresh = false) => {
    if (isRefresh) {
      setRefreshing(true)
    } else {
      setLoading(true)
    }
    setError('')

    try {
      const [summaryRes, findingsRes, historyRes, auditRes, clusterRes] = await Promise.all([
        fetch('/api/dashboard/summary'),
        fetch('/api/findings/'),
        fetch('/api/scans/history'),
        fetch('/api/audit/events'),
        fetch('/api/cluster/status'),
      ])

      if (!summaryRes.ok || !findingsRes.ok || !historyRes.ok || !auditRes.ok || !clusterRes.ok) {
        throw new Error('Unable to load CSPM data.')
      }

      const summaryPayload = await summaryRes.json()
      const findingsPayload = await findingsRes.json()
      const historyPayload = await historyRes.json()
      const auditPayload = await auditRes.json()
      const clusterPayload = await clusterRes.json()

      setSummary(mapSummary(summaryPayload))
      setFindings(mapFindings(findingsPayload))
      setHistory(mapHistory(historyPayload))
      setAuditEvents(mapAuditEvents(auditPayload))
      setClusterStatus(clusterPayload?.status ?? 'UNKNOWN')
      setClusterMessage(clusterPayload?.message ?? '')
      setLastUpdated(new Date().toLocaleString())
    } catch (err) {
      setError(err.message || 'Could not reach the CSPM API.')
    } finally {
      if (isRefresh) {
        setRefreshing(false)
      } else {
        setLoading(false)
      }
    }
  }

  useEffect(() => {
    loadDashboardData(false)

    const refreshInterval = setInterval(() => {
      loadDashboardData(true)
    }, 30000)

    return () => clearInterval(refreshInterval)
  }, [])

  useEffect(() => {
    if (!selectedFinding) return undefined

    const handleEscape = (event) => {
      if (event.key === 'Escape') {
        setSelectedFinding(null)
      }
    }

    window.addEventListener('keydown', handleEscape)
    return () => window.removeEventListener('keydown', handleEscape)
  }, [selectedFinding])

  const runScan = async () => {
    setScanLoading(true)
    setError('')

    try {
      const response = await fetch('/api/scans/run', {
        method: 'POST',
      })

      if (!response.ok) {
        const payload = await response.json().catch(() => ({}))
        throw new Error(payload.message || 'Scan request failed.')
      }

      await loadDashboardData(true)
    } catch (err) {
      setError(err.message || 'Unable to start a new scan.')
    } finally {
      setScanLoading(false)
    }
  }

  const score = numberFrom(summary.securityScore)
  const scoreLabel = score >= 80 ? 'Strong' : score >= 60 ? 'Watchlist' : 'At Risk'

  const summaryCards = [
    { label: 'Open Findings', value: summary.openFindings },
    { label: 'Critical', value: summary.criticalOpen },
    { label: 'High', value: summary.highOpen },
    { label: 'Medium', value: summary.mediumOpen },
    { label: 'Resolved', value: summary.resolvedFindings },
  ]

  const severityDistribution = [
    { label: 'CRITICAL', value: numberFrom(summary.criticalOpen), color: 'var(--critical)' },
    { label: 'HIGH', value: numberFrom(summary.highOpen), color: 'var(--high)' },
    { label: 'MEDIUM', value: numberFrom(summary.mediumOpen), color: 'var(--medium)' },
    { label: 'LOW', value: numberFrom(summary.lowOpen), color: 'var(--low)' },
  ]
  const maxSeverityValue = Math.max(1, ...severityDistribution.map((item) => item.value))
  const hasActiveRisks = severityDistribution.some((item) => item.value > 0)

  const recentTrendValues = history.slice(0, 7).map((entry) => numberFrom(entry.findingsDetected))
  const trendMaxValue = Math.max(1, ...recentTrendValues)
  const trendPoints = recentTrendValues
    .map((value, index) => {
      const x = recentTrendValues.length === 1 ? 50 : (index / (recentTrendValues.length - 1)) * 100
      const y = 92 - (value / trendMaxValue) * 72
      return `${x},${y}`
    })
    .join(' ')

  const filteredFindings = findings.filter((finding) => {
    const query = searchQuery.trim().toLowerCase()
    const matchesQuery =
      !query ||
      [
        finding.ruleId,
        finding.severity,
        finding.namespace,
        finding.workloadKey,
        finding.podName,
        finding.containerName,
        finding.evidence,
        finding.recommendation,
        finding.status,
      ]
        .join(' ')
        .toLowerCase()
        .includes(query)

    const matchesSeverity = severityFilter === 'ALL' || finding.severity === severityFilter
    const matchesStatus = statusFilter === 'ALL' || finding.status === statusFilter

    return matchesQuery && matchesSeverity && matchesStatus
  })

  const selectedFindingAuditEvents = selectedFinding
    ? auditEvents
        .filter((event) => event.fingerprint && selectedFinding.fingerprint && event.fingerprint === selectedFinding.fingerprint)
        .sort((a, b) => new Date(b.occurredAt ?? 0) - new Date(a.occurredAt ?? 0))
    : []

  return (
    <div className="dashboard-shell">
      <header className="topbar">
        <div>
          <p className="eyebrow">CSPM Console</p>
          <h1>Local Kubernetes Security Posture</h1>
        </div>
        <div className="topbar-actions">
          <button
            type="button"
            className="export-button"
            onClick={() => {
              window.location.href = '/api/reports/findings.csv'
            }}
          >
            Export CSV
          </button>
          <button
            type="button"
            className="export-button"
            onClick={() => {
              window.location.href = '/api/reports/findings.pdf'
            }}
          >
            Export PDF
          </button>
          <div className="header-status-group">
            <span className="header-update-time">Last updated: {lastUpdated || '—'}</span>
            <button
              type="button"
              className="refresh-button"
              onClick={() => loadDashboardData(true)}
              disabled={refreshing}
            >
              {refreshing ? 'Refreshing...' : 'Refresh'}
            </button>
            <div
              className={`status-pill ${clusterStatus === 'UNAVAILABLE' ? 'status-pill-unavailable' : ''}`}
              title={clusterMessage || 'Cluster status'}
            >
              <span className={`status-dot ${clusterStatus === 'UNAVAILABLE' ? 'status-dot-unavailable' : ''}`} />
              {clusterStatus === 'UNAVAILABLE' ? 'UNAVAILABLE' : 'CONNECTED'}
            </div>
          </div>
        </div>
      </header>

      {error && <div className="banner banner-error">{error}</div>}

      <main className="dashboard-grid">
        <section className="panel score-panel">
          <div className="score-ring" style={{ '--score-percent': `${score}%` }}>
            <div className="score-ring-inner">
              <strong>{score}</strong>
              <span>{scoreLabel}</span>
            </div>
          </div>
          <div className="score-copy">
            <p className="section-label">Security Score</p>
            <h2>Cluster posture summary</h2>
            <p>
              {summary.openFindings} active findings remain in scope across the local workload cluster.
            </p>
          </div>
        </section>

        <section className="panel action-panel">
          <button type="button" className="scan-button" onClick={runScan} disabled={scanLoading}>
            {scanLoading ? 'Scanning...' : 'Run Scan Now'}
          </button>
        </section>

        <div className="summary-grid">
          {summaryCards.map((card) => (
            <div className="panel stat-card" key={card.label}>
              <span>{card.label}</span>
              <strong>{card.value}</strong>
            </div>
          ))}
        </div>

        <section className="panel insights-panel">
          <div className="panel-header insights-header">
            <h3>Security Insights</h3>
          </div>

          <div className="insights-layout">
            <div className="insight-group">
              <div className="insight-title">Severity Distribution</div>

              {hasActiveRisks ? (
                <div className="severity-list">
                  {severityDistribution.map((item) => (
                    <div className="severity-row" key={item.label}>
                      <div className="severity-label-row">
                        <span>{item.label}</span>
                        <strong>{item.value}</strong>
                      </div>
                      <div className="severity-bar-track" aria-label={`${item.label} ${item.value}`}>
                        <span
                          className="severity-bar"
                          style={{
                            width: `${Math.max((item.value / maxSeverityValue) * 100, item.value > 0 ? 8 : 0)}%`,
                            background: item.color,
                          }}
                        />
                      </div>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="insight-empty">No active risks detected.</div>
              )}
            </div>

            <div className="insight-group">
              <div className="insight-title">Recent Scan Trend</div>
              <div className="trend-label">Findings detected per scan</div>

              {recentTrendValues.length === 0 ? (
                <div className="insight-empty">No scan history available.</div>
              ) : (
                <div className="trend-chart-wrap">
                  <svg className="trend-chart" viewBox="0 0 100 100" preserveAspectRatio="none" aria-label="Findings detected per scan">
                    <polyline points={trendPoints} fill="none" stroke="var(--low)" strokeWidth="3" strokeLinejoin="round" strokeLinecap="round" />
                  </svg>
                  <div className="trend-values">
                    {recentTrendValues.map((value, index) => (
                      <span key={`${value}-${index}`}>{value}</span>
                    ))}
                  </div>
                </div>
              )}
            </div>
          </div>
        </section>

        <section className="panel findings-panel">
          <div className="panel-header">
            <h3>Findings</h3>
          </div>

          {loading ? (
            <div className="empty-state">Loading findings…</div>
          ) : (
            <>
              <div className="findings-toolbar">
                <label className="findings-search">
                  <span className="sr-only">Search findings</span>
                  <input
                    type="text"
                    value={searchQuery}
                    onChange={(event) => setSearchQuery(event.target.value)}
                    placeholder="Search findings..."
                  />
                </label>
                <label className="findings-filter">
                  <span>Severity</span>
                  <select value={severityFilter} onChange={(event) => setSeverityFilter(event.target.value)}>
                    <option value="ALL">All severities</option>
                    {severityOrder.map((level) => (
                      <option key={level} value={level}>
                        {level}
                      </option>
                    ))}
                  </select>
                </label>
                <label className="findings-filter">
                  <span>Status</span>
                  <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
                    <option value="ALL">All statuses</option>
                    <option value="OPEN">OPEN</option>
                    <option value="RESOLVED">RESOLVED</option>
                  </select>
                </label>
              </div>

              <div className="findings-count">Showing {filteredFindings.length} of {findings.length} findings</div>

              {findings.length === 0 ? (
                <div className="empty-state">No findings detected.</div>
              ) : filteredFindings.length === 0 ? (
                <div className="empty-state">No findings match the current filters.</div>
              ) : (
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Rule ID</th>
                        <th>Severity</th>
                        <th>Resource/Workload</th>
                        <th>Namespace</th>
                        <th>Status</th>
                        <th>Evidence</th>
                        <th>Recommendation</th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredFindings.map((finding) => (
                        <tr
                          key={finding.id}
                          className="finding-row"
                          onClick={() => setSelectedFinding(finding)}
                          onKeyDown={(event) => {
                            if (event.key === 'Enter' || event.key === ' ') {
                              event.preventDefault()
                              setSelectedFinding(finding)
                            }
                          }}
                          tabIndex={0}
                          role="button"
                          aria-label={`View details for ${finding.ruleId}`}
                        >
                          <td>{finding.ruleId}</td>
                          <td>
                            <span className={getSeverityClass(finding.severity)}>{finding.severity}</span>
                          </td>
                          <td>
                            <div className="resource-cell">
                              <strong>{finding.podName}</strong>
                              <small>{finding.containerName}</small>
                            </div>
                          </td>
                          <td>{finding.namespace}</td>
                          <td>{finding.status}</td>
                          <td>{finding.evidence}</td>
                          <td>{finding.recommendation}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </>
          )}
        </section>

        <aside className="side-panel-stack">
          <section className="panel history-panel">
            <div className="panel-header">
              <h3>Recent Scan History</h3>
            </div>

            {loading ? (
              <div className="empty-state">Loading scan history…</div>
            ) : history.length === 0 ? (
              <div className="empty-state">No scan history available.</div>
            ) : (
              <div className="history-list">
                {history.slice(0, 5).map((entry) => (
                  <div className="history-item" key={entry.id}>
                    <div className="history-topline">
                      <span className="history-status">{entry.status}</span>
                      <span>{formatDate(entry.startedAt)}</span>
                    </div>
                    <div className="history-metrics">
                      <span>Detected: {entry.findingsDetected}</span>
                      <span>Opened: {entry.findingsOpened}</span>
                      <span>Resolved: {entry.findingsResolved}</span>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>

          <section className="panel activity-panel">
            <div className="panel-header">
              <h3>Recent Finding Activity</h3>
            </div>

            {loading ? (
              <div className="empty-state">Loading activity…</div>
            ) : auditEvents.length === 0 ? (
              <div className="empty-state">No finding activity yet.</div>
            ) : (
              <div className="activity-list">
                {auditEvents.slice(0, 8).map((event) => (
                  <div className="activity-item" key={event.id}>
                    <div className="activity-topline">
                      <span className={`event-badge ${event.eventType}`}>{event.eventType}</span>
                      <span>{formatDate(event.occurredAt)}</span>
                    </div>
                    <div className="activity-rule">{event.ruleId}</div>
                    <div className="activity-message">{event.message}</div>
                  </div>
                ))}
              </div>
            )}
          </section>
        </aside>
      </main>

      {selectedFinding && (
        <div className="detail-backdrop" onClick={() => setSelectedFinding(null)}>
          <aside className="detail-drawer" onClick={(event) => event.stopPropagation()}>
            <div className="detail-header">
              <div>
                <p className="section-label">Finding Details</p>
                <h3>{selectedFinding.ruleId}</h3>
              </div>
              <button type="button" className="close-button" onClick={() => setSelectedFinding(null)}>
                Close
              </button>
            </div>

            <div className="detail-body">
              <div className="detail-meta-row">
                <span className={getSeverityClass(selectedFinding.severity)}>{selectedFinding.severity}</span>
                <span className="detail-status-badge">{selectedFinding.status}</span>
              </div>

              <div className="detail-grid">
                <div className="detail-field">
                  <span>Namespace</span>
                  <strong>{selectedFinding.namespace}</strong>
                </div>
                <div className="detail-field">
                  <span>Workload key</span>
                  <strong>{selectedFinding.workloadKey}</strong>
                </div>
                <div className="detail-field">
                  <span>Pod name</span>
                  <strong>{selectedFinding.podName}</strong>
                </div>
                <div className="detail-field">
                  <span>Container name</span>
                  <strong>{selectedFinding.containerName}</strong>
                </div>
              </div>

              <div className="detail-section">
                <h4>Evidence</h4>
                <p>{selectedFinding.evidence}</p>
              </div>

              <div className="detail-section">
                <h4>Recommendation</h4>
                <p>{selectedFinding.recommendation}</p>
              </div>

              <div className="detail-section">
                <h4>Lifecycle timestamps</h4>
                <div className="detail-timestamp-grid">
                  <div className="detail-field">
                    <span>First detected</span>
                    <strong>{formatDate(selectedFinding.firstDetectedAt)}</strong>
                  </div>
                  <div className="detail-field">
                    <span>Last observed</span>
                    <strong>{formatDate(selectedFinding.lastObservedAt)}</strong>
                  </div>
                  <div className="detail-field">
                    <span>Resolved</span>
                    <strong>{formatDate(selectedFinding.resolvedAt)}</strong>
                  </div>
                </div>
              </div>

              <div className="detail-section">
                <h4>Lifecycle events</h4>
                {selectedFindingAuditEvents.length === 0 ? (
                  <p className="detail-empty">No lifecycle events recorded for this finding.</p>
                ) : (
                  <div className="detail-events-list">
                    {selectedFindingAuditEvents.map((event) => (
                      <div className="detail-event-item" key={event.id}>
                        <div className="detail-event-topline">
                          <span className={`event-badge ${event.eventType}`}>{event.eventType}</span>
                          <span>{formatDate(event.occurredAt)}</span>
                        </div>
                        <div className="detail-event-message">{event.message}</div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </aside>
        </div>
      )}
    </div>
  )
}

export default App
