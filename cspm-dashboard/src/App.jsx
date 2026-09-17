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

const mapRegressions = (payload = []) =>
  (Array.isArray(payload) ? payload : []).map((event) => ({
    id: event.id ?? `${event.workloadKey ?? 'workload'}-${event.detectedAt ?? 'time'}`,
    workloadKey: event.workloadKey ?? 'Unknown workload',
    namespace: event.namespace ?? 'default',
    previousRiskScore: numberFrom(event.previousRiskScore),
    currentRiskScore: numberFrom(event.currentRiskScore),
    riskScoreDelta: numberFrom(event.riskScoreDelta),
    newFindingsCount: numberFrom(event.newFindingsCount),
    detectedAt: event.detectedAt ?? null,
    message: event.message ?? 'Security regression detected.',
  }))

const mapWorkloadPriorities = (payload = []) =>
  (Array.isArray(payload) ? payload : []).map((priority) => ({
    id: `${priority.namespace ?? 'namespace'}-${priority.workloadKey ?? 'workload'}`,
    namespace: priority.namespace ?? 'default',
    workloadKey: priority.workloadKey ?? 'Unknown workload',
    priorityLevel: (priority.priorityLevel ?? 'LOW').toUpperCase(),
    priorityScore: numberFrom(priority.priorityScore),
    openFindingCount: numberFrom(priority.openFindingCount),
    correlationBonus: numberFrom(priority.correlationBonus),
    ruleIdsSummary: priority.ruleIdsSummary ?? '',
    topRecommendation: priority.topRecommendation ?? 'No recommendation provided.',
  }))

const mapRemediationPlan = (payload = {}) => ({
  currentClusterScore: numberFrom(payload.currentClusterScore),
  projectedClusterScoreAfterAllRemediations: numberFrom(payload.projectedClusterScoreAfterAllRemediations),
  steps: (Array.isArray(payload.steps) ? payload.steps : []).map((step) => ({
    order: numberFrom(step.order),
    namespace: step.namespace ?? 'default',
    workloadKey: step.workloadKey ?? 'Unknown workload',
    priorityLevel: (step.priorityLevel ?? 'LOW').toUpperCase(),
    openFindingCount: numberFrom(step.openFindingCount),
    estimatedScoreImprovement: numberFrom(step.estimatedScoreImprovement),
    projectedClusterScoreAfterRemediation: numberFrom(step.projectedClusterScoreAfterRemediation),
    ruleIdsSummary: step.ruleIdsSummary ?? '',
    topRecommendation: step.topRecommendation ?? 'No recommendation provided.',
    note: step.note ?? 'Estimate only',
  })),
})

