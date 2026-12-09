# 07 — Separate REST service, UI and cloud projects

Status: planned, not implemented. P3 portfolio; no dependency on native measurement. Keep separate repositories from core JSGA where practical. ERMS remains the separately agreed flagship project after initial stable JSGA release.

A. Spring Boot server consuming the accepted `jsga.jar`: design `POST /api/v1/runs` with asynchronous 202 and Location, validation for objective/representation/operator compatibility, bounded workload, cancellation, status/result/error model, deterministic seeds, persistence decision and resource limits. Example TSP request only after actual schema review. Unit/integration and contract tests against published or authorized private artifact; no external API token required for local MVP. Stop for independent review before deploying.

B. React TypeScript UI: after a stable API contract (mock contract can support initial design), provide inputs, progress, score/evaluation plots, error handling and reproducible run configuration. Accessibility, typed API client, component tests, responsive layout. No mandatory tokens. Do not turn JSGA core into frontend code.

C. Cloud deployment: depends on independently tested service, not necessarily UI. Define container, health checks, CI/CD, security/auth, quotas, secrets management, observability, cost controls and reproducible infrastructure. Private deployment only until rights permit distribution. No cloud spend or account changes without approval. Separate acceptance and repository boundaries for each project.
