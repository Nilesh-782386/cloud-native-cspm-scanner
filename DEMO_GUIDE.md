# CSPM Live Demo Guide

This guide is for a live walkthrough of the Cloud-Native Security Posture Management (CSPM) project in a local `kind` lab. It is designed to show the full cycle: safe baseline, unsafe workload detection, evidence review, remediation, re-scan, export, and audit trail.

## 1) Pre-demo checklist

Before starting the live demo, verify all of the following:

- Docker Desktop is running
- `kind` cluster is up and the node is `Ready`
- Backend is reachable on `http://localhost:8080`
- Frontend is reachable on `http://localhost:5173`

Check cluster readiness:

```bash
kubectl get nodes
kubectl get pods -A
```

Check the app endpoints:

```bash
curl http://localhost:8080/api/dashboard/summary
curl http://localhost:5173
```

## 2) Start backend and frontend

### Backend

From the project root:

```powershell
cd C:\CSPMCC\cspm-scanner
powershell -ExecutionPolicy Bypass -Command ".\mvnw spring-boot:run"
```

Expected result:

- Spring Boot app starts on port `8080`
- Fabric8 client connects to the local Kubernetes API

### Frontend

From the dashboard folder:

```powershell
cd C:\CSPMCC\cspm-dashboard
npm install
npm run dev -- --host 0.0.0.0
```

Expected result:

- Vite dev server starts on port `5173`
- Dashboard loads at `http://localhost:5173`

## 3) Safe baseline demonstration

Start with the cluster in a clean secure state.

### Baseline expectations

- Dashboard score: `100`
- No open findings
- Resolved history and audit data are visible if prior scans exist

If no prior data exists, the dashboard should still show a clean posture and no active findings.

Check the base API:

```bash
curl http://localhost:8080/api/dashboard/summary
curl http://localhost:8080/api/findings/
curl http://localhost:8080/api/scans/history
curl http://localhost:8080/api/audit/events
```

Expected UI:

- score ring near `100`
- zero active findings in the Findings table
- recent scan history shows completed passes
- audit panel shows a healthy baseline or empty activity

## 4) Unsafe demonstration

Apply the intentionally unsafe workload:

```bash
kubectl apply -f C:\CSPMCC\cspm-scanner\k8s\unsafe-demo.yaml
```

Wait for the rollout to complete:

```bash
kubectl rollout status deployment/unsafe-demo -n default
kubectl get pods -n default
```

Then trigger a scan.

### Trigger scan options

Option A — HTTP API:

```bash
curl -X POST http://localhost:8080/api/scans/run
```

Option B — UI:

- Open the dashboard
- Click `Run Scan Now`

### Expected findings

The current lab intentionally creates the following pattern:

- `1 critical`
- `3 high`
- `1 medium`

This matches the model in the scanner:

- `K8S-RBAC-001` → CRITICAL
- `K8S-PSC-001`, `K8S-PSC-002`, `K8S-PSC-003`, `K8S-PSC-004` → HIGH
- `K8S-RES-001` → MEDIUM

### Expected score

The score should fall to roughly `22` in the current secure lab state because the scoring formula is:

```text
100 - (criticalOpen * 25) - (highOpen * 15) - (mediumOpen * 8) - (lowOpen * 3)
```

For this unsafe state:

```text
100 - (1 * 25) - (3 * 15) - (1 * 8) = 100 - 25 - 45 - 8 = 22
```

This is the expected result for the current project demo configuration.

### Workload priority score is a separate metric

The workload priority list uses `priorityScore` to rank remediation urgency. It sums the severity weights for that workload's OPEN findings, then adds a correlation bonus of 5 for each additional distinct rule, capped at 15. This is not the remaining Security Score and the bonus does not affect the dashboard score or workload posture timeline.

For `unsafe-demo`, three HIGH findings and one MEDIUM finding produce:

```text
priorityScore = (3 * 15) + (1 * 8) + 15 = 68
workload posture score = 100 - (3 * 15) - (1 * 8) = 47
```

In the full demo state, the additional OPEN CRITICAL cluster-admin finding reduces the global dashboard Security Score to 22.

## 5) Evidence demonstration

Use the dashboard to show the actual issue details.

### Show the following in the UI

- Findings table with rule IDs and severities
- Evidence column showing the exact risky condition
- Recommendation column showing the remediation guidance
- Scan History panel showing the latest run
- Recent Finding Activity panel showing lifecycle events

Example evidence to highlight:

