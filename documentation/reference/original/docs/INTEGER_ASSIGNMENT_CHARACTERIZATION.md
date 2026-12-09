# Integer assignment characterization (P8-F)

Status: characterization only, submitted for independent review. No new representation is implemented. Phase 8 remains open. ADR 0002 records independent acceptance of the decision (bounded integer assignment, 26/39), not implementation.

Starting point: accepted P8-E-R1 at `733e5eae41aa146411e9a1a97e37daf86ab0c8e4`.

## Consumer contract

Both consumers use `List<Integer>` genomes. The operator logic is duplicated in each class; no shared helper exists.

| Behavior | GraphColoringProblem | BinPackingProblem |
|---|---|---|
| Encoding | list of length `vertices` | list of length `n` (item count) |
| Domain | 0..3 inclusive (4 colors) | 0..n−1 inclusive |
| Initialization | `nextInt(4)` per vertex, in order | `nextInt(n)` per item, in order |
| Crossover | `nextBoolean()` per position; `true` selects the first parent | same |
| Mutation | `nextDouble()` per position; if draw `<` rate, then `nextInt(4)` | same, with `nextInt(n)` |
| Objective (minimized) | `conflicts * (vertices + 1.0) + distinctColors` | `binsUsed + (n + 1.0) * totalOverflow` |
| Solved | `fitness <= 4.0` | `fitness == ceil(totalWeight / capacity)` (long arithmetic) |

Notes from source:

- Repeated values are valid. There is no permutation uniqueness check, no repair, no normalization and no canonical relabeling.
- Mutation may redraw the existing value.
- Validation runs before any RNG use. Invalid inputs throw `IllegalArgumentException` and consume no draws.
- Returned lists are immutable. Constructors copy the edge list (graph) and clone the weights (bin).
- Long load and overflow arithmetic is used in bin packing.
- `GeneticAlgorithm.run()` draws in this order: `new Random(seed)`, population initialization, then for each child two tournament picks (`nextInt(size)` per candidate), `nextDouble < crossoverRate`, optional crossover, then mutation. Termination is checked per generation.

Assignment validity is distinct from feasibility. A valid assignment can still have conflicts or overflow.

## Observed (not guaranteed) behavior

- Direct operator rates are not validated by these consumers. Negative, greater-than-one, NaN and infinite rates follow Java comparison semantics. The runner rejects invalid configured rates. The test `directRateOutsideUnitIntervalFollowsObservedComparisonSemantics` characterizes this and is not an API guarantee.
- The graph solved predicate `fitness <= 4.0` accepts a conflicting two-vertex graph (`1 * 3 + 1 = 4`). This is recorded as observed behavior. It is not repaired and not advertised as a mathematical guarantee (`graphSolvedPredicateBoundary`).
- Bin packing `fitness == lowerBound` is exact only under the long-arithmetic lower bound. Unused labels do not count (`binExactFitIsSolvedAndUnusedLabelsDoNotCount`).

## Test coverage

Operator characterization: `src/test/java/com/rafaelgpq/jsga/optimization/problems/IntegerAssignmentOperatorCharacterizationTest.java` (29 tests). Uses a test-local strict `ScriptedRandom` that asserts the exact sequence of `nextInt`, `nextBoolean` and `nextDouble` calls, their bounds, and that no draws are left unused. Unexpected RNG methods fail the test.

Covered scenarios include:

- initialization order, endpoints, repeated values, singleton graph (still 4 colors), singleton bin (bound 1);
- uniform crossover with all-true, all-false, equal parents and repeated genes;
- mutation at rates 0, 1 and intermediate, at equality, same-value redraw, and singleton bin;
- invalid input rejection before RNG use (null, wrong length, null element, negative, upper bound);
- constructor validation and defensive copies;
- immutability of returned lists;
- hand-computed objective fixtures and long-arithmetic bin packing.

Run characterization: `src/test/java/com/rafaelgpq/jsga/optimization/problems/IntegerAssignmentRunCharacterizationTest.java` (7 tests). Uses the public `GeneticAlgorithm.solve` with a counting decorator. Expected values were captured from the frozen production implementation and pinned as literals. Fitness and statistics are compared as raw IEEE-754 bits.

Run-level test names:

- `graphDefaultRunSeed42IsPinnedWithOrderedStatistics`
- `graphBudgetRunSeed42IsPinnedWithOrderedStatistics`
- `graphZeroGenerationRunsReturnInitialPopulationBest`
- `graphDefaultAndBudgetRunsForSeeds2026And987654321ArePinned`
- `binPackingDefaultRunsArePinned`
- `binPackingZeroGenerationAndBudgetRunsArePinned`
- `repeatedRunsWithFreshStateAreIdentical`

