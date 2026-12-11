import { useEffect } from 'react'
import { formatDate, getRuleMetadata, getSeverityClass } from '../services/cspmApi'

export default function FindingDetailDrawer({ finding, auditEvents, onClose }) {
  useEffect(() => {
    if (!finding) return undefined

    const handleEscape = (event) => {
      if (event.key === 'Escape') {
        onClose()
      }
    }

    window.addEventListener('keydown', handleEscape)
    return () => window.removeEventListener('keydown', handleEscape)
  }, [finding, onClose])

  if (!finding) return null

  const ruleMeta = getRuleMetadata(finding.ruleId)
  const findingEvents = auditEvents
    .filter(
      (event) =>
        event.fingerprint && finding.fingerprint && event.fingerprint === finding.fingerprint,
    )
    .sort((a, b) => new Date(b.occurredAt ?? 0) - new Date(a.occurredAt ?? 0))

  const hasReopenedHistory = findingEvents.some((event) => event.eventType === 'REOPENED')

  return (
    <div className="detail-backdrop" onClick={onClose}>
      <aside
        className="detail-drawer"
        role="dialog"
        aria-modal="true"
        aria-label={`Finding details for ${finding.ruleId}`}
        onClick={(event) => event.stopPropagation()}
      >
        <div className="detail-header">
          <div>
            <p className="section-label">Finding Details</p>
            <h3>{finding.ruleId}</h3>
            <p className="detail-rule-name">{ruleMeta.name}</p>
          </div>
          <button type="button" className="close-button" onClick={onClose}>
            Close
          </button>
        </div>

        <div className="detail-body">
          <div className="detail-meta-row">
            <span className={getSeverityClass(finding.severity)}>{finding.severity}</span>
            <span
              className={`detail-status-badge ${
                finding.status === 'RESOLVED' ? 'is-resolved' : 'is-open'
              }`}
            >
              {finding.status}
            </span>
            {finding.status === 'OPEN' && hasReopenedHistory && (
              <span className="event-badge REOPENED">REOPENED</span>
            )}
          </div>

          <div className="detail-grid">
            <div className="detail-field">
              <span>Namespace</span>
              <strong>{finding.namespace}</strong>
            </div>
            <div className="detail-field">
              <span>Workload key</span>
              <strong>{finding.workloadKey}</strong>
            </div>
            <div className="detail-field">
              <span>Pod / Resource</span>
              <strong>{finding.podName}</strong>
            </div>
            <div className="detail-field">
              <span>Container</span>
              <strong>{finding.containerName}</strong>
            </div>
          </div>

          <div className="detail-section">
            <h4>Rule description</h4>
            <p>{ruleMeta.description}</p>
          </div>

          <div className="detail-section">
            <h4>Evidence</h4>
            <p>{finding.evidence}</p>
          </div>

          <div className="detail-section">
            <h4>Recommendation</h4>
            <p>{finding.recommendation}</p>
          </div>

          <div className="detail-section">
            <h4>Lifecycle timestamps</h4>
            <div className="detail-timestamp-grid">
              <div className="detail-field">
                <span>First detected</span>
                <strong>{formatDate(finding.firstDetectedAt)}</strong>
              </div>
              <div className="detail-field">
                <span>Last observed</span>
                <strong>{formatDate(finding.lastObservedAt)}</strong>
              </div>
              <div className="detail-field">
                <span>Resolved</span>
                <strong>{formatDate(finding.resolvedAt)}</strong>
              </div>
            </div>
          </div>

          <div className="detail-section">
            <h4>Lifecycle events</h4>
            {findingEvents.length === 0 ? (
              <p className="detail-empty">No lifecycle events recorded for this finding.</p>
            ) : (
              <div className="detail-events-list">
                {findingEvents.map((event) => (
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
  )
}
