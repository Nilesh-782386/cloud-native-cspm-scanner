import { useRef } from 'react'
import { getRuleMetadata, getSeverityClass, severityOrder } from '../services/cspmApi'

export default function YamlPreviewPage({
  previewManifest,
  onManifestChange,
  previewResult,
  previewLoading,
  previewError,
  onPreviewSecurity,
  onClearPreview,
  onValidationError,
}) {
  const fileInputRef = useRef(null)

  const handleFileUpload = (event) => {
    const file = event.target.files?.[0]
    if (!file) return

    const reader = new FileReader()
    reader.onload = () => {
      const content = typeof reader.result === 'string' ? reader.result : ''
      onManifestChange(content)
    }
    reader.onerror = () => {
      onValidationError('Unable to read the selected YAML file.')
    }
    reader.readAsText(file)
    event.target.value = ''
  }

  const previewFindings = Array.isArray(previewResult?.findings) ? previewResult.findings : []
  const totalPreviewFindings = previewResult?.totalFindings ?? previewFindings.length
  const isSafeManifest = previewResult ? totalPreviewFindings === 0 : false

  return (
    <div className="page-stack">
      <div className="yaml-preview-layout">
        <section className="panel preview-panel preview-page-editor-panel">
          <div className="panel-header preview-header">
            <div>
              <h3>Pre-Deployment YAML Security Preview</h3>
              <p>
                Validate and scan Kubernetes YAML manifests before applying them to the cluster.
                This does not modify or scan live cluster resources.
              </p>
            </div>
            <span className="preview-only-label">Preview only</span>
          </div>

          <div className="preview-spec-note">
            Supported Kubernetes kinds: <strong>Pod</strong>, <strong>Deployment</strong>,{' '}
            <strong>ClusterRoleBinding</strong> · Maximum manifest size: <strong>128 KB</strong>
          </div>

          <div className="preview-editor-toolbar">
            <label className="preview-editor-label" htmlFor="preview-manifest">
              Kubernetes YAML
            </label>
            <div>
              <input
                ref={fileInputRef}
                type="file"
                accept=".yaml,.yml,text/yaml,application/x-yaml"
                className="sr-only"
                onChange={handleFileUpload}
              />
              <button
                type="button"
                className="refresh-button"
                onClick={() => fileInputRef.current?.click()}
              >
                Upload YAML File
              </button>
            </div>
          </div>

          <textarea
            id="preview-manifest"
            className="preview-editor preview-editor-tall"
            value={previewManifest}
            onChange={(event) => onManifestChange(event.target.value)}
            placeholder={'apiVersion: apps/v1\nkind: Deployment\nmetadata:\n  name: example'}
            spellCheck="false"
          />

          <div className="preview-actions">
            <button
              type="button"
              className="preview-button"
              onClick={onPreviewSecurity}
              disabled={previewLoading}
            >
              {previewLoading ? 'Analyzing...' : 'Preview Security'}
            </button>
            <button
              type="button"
              className="preview-clear-button"
              onClick={onClearPreview}
              disabled={previewLoading && !previewManifest}
            >
              Clear
            </button>
          </div>

          {previewError && (
            <p className="preview-error" role="alert">
              {previewError}
            </p>
          )}
        </section>

        <section className="panel preview-results-panel" aria-live="polite">
          <div className="panel-header">
            <div>
              <h3>Pre-Deployment Assessment</h3>
              <p className="panel-subtitle">
                Static security rule evaluation for the submitted YAML manifest
              </p>
            </div>
          </div>

          {!previewResult ? (
            <div className="empty-state preview-placeholder-state">
              Paste or upload Kubernetes YAML and click <strong>Preview Security</strong> to inspect
              planned posture score, severity breakdown, and remediation steps.
            </div>
          ) : (
            <div className="preview-result preview-result-standalone">
              <div
                className={`preview-verdict-banner ${isSafeManifest ? 'is-safe' : 'is-unsafe'}`}
              >
                <div>
                  <span className="preview-verdict-pill">
                    {isSafeManifest ? 'SAFE' : 'UNSAFE'}
                  </span>
                  <p>
                    {isSafeManifest
                      ? 'No security issues detected. Preview only — no Kubernetes resources were created or changed.'
                      : `${totalPreviewFindings} security issue(s) detected. Preview only — no Kubernetes resources were created or changed.`}
                  </p>
                </div>
                <strong className="preview-planned-score">
                  {previewResult.plannedSecurityScore ?? 0}
                  <small>/100</small>
                </strong>
              </div>

              <div className="preview-metrics">
                <div>
                  <span>Total findings</span>
                  <strong>{totalPreviewFindings}</strong>
                </div>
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
                {previewFindings.length === 0 ? (
                  <div className="preview-empty">No security findings detected.</div>
                ) : (
                  previewFindings.map((finding, index) => {
                    const ruleMeta = getRuleMetadata(finding.ruleId)
                    return (
                      <article
                        className="preview-finding"
                        key={`${finding.ruleId}-${finding.resourceName}-${index}`}
                      >
                        <div className="preview-finding-topline">
                          <div>
                            <strong>{finding.ruleId}</strong>
                            <span className="preview-rule-name"> · {ruleMeta.name}</span>
                          </div>
                          <span className={getSeverityClass(finding.severity)}>
                            {finding.severity}
                          </span>
                        </div>
                        <div className="preview-resource">
                          Resource: {finding.resourceName}
                          {finding.workloadKey ? ` · Workload: ${finding.workloadKey}` : ''}
                          {finding.namespace ? ` · Namespace: ${finding.namespace}` : ''}
                        </div>
                        <p>
                          <b>Issue / Evidence:</b> {finding.evidence}
                        </p>
                        <p>
                          <b>Recommendation:</b> {finding.recommendation}
                        </p>
                      </article>
                    )
                  })
                )}
              </div>
            </div>
          )}
        </section>
      </div>
    </div>
  )
}
