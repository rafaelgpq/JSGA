# Genetic algorithm concepts and JSGA usage

[Home](../README.md) · [Previous](01-getting-started.md) · [Next](03-problems-and-examples.md)

## Problem formulation

Let S be the solution space, x a candidate, f(x) a finite scalar objective and F the feasible subset. A minimization seeks an x in F for which f is smallest; maximization seeks the largest. A genome is an encoded candidate; a phenotype is its interpreted solution. A locus is a position in a genome and an allele is the value at that position. An individual associates a candidate with its evaluation; a population is a collection of individuals (duplicates may occur). Constraints can be built into the representation, decoder, repair procedure or a penalty in the objective. A penalty must be calibrated so an attractive infeasible solution does not beat the desired feasible one.

For OneMax on `10110`, the number of ones is 3; the built-in minimization objective is -3. For Sphere, f(x)=Σ xᵢ²; for x=(2,-3,1), f=14. For TSP with coordinates, a route's cost is the sum of successive distances including the edge back to the initial city. A valid permutation contains each city exactly once. These are mathematical examples, not measurements.

## Evolutionary cycle

```text
configuration + seed + problem
          ↓
initialize N solutions → evaluate → observe generation 0
          ↓
choose parents → crossover gate → mutation → evaluate offspring
          ↓
survivor replacement → observation → stopping decision
          └────────────── repeat while allowed ─────────────┘
```

This describes the typed runner at a conceptual level. Its implementation in `optimization.GeneticAlgorithm.run` prepares a new selection snapshot once per admitted cycle, requires two parents per child, applies the crossover probability gate, calls the mutation operator with its rate, evaluates each produced child, validates replacement, updates best-ever from evaluated offspring and observes the new population. Initialization may already satisfy the solved predicate. The packed simulator has its own lifecycle, evaluation caching, gap, elitism and optional DPE/measurement/report steps. Consult the [compatibility reference](../reference/INDEX.md); do not use this diagram to infer the exact packed RNG call order.

## Representation and variation

| Representation | Use | Operations and invariant |
|---|---|---|
| Packed binary | MaxOnes, encoded continuous parameters | One-point, two-point, uniform crossover; bitflip, adaptive bitflip, swap, Gaussian bit mutation. Logical length controls usable bits. |
| Immutable Boolean list | OneMax, knapsack, MaxCut, set cover, SAT, feature masks | Uniform bit crossover and mutation; length/nonnull entries must match problem. |
| `Permutation` or list permutation | TSP, N-Queens, VRP, scheduling | Ordered crossover (OX), partially mapped crossover (PMX), swap; every index appears exactly once. Typed permutation operators require the matching type. |
| `RealVector` or real list | Continuous functions and network weights | Bounded coordinates; problem-specific blend crossover and Gaussian variation; ensure finite objectives as well as coordinates. |
| `IntegerAssignment` or integer list | Graph coloring and bin packing | Bounded values per position; reassignment and applicable uniform crossover; duplicates may be legal unlike permutations. |
| Expression tree in symbolic regression | Fit a mathematical expression | Problem-specific subtree operators; not a general tree-genome framework. |

An illustrative one-point crossover of `1100` and `0011` at cut 2 creates `1111` and `0000`. Uniform crossover samples the parent for each locus. A bit flip changes one logical binary value. A swap of positions 1 and 3 in `[0,1,2,3]` creates `[0,3,2,1]`. OX copies a segment and fills remaining places by relative order; PMX uses mappings to avoid duplicate symbols. Both differ from unrestricted per-position recombination. Gaussian variation perturbs real coordinates using normal random values; each concrete operator defines its probability and handling of bounds.

For independent bit flips with probability p on L bits, the expected flips are Lp. This is not a deterministic count; with L=100 and p=0.01 the expectation is one. Packed swap uses a per-individual gate. In the typed runner the rate is passed through to the mutation function and its interpretation is the operator's contract. Do not assume every representation has per-locus probability.

## Parent choice and survival

Selection chooses who reproduces. Replacement decides which evaluated individuals remain. They are separate design decisions.

- Tournament: compare k sampled candidates and take the better one. Larger k generally increases selection pressure. The typed tournament samples with replacement and retains the first winner on ties; the legacy packed tournament samples without replacement and uses a population fraction for k. With one unique best among N and k independent uniform draws, the typed chance of sampling it at least once is `1 - (1 - 1/N)^k`; for k distinct uniform draws in the legacy case it is k/N. Neither formula covers ties or nonuniform sampling.
- Roulette: draw proportionally to nonnegative prepared weights, not arbitrary signed raw objectives. Rank: derive weights from ordered scores rather than raw magnitude. Stochastic universal sampling (SUS): use evenly spaced sampling pointers over cumulative weights with a random start. Direction, tie handling, normalization and RNG consumption follow each engine's documented policy, not one universal formula.
- Elitism preserves selected strong parents. The default typed generational policy preserves one elite, evaluates N-1 children and keeps all those children. `GenerationalReplacement(E)` retains E best parents and N-E children; E must allow positive offspring count. `SteadyStateReplacement` evaluates one child and replaces the first worst parent only on strict improvement. Equal score rejects the child. Rejected children still count as evaluations.
- Packed generation gap g controls the truncated replacement count floor(gN); random parent survivors occupy the other slots. E.g., N=10, g=0.35 gives 3 replacement slots. The exact interaction with configured modes belongs to the packed engine, not the typed policy.

