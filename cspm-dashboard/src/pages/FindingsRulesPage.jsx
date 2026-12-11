import { useMemo, useState } from 'react'
import {
  SECURITY_RULES,
  getRuleMetadata,
  getSeverityClass,
  severityOrder,
} from '../services/cspmApi'

export default function FindingsRulesPage({
  findings,
  auditEvents,
  loading,
  onSelectFinding,
}) {
  const [searchQuery, setSearchQuery] = useState('')
  const [severityFilter, setSeverityFilter] = useState('ALL')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [ruleFilter, setRuleFilter] = useState('ALL')

  const reopenedFingerprints = useMemo(() => {
    const set = new Set()
    for (const event of auditEvents) {
      if (event.fingerprint && event.eventType === 'REOPENED') {
        set.add(event.fingerprint)
      }
    }
    return set
  }, [auditEvents])

  const openCountByRule = useMemo(() => {
    const counts = {}
    for (const finding of findings) {
      if (finding.status === 'OPEN') {
        counts[finding.ruleId] = (counts[finding.ruleId] ?? 0) + 1
      }
    }
    return counts
  }, [findings])

  const lifecycleCounts = useMemo(() => {
    let open = 0
    let resolved = 0
    let reopened = 0
    for (const finding of findings) {
      if (finding.status === 'RESOLVED') {
        resolved += 1
      } else {
        open += 1
        if (reopenedFingerprints.has(finding.fingerprint) || finding.status === 'REOPENED') {
          reopened += 1
        }
      }
    }
    return { total: findings.length, open, resolved, reopened }
  }, [findings, reopenedFingerprints])

  const filteredFindings = useMemo(() => {
    const query = searchQuery.trim().toLowerCase()

    return findings.filter((finding) => {
      const ruleMeta = getRuleMetadata(finding.ruleId)
      const isReopened =
        finding.status === 'REOPENED' ||
        (finding.status === 'OPEN' && reopenedFingerprints.has(finding.fingerprint))

      const matchesQuery =
        !query ||
        [
          finding.ruleId,
          ruleMeta.name,
          finding.severity,
          finding.namespace,
          finding.workloadKey,
          finding.podName,
          finding.containerName,
          finding.evidence,
          finding.recommendation,
          finding.status,
          isReopened ? 'REOPENED' : '',
        ]
          .join(' ')
          .toLowerCase()
          .includes(query)

      const matchesSeverity = severityFilter === 'ALL' || finding.severity === severityFilter
      const matchesRule = ruleFilter === 'ALL' || finding.ruleId === ruleFilter
      const matchesStatus =
        statusFilter === 'ALL' ||
        (statusFilter === 'REOPENED' ? isReopened : finding.status === statusFilter)

      return matchesQuery && matchesSeverity && matchesRule && matchesStatus
    })
  }, [findings, searchQuery, severityFilter, statusFilter, ruleFilter, reopenedFingerprints])

  const hasActiveFilters =
    searchQuery.trim() !== '' ||
    severityFilter !== 'ALL' ||
    statusFilter !== 'ALL' ||
    ruleFilter !== 'ALL'

  const resetFilters = () => {
    setSearchQuery('')
    setSeverityFilter('ALL')
    setStatusFilter('ALL')
    setRuleFilter('ALL')
  }

  return (
    <div className="page-stack">
      <section className="summary-grid findings-lifecycle-strip" aria-label="Lifecycle status counts">
        <div className="panel stat-card">
          <span>Total Tracked</span>
          <strong>{lifecycleCounts.total}</strong>
        </div>
        <div className="panel stat-card">
          <span>Open</span>
          <strong>{lifecycleCounts.open}</strong>
        </div>
        <div className="panel stat-card">
          <span>Resolved</span>
          <strong>{lifecycleCounts.resolved}</strong>
        </div>
        <div className="panel stat-card">
          <span>Reopened (OPEN)</span>
          <strong>{lifecycleCounts.reopened}</strong>
        </div>
      </section>

      <section className="panel findings-page-panel">
        <div className="panel-header">
          <div>
            <h3>Security Findings</h3>
            <p className="panel-subtitle">
              Click any row to inspect lifecycle timestamps, evidence, and audit events
            </p>
          </div>
          {hasActiveFilters && (
            <button type="button" className="export-button" onClick={resetFilters}>
              Clear filters
            </button>
          )}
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
                  placeholder="Search rule ID, rule name, resource, namespace, evidence..."
                />
              </label>

              <label className="findings-filter">
                <span>Rule</span>
                <select value={ruleFilter} onChange={(event) => setRuleFilter(event.target.value)}>
                  <option value="ALL">All rules</option>
                  {SECURITY_RULES.map((rule) => (
                    <option key={rule.ruleId} value={rule.ruleId}>
                      {rule.ruleId}
                    </option>
                  ))}
                </select>
              </label>

              <label className="findings-filter">
                <span>Severity</span>
                <select
                  value={severityFilter}
                  onChange={(event) => setSeverityFilter(event.target.value)}
                >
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
                <select
                  value={statusFilter}
                  onChange={(event) => setStatusFilter(event.target.value)}
                >
                  <option value="ALL">All statuses</option>
                  <option value="OPEN">OPEN</option>
                  <option value="RESOLVED">RESOLVED</option>
                  <option value="REOPENED">REOPENED</option>
                </select>
              </label>
            </div>

            <div className="findings-count">
              Showing {filteredFindings.length} of {findings.length} findings
            </div>

            {findings.length === 0 ? (
              <div className="empty-state">No findings detected.</div>
            ) : filteredFindings.length === 0 ? (
              <div className="empty-state">No findings match the current filters.</div>
            ) : (
              <div
                className="table-wrap"
                tabIndex={0}
                role="region"
                aria-label="Security findings table"
              >
                <table>
                  <thead>
                    <tr>
                      <th scope="col">Rule</th>
                      <th scope="col">Severity</th>
                      <th scope="col">Affected Resource</th>
                      <th scope="col">Namespace / Workload</th>
                      <th scope="col">Status</th>
                      <th scope="col">Security Issue</th>
                      <th scope="col">Recommended Remediation</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredFindings.map((finding) => {
                      const ruleMeta = getRuleMetadata(finding.ruleId)
                      const hasReopened =
                        finding.status === 'REOPENED' ||
                        (finding.status === 'OPEN' &&
                          reopenedFingerprints.has(finding.fingerprint))

                      return (
                        <tr
                          key={finding.id}
                          className="finding-row"
                          onClick={() => onSelectFinding(finding)}
                          onKeyDown={(event) => {
                            if (event.key === 'Enter' || event.key === ' ') {
                              event.preventDefault()
                              onSelectFinding(finding)
                            }
                          }}
                          tabIndex={0}
                          role="button"
                          aria-label={`View details for ${finding.ruleId} on ${finding.podName}`}
                        >
                          <td>
                            <div className="resource-cell">
                              <strong>{finding.ruleId}</strong>
                              <small>{ruleMeta.name}</small>
                            </div>
                          </td>
                          <td>
                            <span className={getSeverityClass(finding.severity)}>
                              {finding.severity}
                            </span>
                          </td>
                          <td>
                            <div className="resource-cell">
                              <strong>{finding.podName}</strong>
                              <small>{finding.containerName}</small>
                            </div>
                          </td>
                          <td>
                            <div className="resource-cell">
                              <strong>{finding.namespace}</strong>
                              <small>{finding.workloadKey || '—'}</small>
                            </div>
                          </td>
                          <td>
                            <div className="status-cell-stack">
                              <span
                                className={`finding-status-pill ${
                                  finding.status === 'RESOLVED' ? 'is-resolved' : 'is-open'
                                }`}
                              >
                                {finding.status}
                              </span>
                              {hasReopened && (
                                <span className="event-badge REOPENED">REOPENED</span>
                              )}
                            </div>
                          </td>
                          <td className="table-copy-cell">{finding.evidence}</td>
                          <td className="table-copy-cell">{finding.recommendation}</td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}
      </section>

      <section className="panel rules-catalog-panel">
        <div className="panel-header">
          <div>
            <h3>Enforced Security Rules</h3>
            <p className="panel-subtitle">
              Active Kubernetes CSPM checks evaluated across live cluster scans and pre-deployment
              YAML previews
            </p>
          </div>
        </div>

        <div className="rules-grid">
          {SECURITY_RULES.map((rule) => {
            const activeCount = openCountByRule[rule.ruleId] ?? 0
            const isSelected = ruleFilter === rule.ruleId

            return (
              <article
                className={`rule-card ${isSelected ? 'is-selected' : ''}`}
                key={rule.ruleId}
              >
                <div className="rule-card-header">
                  <div>
                    <span className="rule-id-label">{rule.ruleId}</span>
                    <h4>{rule.name}</h4>
                  </div>
                  <span className={getSeverityClass(rule.severity)}>{rule.severity}</span>
                </div>
                <div className="rule-scope-line">
                  <span>Scope: {rule.scope}</span>
                  <span>Open findings: {activeCount}</span>
                </div>
                <p className="rule-description">{rule.description}</p>
                <p className="rule-remediation">
                  <strong>Remediation:</strong> {rule.recommendation}
                </p>
                <div className="rule-card-actions">
                  <button
                    type="button"
                    className="refresh-button"
                    onClick={() =>
                      setRuleFilter((current) => (current === rule.ruleId ? 'ALL' : rule.ruleId))
                    }
                  >
                    {isSelected ? 'Showing matching findings' : 'Filter findings by rule'}
                  </button>
                </div>
              </article>
            )
          })}
        </div>
      </section>
    </div>
  )
}
