# Algorithm workbook — mathematics, design and interpretation

[Home](../README.md) · [Concepts](02-user-guide.md) · [Advanced examples](07-advanced-examples.md)

The following hand calculations illustrate the contracts in the retained implementation. They are not claims of new experiments. Refer to the actual source and API for numerical precision, validation order and RNG consumption.

## 1. From a mathematical problem to a Java contract

Choose a solution set, a feasible subset and a finite objective. A candidate should have a stable interpretation after evaluation. In the typed runner, keep solutions immutable; cached scores belong to the particular evaluated candidate. A minimization objective of −number of one bits gives the same preference as maximizing the number of ones, but the raw reported score has a different sign. Never compare these raw scores across directions without making that conversion explicit.

**Exercise:** represent a route using `Permutation.of(0, 2, 1, 3)`. For the unit square in [PermutationTour](../examples/PermutationTour.java), the route has two diagonal and two unit edges, so its cost is 2 + 2√2. A cyclic traversal around the perimeter costs 4. The representation forbids duplicates but does not itself enforce the city's numbering universe; the problem does. In an integer assignment, repeated integers may be valid and can encode several jobs assigned to the same machine. Do not use a permutation crossover for this second domain.

## 2. Selection probabilities, ties and pressure

The packed selectors use selection fitness (which can be adjusted), with smaller values preferred. `FitnessWeights.forObjective` first scales finite scores by maximum absolute magnitude; then for minimization the raw weight is `(maximum − scaled score) / range + 1e-12`. For maximization the numerator is `scaled score − minimum`. Equal scaled scores use uniform raw weights. Finally divide by the sum. Scaling avoids overflowing the range when finite scores have very large opposite signs.

For scores 2, 4, 6 under minimization, ignore the tiny positive floor for this hand calculation. The resulting approximate probabilities are 2/3, 1/3, 0. Roulette draws a fresh pointer per target slot. SUS uses one uniform offset and evenly spaced pointers. For three draws and an offset 0.1, the points are approximately 0.1, 0.433, 0.767: the first candidate is copied twice and the second once. The actual worst candidate has a small positive probability, not exactly zero.

Rank selection in the packed implementation sorts by fitness, assigning N through 1 as weights. Ties retain source order, not necessarily equal weights. Tournament pressure is a fraction in (0,1]; with 10 source slots and pressure 0.21, three distinct indices are sampled for each tournament. Strict comparison retains the first sampled winner on a tie. Winners may repeat across independent tournaments. The typed selection APIs have their own preparation and RNG contracts; do not assume every detail is identical.

See `selection/FitnessWeights.java`, `TournamentSelector.java`, `RankSelector.java`, `RouletteSelector.java`, `StochasticUniversalSamplingSelector.java` and their test families. The [developer API](../../api/developer/index.html) describes the concrete implementations.

## 3. Mutation, crossover and representation invariants

A bit-flip changes a binary allele. A packed genome may contain padding in its last byte; only logical bits belong to the domain. A permutation swap instead exchanges two distinct positions, preserving all identifiers. JSGA's typed `SwapMutation` rate is a per-invocation probability of one swap, not an independent probability for each position. Size below two or zero rate consumes no random draws; a successful gate consumes two bounded index draws after the probability draw. A Gaussian variation is different again: its scale and bounds belong to the actual real-valued problem/operator contract.

Ordered crossover (OX) preserves a segment and fills the other positions in cyclic order from the second parent, skipping already copied values. PMX instead uses the segment correspondence to resolve duplicates. Both need compatible identifier sets. Refer to the [permutation design guide](../reference/original/docs/PERMUTATION_GUIDE.md) for exact cut conventions and examples. Try the verified TSP example with each operator while retaining the same seed and budget. This is a learning comparison, not a superiority test.

## 4. Evaluation budgets and replacement

For typed population size N and E elite slots, a full generational cycle evaluates N−E children. With N=24 and E=1, 254 evaluations allow the initial 24 plus ten full batches of 23. A one-child steady-state policy can complete 230 cycles under that same cap. If the remaining budget cannot admit the entire next batch, the engine stops instead of partially applying it. An already solved initial population may stop earlier. A direct evaluation ledger is not an accounting of all work inside user callbacks.

The steady-state policy accepts a child only if strictly better than the first worst parent. For minimization parents [3,8,8,5], child 7 replaces index 1, whereas child 8 is rejected. The rejected child still consumed an evaluation. Generational replacement with one elite keeps score 3 and admits all three supplied children, even if they have worse scores. Best-ever reporting is not identical to current population reporting. The packed gap fraction is another mechanism: `floor(gap × N)` selected slots are mixed with remaining parent copies. Do not treat the gap as the typed elite count.

## 5. Diversity, schemas and evolutionary interpretation

Hamming distance counts differing positions. For 10110 and 10001 it is 3, normalized to 0.6 over five loci. Marginal binary entropy at a locus with one-bit frequency p is `−p log2(p) − (1−p) log2(1−p)`, with zero terms defined as zero. At p=0.5 it is one bit; at p=0 or 1 it is zero. A mean of locus entropies is not the joint entropy of complete genomes. Duplicate count, marginal entropy and pairwise distance answer different questions.

A schema such as `1#1##` has order two (two fixed positions) and defining length two (distance from first to last fixed locus). A candidate `10110` matches it; `10010` does not. The schema theorem is a theoretical statement under specific assumptions, not a guarantee that an arbitrary schema increases every generation. The schema report is an observation of the actual configured run; it does not establish causation or optimality. See [schema example](07-advanced-examples.md) and [compatibility guide](../reference/original/docs/GAUCSD_COMPATIBILITY.md).

Deterministic crowding pairs parent and child candidates by distance and uses competitive replacement within those pairs. Fitness sharing changes selection fitness to reduce crowd dominance. Random immigrants introduce candidates. Persistent islands maintain separate populations/RNG state and exchange migrants at specified boundaries; the older transient island strategy is not interchangeable. These techniques address loss of diversity but may cost objective work or slow exploitation. Compare solution quality at matched budgets and report failure cases. [Scientific evaluation](05-scientific-evaluation.md) contains the observed finite-sample evidence.

## 6. Reproducibility and software engineering

Seed equality is necessary for some comparisons but not sufficient across different algorithms, RNG consumption paths or mutable callbacks. Archive exact source, JDK, input, seed, raw outputs, objective accounting, and supported checkpoint format. The restart example asserts equality of 15 boundary records and final checkpoint bytes for the supported persistent-island mode. It is not a promise that arbitrary DPE or user-defined objects can resume exactly.

When extending the API, first write a small independent oracle (a known optimum, exhaustive tiny domain, or feasibility check), then unit tests for operators and invalid inputs, then a consumer example using the compiled JAR. Measure before optimizing. Keep comments tied to actual implementation and distinguish public contracts from private implementation details. The [deferred-work manager](../maintainer/MISSING-JSGA-FEATURES-PROJECTS-MANAGER.md) is the starting point for future development, not a list of features to implement during documentation.
