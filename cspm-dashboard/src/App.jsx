import { useCallback, useEffect, useRef, useState } from 'react'
import FindingDetailDrawer from './components/FindingDetailDrawer'
import Sidebar from './components/Sidebar'
import Topbar from './components/Topbar'
import FindingsRulesPage from './pages/FindingsRulesPage'
import HistoryReportsPage from './pages/HistoryReportsPage'
import OverviewPage from './pages/OverviewPage'
import YamlPreviewPage from './pages/YamlPreviewPage'
import {
  emptySummary,
  fetchDashboardSnapshot,
  fetchWorkloadTimelineApi,
  previewYamlSecurity,
  triggerSecurityScan,
} from './services/cspmApi'

const NAV_ITEMS = [
  {
    id: 'overview',
    hash: 'overview',
    label: 'Overview Dashboard',
    eyebrow: 'Overview Dashboard',
    title: 'Local Kubernetes Security Posture',
    subtitle: 'Cluster security score, severity breakdown, trends, and remediation priorities.',
  },
  {
    id: 'findings',
    hash: 'findings',
    label: 'Security Findings & Rules',
    eyebrow: 'Security Findings & Rules',
    title: 'Findings & Enforced Security Rules',
    subtitle: 'Active and resolved cluster findings, lifecycle status, evidence, and rule catalog.',
  },
  {
    id: 'yaml-preview',
    hash: 'yaml-preview',
    label: 'YAML Security Preview',
    eyebrow: 'Pre-Deployment Analysis',
    title: 'YAML Security Preview',
    subtitle: 'Validate and scan Kubernetes YAML manifests before deploying to the cluster.',
  },
  {
    id: 'history-reports',
    hash: 'history-reports',
    label: 'Scan History & Reports',
    eyebrow: 'History, Regressions & Exports',
    title: 'Scan History & Reports',
    subtitle: 'Historical scan runs, regression tracking, finding lifecycle audit trail, and exports.',
  },
]

const PAGE_BY_HASH = Object.fromEntries(NAV_ITEMS.map((item) => [item.hash, item.id]))

