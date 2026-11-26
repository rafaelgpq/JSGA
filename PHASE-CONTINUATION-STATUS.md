# JSGA Phase Continuation Status

This living guide is the current snapshot. Historical reports keep the status and measurements of their own reviews.

## Current snapshot

- **Latest accepted checkpoint:** P5-B2/P5-B2A at `a0ff215d71bf63d173f801b59de47f5798781354`.
- **Accepted and closed:** Foundation / Phase 0B, Phase 2 (run-scoped randomness), Phase 3 (shared typed contracts), Phase 4 (permutation subsystem), Phase 5 N-Queens packets P5-A and P5-A1, and Phase 5 VRP packets P5-B1 and P5-B2/P5-B2A.
- **Current packet:** P5-C, documentation and verified examples. Status: **READY FOR FINAL PHASE 5 REVIEW**. This status does not approve Phase 5. Phase 6 has not started.
- **Phase 5 review record:** [docs/phase-reports/phase-5-reuse-review.md](docs/phase-reports/phase-5-reuse-review.md).
- **Permutation guide:** [docs/PERMUTATION_GUIDE.md](docs/PERMUTATION_GUIDE.md).

## Measured results (P5-C final verify)

Command: `bash ./mvnw clean verify`, Oracle JDK 25.0.1, Maven wrapper 3.9.6, compiler `release 17`.

- Tests: 74 suites, 554 tests, 0 failures, 0 errors, 0 skipped.
- LINE: 3,647 covered / 66 missed = 98.22% (gate 95%).
- BRANCH: 2,276 covered / 219 missed = 91.22% (gate 85%).
- Golden fixture `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt` SHA-256: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`.

## Scope

- **Binary engine:** packed-binary GAucsd-derived engine, DPE, schema analysis, and checkpoint replay (limited, see `docs/GAUCSD_COMPATIBILITY.md`).
- **Typed permutation family:** immutable `Permutation`, PMX, OX, swap mutation, typed TSP, typed N-Queens, and typed VRP adapters. Legacy list-based TSP, N-Queens, and VRP remain available.
- **Domain stopping:** TSP runs the configured generation budget. N-Queens stops when fitness is exactly `0.0`. VRP has no solved shortcut, so a zero-score singleton still runs the full budget.
- **Generic runner limits:** tournament selection, one elite, and a generation limit. No configurable elitism, fitness scaling, evaluation-budget termination, or generic checkpoints.

## Remaining steps

| Step | Status | Outcome / next goal |
| --- | --- | --- |
| Foundation / Phase 0B, R1–R9 | Accepted, closed | Stable baseline and trustworthy evidence |
| Phase 2 — Run-scoped randomness | Accepted, closed | Isolated reproducible runs and replay |
| Phase 3 — Shared typed contracts | Accepted, closed | Objectives and typed variation contracts |
| Phase 4 — Permutation subsystem | Accepted, closed | Immutable permutations, PMX/OX/swap, typed TSP |
| Phase 5 / P5-A, P5-A1 | Accepted, closed | Typed N-Queens |
| Phase 5 / P5-B1 | Accepted, closed | Overflow-safe VRP capacity arithmetic |
| Phase 5 / P5-B2, P5-B2A | Accepted, closed | Typed VRP reuse |
| Phase 5 / P5-C | Ready for final review | Documentation, verified examples, completion evidence |
| Phase 6 — Shared semantics | Next after Phase 5 acceptance | Objectives, selection weights/scaling, counts, statistics, stopping |
| Phase 7 — Evolution policies | Remaining | Precise replacement policies and justified alternatives |
| Phase 8 — Additional representations | Remaining | Individually justified representation families |
| Phase 9 — Diversity and islands | Remaining | Accurate definitions, deterministic migration, persistence |
| Phase 10 — Release readiness | Remaining | Runtime/JAR consumer checks, examples, attribution, docs, benchmarks |
| Phase 11 — Final optimization | Remaining | Profile measured bottlenecks and refactor with behavior preserved |

No completion percentage is inferred from packet counts.

## Verification commands

```bash
bash ./mvnw clean verify
git status --short
git log --oneline -5
```

The reuse and TSP examples in the permutation guide compile against `target/jsga-1.0-SNAPSHOT.jar` with `javac --release 17`. Runtime certification on a Java 17 JVM is not claimed.