Total new executed tests: 36 (29 operator, 7 run). Two new suites.

## Fixtures and results

- Graph: complete 4-partite K(3,3,3,3), 12 vertices, 54 edges. The denser fixture was chosen because the earlier 8-vertex ring was solved at initialization for seeds 42 and 2026. That exploratory run is preserved as evidence, not discarded.
- Bin: weights `{7,5,9,3,6,4,8,2,5,6}`, capacity 15 (lower bound 4).
- Population 30, generations 60 (default), tournament size 3, crossover rate 0.8, mutation rate 0.1.
- Seeds: 42, 2026, 987654321. Scenarios: default, zero-generation, evaluation budget 100.

| Case | Termination | Generations | Evaluations | Best fitness |
|---|---|---|---|---|
| graph, seed 42, default | SOLVED | 10 | 320 | 4.0 |
| graph, seed 2026, default | SOLVED | 13 | 407 | 4.0 |
| graph, seed 987654321, default | SOLVED | 5 | 175 | 4.0 |
| bin, seed 42, default | SOLVED | 26 | 784 | 4.0 |
| bin, seed 2026, default | SOLVED | 6 | 204 | 4.0 |
| bin, seed 987654321, default | SOLVED | 10 | 320 | 4.0 |
| all six zero-generation | GENERATION_LIMIT | 0 | 30 | varies |
| all six budget | EVALUATION_BUDGET | 2 | 88 | varies |

Direct evaluate calls equal the reported evaluation count in every case. Full ordered statistics are pinned for graph seed 42 default (11 snapshots) and graph seed 42 budget (3 snapshots). The other cases pin the final result only.

## P8-F-R1 additions

- Operator tests: 29 original methods are kept unchanged. 10 gap methods were added to `IntegerAssignmentOperatorCharacterizationTest` for mutation-rate edges, invalid-assignment rejection, and draw-order checks.
- Run tests: all 18 seeded scenarios (2 consumers x 3 seeds x default/zero-generation/budget) run at least twice. Each execution builds fresh problem, runner, configuration and observer instances.
- Every scenario pins its complete ordered observer trace as test-local literals. Rows store completed generations, evaluations, and best/worst/mean/sample-stddev as raw IEEE-754 bits. The traces were captured from the sealed P8-F log and checked against a fresh external capture of the baseline JAR.
- The 7 original run-test method names and all 18 original result pins are preserved.
- Suite delta: 823 to 833 test identities (10 added, none removed). LINE coverage is unchanged (4046/65). BRANCH coverage rose from 2494/207 to 2496/205.

## P8-F-R2 additions

- Operator tests: the 39 existing methods (29 original plus 10 from R1) are unchanged. 4 authorized gap methods were added to `IntegerAssignmentOperatorCharacterizationTest` (bin all-true/all-false/equal-parent crossover, bin parent immutability after crossover, bin mutation input immutability, bin feasible packing above lower bound is not solved). Total 43 operator methods.
- Run tests: each of the 7 run methods now passes its independent literal expectations (solution, fitness bits, generations, evaluations, termination) to `assertRepeatedTrace`. Both fresh executions are checked directly against those literals, not only against each other. The redundant third run per case was removed.
- Scenario inventory: all 18 scenarios were executed twice by an external harness (36 executions, all matching their pinned literals). The inventory is in the external evidence root.
- Suite delta: 833 to 837 test identities (4 added, none removed), 96 suites. LINE coverage is unchanged (4046/65). BRANCH coverage is unchanged (2496/205).
- Production class entries (138) are byte-identical to the baseline.

## Limitations

- Each run scenario compares the full observer trace against literals. This is a characterization of current behavior, not an independent specification.
- The seed/draw-order sensitivity is covered at the operator level by the scripted-random tests. The runner creates its own `Random(seed)`, so a scripted runner-level check is not possible without changing production code.
- No timing claims. No broad benchmark.
- The bin default solved path (26 generations) covers multi-generation solving. The graph default solved path is exercised for seeds 42, 2026 and 987654321.

## Candidate design constraints for a later packet

- Fixed length, repeated bounded integers, and a per-consumer domain bound.
- Immutable ownership: copy on construction and return immutable lists.
- Opt-in adapters only. Existing `List<Integer>` APIs remain unchanged.
- RNG draw order and evaluation accounting must be preserved exactly.

## Trigger wording

The roadmap's Expression-specific generalization trigger is separate from the general one-consumer eligibility criterion. This document does not edit the authoritative roadmap.

## Non-goals

No new representation, no generic per-position domains, registries, new interfaces, operators, codecs, production changes, test changes outside the two new characterization classes, build changes, or dependency changes. No decision to introduce a generic per-position domain without demonstrated need.
