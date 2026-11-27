# JSGA Phase Continuation Status

This living guide is the current snapshot. Historical reports keep the status and measurements of their own reviews.

## Current snapshot

- **Last accepted checkpoint:** Phase 5 closed at `0f0ca0d0a0da59c93cf2026f6e837421b8e3e588`.
- **Accepted and closed:** Foundation / Phase 0B, Phases 2–5.
- **Last accepted packet:** P6-D1, evaluation-accounting characterization, accepted at `1aa2a189be346205427ad8d34d58ba202a4f9bd9`.
- **Current packet:** P6-E1, statistics semantics and observation/snapshot boundary design: eight contract tests and [docs/STATISTICS_SEMANTICS.md](docs/STATISTICS_SEMANTICS.md), with no production change. Status: **READY FOR REVIEW**. Phase 6 remains open.
- **Phase 5 review record:** [docs/phase-reports/phase-5-reuse-review.md](docs/phase-reports/phase-5-reuse-review.md) (historical; not modified).
- **Permutation guide:** [docs/PERMUTATION_GUIDE.md](docs/PERMUTATION_GUIDE.md).

## Measured results (P6-E1 verify)

Command: `bash ./mvnw clean verify`, Maven wrapper 3.9.6, runtime Oracle Java 25.0.1, compiler `release 17`. Exit code 0.

- Tests: 82 suites / 627 tests (619 baseline + 8 `StatisticsSemanticsContractTest`), 0 failures, 0 errors, 0 skipped.
- Focused group before the full run: 196 tests, 0 failures, 0 errors, 0 skipped.
- LINE: 3,801 covered / 65 missed = 98.32% (gate 95%; global JaCoCo XML report counter).
- BRANCH: 2,353 covered / 218 missed = 91.52% (gate 85%).
- Change from D1: +1 line and +1 branch, both in `MeasureEngine.update(Population, long)` null-population guard (line 54 both branches, line 55 throw), covered by `StatisticsSemanticsContractTest#rejectedObservationsLeaveAllPublishedMetricsAndTheRollingHistoryUnchanged`. MeasureEngine is 94/1 lines and 51/5 branches; this is not 100% class coverage.
- `LinearRankParentSelection` (P6-C3 baseline): 38/38 lines and 20/20 branches covered; its anonymous sampler: 11/11 lines and 6/6 branches covered.
- `StochasticUniversalParentSelection`: 12/12 lines and 4/4 branches covered; its anonymous sampler: 13/13 lines and 8/8 branches covered.
- `RouletteParentSelection`: 12/12 lines and 4/4 branches covered; its anonymous sampler: 14/14 lines and 6/6 branches covered.
- `TournamentParentSelection`: 23/23 lines and 12/12 branches covered; its anonymous sampler: 12/12 lines and 6/6 branches covered.
- Golden fixture `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt` SHA-256: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`.

## Scope

- **Binary engine:** packed-binary GAucsd-derived engine, DPE, schema analysis, and checkpoint replay (limited, see `docs/GAUCSD_COMPATIBILITY.md`).
- **Typed permutation family:** immutable `Permutation`, PMX, OX, swap mutation, typed TSP, typed N-Queens, and typed VRP adapters. Legacy list-based TSP, N-Queens, and VRP remain available.
- **Domain stopping:** TSP runs the configured generation budget. N-Queens stops when fitness is exactly `0.0`. VRP has no solved shortcut, so a zero-score singleton still runs the full budget.
- **Accounting and statistics contracts:** [docs/EVALUATION_ACCOUNTING.md](docs/EVALUATION_ACCOUNTING.md) and [docs/STATISTICS_SEMANTICS.md](docs/STATISTICS_SEMANTICS.md) characterize existing behavior. E1 adds no runtime snapshot, observer, maximization support to MeasureEngine, or stopping policy.
- **Generic runner scope:** caller-supplied `ParentSelection` through the five-argument `solve`; the default with-replacement tournament remains. Optional `RouletteParentSelection` (with-replacement, shared direction-aware weights) `StochasticUniversalParentSelection` (one phase per correlated round, shared weights), and `LinearRankParentSelection` (with-replacement linear ranks N..1, equal-score groups receive their mean rank, original-index sampling) are available. One elite and a generation limit. Configurable elitism, evaluation-budget termination, and generic checkpoints are pending.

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
| Phase 5 / P5-C | Accepted, closed | Documentation, verified examples, completion evidence |
| Phase 6 / P6-A | Accepted, closed | Shared direction-aware fitness weights; legacy minimization bits preserved |
| Phase 6 / P6-B1 | Accepted, closed | Prepared parent-sampling contracts and standalone with-replacement tournament (`3ae5e039…` with B1A) |
| Phase 6 / P6-B2/B2A | Accepted, closed | Five-argument `GeneticAlgorithm.solve` with `ParentSelection`; default tournament preserved; retained lifetime/RNG-ownership assertions (`cc931fd…`) |
| Phase 6 / P6-C1 | Accepted, closed | Optional `RouletteParentSelection` with shared `FitnessWeights`, ordered subtraction, one double per pick, independent budgets, and runner replay coverage (`7f1be4a…`) |
| Phase 6 / P6-C2 | Accepted, closed | Optional `StochasticUniversalParentSelection` with shared weights, one lazy phase per M-pick round, FMA threshold, and runner replay coverage (`3e7c99b…`) |
| Phase 6 / P6-C3 | Accepted, closed | Optional `LinearRankParentSelection` with N..1 ordinal weights, equal-score mean ranks, original-index wheel, and fixed runner traces (`66fd555…`) |
| Phase 6 / P6-D1 | Accepted, closed | Evaluation-accounting contracts and audit, no production change (`1aa2a18…`) |
| Phase 6 / P6-E1 | Ready for review | Eight statistics contract tests and observation/snapshot boundary design; no production change |
| Phase 6 / P6-E2 | Next after E1 review; not started | Immutable objective-score snapshot implementation with numeric/ownership tests; exact API and scope after review |
| Phase 6 — Remaining shared semantics | Open | Evaluation counts, statistics, stopping, and the final Phase 6 gate |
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