## Termination and evaluation accounting

A typed run has initial evaluations N; each admitted cycle evaluates its requested children. The budget is a hard cap on **direct runner** objective calls, including initialization, not on extra objective work inside user operators or observers. With N=10, one elite, budget 30 and no solved result, two cycles use 10+9+9=28; the third would exceed the cap. Two units are unused. This exact case is executed in [BudgetAndObserver](../examples/BudgetAndObserver.java). The packed engine counts actual evaluator work with dirty flags; its trial limit is checked at observation boundaries, and a completed batch may cross the limit. Never convert trials into direct work by assuming N times generation count.

Termination may be driven by a problem's solved predicate, an iteration/epoch limit, or the typed evaluation cap. Packed optional stopping also includes convergence and trial/stagnation controls. Initial observations and completed-cycle conventions differ by mode. A zero-generation typed run can still initialize and evaluate. See `OptimizationConfig`, `TerminationReason`, `MainSimulator`, `ConvergenceChecker` and `DoneChecker`.

## Fitness, statistics and diversity

Raw objective and selection-adjusted fitness must be distinguished. `ObjectiveStatistics` computes a snapshot of cached raw scores: direction-aware best and worst, mean μ=Σxᵢ/n and sample deviation s=√(Σ(xᵢ-μ)²/(n-1)), with zero for n=1. For scores 1,3,5 in minimization, best=1, worst=5, mean=3, sample deviation=2. The returned best-ever candidate is not necessarily the best in the current population. Packed online/offline, raw/adjusted scores and best-set archives use their own semantics. The synchronous typed observer does not create a default history store, add objective evaluations or consume RNG; the caller may store snapshots. Its exceptions propagate.

Premature convergence means a population loses useful variation before it finds satisfactory solutions. Diversity metrics illuminate, but do not by themselves prove, search quality:

- Hamming distance counts unequal bit positions. `1100` and `1010` differ at two of four positions; normalized distance is 0.5. Mean pairwise normalized distance can be computed across distinct population slots.
- Binary locus entropy is `-p log2(p) - (1-p) log2(1-p)`, with zero terms defined by continuity. It is 1 bit when p=0.5 and 0 when fixed. Average across loci describes marginal variation, not all joint dependencies.
- Random immigrants inject random candidates. Consensus replacement compares to the bitwise-majority genome, using strict threshold comparison; the legacy name `crowding` is an alias, not deterministic crowding.
- Fitness sharing adjusts selection scores using Hamming niches to reduce crowd concentration; raw evaluations remain separate.
- Deterministic crowding pairs parents, matches offspring to parents by similarity and admits strictly improving competitors. JSGA's simulator integration is restricted to supported packed MaxOnes settings. The low-level experiment harness can use additional objectives without implying configuration support.
- `island_model` partitions and merges a single generation. `persistent_islands` keeps distinct populations and independent RNGs across epochs and migrates frozen copies around a ring; it is sequential, not proof of parallel execution. Supported persistent mode is packed MaxOnes with a restricted operator/configuration set. See [examples](03-problems-and-examples.md) and the original evolution guide index.

## Schema and DPE

A schema is a pattern over bits and wildcards, e.g. `1*0*`. Its order is the count of fixed positions (2); defining length is distance between extreme fixed positions (2 using zero-based indices 0 and 2). A classic schema-theorem expression under simplified fitness-proportionate selection, single-point crossover and independent bit mutation is a lower-bound expectation for schema survival, not a guarantee of convergence or an exact model for every JSGA policy. `SchemaAnalyzer` tracks specified schemas; do not infer proof of Holland's theorem from counts.

DPE means **Dynamic Parameter Encoding**. A bit segment represents an encoded parameter; a base and scale map decoded integer values to parameter space. Gray coding arranges adjacent integer encodings to differ by one bit: binary 0,1,2,3 maps to Gray 00,01,11,10. DPE adapts encoding according to the configured implementation; segment endpoints, signs, bases, factors and frequency must match the problem. This is not parallel evaluation. See `DPEngine`, `DPEConfiguration`, `EncodeUtils`, `DecodeUtils` and `ParameterizedProblem`. Exact adaptive DPE restart is deferred; a checkpoint of bits alone is insufficient to reproduce changing encoding state.

## Randomness, checkpoints and reproducibility

Use the provided RNG, never hidden global randomness inside an operator. The typed runner owns a seeded `Random`; immutable solutions prevent accidental mutation of retained elites. The packed engine's supported restart restores serialized population and RNG state (including cached Gaussian). The separate persistent-island checkpoint carries additional island state and validates compatible configuration. Legacy restart does not reconstruct unsupported DPE, schema or stopping-history state; deterministic-crowding checkpointing and generic typed restart are not supported. Reproducibility requires more than a seed: same implementation, input, runtime, operators, execution path and output interpretation.

## Practical tuning workflow

Start small. Validate a known optimum or independent feasibility oracle. Choose the correct representation, specify objective direction, fix seeds and log budget. Change one design dimension at a time, compare distributions across paired seeds and equal work, examine failed runs, and separate solution quality from time/memory. Do not select one favorable run and call it general superiority. More on evidence in [Scientific evaluation](05-scientific-evaluation.md).
