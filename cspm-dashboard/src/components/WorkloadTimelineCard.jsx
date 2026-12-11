import { formatDate } from '../services/cspmApi'

export default function WorkloadTimelineCard({
  workloadPriorities,
  selectedWorkloadId,
  onSelectWorkload,
  workloadTimeline,
  timelineLoading,
  title = 'Security Score Trend (Workload Timeline)',
  subtitle = 'Observed workload security score across scan snapshots',
}) {
  const selectedTimelinePoints = workloadTimeline.points ?? []
  const timelineWidth = 520
  const timelineHeight = 190
  const timelinePadding = { top: 18, right: 16, bottom: 34, left: 30 }
  const timelineChartWidth = timelineWidth - timelinePadding.left - timelinePadding.right
  const timelineChartHeight = timelineHeight - timelinePadding.top - timelinePadding.bottom

  const timelinePoints = selectedTimelinePoints.map((point, index) => {
    const x =
      selectedTimelinePoints.length === 1
        ? timelinePadding.left + timelineChartWidth / 2
        : timelinePadding.left + (index / (selectedTimelinePoints.length - 1)) * timelineChartWidth
    const y =
      timelinePadding.top +
      ((100 - Math.max(0, Math.min(100, point.riskScore))) / 100) * timelineChartHeight
    return { ...point, x, y }
  })
  const timelineLine = timelinePoints.map((point) => `${point.x},${point.y}`).join(' ')
  const selectedPriority = workloadPriorities.find((priority) => priority.id === selectedWorkloadId)

  return (
    <section className="panel timeline-panel">
      <div className="panel-header timeline-header">
        <div>
          <h3>{title}</h3>
          <p className="panel-subtitle">{subtitle}</p>
        </div>
        <label className="timeline-selector">
          <span className="sr-only">Select workload</span>
          <select
            value={selectedWorkloadId}
            onChange={(event) => onSelectWorkload(event.target.value)}
            disabled={workloadPriorities.length === 0}
          >
            {workloadPriorities.length === 0 ? (
              <option value="">No workloads</option>
            ) : (
              workloadPriorities.map((priority) => (
                <option value={priority.id} key={priority.id}>
                  {priority.workloadKey} · {priority.namespace}
                </option>
              ))
            )}
          </select>
        </label>
      </div>

      {timelineLoading ? (
        <div className="empty-state">Loading timeline…</div>
      ) : selectedTimelinePoints.length === 0 ? (
        <div className="empty-state">
          No security snapshots are available for this workload yet.
        </div>
      ) : (
        <>
          <div className="timeline-summary">
            <span>{selectedPriority?.workloadKey ?? workloadTimeline.workloadKey}</span>
            <strong>{selectedTimelinePoints[selectedTimelinePoints.length - 1].riskScore}</strong>
            <small>
              Latest score ·{' '}
              {selectedTimelinePoints[selectedTimelinePoints.length - 1].openFindingCount} open
              findings
            </small>
          </div>
          <div className="timeline-chart-wrap">
            <svg
              className="timeline-chart"
              viewBox={`0 0 ${timelineWidth} ${timelineHeight}`}
              role="img"
              aria-label="Workload risk score timeline"
            >
              {[0, 50, 100].map((value) => {
                const y = timelinePadding.top + ((100 - value) / 100) * timelineChartHeight
                return (
                  <g key={value}>
                    <line
                      x1={timelinePadding.left}
                      x2={timelineWidth - timelinePadding.right}
                      y1={y}
                      y2={y}
                      className="timeline-gridline"
                    />
                    <text x="0" y={y + 4} className="timeline-axis-label">
                      {value}
                    </text>
                  </g>
                )
              })}
              {timelinePoints.length > 1 && (
                <polyline points={timelineLine} className="timeline-line" />
              )}
              {timelinePoints.map((point) => (
                <circle
                  key={`${point.observedAt}-${point.x}`}
                  cx={point.x}
                  cy={point.y}
                  r="4"
                  className={`timeline-point ${
                    point.riskScore < 70 ? 'timeline-point-risk' : 'timeline-point-healthy'
                  }`}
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
  )
}
