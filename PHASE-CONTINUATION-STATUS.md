# JSGA Phase Continuation Status

This living guide is the current snapshot. Historical reports keep the status and measurements of their own reviews.

## Current snapshot

- **Last accepted packet:** P7-B, opt-in runner wiring, accepted at `71439247d46550913175ecadfa2bee339d7a50ed`. Phase 6 remains closed at `b55b24aa6a5a6f23687c1cb3b8c10f9a73f2836e`.
- **Accepted and closed:** Foundation / Phase 0B, Phases 2–6.
- **Historical packets:** P6-G (final Phase 6 gate, `b55b24aa6a5a6f23687c1cb3b8c10f9a73f2836e`); P7-A (`EvaluatedSolution`, `ReplacementPolicy`, `GenerationalReplacement`, `8ba90e8653e8582c4958d969e9fb475ddf0844b2`).
- **Current packet:** P7-C, deterministic one-child steady-state replacement. Status: **READY FOR REVIEW**; Phase 7 is open. `SteadyStateReplacement` plans M=1 for N>=2 and selects the first worst parent (MIN: largest score; MAX: smallest). A child replaces the victim only if strictly better; ties and opposite-sign zeros are rejected, and no RNG draws occur. Rejected cycles still spend one direct evaluation and complete the cycle. The four legacy `solve` forms still use one-elite `GenerationalReplacement`; the named `solveWithReplacement` overloads are the opt-in route. Configured clean verify: 90 suites / 736 tests (716 accepted + 12 `SteadyStateReplacementTest` + 8 `GeneticAlgorithmSteadyStateTest`), 0 failures/errors/skips, Maven wrapper 3.9.6, compiler release 17. Root JaCoCo LINE 3,987 covered / 65 missed (98.4%); BRANCH 2,454 / 219 (91.8%); gates 95% line / 85% branch pass. `SteadyStateReplacement` 25/0 lines and 10/0 branches; `GeneticAlgorithm` 107/0 lines and 49/1 branches. Golden fixture SHA-256 `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867` unchanged. Scope and rules: [docs/EVOLUTION_POLICIES.md](docs/EVOLUTION_POLICIES.md).
- **Historical P7-B measurements:** 88 suites / 716 tests; LINE 3,962 / 65 (98.39%); BRANCH 2,444 / 219 (91.78%). Named `solveWithReplacement` overloads (unobserved and observed with a required `Consumer<? super ObjectiveStatistics>`) use a shared private run. The policy is asked once per eligible cycle for a positive planned count M; admission requires `maxEvaluations - evaluations >= M` before mating; parents are prepared with 2L*M picks and exactly M children are evaluated. Survivors must be identity-supplied `EvaluatedSolution` wrappers, exactly N, and are structurally copied. Best-ever uses all directly evaluated children, while observer snapshots describe the current survivors. The four legacy `solve` forms still default to one elite (`new GenerationalReplacement<>()`) with unchanged traces. Verified with 88 suites / 716 tests (693 accepted + 23 new), 0 failures/errors/skips, under Java 25.0.1, Maven 3.9.6 and compiler release 17. Root JaCoCo LINE 3,962 covered / 65 missed (98.39%); BRANCH 2,444 / 219 (91.78%); gates 95% line / 85% branch pass. `GeneticAlgorithm` 107/0 lines and 49/1 branches; `GenerationalReplacement` 38/0 and 20/0; `EvaluatedSolution` 5/0 and 2/0. Golden fixture SHA-256 `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867` unchanged. Scope and rules: [docs/EVOLUTION_POLICIES.md](docs/EVOLUTION_POLICIES.md).
- **Next packet:** P7-D (examples, integration and Phase 7 gate), after P7-C review. Phases 8–11 remain.
- **Phase 5 review record:** [docs/phase-reports/phase-5-reuse-review.md](docs/phase-reports/phase-5-reuse-review.md) (historical; not modified).
- **Permutation guide:** [docs/PERMUTATION_GUIDE.md](docs/PERMUTATION_GUIDE.md).

