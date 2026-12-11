export const emptySummary = {
  securityScore: 0,
  totalFindings: 0,
  openFindings: 0,
  criticalOpen: 0,
  highOpen: 0,
  mediumOpen: 0,
  lowOpen: 0,
  resolvedFindings: 0,
}

export const severityOrder = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW']

export const REPORT_URLS = {
  csv: '/api/reports/findings.csv',
  pdf: '/api/reports/findings.pdf',
}

/**
 * Security rules implemented in the Spring Boot Kubernetes CSPM scanner services.
 */
export const SECURITY_RULES = [
  {
    ruleId: 'K8S-RBAC-001',
    name: 'ServiceAccount Bound to cluster-admin',
    severity: 'CRITICAL',
    scope: 'ClusterRoleBinding / RBAC',
    description:
      'Detects ServiceAccounts bound to the built-in cluster-admin ClusterRole, which grants unrestricted cluster-wide administrative privileges.',
    recommendation:
      'Replace cluster-admin with a namespace-scoped Role or a least-privilege ClusterRole.',
  },
  {
    ruleId: 'K8S-PSC-001',
    name: 'Privileged Container',
    severity: 'HIGH',
    scope: 'Pod / Container SecurityContext',
    description:
      'Detects containers running with securityContext.privileged set to true, disabling Linux namespace and capability isolation.',
    recommendation: 'Set securityContext.privileged to false or remove it.',
  },
  {
    ruleId: 'K8S-PSC-002',
    name: 'Allow Privilege Escalation',
    severity: 'HIGH',
    scope: 'Pod / Container SecurityContext',
    description:
      'Detects containers where securityContext.allowPrivilegeEscalation is true, allowing processes to gain more privileges than their parent process.',
    recommendation: 'Set securityContext.allowPrivilegeEscalation to false.',
  },
  {
    ruleId: 'K8S-PSC-003',
    name: 'Running as Root',
    severity: 'HIGH',
    scope: 'Pod / Container SecurityContext',
    description:
      'Detects containers with an effective securityContext.runAsUser value of 0 (root user).',
    recommendation: 'Run the container as a non-root user and set runAsNonRoot to true.',
  },
  {
    ruleId: 'K8S-PSC-004',
    name: 'Host Network Enabled',
    severity: 'HIGH',
    scope: 'Pod Spec',
    description:
      'Detects Pods running with spec.hostNetwork set to true, exposing the node network namespace directly to the workload.',
    recommendation:
      'Disable hostNetwork unless the workload has a documented network requirement.',
  },
  {
    ruleId: 'K8S-RES-001',
    name: 'Missing CPU / Memory Limits',
    severity: 'MEDIUM',
    scope: 'Container Resources',
    description:
      'Detects containers missing resources.limits.cpu or resources.limits.memory configuration.',
    recommendation:
      'Configure CPU and memory limits to reduce resource-exhaustion risk.',
  },
]

const SECURITY_RULES_BY_ID = Object.fromEntries(
  SECURITY_RULES.map((rule) => [rule.ruleId, rule]),
)

export const getRuleMetadata = (ruleId) =>
  SECURITY_RULES_BY_ID[ruleId] ?? {
    ruleId: ruleId ?? 'N/A',
    name: ruleId ?? 'Security Rule',
    severity: 'LOW',
    scope: 'Kubernetes Resource',
    description: 'Security rule detected by the Kubernetes CSPM scanner.',
    recommendation: 'Review the finding evidence and remediation guidance.',
  }

export const numberFrom = (value, fallback = 0) => {
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : fallback
}

export const mapSummary = (payload = {}) => {
  const source = payload.summary ?? payload
  const openFindings = numberFrom(
    source.openFindings ??
      source.open ??
      source.openCount ??
      source.totalOpen ??
      source.opening ??
      source.findingsOpen,
  )
  const resolvedFindings = numberFrom(
    source.resolvedFindings ?? source.resolved ?? source.resolvedCount ?? source.resolvedTotal,
  )

  return {
    securityScore: numberFrom(source.securityScore),
    totalFindings: numberFrom(source.totalFindings ?? openFindings + resolvedFindings),
    openFindings,
    criticalOpen: numberFrom(
      source.criticalOpen ?? source.critical ?? source.criticalCount ?? source.criticalTotal,
    ),
    highOpen: numberFrom(source.highOpen ?? source.high ?? source.highCount ?? source.highTotal),
    mediumOpen: numberFrom(
      source.mediumOpen ?? source.medium ?? source.mediumCount ?? source.mediumTotal,
    ),
    lowOpen: numberFrom(source.lowOpen ?? source.low ?? source.lowCount ?? source.lowTotal),
    resolvedFindings,
  }
}