- `K8S-RBAC-001`: ServiceAccount is bound to `cluster-admin`
- `K8S-PSC-002`: `allowPrivilegeEscalation: true`
- `K8S-PSC-003`: root user (`runAsUser: 0`)
- `K8S-PSC-004`: `hostNetwork: true`
- `K8S-RES-001`: missing CPU or memory limits

Optional API check:

```bash
curl http://localhost:8080/api/findings/
```

## 6) Remediation demonstration

Remove the dangerous cluster-admin binding first:

```bash
kubectl delete clusterrolebinding unsafe-demo-cluster-admin
```

Then apply the secure manifest:

```bash
kubectl apply -f C:\CSPMCC\cspm-scanner\k8s\secure-demo.yaml
kubectl apply -f C:\CSPMCC\cspm-scanner\k8s\lab-web.yaml
```

Wait for rollout and re-run the scan:

```bash
kubectl rollout status deployment/unsafe-demo -n default
kubectl rollout status deployment/lab-web -n default
curl -X POST http://localhost:8080/api/scans/run
```

Expected result:

- Score returns to `100`
- findings resolve
- audit entries show `RESOLVED` transitions
- scan history marks the new successful run

## 7) Reopen demonstration

Reapply the unsafe workload to demonstrate lifecycle tracking:

```bash
kubectl apply -f C:\CSPMCC\cspm-scanner\k8s\unsafe-demo.yaml
curl -X POST http://localhost:8080/api/scans/run
```

Then show the audit timeline. Expected event flow:

- `OPENED` on first detection
- `RESOLVED` after remediation
- `REOPENED` when the unsafe workload returns

This demonstrates that findings are tracked by stable workload fingerprints rather than by a transient UI state.

## 8) CSV and PDF export demonstration

From the dashboard, click:

- `Export CSV`
- `Export PDF`

Expected result:

- Browser downloads `cspm-findings-report.csv`
- Browser downloads `cspm-security-report.pdf`

Direct API examples:

```bash
curl -L http://localhost:8080/api/reports/findings.csv -o findings.csv
curl -L http://localhost:8080/api/reports/findings.pdf -o findings.pdf
```

## 9) Screenshot checklist for project report / PPT

Capture the following views for a clear and professional demo deck:

- Dashboard home view with the score ring
- Findings table with active findings
- Recent Scan History panel
- Recent Finding Activity panel with audit events
- Unsafe workload evidence and recommendation section
- Secure posture after remediation
- CSV export and PDF export download actions
- Terminal output showing `kubectl` status and scan results

## 10) 60-second viva explanation

This project is a local Kubernetes CSPM lab built with a React dashboard and a Spring Boot scanner. The backend connects to the cluster using the Fabric8 Kubernetes client and inspects common posture risks such as privileged containers, host networking, root execution, cluster-admin bindings, and missing resource limits. Findings are stored in H2, scan runs are tracked in history, and audit events capture the lifecycle transitions of each issue. The demo shows a clean secure baseline, a deliberately unsafe workload, evidence-driven risk detection, remediation, and a return to a safe state with full reporting.

## 11) Likely viva questions and short answers

### Q1: What does the project scan?
A: It scans Kubernetes workloads and RBAC posture, including container security, host networking, root execution, resource limits, and cluster-admin service account bindings.

### Q2: Why does the score drop after the unsafe YAML is applied?
A: Because the scanner detects multiple critical and high-risk configuration issues, and the risk formula subtracts weighted penalties for each open risk.

### Q3: What is the lifecycle model?
A: `OPENED -> RESOLVED -> REOPENED` with stable workload fingerprints so the same issue can be identified across scans.

### Q4: What was the expected score with the unsafe demo?
A: Roughly `22`, based on `1 critical + 3 high + 1 medium` findings in the current lab.

### Q5: What makes the demo safe?
A: It is run only in a local `kind` cluster using the provided demo YAML files, and the unsafe configuration is intentionally isolated to the local lab environment.

## 12) Final demo flow summary

1. Verify Docker Desktop and `kind`
2. Start backend and frontend
3. Confirm secure baseline (`score 100`, no findings)
4. Apply unsafe YAML and run a scan
5. Show risk score drop and evidence
6. Remove unsafe binding and apply secure YAML
7. Rescan and confirm score returns to `100`
8. Reapply unsafe YAML and show `REOPENED` events
9. Export CSV and PDF
10. Capture screenshots for the project report or presentation

> Important: The unsafe manifest must only be used in the local kind demo cluster. Do not apply it to shared, staging, or production Kubernetes environments.