## Measured results (P7-A configured run)

Command: `bash ./mvnw clean verify` (recorded by `run-p7a.py`), Maven wrapper 3.9.6, Java/javac 25.0.1, compiler `release 17`. Verify exit 0, VERIFY_PASSED.

- Tests: 87 suites / 693 tests (676 accepted + 2 `EvaluatedSolutionTest` + 15 `GenerationalReplacementTest`), 0 failures, 0 errors, 0 skipped.
- Global JaCoCo: LINE 3,947 covered / 65 missed; BRANCH 2,432 covered / 219 missed.
- New classes: `EvaluatedSolution` LINE 5/0, BRANCH 2/0; `GenerationalReplacement` LINE 38/0, BRANCH 20/0.
- Golden SHA-256 unchanged: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`.

Earlier P6-F numbers are kept in the Phase 6 history report.
- Focused group: exit 0.
- LINE: 3,904 covered / 65 missed = 98.36% (gate 95%). BRANCH: 2,410 covered / 219 missed = 91.67% (gate 85%).
- `GeneticAlgorithm` runner: 88/0 lines, 37/1 branches. The remaining missed branch is the null-name arm at the name guard (informational, as in E3).
- Protected E2 snapshot class/test, E3 observation test, statistics document and golden fixture are unchanged; the generic runner itself changed intentionally in F.

## Measured results (P6-E3 verify, historical)

Command: `bash ./mvnw clean verify`, Maven wrapper 3.9.6, runtime Oracle Java 25.0.1, compiler `release 17`. Exit code 0.

- Tests: 84 suites / 659 tests (645 E2 + 14 `GeneticAlgorithmObservationTest`), 0 failures, 0 errors, 0 skipped.
- Focused group before the full run: exit 0 (includes the 14 new observation tests).
- LINE: 3,885 covered / 65 missed = 98.35% (gate 95%; global JaCoCo XML report counter).
- BRANCH: 2,400 covered / 219 missed = 91.64% (gate 85%).
- `GeneticAlgorithm` runner: 81/0 lines, 33/1 branches. The one missed runner branch is not yet identified.
- E2 baseline: 3,874/65 lines, 2,396/219 branches. The E2 status text's "91.62%" truncated the exact value; this packet uses normal rounding.
- Golden fixture `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt` SHA-256 unchanged: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`.
- E1 baseline: 3,801/65 lines, 2,353/218 branches; `MeasureEngine` is 94/1 lines and 51/5 branches (unchanged, not 100% class coverage).

## Measured results (P6-E2 verify, historical)

- Tests: 83 suites / 645 tests (627 E1 + 18 `ObjectiveStatisticsTest`), 0 failures, 0 errors, 0 skipped.
- LINE: 3,874 covered / 65 missed = 98.35%. BRANCH: 2,396 covered / 219 missed = 91.62% (as recorded in E2).
- `ObjectiveStatistics`: 67/0 lines, 41/1 branches; `ObjectiveStatistics$CompensatedSum` is 6/0 lines and 2/0 branches.
- `LinearRankParentSelection` (P6-C3 baseline): 38/38 lines and 20/20 branches covered; its anonymous sampler: 11/11 lines and 6/6 branches covered.
- `StochasticUniversalParentSelection`: 12/12 lines and 4/4 branches covered; its anonymous sampler: 13/13 lines and 8/8 branches covered.
- `RouletteParentSelection`: 12/12 lines and 4/4 branches covered; its anonymous sampler: 14/14 lines and 6/6 branches covered.
- `TournamentParentSelection`: 23/23 lines and 12/12 branches covered; its anonymous sampler: 12/12 lines and 6/6 branches covered.
- Golden fixture `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt` SHA-256: `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`.

## Scope