export const mapFindings = (payload = []) =>
  (Array.isArray(payload) ? payload : []).map((finding) => ({
    id:
      finding.id ??
      `${finding.ruleId ?? 'rule'}-${finding.podName ?? 'pod'}-${finding.containerName ?? 'container'}`,
    fingerprint:
      finding.fingerprint ??
      `${finding.ruleId ?? 'rule'}-${finding.namespace ?? 'ns'}-${finding.podName ?? 'pod'}-${finding.containerName ?? 'container'}`,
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

export const mapHistory = (payload = []) =>
  (Array.isArray(payload) ? payload : []).map((entry) => ({
    id: entry.id ?? `${entry.startedAt ?? 'scan'}-${entry.status ?? 'status'}`,
    status: entry.status ?? 'COMPLETED',
    findingsDetected: numberFrom(entry.findingsDetected ?? entry.detected ?? entry.totalFindings),
    findingsOpened: numberFrom(entry.findingsOpened ?? entry.opened ?? 0),
    findingsResolved: numberFrom(entry.findingsResolved ?? entry.resolved ?? 0),
    startedAt: entry.startedAt ?? entry.createdAt ?? null,
    completedAt: entry.completedAt ?? null,
  }))

export const mapAuditEvents = (payload = []) =>
  (Array.isArray(payload) ? payload : []).map((event) => ({
    id:
      event.id ??
      `${event.ruleId ?? 'rule'}-${event.eventType ?? 'event'}-${event.occurredAt ?? 'time'}`,
    fingerprint: event.fingerprint ?? null,
    ruleId: event.ruleId ?? 'N/A',
    eventType: (event.eventType ?? 'UNKNOWN').toUpperCase(),
    occurredAt: event.occurredAt ?? null,
    message: event.message ?? 'No message provided.',
  }))

export const mapRegressions = (payload = []) =>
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

export const mapWorkloadPriorities = (payload = []) =>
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

export const mapRemediationPlan = (payload = {}) => ({
  currentClusterScore: numberFrom(payload.currentClusterScore),
  projectedClusterScoreAfterAllRemediations: numberFrom(
    payload.projectedClusterScoreAfterAllRemediations,
  ),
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

export const mapWorkloadTimeline = (payload = {}) => ({
  namespace: payload.namespace ?? '',
  workloadKey: payload.workloadKey ?? '',
  points: (Array.isArray(payload.points) ? payload.points : []).map((point) => ({
    observedAt: point.observedAt ?? null,
    riskScore: numberFrom(point.riskScore),
    openFindingCount: numberFrom(point.openFindingCount),
  })),
})

export const formatDate = (value) => {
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

export const getSeverityClass = (severity = 'LOW') =>
  `severity-badge ${String(severity).toUpperCase()}`

export async function fetchDashboardSnapshot() {
  const [
    summaryRes,
    findingsRes,
    historyRes,
    auditRes,
    clusterRes,
    regressionsRes,
    prioritiesRes,
    remediationPlanRes,
  ] = await Promise.all([
    fetch('/api/dashboard/summary'),
    fetch('/api/findings/'),
    fetch('/api/scans/history'),
    fetch('/api/audit/events'),
    fetch('/api/cluster/status'),
    fetch('/api/security-regressions'),
    fetch('/api/workload-risk-priorities'),
    fetch('/api/remediation-plan'),
  ])

  const clusterHandled = clusterRes.ok || clusterRes.status === 503
  if (
    !summaryRes.ok ||
    !findingsRes.ok ||
    !historyRes.ok ||
    !auditRes.ok ||
    !clusterHandled ||
    !regressionsRes.ok ||
    !prioritiesRes.ok ||
    !remediationPlanRes.ok
  ) {
    throw new Error('Unable to load CSPM data.')
  }

  const [
    summaryPayload,
    findingsPayload,
    historyPayload,
    auditPayload,
    clusterPayload,
    regressionsPayload,
    prioritiesPayload,
    remediationPlanPayload,
  ] = await Promise.all([
    summaryRes.json(),
    findingsRes.json(),
    historyRes.json(),
    auditRes.json(),
    clusterRes.json().catch(() => ({ status: 'UNAVAILABLE', message: '' })),
    regressionsRes.json(),
    prioritiesRes.json(),
    remediationPlanRes.json(),
  ])

  return {
    summary: mapSummary(summaryPayload),
    findings: mapFindings(findingsPayload),
    history: mapHistory(historyPayload),
    auditEvents: mapAuditEvents(auditPayload),
    clusterStatus: clusterPayload?.status ?? 'UNKNOWN',
    clusterMessage: clusterPayload?.message ?? '',
    regressions: mapRegressions(regressionsPayload),
    workloadPriorities: mapWorkloadPriorities(prioritiesPayload),
    remediationPlan: mapRemediationPlan(remediationPlanPayload),
  }
}

export async function fetchWorkloadTimelineApi(priority) {
  const params = new URLSearchParams({
    namespace: priority.namespace,
    workloadKey: priority.workloadKey,
    limit: '12',
  })
  const response = await fetch(`/api/workload-snapshots/timeline?${params.toString()}`)
  if (!response.ok) throw new Error('Unable to load workload timeline.')
  return mapWorkloadTimeline(await response.json())
}

export async function triggerSecurityScan() {
  const response = await fetch('/api/scans/run', {
    method: 'POST',
  })

  if (!response.ok) {
    const payload = await response.json().catch(() => ({}))
    throw new Error(payload.message || 'Scan request failed.')
  }

  return response.json()
}

export async function previewYamlSecurity(manifest) {
  const response = await fetch('/api/pre-deployment/preview', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ manifest }),
  })

  const payload = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(payload.message || 'Unable to preview this Kubernetes YAML.')
  }
  return payload
}
