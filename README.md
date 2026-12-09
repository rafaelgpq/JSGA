# JSGA — A Modern Java Genetic Algorithm Framework

**By Rafael Padron**

**Private Phase 12 documentation checkpoint. Public redistribution remains blocked pending rights and attribution clearance.**

[Documentation website](site/index.html) | [Getting started](documentation/guides/01-getting-started.md) | [Verification and research](site/guides/09-verification-research-center.html) | [Public API](api/public/index.html) | [Developer API](api/developer/index.html) | [Test API](api/test/index.html) | [Future projects](documentation/maintainer/MISSING-JSGA-FEATURES-PROJECTS-MANAGER.md) | [Acceptance record](documentation/maintainer/PHASE12-PRIVATE-ACCEPTANCE.md)

Latest retained-baseline verification: 1,022 tests in 104 suites; zero failures, errors or skips; 98.49% line and 90.92% branch coverage. Older metrics below are historical.

[![Build Status](https://github.com/rafaelgpq/JSGA/actions/workflows/ci.yml/badge.svg)](https://github.com/rafaelgpq/JSGA/actions/workflows/ci.yml)

**JSGA** ("Java Simple Genetic Algorithm") provides a GAucsd-derived packed-binary engine alongside a separate, typed optimization runner. The project preserves characterized JSGA behavior while adding explicit objective directions, typed variation, prepared selection, objective statistics, and optional evaluation budgets.

The [GAucsd compatibility map](docs/GAUCSD_COMPATIBILITY.md) defines the evidence and limitations for the binary engine. Direct C/Java equivalence has not been established in this snapshot. The typed runner is a JSGA addition; its APIs and counters must not be treated as interchangeable with the binary simulator's.


## Visual documentation and scientific results

Explore the figures directly on GitHub. The following visualizations use the existing Phase 12 evidence; they are not new experiments. Conceptual and mathematical illustrations are distinguished from measured results in the Visual Atlas.

- [Visual Atlas (HTML source)](site/visual-atlas.html)
- [Scientific experiment register (HTML source)](site/guides/10-scientific-study-register.html)
- [Scientific evidence and underlying datasets](documentation/research-evidence/)
- [Software engineering verification (HTML source)](site/guides/11-software-engineering-verification.html)
- [Hosted documentation — available after GitHub Pages deployment](https://rafaelgpq.github.io/JSGA/)

### Highlights

**Architecture — two distinct Java engines**

![Architecture — two distinct Java engines](site/assets/architecture.svg)

**Evolutionary cycle — conceptual illustration**

![Evolutionary cycle — conceptual illustration](site/assets/evolution-cycle.svg)

**Binary marginal entropy — mathematical illustration**

![Binary marginal entropy — mathematical illustration](site/assets/binary-entropy.svg)

**Replacement policy comparison**

![Replacement policy comparison](site/assets/policy-comparison.svg)

**Objective evaluation ledger**

![Objective evaluation ledger](site/assets/evaluation-ledger.svg)

**Traveling Salesman tour**

![Traveling Salesman tour](site/assets/tsp-tour.svg)

**Checkpoint continuity**

![Checkpoint continuity](site/assets/restart.svg)

**Packed-binary population diversity**

![Packed-binary population diversity](site/assets/packed-diversity.svg)

**Deceptive-trap optimum discoveries**

![Deceptive-trap optimum discoveries](site/assets/trap-success.svg)

**Deceptive-trap final diversity**

![Deceptive-trap final diversity](site/assets/trap-diversity.svg)

<details>
<summary>All nine scientific study plots</summary>

**Selection — historical study distributions**

![Selection — historical study distributions](documentation/research-evidence/studies/selection/group-distributions.svg)

**Diversity — historical study distributions**

![Diversity — historical study distributions](documentation/research-evidence/studies/diversity/group-distributions.svg)

**Equal evaluation cap — historical study distributions**

![Equal evaluation cap — historical study distributions](documentation/research-evidence/studies/equal-cap/group-distributions.svg)

**Problem families — historical study distributions**

![Problem families — historical study distributions](documentation/research-evidence/studies/families/group-distributions.svg)

**OneMax — historical study distributions**

![OneMax — historical study distributions](documentation/research-evidence/studies/onemax/group-distributions.svg)

**Packed representations — historical study distributions**

![Packed representations — historical study distributions](documentation/research-evidence/studies/packed/group-distributions.svg)

**Restart — historical study distributions**

![Restart — historical study distributions](documentation/research-evidence/studies/restart/group-distributions.svg)

**Distance metrics — historical study distributions**

![Distance metrics — historical study distributions](documentation/research-evidence/studies/distances/group-distributions.svg)

**Deceptive trap — historical study distributions**

![Deceptive trap — historical study distributions](documentation/research-evidence/studies/trap/group-distributions.svg)

</details>

### Software engineering verification

![Retained-baseline Java coverage](documentation/research-evidence/java-coverage.svg)

Interpretation, limitations, and provenance are documented in the accompanying guides. Public redistribution and native qualification restrictions remain unchanged.

## Why JSGA?

- **Explicit compatibility boundaries.** Regression tests characterize seeded JSGA behavior, including gap sizing, adaptive mutation, Gray-coded DPE and reports. The compatibility map distinguishes inspected Java behavior, intentional differences and unverified original-C equivalence; passing Java tests does not establish C parity.
- **Batteries included.** 15 ready-to-run example problems (see
  [docs/PROBLEM_GUIDE.md](docs/PROBLEM_GUIDE.md)) show OneMax, Knapsack, TSP,
  Graph Coloring, Continuous Optimization, N-Queens, Job-Shop Scheduling,
  Vehicle Routing, Bin Packing, Max-Cut, Set Cover, SAT/MAX-SAT, Feature
  Selection, Symbolic Regression, and Neural-Network weight training —
  solved end-to-end with JSGA, with clear, adaptable code for your own
  problems.
- **Two APIs, two engines (for now).** Use the modern, generic
  `OptimizationProblem<S>` interface with the lightweight `GeneticAlgorithm`
  engine to plug in *any* solution representation (bit strings, permutations,
  real vectors, trees) in a few methods — or drive the GAucsd-derived packed-binary
  `MainSimulator` from a `.properties` file with no code at all. These are
  currently two independent evolutionary loops (`optimization.GeneticAlgorithm`
  and `MainSimulator`); unifying them behind one reusable engine is tracked as
  follow-up work.
- **Reproducible runs with scoped persistence.** Seeded execution, supported binary checkpoint/restart, diversity strategies, schema analysis and report processing are available. Checkpoints apply to the binary simulator's supported subset; the generic runner does not have checkpoint support. These features do not establish release readiness or a universal convergence guarantee.
- **Measured verification.** The accepted P7-C configured build passed 736 JUnit tests in 90 suites, with 98.40% line and 91.81% branch coverage. The gates remain 95% line / 85% branch. The [current status guide](PHASE-CONTINUATION-STATUS.md) and [Phase 7 report](docs/phase-reports/phase-7-evolution-policies-review.md) record the final gate measurements and limits. Catalog checks use exhaustive or lower-bound comparisons where appropriate, and explicit tolerances for continuous examples.
- **Approachable by design.** Clear package boundaries
  (`config`, `core`, `selection`, `recombine`, `diversity`, `dpe`,
  `checkpoint`, `report`, `analysis`, `schema`, `optimization`), consistent
  naming, and documentation written to be read by someone who has never seen
  GAucsd or JSGA before.

Whether you are studying classic genetic algorithms, need a dependable GA
building block for a Java application, or want a worked example of porting a
legacy scientific C codebase to idiomatic, testable Java — JSGA is built to be
read, run, and extended with confidence.

## License and attribution

JSGA's own Java source is released under the [MIT License](LICENSE). JSGA is
an independent, from-scratch Java implementation informed by and functionally
modeled on **GAucsd 1.4** (1993), originally developed as **GENESIS** by John
J. Grefenstette and later extended/maintained as GAucsd by Nicol N.
Schraudolph at UC San Diego (source: https://nic.schraudolph.org/pubs/GAucsd.sh.gz).
No original GAucsd/GENESIS C source is redistributed here. Java regression
tests characterize JSGA behavior; original-C equivalence remains unverified. See
[LICENSE](LICENSE) for the full attribution and provenance notice, including
a note on GAucsd's own (informal, non-SPDX) distribution terms.

## Run

Run with the default `jsga.properties` file, or pass a properties-file path:

```sh
./mvnw package
java -cp target/jsga-1.0-SNAPSHOT.jar com.rafaelgpq.jsga.MainSimulator path/to/config.properties
```

The seed, population size, gene length, generation limit, operator types, and
rates are read from the selected properties file. Invalid values are rejected
before the simulation starts. Population size, gene length, and generation
limit must be positive; crossover and mutation rates must be between 0 and 1.
The configured seed is used by initialization and the genetic operators.
`max.generations` is the hard generation cap. Optional early termination can
also use `termination.trial_limit` (objective evaluations) or
`termination.stagnation.generations`; both default to `0` (disabled).
The binary trial limit is checked at observation boundaries and a completed
batch can cross it; it is not the typed runner's hard direct-evaluation cap.
When `convergence.enabled=true`, `convergence.maxconv` enables fitness
stagnation termination after that many consecutive generations without a
fitness improvement; `0` disables that check. `convergence.threshold`
specifies the maximum absolute fitness change treated as stagnation.
`gap.size` controls the fraction replaced by selected offspring each generation
and defaults to `1.0`; the replacement count truncates `gap.size * population.size`.
This characterizes JSGA's gap rule; equivalence to original C remains unverified.
Unselected slots carry forward randomly sampled parent survivors.
Tournament `selection.parameter` is a tournament-size fraction of the source
population and must be in `(0, 1]`.

Population initialization defaults to `random`. To start from specified
genomes, set `initialization.type=manual` and provide comma-separated binary
strings in `initialization.genes`; every string must match `gene.length`.

Binary operators support `onepoint`, `twopoint`, and `uniform` crossover, and
`bitflip`, `adaptivebitflip`, `swap`, and `gaussian` mutation. Crossover acts
only at valid logical bit positions, including for gene lengths that are not a
multiple of eight. The mutation rate is a per-bit probability gate for
`bitflip`, `adaptivebitflip`, and `gaussian` (Gaussian mutation also requires
its perturbation to exceed the flip threshold); `swap` applies the rate once
per individual. The `mutation.adaptive` setting adjusts the rate only for
`adaptivebitflip`, capped at 1. Changed genomes are marked for re-evaluation,
while unchanged clean individuals retain their cached fitness.

Optional diversity controls are selected with `diversity.enabled` and
`diversity.strategy`. Random immigrants inject seeded random genomes.
`consensus_replacement` (legacy alias `crowding`) replaces members whose
logical-bit Hamming distance from the bitwise-majority genome is strictly below
`crowding.similarity.threshold` times the genome length. Tied bit votes resolve
to zero. If every member qualifies, the first member with minimum fitness is
retained. Replacements use seeded random genomes.
`island_model` partitions the current generation, periodically migrates the best
members around a ring, and merges the partitions back into one population.
These partitions are recreated each generation. Fitness sharing uses
raw minimization objective values and logical-bit Hamming-distance niches;
crowded niches move adjusted scores toward the population's worst score.
Adjusted scores are recomputed without repeating objective evaluations. Set
`schema.enabled=true` with `schema.file` and `schema.worst_fitness` to record
schema counts; results go to `<schema.file>.analysis` unless `schema.output`
is supplied. The schema source file is never overwritten.

Set `diversity.enabled=true` and `diversity.strategy=deterministic_crowding`
to opt in to parent-based deterministic crowding for packed MaxOnes. It pairs
population slots at random without replacement, matches the two children by
logical Hamming distance, and replaces a matched parent only on strict
objective improvement. Selection settings remain valid configuration entries,
but mating does not use them. An unpaired slot survives unchanged.

Use `gap.size=1`, random initialization or one manual genome per slot, any
packed crossover, and nonadaptive bitflip, swap, or Gaussian mutation.
Disable elitism, DPE, fitness sharing, schema tracking, checkpoint, restart,
convergence, and done termination. Set the trial and stagnation limits to
zero. The packed checkpoint format does not bind the evolution mode and is
therefore unavailable for this selector. Reporting remains available and the
disabled convergence columns are zero. Generation 0 reports the evaluated
initial population. A run with `max.generations=1` stops at that boundary.

Packed genomes store the first logical bit in the least-significant bit of the
first byte. `CheckpointWriter` and `CheckpointReader` persist and restore
population genomes, fitness, raw fitness, and evaluation flags; older
three-field population records remain readable. `ReportGenerator` summarizes
the first nine numeric columns of whitespace-separated report data and rejects
malformed or non-finite data rows.

### Persistent islands

Opt in to sequential, independently evolving packed MaxOnes islands with a
separate properties file:

```properties
diversity.enabled=true
diversity.strategy=persistent_islands
population.size=5
gene.length=4
seed=0
initialization.type=manual
initialization.genes=0000,1000,1100,1111,1110
selection.type=tournament
selection.parameter=1
crossover.type=onepoint
crossover.rate=0
mutation.type=bitflip
mutation.rate=1
gap.size=1
elitism.enabled=false
convergence.enabled=false
termination.done.enabled=false
island.count=2
island.migration.interval=2
island.migration.size=1
max.generations=4
trace=true
```

Each island owns its population and RNG. Use two or more islands, up to the
population size. Extra members go to the lowest island IDs. Random
initialization is supported. Manual initialization takes exactly one genome
per slot and assigns contiguous slices in island order. The supported
operators are tournament selection, one-point crossover, and bit-flip or
Gaussian mutation, with full local replacement. Keep DPE, fitness sharing,
schema and legacy report output disabled, and leave both early-stop counters
at zero. The mode supports only the built-in packed MaxOnes objective.

Initialization is epoch zero, and `max.generations` counts completed epochs
after initialization. On each positive multiple of the migration interval,
islands send frozen copies of their best members to replace the worst members
on the next island in the ring. A migration size of zero disables migration.
With `trace=true`, each new boundary prints local and aggregate statistics.
The final summary is always printed.

Set `checkpoint.enabled=true` and `checkpoint.file` to a fresh path in an
existing writable directory. The new versioned text format stores population
order, cached fitness, evaluation counters, historical best records, and each
island's RNG including its Gaussian cache. It uses atomic publication at
epoch zero, every `checkpoint.interval` epochs, and the final epoch. The
legacy single-population format uses its existing reader and writer.

To resume, enable `restart.enabled` and set `restart.file` to a persistent
islands checkpoint. Keep the same seed, initializer and evolution settings,
including the manual genomes when used. The target epoch may stay at the
saved epoch or increase. Output paths, trace and checkpoint interval may
change. Resume continues from the next epoch without re-evaluating residents
or repeating saved migration. Output may use a fresh path or the verified
restart path. Use a single writer per path. A filesystem without atomic
publication support causes a checkpoint write to fail. Exact replay is
supported within the same toolchain and platform.

## Problem library and demonstrations

The reusable `OptimizationProblem<S>` API lets each problem define its own
immutable solution representation, objective, crossover, and mutation. The
generic GA runner minimizes fitness, uses tournament selection and elitism,
and uses a local seeded random generator. Run one reproducible demonstration
or all bundled examples with:

```sh
java -cp target/jsga-1.0-SNAPSHOT.jar com.rafaelgpq.jsga.optimization.ProblemDemoMain onemax
java -cp target/jsga-1.0-SNAPSHOT.jar com.rafaelgpq.jsga.optimization.ProblemDemoMain all \
  --generations 150 --seed 12345
java -cp target/jsga-1.0-SNAPSHOT.jar com.rafaelgpq.jsga.optimization.ProblemDemoMain tsp \
  --population 120 --generations 500 --tournament 3 \
  --crossover 0.9 --mutation 0.04 --seed 12345 --runs 10
```

`ProblemDemoMain [problem-id|all]` uses small included instances. Named
parameters control population size, generation limit, tournament size,
crossover and mutation rates, random seed, and number of independent runs.
Repeated runs use consecutive seeds and print each best solution plus best,
mean, and worst fitness. The IDs and their representations are:

| ID | Problem | Representation / operators |
|---|---|---|
| `onemax` | OneMax | Boolean vector; uniform crossover and bit flips |
| `knapsack` | 0/1 Knapsack | Boolean item selection; infeasible-weight penalty |
| `tsp` | Traveling Salesman | City permutation; ordered crossover, swaps, and 2-opt local improvement |
| `graph-coloring` | Four-color graph coloring | Per-vertex colors; uniform crossover and recoloring |
| `continuous` | Continuous optimization | Bounded real vector; blend crossover and Gaussian mutation |
| `n-queens` | N-Queens | Row permutation; ordered crossover and swaps |
| `job-shop` | Job-shop scheduling | Operation-priority permutation; precedence-aware schedule decoding |
| `vrp` | Capacitated vehicle routing | Customer permutation; capacity-based route splitting |
| `bin-packing` | Bin packing | Item-to-bin assignment; overflow penalty |
| `max-cut` | Maximum Cut | Boolean partition; uniform crossover and bit flips |
| `set-cover` | Set Cover | Boolean subset selection; uncovered-element penalty |
| `max-sat` | SAT / MAX-SAT | Boolean assignment; maximizes satisfied clauses |
| `feature-selection` | Feature Selection | Boolean feature mask; leave-one-out 1-NN objective |
| `symbolic-regression` | Symbolic Regression | Expression tree; subtree crossover and mutation |
| `neural-network` | Neural-network weights | Bounded real weights; dense one-hidden-layer network and MSE |

Problems can also be constructed and solved directly from Java:

```java
OptimizationProblem<List<Boolean>> problem = new OneMaxProblem(64);
OptimizationConfig settings = new OptimizationConfig(100, 300, 3, 0.9, 0.02, 12345L);
OptimizationResult<List<Boolean>> result = new GeneticAlgorithm().solve(problem, settings);
System.out.println(result.getBestFitness() + " " + result.getBestSolution());
```

See [docs/PROBLEM_GUIDE.md](docs/PROBLEM_GUIDE.md) for an end-to-end tutorial,
problem-by-problem formulations and adaptation points, CLI option reference,
parameter-tuning workflow, reproducible multi-seed experiments, and a complete
custom `OptimizationProblem` example.

The legacy `MainSimulator` accepts problem classes implementing
`com.rafaelgpq.jsga.problem.Problem`. Parameterized objectives implement
`ParameterizedProblem` and require `dpe.enabled=true` plus comma-separated
`dpe.positions`, `dpe.factors`, and `dpe.bases`. Position entries are absolute
segment endpoints; a negative endpoint disables DPE adaptation for that
parameter. `dpe.gray=true` decodes Gray-coded parameter segments. DPE evaluates
real parameter vectors while the included OneMax problem continues to evaluate
logical bits. The problem demos are heuristic examples, not guarantees of a
global optimum; production instances should be supplied with domain-specific
data and tuned settings. Verify the included small instances with:

```sh
./mvnw -Dtest=ProblemCatalogVerificationTest,OptimizationProblemsTest test
./mvnw package
java -cp target/jsga-1.0-SNAPSHOT.jar com.rafaelgpq.jsga.optimization.ProblemDemoMain all \
  --generations 150 --seed 12345
```

The verification test compares seeded runs against exhaustive enumeration or
a proven lower bound for the small discrete instances; continuous, symbolic
regression, and neural-network examples use explicit objective tolerances.
For the catalog graph, the run returns a valid three-coloring, while exhaustive
enumeration finds that this particular bipartite graph is two-colorable. This
is feasible but not the minimum-color assignment. Passing these checks verifies
the catalog examples only; it does not establish global-optimum guarantees or
statistical robustness on other seeds or real-world instances.

Generate the JaCoCo test coverage report with:

```sh
./mvnw verify
```

The HTML report is written to `target/site/jacoco/index.html`; XML coverage
data is available at `target/site/jacoco/jacoco.xml`.

The legacy simulator can periodically save evaluated population checkpoints
with `checkpoint.enabled=true`, `checkpoint.file`, and
`checkpoint.interval`. Resume by setting `restart.enabled=true` and
`restart.file` to a checkpoint; `max.generations` remains the total generation
limit, and the saved generation number is continued. Restart restores genomes,
fitness, raw fitness, evaluation flags, evaluation count, and JSGA's seeded
random-generator state, including a cached Gaussian value. With the same
configuration and runtime version, checkpoint/resume continues the same
stochastic sequence. Restart is rejected with DPE, schema tracking, or
stagnation-based early stopping because their adaptive/history state is not
part of the simulator checkpoint format.

Setting `report.enabled=true` makes the simulator append one performance row
per `report.interval` generations to `report.file` (default `ga_output.txt`),
using GAucsd-style columns: `Gen Trials Lost Conv Bias Online Offline Best Average`.
`Lost`, `Conv`, and `Bias` reflect JSGA's convergence analysis and are zero
when `convergence.enabled=false`. Summarize one or more report files with
`com.rafaelgpq.jsga.report.ReportGenerator`, which computes per-column means
and sample variances. These are characterized Java reporting behaviors;
original-C report-utility equivalence remains unverified.

After the run completes, `MainSimulator` prints a ranked "best solutions"
summary drawn from a `BestSetManager` archive maintained across every
generation (not just the final population): the top individuals ever seen,
each with its chromosome, fitness, and the generation/trial where it was
found, followed by the single overall best ("champion"). The binary
MainSimulator minimizes its fitness values, including domain wrappers that
negate a maximization score. The separate typed GeneticAlgorithm instead
honors ObjectiveDirection.MINIMIZE or MAXIMIZE, with minimization as the
backward-compatible default. Its raw objective statistics are distinct from
the binary engine's adjusted fitness and online/offline observations.

## Architecture: how GAucsd maps onto JSGA

This table is a historical subsystem mapping used during Java implementation, not evidence that each subsystem was executed against the original C source. Current preservation claims and their limits are in the compatibility map:

| Phase | Focus | GAucsd source | JSGA packages |
|---|---|---|---|
| 1 | Configuration & initialization | `global.h`, `define.h`, `format.h`, `init.c`, `generate.c`, `setflag.c`, `input.c` | `config`, `init`, `util.InputPrinter` |
| 2 | Core GA loop & elitism | `main.c`, `evaluate.c`, `elitist.c`, `best.c`, `checkpt.c`, `restart.c` | `MainSimulator`, `elitism`, `checkpoint`, `evaluation`, `track` |
| 3 | Genetic operators | `cross.c`, `mutate.c` | `recombine.crossover`, `recombine.mutation`, `core.Recombination` |
| 4 | Selection & diversity | `select.c`, `gap.c`, `measure.c`, `schema.c` | `selection` (including `selection.GapHandler`), `measure`, `schema`, `diversity` |
| 5 | Advanced features | `dpe.c`, `random.c`, `decode.c`/`encode.c`, `report.c`, `converge.c`, `done.c` | `dpe`, `util.RandomUtils`, `util.DecodeUtils`/`EncodeUtils`, `report`, `analysis.ConvergenceChecker`, `core.DoneChecker` |

The reusable `optimization` package (`OptimizationProblem<S>`, `GeneticAlgorithm` and the bundled example problems) is a JSGA-native addition alongside the binary engine. Its typed loop and MainSimulator remain independent. Shared semantics are consolidated gradually while preserving the specialized binary behavior; this is not a claim of full engine unification or full GAlib integration.

## Typed runner: shared semantics and replacement

The typed runner supports MIN/MAX objectives, caller-selected variation and prepared tournament, roulette, stochastic-universal or linear-rank parent selection. Each run owns its seeded Random. Default mating remains with-replacement tournament. The two-, four-, five- and six-argument `solve` overloads retain one-elite generational replacement; only the six-argument form requests a required synchronous observer. Observations contain immutable ObjectiveStatistics after initialization and each completed cycle, with no default history store.

Named `solveWithReplacement` overloads accept an explicit ReplacementPolicy, optionally followed by a required observer. `GenerationalReplacement(E)` keeps the best E parent slots and all N-E children, while `SteadyStateReplacement` evaluates one child and replaces the first worst parent only when the child is strictly better. Ties are rejected. Both concrete policies are deterministic and consume no RNG draws. A rejected child still counts as direct work and a completed cycle.

The six-argument OptimizationConfig keeps evaluation budgets disabled. The optional seventh argument is long maxEvaluations after seed: zero disables it, and a positive cap must allow full initialization N. Each eligible cycle is admitted only when the entire planned child batch M fits. Direct evaluations are N+sum(Mg); fixed generational E gives N+G*(N-E), and steady-state gives N+G. Equal cycles are not equal work. A cap does not meter arbitrary objective work inside operators, observers or local search. OptimizationResult.getTerminationReason() reports SOLVED, GENERATION_LIMIT or EVALUATION_BUDGET. Its best-ever result can differ from the actual survivor population described by observations.

- [Current status and remaining phases](PHASE-CONTINUATION-STATUS.md)
- [Evolution contracts, ordering, ties and survivor identity](docs/EVOLUTION_POLICIES.md)
- [Runnable replacement examples and evaluation-count comparison](docs/REPLACEMENT_EXAMPLES.md)
- [Typed permutations, domains and retained runnable examples](docs/PERMUTATION_GUIDE.md)
- [Evaluation accounting, budget boundaries and termination reasons](docs/EVALUATION_ACCOUNTING.md)
- [Statistics semantics, immutable snapshots and opt-in observation](docs/STATISTICS_SEMANTICS.md)

Binary behavior and supported checkpoint/restart remain separate and unchanged; typed runner persistence and full engine/GAlib unification are not implemented. Compiler release 17 does not certify execution on a Java 17 runtime. Configured accepted measurements used JDK 25.0.1; explicit runtime/release matrix work remains Phase 10. Final Phase 7 gate acceptance is a separate review decision.

## Learn more

- [docs/PROBLEM_GUIDE.md](docs/PROBLEM_GUIDE.md) — an end-to-end tutorial for
  the 15 bundled example problems: how to run them, how to read and tune
  every parameter, how to reproduce experiments, and how to plug in your own
  problem using the same API.
- Run `./mvnw test` to execute the full JUnit 5 suite, or `./mvnw verify` for tests
  plus a JaCoCo coverage report.
- Every package under `src/main/java/com/rafaelgpq/jsga` has a matching test
  package under `src/test/java/com/rafaelgpq/jsga` — reading the tests
  alongside the source is the fastest way to understand expected behavior.