- **Binary engine:** packed-binary GAucsd-derived engine, DPE, schema analysis, and checkpoint replay (limited, see `docs/GAUCSD_COMPATIBILITY.md`).
- **Typed permutation family:** immutable `Permutation`, PMX, OX, swap mutation, typed TSP, typed N-Queens, and typed VRP adapters. Legacy list-based TSP, N-Queens, and VRP remain available.
- **Domain stopping:** N-Queens reports solved at fitness exactly `0.0`; TSP and VRP have no solved shortcut. All use the generic generation limit and, when configured, the optional direct-evaluation cap. The six-argument configuration used by existing examples leaves evaluation budgets disabled; a zero-score VRP singleton then runs its full generation limit.
- **Accounting and statistics contracts:** [docs/EVALUATION_ACCOUNTING.md](docs/EVALUATION_ACCOUNTING.md) and [docs/STATISTICS_SEMANTICS.md](docs/STATISTICS_SEMANTICS.md) characterize existing behavior. E1 added no runtime snapshot, observer, maximization support to MeasureEngine, or stopping policy. E2 adds a standalone immutable `ObjectiveStatistics` value for cached raw objective scores, with no runner, observer, or MeasureEngine change. E3 adds an opt-in six-argument generic-runner overload that delivers `ObjectiveStatistics` snapshots synchronously; legacy overloads stay unobserved and no history is stored.
- **Generic runner scope:** caller-supplied `ParentSelection` through the five-argument `solve`; the default with-replacement tournament remains. Optional `RouletteParentSelection` (with-replacement, shared direction-aware weights) `StochasticUniversalParentSelection` (one phase per correlated round, shared weights), and `LinearRankParentSelection` (with-replacement linear ranks N..1, equal-score groups receive their mean rank, original-index sampling) are available. One elite, a generation limit, optional complete-generation direct-evaluation budget admission, and explicit result termination reasons are available. The six-argument config defaults to an unlimited evaluation budget. Configurable elitism and generic checkpoints remain outside Phase 6 scope.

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
| Phase 6 / P6-E1 | Accepted, closed | Eight statistics contract tests and observation/snapshot boundary design; no production change (`9eb9e58…`) |
| Phase 6 / P6-E2 | Accepted, closed | Standalone immutable `ObjectiveStatistics` for cached raw objective scores with explicit metadata, MIN/MAX best/worst, sample deviation and 18 tests (`e0b46db…`) |
| Phase 6 / P6-E3 | Accepted | Opt-in six-argument generic-runner observation overload delivering `ObjectiveStatistics` snapshots; legacy overloads unobserved; 14 tests; no default history |
| Phase 6 / P6-F | Accepted, closed | Optional hard direct-evaluation cap and explicit TerminationReason; 676 tests pass; cap is not a total-runtime or callback-work meter (`a5dff3f…`) |
| Phase 6 / P6-G — Final gate | Accepted, closed | Documentation consistency, public-JAR/guide-example checks and complete traceable evidence (`b55b24a…`) |
| Phase 7 / P7-A | Ready for review | Standalone evaluated-solution and generational replacement contracts; 17 new tests; runner not wired (`docs/EVOLUTION_POLICIES.md`) |
| Phases 7–11 | Remaining | Evolution policies; justified representations; diversity/islands; release readiness; measured optimization |
| Phase 6 — Shared semantics | Accepted, closed | Weights, prepared selection, accounting, snapshots, observations and budgeted stopping (closed at `b55b24a…`) |
| Phase 7 / P7-A | Accepted, closed | Standalone `EvaluatedSolution`, `ReplacementPolicy` and `GenerationalReplacement` (`8ba90e8…`) |
| Phase 7 / P7-B | Accepted | Named opt-in `solveWithReplacement` runner wiring; legacy solve defaults preserved; 716 tests |
| Phase 7 / P7-C | Ready for review | Deterministic one-child first-worst strict-improvement steady-state policy; 736 tests |
| Phase 7 — Evolution policies | Open; P7-C ready for review | P7-D (examples, integration, Phase 7 gate) is next after review |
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
