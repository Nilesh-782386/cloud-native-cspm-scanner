# Cloud-Native Security Posture Management (CSPM) Platform

A lightweight security posture platform for Kubernetes that combines a React dashboard, a Spring Boot scanning API, and a local kind-based demo environment. The project continuously inspects cluster workloads, captures findings and scan history, and exposes risk metrics, audit activity, and exportable reports so teams can validate posture changes in a lab before moving into a production-grade control plane.

## Overview

This project demonstrates a practical CSPM workflow in a local environment: a React dashboard calls a Spring Boot backend, which uses the Fabric8 Kubernetes client to query the cluster and evaluate common misconfigurations and RBAC risks. Findings are stored in a local H2 database alongside scan history and audit events, and the dashboard highlights score, lifecycle state, and evidence-driven remediation guidance.

## Problem statement and real use case

Kubernetes environments often drift into risky states without being noticed until a workload is compromised or a user gains excessive access. Common issues include privileged containers, host networking, root execution, missing resource limits, and service accounts bound to cluster-admin. In many teams, this visibility is missing until after deployment or during incident response.

This project addresses that gap in a local-first, low-friction way. It is designed for learning, validation, and demo scenarios on a local `kind` cluster: teams can quickly apply an intentionally unsafe workload, trigger a scan, review evidence and recommendations, and then validate that the cluster returns to a safer posture after remediation.

## Architecture

```mermaid
flowchart LR
    A[React Dashboard] --> B[Spring Boot API]
    B --> C[H2 findings/history/audit]
    D[Spring Boot Fabric8 Client] --> E[kind Kubernetes API]
    E --> F[Kubernetes workloads/RBAC]
    D --> B
```

## Implemented capabilities

- Live Kubernetes scanning of workloads and RBAC posture
- Automated 5-minute scheduled scan loop
- Risk score and summary metrics in the dashboard
- Finding lifecycle tracking across scan runs
- Audit events for OPENED, REOPENED, and RESOLVED transitions
- CSV and PDF report export for findings
- Search and filtering in the dashboard for findings and recent history

## Security rules in scope

| Rule ID | Rule | Severity |
| --- | --- | --- |
| K8S-PSC-001 | Privileged Container | HIGH |
| K8S-PSC-002 | Allow Privilege Escalation | HIGH |
| K8S-PSC-003 | Running as Root | HIGH |
| K8S-PSC-004 | Host Network | HIGH |
| K8S-RES-001 | Missing CPU/Memory Limits | MEDIUM |
| K8S-RBAC-001 | ServiceAccount bound to cluster-admin | CRITICAL |

## Finding lifecycle model

The platform tracks findings using stable workload fingerprints and preserves the lifecycle state across scans:

```text
OPENED -> RESOLVED -> REOPENED
```

A fingerprint is derived from rule, namespace, workload key, and container name so the same workload can be recognized consistently between scans. When a finding is newly seen it is marked as `OPENED`; when it disappears it is marked as `RESOLVED`; when it reappears after being resolved it becomes `REOPENED`.

## Tech stack

- Frontend: React + Vite
- Backend: Spring Boot 4.1.1, Java 21
- Kubernetes client: Fabric8 Kubernetes Client
- Local database: H2
- Local cluster: kind
- Container runtime: Docker Desktop
- Reporting: CSV and PDF generation

## Local setup and run

The project is designed for a local lab. Use Docker Desktop and a local `kind` cluster only.

### 1) Start Docker Desktop

```bash
docker version
docker ps
```

### 2) Create a local kind cluster

```bash
kind create cluster --name cspm-kind
kubectl cluster-info
kubectl get nodes
```

### 3) Apply a demo workload (unsafe example)

```bash
kubectl apply -f C:\CSPMCC\cspm-scanner\k8s\unsafe-demo.yaml
```

> Warning: Use the unsafe YAML only in the local kind demo cluster. Do not apply it to shared or production environments.

### 4) Run the backend

```powershell
cd C:\CSPMCC\cspm-scanner
powershell -ExecutionPolicy Bypass -Command ".\mvnw spring-boot:run"
```

The backend exposes the API on the default Spring Boot port and connects to Kubernetes through the Fabric8 client.

### 5) Run the frontend

```powershell
cd C:\CSPMCC\cspm-dashboard
npm install
npm run dev -- --host 0.0.0.0
```

Open the Vite local URL displayed in the terminal to access the dashboard.

### 6) Run a secure example after remediation

```bash
kubectl apply -f C:\CSPMCC\cspm-scanner\k8s\secure-demo.yaml
```

The dashboard should reflect the reduced risk posture after the secure configuration is applied.

## API endpoints

