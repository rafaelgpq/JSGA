# Scientific evaluation and evidence

[Home](../README.md) · [Previous](04-architecture.md) · [Next](06-api-reference.md)

[Complete recovered experiment register](10-scientific-study-register.md) · [Software engineering verification](11-software-engineering-verification.md)

## Scientific questions and separation of evidence

A GA is a stochastic heuristic. Ask whether its returned solution is valid, how good it is at a matched evaluation budget, how reliably it succeeds across seeds, and how costly that work is. These are separate questions. A correct implementation may converge poorly; a fast implementation may produce weak results; high test coverage does not prove algorithmic superiority. A population with high diversity may still be far from an optimum.

Use known optima, exhaustive enumeration for small discrete cases, independently computed feasibility/objective scores and justified tolerances. Compare policies using fixed problem instances, equal evaluation definitions and budgets, matched seeds and initial states where appropriate. Report sample sizes, success definitions, distributions (median, quantiles, dispersion), uncertainty and failure cases. Separate held-out evaluation from fitting examples. Measure runtime, allocation and memory only with controlled warmup, repeated forks and clearly defined workload boundaries. Archive source commit, Java version, parameters, seed list, raw CSVs and scripts.

## Accepted baseline versus research candidate

| Evidence | Retained Phase 10 baseline | Phase 11 optimized research candidate |
|---|---|---|
| Source authority | Private checkpoint `c8a581e...`, production unchanged from Phase 10 | Step 2 isolated source with six portable test changes |
| Historical Java suite | 1,022 tests, 104 suites, zero failures/errors/skips | 1,024 tests, 105 suites, zero failures/errors/skips, fresh Windows Maven |
| Candidate coverage | Do not substitute research figures for baseline | 4,849/4,965 lines (97.66%), 2,984/3,314 branches (90.04%) |
| Acceptance | Private production retained | Functional verification passed; performance acceptance not established |

The configured gates are 95% line and 85% branch. This documentation work recompiled the 129 baseline production Java files with JDK 21 targeting release 17; it did not rerun the full Maven suite. Historical provenance and archive locations are listed in [Evidence index](../maintainer/EVIDENCE-INDEX.md).

## Reproduced exploratory studies

The Phase 11 Step 1 consolidation compared five Java harnesses on both archived Java trees. All five CSV histories matched their archived results. There were 320 configurations per implementation. The CSV row counts below include observations or summaries, not independent runs. (The original consolidation receipt records the counts per harness; use those rather than an aggregate from conversational summaries.)

| Harness in original baseline examples | Configurations | Data rows | Research question |
|---|---:|---:|---|
| `Phase11Exploratory.java` | 30 | 30 | Seeded OneMax summaries |
| `Phase11Families.java` | 90 | 90 | Representation family comparison |
| `Phase11Diversity.java` | 60 | 2,096 | Population observations |
| `Phase11Distances.java` | 80 | 19,609 | Distance and convergence diagnostics |
| `Phase11Packed.java` | 60 | 3,000 | Packed crowding/island diagnostics |

These are archived experimental replay results, not new execution in this documentation step. See the archive paths and digests in [evidence index](../maintainer/EVIDENCE-INDEX.md). The five harnesses are canonical original source, not reimplemented in this package. To reproduce a harness, compile against the baseline JAR in a scratch folder and invoke its declared fully-qualified main class. For example, `javac --release 17 -cp "$JAR" -d classes /path/to/JSGA/examples/Phase11Packed.java`, followed by `java -cp "$JAR:classes" com.rafaelgpq.jsga.Phase11Packed > packed.csv`. Its own source fixes population 20, lengths 32/128, seeds 1–5 and epochs 0–49 across six modes. It compares paired replay histories; some modes use different objective work. Do not interpret them as a fair matched-budget ranking simply because they are on the same plot.

The separate Step 2 candidate study ran 180 deceptive-trap, 240 selection/elitism and 36 island-restart configurations. Archived comparison showed the same CSV bytes; in one 20-bit deceptive-trap setting (64 individuals, 4,096 evaluations, ten seeds) deterministic crowding found the optimum in 8/10 seeds versus 1/10 and 0/10 for two tested generational settings. In tested 80-bit cases none reached the global optimum. These are exploratory, finite-sample results, not evidence of universal dominance or multiobjective solution quality. A low-level deceptive trap harness is not evidence that `MainSimulator` accepts that objective in every diversity mode.

## Worked diversity calculation

For a 4-bit population of `0000`, `0011`, `1111`, `1100`, each locus has p=0.5 and entropy 1. The six unordered Hamming distances are 2,4,2,2,4,2, so their mean normalized distance is 16/(6*4)=2/3. The unique genotype count is 4. If all four slots are identical, both distance and entropy become zero. These illustrative calculations do not measure JSGA runtime. The actual packed diagnostic harness reports normalized pairwise distance, marginal entropy and unique strings at each epoch; retain its precise definition when plotting.

## Native instrumentation is private research

The historical Windows trace had 138,989 Tracerpt events, 101,621 context switches and 16 observed logical processors. Historical cross-decoder validation and offline bridge tests are useful engineering evidence but not a complete live native profiler. Some schemas remain uncertain; CPU boundaries and exact physical file attribution are unresolved; custom native execution was blocked by Windows Application Control. There is no qualified native CPU/memory/disk overhead or performance claim. Keep this research outside the library's supported capabilities. Do not disable OS security to resume it.

## Publication-quality evidence still to prepare

Step 3 will extract figures and reproducible instructions from already collected data, validate their source and captions, and prepare a reference audit. No new benchmark campaign is required under the accelerated documentation scope. QGISE is mentioned by the authoritative roadmap but no verified definition/source was found in the reviewed baseline Markdown. Do not expand the acronym, invent a formula or claim QGISE measurements. The maintainer can supply its canonical source separately; this omission must be explicit until resolved.
