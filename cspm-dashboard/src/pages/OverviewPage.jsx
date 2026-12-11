import WorkloadTimelineCard from '../components/WorkloadTimelineCard'
import { formatDate, numberFrom } from '../services/cspmApi'

export default function OverviewPage({
  summary,
  history,
  regressions,
  workloadPriorities,
  selectedWorkloadId,
  onSelectWorkload,
  workloadTimeline,
  timelineLoading,
  remediationPlan,
  clusterStatus,
  clusterMessage,
  loading,
  scanLoading,
  onRunScan,
  onNavigate,
}) {
  const score = numberFrom(summary.securityScore)
  const scoreLabel = score >= 80 ? 'Strong' : score >= 60 ? 'Watchlist' : 'At Risk'

  const summaryCards = [
    { label: 'Total Findings', value: summary.totalFindings },
    { label: 'Open Findings', value: summary.openFindings },
    { label: 'Resolved Findings', value: summary.resolvedFindings },
    { label: 'Critical Open', value: summary.criticalOpen, tone: 'critical' },
    { label: 'High Open', value: summary.highOpen, tone: 'high' },
    { label: 'Medium Open', value: summary.mediumOpen, tone: 'medium' },
    { label: 'Low Open', value: summary.lowOpen, tone: 'low' },
  ]

  const severityDistribution = [
    { label: 'CRITICAL', value: numberFrom(summary.criticalOpen), color: 'var(--critical)' },
    { label: 'HIGH', value: numberFrom(summary.highOpen), color: 'var(--high)' },
    { label: 'MEDIUM', value: numberFrom(summary.mediumOpen), color: 'var(--medium)' },
    { label: 'LOW', value: numberFrom(summary.lowOpen), color: 'var(--low)' },
  ]
  const maxSeverityValue = Math.max(1, ...severityDistribution.map((item) => item.value))
  const hasActiveRisks = severityDistribution.some((item) => item.value > 0)

  const latestScan = history[0] ?? null
  const recentTrendEntries = history.slice(0, 7).slice().reverse()
  const recentTrendValues = recentTrendEntries.map((entry) => numberFrom(entry.findingsDetected))
  const trendMaxValue = Math.max(1, ...recentTrendValues)
  const trendPoints = recentTrendValues
    .map((value, index) => {
      const x =
        recentTrendValues.length === 1 ? 50 : (index / (recentTrendValues.length - 1)) * 100
      const y = 92 - (value / trendMaxValue) * 72
      return `${x},${y}`
    })
    .join(' ')

  return (
    <div className="page-stack">
      <div className="overview-hero-grid">
        <section className="panel score-panel">
          <div className="score-ring" style={{ '--score-percent': `${score}%` }}>
            <div className="score-ring-inner">
              <strong>{score}</strong>
              <span>{scoreLabel}</span>
            </div>
          </div>
          <div className="score-copy">
            <p className="section-label">Overall Security Score</p>
            <h2>Cluster posture summary</h2>
            <p>
              {summary.openFindings} open findings across {summary.totalFindings} total tracked
              findings in the local workload cluster.
            </p>
            <div className="score-inline-meta">
              <span>Cluster: {clusterStatus === 'UNAVAILABLE' ? 'Unavailable' : 'Connected'}</span>
              <span>·</span>
              <span>Regressions recorded: {regressions.length}</span>
            </div>
          </div>
        </section>

        <section className="panel action-panel">
          <div className="action-panel-copy">
            <p className="section-label">Live Cluster Scan</p>
            <p className="action-panel-note">
              {clusterMessage || 'Evaluate running workloads and RBAC posture.'}
            </p>
          </div>
          <button
            type="button"
            className="scan-button"
            onClick={onRunScan}
            disabled={scanLoading}
          >
            {scanLoading ? 'Scanning...' : 'Run Scan Now'}
          </button>
          <button
            type="button"
            className="secondary-link-button"
            onClick={() => onNavigate('findings')}
          >
            Inspect Findings &amp; Rules →
          </button>
        </section>
      </div>

      <section className="summary-grid overview-summary-grid" aria-label="Security finding totals">
        {summaryCards.map((card) => (
          <div className={`panel stat-card ${card.tone ? `stat-card-${card.tone}` : ''}`} key={card.label}>
            <span>{card.label}</span>
            <strong>{card.value}</strong>
          </div>
        ))}
      </section>

      <div className="overview-charts-grid">
        <section className="panel insights-panel-card">
          <div className="panel-header">
            <div>
              <h3>Severity Distribution</h3>
              <p className="panel-subtitle">Open findings grouped by severity level</p>
            </div>
          </div>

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

          <div className="overview-subtrend">
            <div className="trend-label">Recent Scan Findings Trend (last {recentTrendValues.length} runs)</div>
            {recentTrendValues.length === 0 ? (
              <div className="insight-empty">No scan history available.</div>
            ) : (
              <div className="trend-chart-wrap">
                <svg
                  className="trend-chart"
                  viewBox="0 0 100 100"
                  preserveAspectRatio="none"
                  aria-label="Findings detected per scan"
                >
                  <polyline
                    points={trendPoints}
                    fill="none"
                    stroke="var(--low)"
                    strokeWidth="3"
                    strokeLinejoin="round"
                    strokeLinecap="round"
                  />
                </svg>
                <div className="trend-values">
                  {recentTrendValues.map((value, index) => (
                    <span key={`${value}-${index}`}>{value}</span>
                  ))}
                </div>
              </div>
            )}
          </div>
        </section>

        <WorkloadTimelineCard
          workloadPriorities={workloadPriorities}
          selectedWorkloadId={selectedWorkloadId}
          onSelectWorkload={onSelectWorkload}
          workloadTimeline={workloadTimeline}
          timelineLoading={timelineLoading}
        />
      </div>

      <section className="panel recent-scan-summary-panel">
        <div className="panel-header">
          <div>
            <h3>Recent Scan Summary</h3>
            <p className="panel-subtitle">Latest cluster evaluation run and posture change</p>
          </div>
          <button
            type="button"
            className="export-button"
            onClick={() => onNavigate('history-reports')}
          >
            View History &amp; Reports
          </button>
        </div>

        {loading ? (
          <div className="empty-state">Loading recent scan summary…</div>
        ) : !latestScan ? (
          <div className="empty-state">
            No scans have been executed yet. Click Run Scan Now to capture the first posture snapshot.
          </div>
        ) : (
          <div className="recent-scan-metrics-grid">
            <div className="detail-field">
              <span>Status</span>
              <strong>{latestScan.status}</strong>
            </div>
            <div className="detail-field">
              <span>Scan Timestamp</span>
              <strong>{formatDate(latestScan.startedAt)}</strong>
            </div>
            <div className="detail-field">
              <span>Findings Detected</span>
              <strong>{latestScan.findingsDetected}</strong>
            </div>
            <div className="detail-field">
              <span>Opened / Reopened</span>
              <strong>{latestScan.findingsOpened}</strong>
            </div>
            <div className="detail-field">
              <span>Resolved</span>
              <strong>{latestScan.findingsResolved}</strong>
            </div>
          </div>
        )}
      </section>

      <div className="overview-info-grid">
        <section className="panel priorities-panel">
          <div className="panel-header">
            <div>
              <h3>Fix First: Workload Priorities</h3>
              <p className="priority-score-note">
                Priority scores add severity weights and a capped correlation bonus to rank remediation
                urgency; they are not the remaining Security Score.
              </p>
            </div>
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
                      <span className={`priority-badge ${priority.priorityLevel}`}>
                        {priority.priorityLevel}
                      </span>
                      <strong>{priority.workloadKey}</strong>
                      <small>{priority.namespace}</small>
                    </div>
                    <div className="priority-score-wrap">
                      <small>Priority score</small>
                      <strong className="priority-score">{priority.priorityScore}</strong>
                    </div>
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
            <div>
              <h3>Fix Order &amp; Expected Score Impact</h3>
              <p className="panel-subtitle">
                Estimated cluster score progression as workload findings are remediated
              </p>
            </div>
          </div>

          {loading ? (
            <div className="empty-state">Loading remediation plan…</div>
          ) : remediationPlan.steps.length === 0 ? (
            <div className="empty-state">
              No remediation plan is needed. No open findings remain.
            </div>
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
                  <article
                    className="remediation-item"
                    key={`${step.order}-${step.namespace}-${step.workloadKey}`}
                  >
                    <div className="remediation-topline">
                      <span className="remediation-order">Step {step.order}</span>
                      <span className={`priority-badge ${step.priorityLevel}`}>
                        {step.priorityLevel}
                      </span>
                    </div>
                    <div className="remediation-workload">
                      <strong>{step.workloadKey}</strong>
                      <span>{step.namespace}</span>
                    </div>
                    <div className="remediation-metrics">
                      <span>Open: {step.openFindingCount}</span>
                      <span className="remediation-improvement">
                        +{step.estimatedScoreImprovement}
                      </span>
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
      </div>
    </div>
  )
}