const resolvePageFromHash = () => {
  if (typeof window === 'undefined') return 'overview'
  const rawHash = window.location.hash.replace(/^#\/?/, '').trim()
  return PAGE_BY_HASH[rawHash] ?? 'overview'
}

function App() {
  const [activePage, setActivePage] = useState(resolvePageFromHash)
  const [mobileNavOpen, setMobileNavOpen] = useState(false)

  const [summary, setSummary] = useState(emptySummary)
  const [findings, setFindings] = useState([])
  const [history, setHistory] = useState([])
  const [auditEvents, setAuditEvents] = useState([])
  const [regressions, setRegressions] = useState([])
  const [workloadPriorities, setWorkloadPriorities] = useState([])
  const [selectedWorkloadId, setSelectedWorkloadId] = useState('')
  const [workloadTimeline, setWorkloadTimeline] = useState({
    namespace: '',
    workloadKey: '',
    points: [],
  })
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
  const [lastUpdated, setLastUpdated] = useState('')
  const [selectedFinding, setSelectedFinding] = useState(null)

  const selectedWorkloadIdRef = useRef(selectedWorkloadId)
  useEffect(() => {
    selectedWorkloadIdRef.current = selectedWorkloadId
  }, [selectedWorkloadId])

  useEffect(() => {
    const handleHashChange = () => {
      setActivePage(resolvePageFromHash())
    }
    window.addEventListener('hashchange', handleHashChange)
    return () => window.removeEventListener('hashchange', handleHashChange)
  }, [])

  const navigateTo = useCallback((pageId) => {
    const target = NAV_ITEMS.find((item) => item.id === pageId) ?? NAV_ITEMS[0]
    setActivePage(target.id)
    const expectedHash = `#/${target.hash}`
    if (window.location.hash !== expectedHash) {
      window.location.hash = expectedHash
    }
  }, [])

  const fetchWorkloadTimeline = useCallback(async (priority) => {
    if (!priority) {
      setWorkloadTimeline({ namespace: '', workloadKey: '', points: [] })
      return
    }

    setTimelineLoading(true)
    try {
      const timeline = await fetchWorkloadTimelineApi(priority)
      setWorkloadTimeline(timeline)
    } catch (err) {
      setError(err.message || 'Could not load workload timeline.')
      setWorkloadTimeline({
        namespace: priority.namespace,
        workloadKey: priority.workloadKey,
        points: [],
      })
    } finally {
      setTimelineLoading(false)
    }
  }, [])

  const applySnapshot = useCallback(
    async (snapshot, isCancelled = () => false) => {
      if (isCancelled()) return

      setSummary(snapshot.summary)
      setFindings(snapshot.findings)
      setHistory(snapshot.history)
      setAuditEvents(snapshot.auditEvents)
      setClusterStatus(snapshot.clusterStatus)
      setClusterMessage(snapshot.clusterMessage)
      setRegressions(snapshot.regressions)
      setWorkloadPriorities(snapshot.workloadPriorities)
      setRemediationPlan(snapshot.remediationPlan)

      const selectedPriority =
        snapshot.workloadPriorities.find(
          (priority) => priority.id === selectedWorkloadIdRef.current,
        ) ??
        snapshot.workloadPriorities.find((priority) => priority.workloadKey === 'unsafe-demo') ??
        snapshot.workloadPriorities[0]
      setSelectedWorkloadId(selectedPriority?.id ?? '')
      if (selectedPriority) {
        try {
          const timeline = await fetchWorkloadTimelineApi(selectedPriority)
          if (!isCancelled()) {
            setWorkloadTimeline(timeline)
          }
        } catch (err) {
          if (!isCancelled()) {
            setError(err.message || 'Could not load workload timeline.')
            setWorkloadTimeline({
              namespace: selectedPriority.namespace,
              workloadKey: selectedPriority.workloadKey,
              points: [],
            })
          }
        }
      } else {
        setWorkloadTimeline({ namespace: '', workloadKey: '', points: [] })
      }
      if (!isCancelled()) {
        setLastUpdated(new Date().toLocaleString())
      }
    },
    [],
  )

  const loadDashboardData = useCallback(
    async (isRefresh = false) => {
      if (isRefresh) {
        setRefreshing(true)
      } else {
        setLoading(true)
      }
      setError('')

      try {
        const snapshot = await fetchDashboardSnapshot()
        await applySnapshot(snapshot)
      } catch (err) {
        setError(err.message || 'Could not reach the CSPM API.')
      } finally {
        if (isRefresh) {
          setRefreshing(false)
        } else {
          setLoading(false)
        }
      }
    },
    [applySnapshot],
  )

  useEffect(() => {
    let cancelled = false

    const initializeDashboard = async () => {
      try {
        const snapshot = await fetchDashboardSnapshot()
        await applySnapshot(snapshot, () => cancelled)
      } catch (err) {
        if (!cancelled) {
          setError(err.message || 'Could not reach the CSPM API.')
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    initializeDashboard()

    const refreshInterval = setInterval(() => {
      loadDashboardData(true)
    }, 30000)

    return () => {
      cancelled = true
      clearInterval(refreshInterval)
    }
  }, [applySnapshot, loadDashboardData])

  const handleSelectWorkload = useCallback(
    (workloadId) => {
      setSelectedWorkloadId(workloadId)
      const selectedPriority = workloadPriorities.find((priority) => priority.id === workloadId)
      fetchWorkloadTimeline(selectedPriority)
    },
    [workloadPriorities, fetchWorkloadTimeline],
  )

  const runScan = async () => {
    setScanLoading(true)
    setError('')

    try {
      await triggerSecurityScan()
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
      const payload = await previewYamlSecurity(previewManifest)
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

  const activeNavItem = NAV_ITEMS.find((item) => item.id === activePage) ?? NAV_ITEMS[0]

  return (
    <div className="app-layout">
      <Sidebar
        navItems={NAV_ITEMS}
        activePage={activePage}
        onSelectPage={navigateTo}
        clusterStatus={clusterStatus}
        clusterMessage={clusterMessage}
        openFindingsCount={summary.openFindings}
        mobileOpen={mobileNavOpen}
        onCloseMobile={() => setMobileNavOpen(false)}
      />

      <div className="main-workspace">
        <div className="dashboard-shell">
          <Topbar
            eyebrow={activeNavItem.eyebrow}
            title={activeNavItem.title}
            subtitle={activeNavItem.subtitle}
            lastUpdated={lastUpdated}
            refreshing={refreshing}
            onRefresh={() => loadDashboardData(true)}
            clusterStatus={clusterStatus}
            clusterMessage={clusterMessage}
            mobileNavOpen={mobileNavOpen}
            onOpenMobileNav={() => setMobileNavOpen(true)}
          />

          {error && (
            <div className="banner banner-error" role="alert">
              {error}
            </div>
          )}

          <main className="page-content">
            {activePage === 'overview' && (
              <OverviewPage
                summary={summary}
                history={history}
                regressions={regressions}
                workloadPriorities={workloadPriorities}
                selectedWorkloadId={selectedWorkloadId}
                onSelectWorkload={handleSelectWorkload}
                workloadTimeline={workloadTimeline}
                timelineLoading={timelineLoading}
                remediationPlan={remediationPlan}
                clusterStatus={clusterStatus}
                clusterMessage={clusterMessage}
                loading={loading}
                scanLoading={scanLoading}
                onRunScan={runScan}
                onNavigate={navigateTo}
              />
            )}

            {activePage === 'findings' && (
              <FindingsRulesPage
                findings={findings}
                auditEvents={auditEvents}
                loading={loading}
                onSelectFinding={setSelectedFinding}
              />
            )}

            {activePage === 'yaml-preview' && (
              <YamlPreviewPage
                previewManifest={previewManifest}
                onManifestChange={(value) => {
                  setPreviewManifest(value)
                  if (previewError) setPreviewError('')
                }}
                previewResult={previewResult}
                previewLoading={previewLoading}
                previewError={previewError}
                onPreviewSecurity={previewSecurity}
                onClearPreview={clearPreview}
                onValidationError={setPreviewError}
              />
            )}

            {activePage === 'history-reports' && (
              <HistoryReportsPage
                summary={summary}
                history={history}
                regressions={regressions}
                auditEvents={auditEvents}
                loading={loading}
              />
            )}
          </main>
        </div>
      </div>

      <FindingDetailDrawer
        finding={selectedFinding}
        auditEvents={auditEvents}
        onClose={() => setSelectedFinding(null)}
      />
    </div>
  )
}

export default App
