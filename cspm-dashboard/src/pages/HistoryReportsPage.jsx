import { useMemo, useState } from 'react'
import { REPORT_URLS, formatDate, getRuleMetadata, numberFrom } from '../services/cspmApi'

export default function HistoryReportsPage({
  summary,
  history,
  regressions,
  auditEvents,
  loading,
}) {
  const [eventFilter, setEventFilter] = useState('ALL')

  const trendEntries = history.slice(0, 10).slice().reverse()
  const trendValues = trendEntries.map((entry) => numberFrom(entry.findingsDetected))
  const trendMaxValue = Math.max(1, ...trendValues)
  const trendPoints = trendValues
    .map((value, index) => {
      const x = trendValues.length === 1 ? 50 : (index / (trendValues.length - 1)) * 100
      const y = 92 - (value / trendMaxValue) * 72
      return `${x},${y}`
    })
    .join(' ')

  const filteredEvents = useMemo(() => {
    if (eventFilter === 'ALL') return auditEvents
    return auditEvents.filter((event) => event.eventType === eventFilter)
  }, [auditEvents, eventFilter])

  return (
    <div className="page-stack">
      <section className="panel reports-banner-panel">
        <div>
          <p className="section-label">Exportable Posture Reports</p>
          <h3>Download Findings Reports</h3>
          <p className="panel-subtitle">
            Generate point-in-time CSV or PDF reports covering {summary.totalFindings} tracked
            findings ({summary.openFindings} open, {summary.resolvedFindings} resolved).
          </p>
        </div>
        <div className="reports-actions">
          <button
            type="button"
            className="export-button"
            onClick={() => {
              window.location.href = REPORT_URLS.csv
            }}
          >
            Export CSV
          </button>
          <button
            type="button"
            className="preview-button"
            onClick={() => {
              window.location.href = REPORT_URLS.pdf
            }}
          >
            Download PDF Report
          </button>
        </div>
      </section>

      <div className="history-top-grid">
        <section className="panel history-panel">
          <div className="panel-header">
            <div>
              <h3>Scan History Trend</h3>
              <p className="panel-subtitle">Findings detected across recent scan runs</p>
            </div>
          </div>

          {loading ? (
            <div className="empty-state">Loading scan trend…</div>
          ) : trendValues.length === 0 ? (
            <div className="empty-state">No scan history available.</div>
          ) : (
            <div className="trend-chart-wrap">
              <svg
                className="trend-chart trend-chart-tall"
                viewBox="0 0 100 100"
                preserveAspectRatio="none"
                aria-label="Findings detected across scan history"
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
                {trendEntries.map((entry) => (
                  <span key={entry.id}>
                    {entry.findingsDetected} ({formatDate(entry.startedAt)})
                  </span>
                ))}
              </div>
            </div>
          )}
        </section>

        <section className="panel regressions-panel">
          <div className="panel-header">
            <div>
              <h3>Security Regression Detection</h3>
              <p className="panel-subtitle">
                Workloads whose security score dropped compared to their prior snapshot
              </p>
            </div>
          </div>

          {loading ? (
            <div className="empty-state">Loading regressions…</div>
          ) : regressions.length === 0 ? (
            <div className="empty-state">No security regressions detected yet.</div>
          ) : (
            <div className="regression-list">
              {regressions.map((event) => (
                <article className="regression-item" key={event.id}>
                  <div className="regression-topline">
                    <div>
                      <strong>{event.workloadKey}</strong>
                      <span>{event.namespace}</span>
                    </div>
                    <span className="regression-delta">{event.riskScoreDelta}</span>
                  </div>
                  <div className="regression-score">
                    <strong>
                      {event.previousRiskScore} → {event.currentRiskScore}
                    </strong>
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
      </div>

      <section className="panel history-panel">
        <div className="panel-header">
          <div>
            <h3>Scan Execution Records</h3>
            <p className="panel-subtitle">
              Recent cluster scan runs stored by the CSPM backend (most recent first)
            </p>
          </div>
        </div>

        {loading ? (
          <div className="empty-state">Loading scan history…</div>
        ) : history.length === 0 ? (
          <div className="empty-state">No scan history available.</div>
        ) : (
          <div
            className="table-wrap"
            tabIndex={0}
            role="region"
            aria-label="Historical scan records"
          >
            <table className="compact-table">
              <thead>
                <tr>
                  <th scope="col">Started At</th>
                  <th scope="col">Completed At</th>
                  <th scope="col">Status</th>
                  <th scope="col">Findings Detected</th>
                  <th scope="col">Opened / Reopened</th>
                  <th scope="col">Resolved</th>
                </tr>
              </thead>
              <tbody>
                {history.map((entry) => (
                  <tr key={entry.id}>
                    <td>{formatDate(entry.startedAt)}</td>
                    <td>{formatDate(entry.completedAt)}</td>
                    <td>
                      <span className="history-status">{entry.status}</span>
                    </td>
                    <td>{entry.findingsDetected}</td>
                    <td>{entry.findingsOpened}</td>
                    <td>{entry.findingsResolved}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="panel activity-panel">
        <div className="panel-header">
          <div>
            <h3>Finding Lifecycle History</h3>
            <p className="panel-subtitle">
              Audit trail of OPENED → RESOLVED → REOPENED transitions across scans
            </p>
          </div>
          <label className="findings-filter lifecycle-filter">
            <span>Event Type</span>
            <select value={eventFilter} onChange={(event) => setEventFilter(event.target.value)}>
              <option value="ALL">All events ({auditEvents.length})</option>
              <option value="OPENED">OPENED</option>
              <option value="RESOLVED">RESOLVED</option>
              <option value="REOPENED">REOPENED</option>
            </select>
          </label>
        </div>

        {loading ? (
          <div className="empty-state">Loading lifecycle history…</div>
        ) : filteredEvents.length === 0 ? (
          <div className="empty-state">No lifecycle events match the selected filter.</div>
        ) : (
          <div className="activity-list">
            {filteredEvents.map((event) => {
              const ruleMeta = getRuleMetadata(event.ruleId)
              return (
                <div className="activity-item" key={event.id}>
                  <div className="activity-topline">
                    <span className={`event-badge ${event.eventType}`}>{event.eventType}</span>
                    <span>{formatDate(event.occurredAt)}</span>
                  </div>
                  <div className="activity-rule">
                    {event.ruleId} · {ruleMeta.name}
                  </div>
                  <div className="activity-message">{event.message}</div>
                </div>
              )
            })}
          </div>
        )}
      </section>
    </div>
  )
}
