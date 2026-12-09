# Architecture and developer guide

[Home](../README.md) · [Previous](03-problems-and-examples.md) · [Next](05-scientific-evaluation.md)

## Origins and architectural decision

JSGA preserves a GAucsd-derived packed-binary line and separately develops native Java typed optimization capabilities inspired by GAlib's design. GAucsd (GENESIS lineage, Grefenstette and Schraudolph) motivated the binary simulator and its scientific instrumentation. GAlib influenced representation, operator and policy extensibility. This is a conceptual and historical lineage, not a claim that JSGA embeds GAlib C++ or that original GAucsd C behavior is fully equivalent. The original source and license/reference review remain necessary for public distribution. See the [historical references index](../reference/INDEX.md).

```text
properties file ──> MainSimulator ──> packed population, raw/adjusted fitness
                         │               ├─ selection, gap, recombination
                         │               ├─ elitism, diversity, measurement
                         │               └─ DPE, schema, checkpoint, reports
                         └─ supported special packed modes
                            ├─ DeterministicCrowding
                            └─ PersistentIslandRunner + own checkpoint

Java caller ──> GeneticAlgorithm ──> OptimizationProblem<S>
                     │                   ├─ immutable candidate / raw objective
                     ├─ prepared ParentSelection / ParentSampler
                     ├─ CrossoverOperator + MutationOperator
                     ├─ ReplacementPolicy<S> (operates on evaluated slots)
                     └─ ObjectiveStatistics + OptimizationResult<S>
```

The replacement policy operates on evaluated slots. Neither runner is implemented by wrapping the other. Keep specialized semantics where they differ; share concepts only when equivalence is demonstrated. The typed representation objects are opt-in and do not silently change legacy list APIs.

## Package responsibilities and traceability

All paths below are relative to `src/main/java/com/rafaelgpq/jsga/`. Corresponding test families live under `src/test/java/com/rafaelgpq/jsga/`; see [complete file inventory](../maintainer/SOURCE-INVENTORY.tsv) for every path and digest.

| Module | Responsibility and key classes | Verification focus |
|---|---|---|
| Root | `MainSimulator`, `PersistentIslandRunner`, `PersistentIslandCheckpoint` | Configuration integration, isolation, packed mode replay |
| `config`, `init`, `model` | Parse inputs, configure flags, construct/initialize individuals and populations | Invalid settings, manual/random initialization, genome ownership |
| `core`, `recombine.*`, `selection`, `elitism` | Packed genetic pipeline, selectors, gap and survivor preservation | Scripted RNG, logical-bit boundaries, tie/gap rules |
| `evaluation`, `problem` | Packed objective interfaces, evaluation caching and raw/adjusted scores | Dirty flags, cached fitness, evaluation ledger |
| `dpe`, `util` | Dynamic Parameter Encoding, Gray/binary conversion, reporting helpers | Segment arithmetic, configuration, RNG and golden Sphere |
| `measure`, `schema`, `analysis`, `track`, `report` | Statistics, schema counts, stopping, best archive, reporting | Numeric/semantic oracles, file format, historical incumbent |
| `random`, `checkpoint` | Run-scoped RNG and supported serialization/restart | State isolation, next sequence, malformed checkpoint rejection |
| `diversity` | Immigrants, consensus replacement, fitness sharing, transient islands, deterministic crowding | Hamming distance, pairing, migration, diversity state |
| `optimization` | Generic engine, immutable result/settings, objective direction and evaluated slots | Evaluation budget, operator contracts, observations, objective sign |
| `optimization.selection`, `.replacement`, `.statistics` | Prepared mating, survivor strategy, raw snapshot statistics | Prepared pick counts, deterministic ties, no implicit objective calls |
| `representation`, `optimization.operator.permutation` | Immutable permutation, finite vector, bounded assignment, OX/PMX/swap | Domain invariants, defensive copies, compatible operator inputs |
| `optimization.problems` | Example objective, representation and variation definitions | Exhaustive oracles on small cases, feasibility, tolerance, consumer parity |

## Design contracts

`OptimizationProblem<S>` supplies name, random solution, evaluate, crossover, mutate, objective direction and solved predicate. Returning mutable solutions that later change breaks the cached-score association. The runner cannot make an arbitrary generic object immutable. `EvaluatedSolution<S>` is a record holding a reference and a finite raw score. Replacement must return exactly N supplied evaluated wrappers by identity, not manufactured wrappers with plausible scores. Population slots may repeat. Result direction and ties follow explicit comparisons, not value equality of records.

`ParentSelection.prepare` consumes an immutable raw-score snapshot and a pick budget. It produces a sampler, not a population. Operators receive the run-owned RNG. Reproducibility and run isolation depend on callers not keeping global mutable state. There is no blanket thread-safety guarantee for arbitrary user problems, listeners or policies. The observer executes synchronously on the calling thread; expensive observation or local search can affect measured runtime even if direct-evaluation counts remain fixed.

Packed individuals can be changed by genetic operators and use dirty state to decide when evaluation is required. Byte padding does not represent extra logical alleles. Packed generation/measurement semantics, DPE and restart have explicit restrictions. Avoid refactoring these into the generic path without preserving observable behavior and reproducibility.

## Development and quality practices

Keep domain invariants in the type or component that owns them. Add small interfaces only when a real caller requires the contract. Prefer immutable results and dependency injection of RNG/strategies. Apply DRY to identical semantics, not merely similarly named algorithms. Keep public contracts stable; favor composition over unnecessary inheritance. Use unit tests for deterministic small oracles, integration tests for pipeline ordering and persistence, external-JAR consumers for library usability, coverage as a gate rather than proof, and measured evidence before optimization. Never weaken assertions to pass a build. Changes to JavaDoc must not change executable Java semantics.

## What was done and what it implies

| Historical work | Resulting capability or decision |
|---|---|
| Compatibility specification, selector corrections and golden fixtures (0A,1,0B) | Preserve characterized binary behavior; explicitly classify unverified C equivalence. |
| Run-owned randomness and replay (2) | Seeded, isolated supported execution and stateful packed restart. |
| Generic contracts (3), permutation family (4), problem reuse (5) | Typed native Java API, explicit direction and reusable operators with domain boundaries. |
| Shared semantics (6), survivor policies (7) | Direct evaluation ledger, observation contracts, generational and steady-state replacement. |
| Representation families (8) | Opt-in immutable real-vector and integer-assignment adapters alongside list variants. |
| Diversity and islands (9) | Distinct consensus, deterministic crowding, transient and persistent island concepts; scoped integration. |
| Private release validation (10) | Pinned build, accepted tests/coverage and private artifacts; public rights gate remains open. |
| Verification and optimization research (11) | Reproducible exploratory studies, validated research candidate and native offline evidence; no qualified speedup adopted. The production baseline remains unchanged. |

These are historical dispositions, not a claim that every planned feature in an older phase report was implemented. Historical sources are indexed separately; [support matrix](support-matrix.md) controls what documentation may advertise.