const mapWorkloadTimeline = (payload = {}) => ({
  namespace: payload.namespace ?? '',
  workloadKey: payload.workloadKey ?? '',
  points: (Array.isArray(payload.points) ? payload.points : []).map((point) => ({
    observedAt: point.observedAt ?? null,
    riskScore: numberFrom(point.riskScore),
    openFindingCount: numberFrom(point.openFindingCount),
  })),
})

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
  const [regressions, setRegressions] = useState([])
  const [workloadPriorities, setWorkloadPriorities] = useState([])
  const [selectedWorkloadId, setSelectedWorkloadId] = useState('')
  const [workloadTimeline, setWorkloadTimeline] = useState({ namespace: '', workloadKey: '', points: [] })
  const [timelineLoading, setTimelineLoading] = useState(false)
  const [remediationPlan, setRemediationPlan] = useState({
    currentClusterScore: 100,
    projectedClusterScoreAfterAllRemediations: 100,
    steps: [],
  })
  const [clusterStatus, setClusterStatus] = useState('UNKNOWN')
  const [clusterMessage, setClusterMessage] = useState('')
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [scanLoading, setScanLoading] = useState(false)
  const [previewManifest, setPreviewManifest] = useState('')
  const [previewResult, setPreviewResult] = useState(null)
  const [previewLoading, setPreviewLoading] = useState(false)
  const [previewError, setPreviewError] = useState('')
  const [error, setError] = useState('')
  const [searchQuery, setSearchQuery] = useState('')
  const [severityFilter, setSeverityFilter] = useState('ALL')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [lastUpdated, setLastUpdated] = useState('')
  const [selectedFinding, setSelectedFinding] = useState(null)

  const fetchWorkloadTimeline = async (priority) => {
    if (!priority) {
      setWorkloadTimeline({ namespace: '', workloadKey: '', points: [] })
      return
    }

    setTimelineLoading(true)
    try {
      const params = new URLSearchParams({
        namespace: priority.namespace,
        workloadKey: priority.workloadKey,
        limit: '12',
      })
      const response = await fetch(`/api/workload-snapshots/timeline?${params.toString()}`)
      if (!response.ok) throw new Error('Unable to load workload timeline.')
      setWorkloadTimeline(mapWorkloadTimeline(await response.json()))
    } catch (err) {
      setError(err.message || 'Could not load workload timeline.')
      setWorkloadTimeline({ namespace: priority.namespace, workloadKey: priority.workloadKey, points: [] })
    } finally {
      setTimelineLoading(false)
    }
  }

  const loadDashboardData = async (isRefresh = false) => {
    if (isRefresh) {
      setRefreshing(true)
    } else {
      setLoading(true)
    }
    setError('')

    try {
      const [summaryRes, findingsRes, historyRes, auditRes, clusterRes, regressionsRes, prioritiesRes, remediationPlanRes] = await Promise.all([
        fetch('/api/dashboard/summary'),
        fetch('/api/findings/'),
        fetch('/api/scans/history'),
        fetch('/api/audit/events'),
        fetch('/api/cluster/status'),
        fetch('/api/security-regressions'),
        fetch('/api/workload-risk-priorities'),
        fetch('/api/remediation-plan'),
      ])

      if (!summaryRes.ok || !findingsRes.ok || !historyRes.ok || !auditRes.ok || !clusterRes.ok || !regressionsRes.ok || !prioritiesRes.ok || !remediationPlanRes.ok) {
        throw new Error('Unable to load CSPM data.')
      }

      const summaryPayload = await summaryRes.json()
      const findingsPayload = await findingsRes.json()
      const historyPayload = await historyRes.json()
      const auditPayload = await auditRes.json()
      const clusterPayload = await clusterRes.json()
      const regressionsPayload = await regressionsRes.json()
      const prioritiesPayload = await prioritiesRes.json()
      const remediationPlanPayload = await remediationPlanRes.json()

      setSummary(mapSummary(summaryPayload))
      setFindings(mapFindings(findingsPayload))
      setHistory(mapHistory(historyPayload))
      setAuditEvents(mapAuditEvents(auditPayload))
      setClusterStatus(clusterPayload?.status ?? 'UNKNOWN')
      setClusterMessage(clusterPayload?.message ?? '')
      setRegressions(mapRegressions(regressionsPayload))
      const mappedPriorities = mapWorkloadPriorities(prioritiesPayload)
      setWorkloadPriorities(mappedPriorities)
      setRemediationPlan(mapRemediationPlan(remediationPlanPayload))

      const selectedPriority = mappedPriorities.find((priority) => priority.id === selectedWorkloadId)
        ?? mappedPriorities.find((priority) => priority.workloadKey === 'unsafe-demo')
        ?? mappedPriorities[0]
      setSelectedWorkloadId(selectedPriority?.id ?? '')
      await fetchWorkloadTimeline(selectedPriority)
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
    if (!selectedWorkloadId || loading) return undefined
    const selectedPriority = workloadPriorities.find((priority) => priority.id === selectedWorkloadId)
    fetchWorkloadTimeline(selectedPriority)
    return undefined
  }, [selectedWorkloadId])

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

  const previewSecurity = async () => {
    if (!previewManifest.trim()) {
      setPreviewError('Paste Kubernetes YAML to preview its security posture.')
      setPreviewResult(null)
      return
    }

    setPreviewLoading(true)
    setPreviewError('')

    try {
      const response = await fetch('/api/pre-deployment/preview', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ manifest: previewManifest }),
      })

      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        throw new Error(payload.message || 'Unable to preview this Kubernetes YAML.')
      }
      setPreviewResult(payload)
    } catch (err) {
      setPreviewResult(null)
      setPreviewError(err.message || 'Unable to preview this Kubernetes YAML.')
    } finally {
      setPreviewLoading(false)
    }
  }

  const clearPreview = () => {
    setPreviewManifest('')
    setPreviewResult(null)
    setPreviewError('')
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

  const selectedTimelinePoints = workloadTimeline.points
  const timelineWidth = 520
  const timelineHeight = 190
  const timelinePadding = { top: 18, right: 16, bottom: 34, left: 30 }
  const timelineChartWidth = timelineWidth - timelinePadding.left - timelinePadding.right
  const timelineChartHeight = timelineHeight - timelinePadding.top - timelinePadding.bottom
  const timelinePoints = selectedTimelinePoints.map((point, index) => {
    const x = selectedTimelinePoints.length === 1
      ? timelinePadding.left + timelineChartWidth / 2
      : timelinePadding.left + (index / (selectedTimelinePoints.length - 1)) * timelineChartWidth
    const y = timelinePadding.top + ((100 - Math.max(0, Math.min(100, point.riskScore))) / 100) * timelineChartHeight
    return { ...point, x, y }
  })
  const timelineLine = timelinePoints.map((point) => `${point.x},${point.y}`).join(' ')
  const selectedPriority = workloadPriorities.find((priority) => priority.id === selectedWorkloadId)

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
          <section className="panel regressions-panel">
            <div className="panel-header">
              <h3>Deployment Security Regressions</h3>
            </div>

            {loading ? (
              <div className="empty-state">Loading regressions…</div>
            ) : regressions.length === 0 ? (
              <div className="empty-state">No security regressions detected yet.</div>
            ) : (
              <div className="regression-list">
                {regressions.slice(0, 5).map((event) => (
                  <article className="regression-item" key={event.id}>
                    <div className="regression-topline">
                      <div>
                        <strong>{event.workloadKey}</strong>
                        <span>{event.namespace}</span>
                      </div>
                      <span className="regression-delta">{event.riskScoreDelta}</span>
                    </div>
                    <div className="regression-score">
                      <strong>{event.previousRiskScore} → {event.currentRiskScore}</strong>
                      <span>{formatDate(event.detectedAt)}</span>
                    </div>
                    <div className="regression-metrics">
                      <span>New findings: {event.newFindingsCount}</span>
                    </div>
                    <p>{event.message}</p>
                  </article>
                ))}
              </div>
            )}
          </section>

          <section className="panel priorities-panel">
            <div className="panel-header">
              <h3>Fix First: Workload Priorities</h3>
            </div>

            {loading ? (
              <div className="empty-state">Loading priorities…</div>
            ) : workloadPriorities.length === 0 ? (
              <div className="empty-state">No open workload risks to prioritize.</div>
            ) : (
              <div className="priority-list">
                {workloadPriorities.slice(0, 5).map((priority) => (
                  <article className="priority-item" key={priority.id}>
                    <div className="priority-topline">
                      <div>
                        <span className={`priority-badge ${priority.priorityLevel}`}>{priority.priorityLevel}</span>
                        <strong>{priority.workloadKey}</strong>
                        <small>{priority.namespace}</small>
                      </div>
                      <strong className="priority-score">{priority.priorityScore}</strong>
                    </div>
                    <div className="priority-metrics">
                      <span>Open: {priority.openFindingCount}</span>
                      <span>Correlation: +{priority.correlationBonus}</span>
                    </div>
                    <div className="priority-rules">Rules: {priority.ruleIdsSummary || '—'}</div>
                    <p>{priority.topRecommendation}</p>
                  </article>
                ))}
              </div>
            )}
          </section>

          <section className="panel remediation-panel">
            <div className="panel-header">
              <h3>Fix Order &amp; Expected Score Impact</h3>
            </div>

            {loading ? (
              <div className="empty-state">Loading remediation plan…</div>
            ) : remediationPlan.steps.length === 0 ? (
              <div className="empty-state">No remediation plan is needed. No open findings remain.</div>
            ) : (
              <>
                <div className="remediation-score-summary">
                  <div>
                    <span>Current score</span>
                    <strong>{remediationPlan.currentClusterScore}</strong>
                  </div>
                  <div>
                    <span>After all remediations</span>
                    <strong>{remediationPlan.projectedClusterScoreAfterAllRemediations}</strong>
                  </div>
                </div>
                <div className="remediation-list">
                  {remediationPlan.steps.map((step) => (
                    <article className="remediation-item" key={`${step.order}-${step.namespace}-${step.workloadKey}`}>
                      <div className="remediation-topline">
                        <span className="remediation-order">Step {step.order}</span>
                        <span className={`priority-badge ${step.priorityLevel}`}>{step.priorityLevel}</span>
                      </div>
                      <div className="remediation-workload">
                        <strong>{step.workloadKey}</strong>
                        <span>{step.namespace}</span>
                      </div>
                      <div className="remediation-metrics">
                        <span>Open: {step.openFindingCount}</span>
                        <span className="remediation-improvement">+{step.estimatedScoreImprovement}</span>
                        <span>Projected: {step.projectedClusterScoreAfterRemediation}</span>
                      </div>
                      <div className="priority-rules">Rules: {step.ruleIdsSummary || '—'}</div>
                      <p>{step.topRecommendation}</p>
                      <small className="remediation-note">{step.note}</small>
                    </article>
                  ))}
                </div>
              </>
            )}
          </section>

          <section className="panel timeline-panel">
            <div className="panel-header timeline-header">
              <h3>Workload Security Timeline</h3>
              <label className="timeline-selector">
                <span className="sr-only">Select workload</span>
                <select
                  value={selectedWorkloadId}
                  onChange={(event) => setSelectedWorkloadId(event.target.value)}
                  disabled={workloadPriorities.length === 0}
                >
                  {workloadPriorities.length === 0 ? (
                    <option value="">No workloads</option>
                  ) : workloadPriorities.map((priority) => (
                    <option value={priority.id} key={priority.id}>
                      {priority.workloadKey} · {priority.namespace}
                    </option>
                  ))}
                </select>
              </label>
            </div>

            {timelineLoading ? (
              <div className="empty-state">Loading timeline…</div>
            ) : selectedTimelinePoints.length === 0 ? (
              <div className="empty-state">No security snapshots are available for this workload yet.</div>
            ) : (
              <>
                <div className="timeline-summary">
                  <span>{selectedPriority?.workloadKey ?? workloadTimeline.workloadKey}</span>
                  <strong>{selectedTimelinePoints[selectedTimelinePoints.length - 1].riskScore}</strong>
                  <small>Latest score · {selectedTimelinePoints[selectedTimelinePoints.length - 1].openFindingCount} open findings</small>
                </div>
                <div className="timeline-chart-wrap">
                  <svg className="timeline-chart" viewBox={`0 0 ${timelineWidth} ${timelineHeight}`} role="img" aria-label="Workload risk score timeline">
                    {[0, 50, 100].map((value) => {
                      const y = timelinePadding.top + ((100 - value) / 100) * timelineChartHeight
                      return (
                        <g key={value}>
                          <line x1={timelinePadding.left} x2={timelineWidth - timelinePadding.right} y1={y} y2={y} className="timeline-gridline" />
                          <text x="0" y={y + 4} className="timeline-axis-label">{value}</text>
                        </g>
                      )
                    })}
                    {timelinePoints.length > 1 && <polyline points={timelineLine} className="timeline-line" />}
                    {timelinePoints.map((point) => (
                      <circle
                        key={`${point.observedAt}-${point.x}`}
                        cx={point.x}
                        cy={point.y}
                        r="4"
                        className={`timeline-point ${point.riskScore < 70 ? 'timeline-point-risk' : 'timeline-point-healthy'}`}
                      />
                    ))}
                  </svg>
                  <div className="timeline-labels">
                    {selectedTimelinePoints.map((point) => (
                      <span key={`${point.observedAt}-label`}>
                        <b>{point.riskScore}</b>
                        {formatDate(point.observedAt)}
                      </span>
                    ))}
                  </div>
                </div>
              </>
            )}
          </section>

          <section className="panel preview-panel">
            <div className="panel-header preview-header">
              <div>
                <h3>Pre-Deployment YAML Preview</h3>
                <p>Analyze Kubernetes YAML before deployment. This does not modify the cluster.</p>
              </div>
              <span className="preview-only-label">Preview only</span>
            </div>

            <label className="preview-editor-label" htmlFor="preview-manifest">
              Kubernetes YAML
            </label>
            <textarea
              id="preview-manifest"
              className="preview-editor"
              value={previewManifest}
              onChange={(event) => {
                setPreviewManifest(event.target.value)
                if (previewError) setPreviewError('')
              }}
              placeholder={'apiVersion: apps/v1\nkind: Deployment\nmetadata:\n  name: example'}
              spellCheck="false"
            />

            <div className="preview-actions">
              <button type="button" className="preview-button" onClick={previewSecurity} disabled={previewLoading}>
                {previewLoading ? 'Analyzing...' : 'Preview Security'}
              </button>
              <button type="button" className="preview-clear-button" onClick={clearPreview} disabled={previewLoading && !previewManifest}>
                Clear
              </button>
            </div>

            {previewError && <p className="preview-error" role="alert">{previewError}</p>}

            {previewResult && (
              <div className="preview-result" aria-live="polite">
                <div className="preview-result-banner">
                  <span>Preview only — no Kubernetes resources were created or changed.</span>
                  <strong>{previewResult.plannedSecurityScore ?? 0}<small>/100</small></strong>
                </div>
                <div className="preview-metrics">
                  <div><span>Total findings</span><strong>{previewResult.totalFindings ?? 0}</strong></div>
                  {severityOrder.map((severity) => {
                    const key = `${severity.toLowerCase()}Count`
                    return (
                      <div key={severity}>
                        <span className={`preview-severity ${severity}`}>{severity}</span>
                        <strong>{previewResult[key] ?? 0}</strong>
                      </div>
                    )
                  })}
                </div>
                <div className="preview-findings">
                  {(Array.isArray(previewResult.findings) ? previewResult.findings : []).length === 0 ? (
                    <div className="preview-empty">No security findings detected.</div>
                  ) : (
                    previewResult.findings.map((finding, index) => (
                      <article className="preview-finding" key={`${finding.ruleId}-${finding.resourceName}-${index}`}>
                        <div className="preview-finding-topline">
                          <strong>{finding.ruleId}</strong>
                          <span className={getSeverityClass(finding.severity)}>{finding.severity}</span>
                        </div>
                        <div className="preview-resource">{finding.resourceName}</div>
                        <p><b>Evidence:</b> {finding.evidence}</p>
                        <p><b>Recommendation:</b> {finding.recommendation}</p>
                      </article>
                    ))
                  )}
                </div>
              </div>
            )}
          </section>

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