| Endpoint | Description |
| --- | --- |
| `GET /api/dashboard/summary` | Returns the current security summary and score |
| `GET /api/findings/` | Lists current findings |
| `POST /api/scans/run` | Runs the full scan lifecycle |
| `POST /api/scans/privileged-containers` | Runs the scan flow for the configured rule set |
| `GET /api/scans/history` | Returns recent scan history |
| `GET /api/audit/events` | Returns the latest audit events |
| `GET /api/reports/findings.csv` | Downloads the CSV findings report |
| `GET /api/reports/findings.pdf` | Downloads the PDF findings report |
| `GET /api/cluster/pods` | Lists pods from the connected cluster |

## Demo scenario

1. Start `kind` and apply the unsafe workload from the demo YAML.
2. Trigger a scan from the dashboard or API.
3. The scanner inspects the cluster and detects risky configuration such as privileged containers, host networking, root execution, or cluster-admin binding.
4. The dashboard drops the security score and shows the evidence and recommendation for each finding.
5. Fix the workload or apply the secure YAML manifest.
6. Run the scan again and observe the findings transition to a safer state.
7. Review the scan history, audit timeline, and export CSV/PDF reports for the final posture assessment.

A typical result is a score reduction under the unsafe configuration and a score of `100` after the secure workload is applied and the cluster is re-scanned.

## Project folder structure

```text
CSPMCC/
├── README.md
├── cspm-dashboard/
│   ├── index.html
│   ├── package.json
│   ├── vite.config.js
│   ├── public/
│   └── src/
│       ├── App.jsx
│       ├── App.css
│       ├── index.css
│       ├── main.jsx
│       └── assets/
├── cspm-scanner/
│   ├── HELP.md
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── pom.xml
│   ├── data/
│   ├── k8s/
│   │   ├── secure-demo.yaml
│   │   ├── unsafe-demo.yaml
│   │   └── lab-web.yaml
│   └── src/
│       ├── main/
│       │   ├── java/
│       │   ├── resources/
│       │   └── static/
│       └── test/
└── data/
```

## Limitations and future scope

This project is intentionally designed as a local-first security lab and demo platform. It does not yet include:

- Multi-cloud integration with AWS, Azure, or GCP providers
- Enterprise authentication and RBAC for users and teams
- Alerting, notifications, or ticketing workflows
- Advanced policy-as-code enforcement and drift detection
- Historical analytics beyond the current local scan model

Future improvements could include a cloud connector layer, richer risk scoring, alert subscriptions, and production-grade CI/CD enforcement around policy validation.

## Free local lab note

This project is a free local lab for experimentation, training, and demo use. It is intended to help teams understand Kubernetes posture issues in a controlled environment with a `kind` cluster.

## Safe-use disclaimer

The unsafe demo YAML is intentionally misconfigured and must only be used inside a local demo cluster created for learning and testing. It should never be applied to a shared cluster, a staging environment, or a production system. Use the secure YAML only after validating the risk posture and confirming the environment is isolated and disposable.

---

Built for local Kubernetes security validation, finding lifecycle tracking, and security reporting in a small, self-contained lab environment.




//

Front  Command  

cd C:\CSPMCC\cspm-dashboard
$env:Path = "C:\Program Files\nodejs;" + $env:Path
npm.cmd run dev

# Backend 

cd C:\CSPMCC\cspm-scanner
.\mvnw.cmd spring-boot:run

#Unsafe state start

cd C:\CSPMCC\cspm-scanner
kubectl apply -f .\k8s\unsafe-demo.yaml
kubectl rollout status deployment/unsafe-demo -n default --timeout=120s
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/scans/run" | Out-Null
Invoke-RestMethod -Uri "http://localhost:8080/api/dashboard/summary" | Format-List

#safe 

cd C:\CSPMCC\cspm-scanner
kubectl delete clusterrolebinding unsafe-demo-cluster-admin --ignore-not-found
kubectl apply -f .\k8s\secure-demo.yaml
kubectl rollout status deployment/unsafe-demo -n default --timeout=120s
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/scans/run" | Out-Null
Invoke-RestMethod -Uri "http://localhost:8080/api/dashboard/summary" | Format-List



#preDeployment //Payment-API

apiVersion: v1
kind: ServiceAccount
metadata:
  name: payment-api-service
  namespace: default
---
apiVersion: apps/v1
kind: Deployment
metadata:
  name: payment-api
  namespace: default
spec:
  replicas: 1
  selector:
    matchLabels:
      app: payment-api
  template:
    metadata:
      labels:
        app: payment-api
    spec:
      hostNetwork: true
      serviceAccountName: payment-api-service
      containers:
        - name: payment-api
          image: nginx:alpine
          securityContext:
            privileged: true
            allowPrivilegeEscalation: true
            runAsUser: 0
---
apiVersion: rbac.authorization.k8s.io/v1
kind: ClusterRoleBinding
metadata:
  name: payment-api-cluster-admin
subjects:
  - kind: ServiceAccount
    name: payment-api-service
    namespace: default
roleRef:
  kind: ClusterRole
  name: cluster-admin
  apiGroup: rbac.authorization.k8s.io