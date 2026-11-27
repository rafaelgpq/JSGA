# Evolution and replacement policies in JSGA

## Current scope: P7-A standalone contracts

Phase 6 is accepted and closed at `b55b24aa6a5a6f23687c1cb3b8c10f9a73f2836e`. P7-A adds standalone evaluated-solution and replacement-policy types. It does not wire a replacement policy into GeneticAlgorithm and does not change any existing solve overload, configuration, evaluation budget, observation, binary simulator or checkpoint behavior. Custom replacement is not yet selectable through solve. Runner wiring is the next packet, P7-B.

Parent selection chooses mating inputs. Replacement chooses the next population from already evaluated parent and offspring slots. The two operations have different contracts and do not share a single selection interface.

## EvaluatedSolution: cached raw score and reference ownership

`optimization.EvaluatedSolution<S>` is a Java record with `solution()` and `fitness()` accessors. Construction rejects a null solution or a nonfinite raw objective score. Finite extremes, subnormals and signed-zero bits are retained. Construction does not invoke the objective.

The record is an immutable wrapper around a solution reference and its cached score, not a deep copy of S. Callers must preserve that association and treat solutions as immutable while the wrapper is in use. It cannot detect a later mutation that invalidates the score. The wrapper's generated value equality is not a survivor tie rule: replacement uses ObjectiveDirection comparisons, under which signed zeros tie.

Population entries are slots, not a uniqueness set. The same wrapper or solution may appear more than once. Duplicates are not removed, and their presence does not reduce the planned offspring-slot count.

## ReplacementPolicy contract

`optimization.replacement.ReplacementPolicy<S>` exposes:

- `int offspringCount(int populationSize)`: the exact number of child slots needed by that policy for the given population size.
- `List<EvaluatedSolution<S>> replace(List<EvaluatedSolution<S>> parents, List<EvaluatedSolution<S>> offspring, ObjectiveDirection direction, Random random)`: a complete, structurally unmodifiable survivor list, using cached raw scores.

The caller owns objective evaluation, RNG state, best-ever tracking, stopping and observations. A policy uses only the supplied run-owned Random when its documented rule needs randomness; it must not own a hidden generator or use a global stream. GenerationalReplacement below requires a nonnull supplied Random but consumes no draws and does not retain it.

This is a standalone selection-of-survivors contract, not an evaluation service, variation pipeline, automatic cache invalidator, history store or complete GA loop. Concrete policies must define their counts, ordering, tie handling, validation and random-draw behavior. No universal deep copy or whole-library thread-safety guarantee is implied.

## Deterministic generational replacement

`new GenerationalReplacement<S>()` defaults to one elite. `new GenerationalReplacement<S>(E)` configures a fixed elite-slot count, exposed by `getEliteCount()`.

For parent size N:

| Item | Rule |
| --- | --- |
| Population size | N >= 2 |
| Elite count | 0 <= E < N |
| Required child slots | M = N - E, always at least one |
| Elite prefix | Best E parent slots by raw objective direction, best first |
| Parent-score ties | Preserve original parent order, including +0.0 versus -0.0 |
| Child suffix | All supplied M child slots, in supplied order |
| Final size | Exactly N |
| Inputs | Never structurally modified |
| Output | Structurally unmodifiable; wrappers and solutions retained by reference |
| Objective calls / RNG draws | None |

A negative E is rejected in the constructor. Population-dependent constraints are checked by offspringCount and replace. An all-elite population E=N is intentionally rejected, as is E>N, so every valid plan requires positive offspring progress. The planning method supports large int counts without allocating a population.

replace requires nonnull parent/offspring lists, direction and Random, rejects null slots, and requires exactly M offspring. Lists are structurally snapshotted before survivor construction. Existing EvaluatedSolution construction enforces finite scores and nonnull solution references. A concurrent mutation of caller-owned lists or solutions is outside this contract; structural copying is not synchronization.

E=0 returns only children. E=1 preserves a linear scan over parents, keeping the first strictly best slot. E>1 stably orders parent slots by strict directional comparisons. Comparisons do not subtract scores and do not use Double.compare to distinguish signed-zero ties. The policy stores only its immutable E setting and can be reused across populations and objective directions.

This rule is generational replacement, not best-N truncation from the union of parents and children, and not steady-state replacement. Poorer children still replace nonelite parents. Children are not sorted, filtered or evaluated for acceptance; the best-ever incumbent remains a caller/runner responsibility.

## Literal examples

Names below identify population slots; their numbers are cached raw scores.

| Mode | Parents | Children | Result |
| --- | --- | --- | --- |
| Default E=1, MIN | p0:4, p1:1, p2:3, p3:2 | c0:10, c1:8, c2:9 | p1, c0, c1, c2 |
| Default E=1, MAX | p0:4, p1:1, p2:3, p3:2 | c0:-10, c1:-8, c2:-9 | p0, c0, c1, c2 |
| E=2, MIN | p0:5, p1:1, p2:5, p3:1, p4:4 | c0:100, c1:-100, c2:60 | p1, p3, c0, c1, c2 |
| E=2, MAX | Same parents | Same children | p0, p2, c0, c1, c2 |
| E=0, either direction | Any valid four parents | c0:100, c1:400, c2:200, c3:300 | c0, c1, c2, c3 |

Signed-zero parent ties retain their input order; input signs are not canonicalized. An unmodifiable returned list does not make an arbitrary mutable solution object immutable.

## Compatibility and next packets

No current runner consumes ReplacementPolicy in P7-A. The existing runner still uses its fixed one-elite behavior and E_direct = N + G*(N-1), its existing solved/limit precedence, the supplied parent-selection contracts and opt-in observation timing. Binary evaluation and persistence remain separate.

P7-B will define the explicit runner entry point and wire replacement while preserving all legacy defaults. It must plan the exact number of direct child evaluations and parent draws before admitting a generation, then use the plan consistently. The standalone M=N-E rule is not a claim that current solve already supports configurable E.

P7-C will scope a justified steady-state alternative with explicit acceptance, victim, tie and count rules before implementation. P7-D is the planned examples/integration/final Phase 7 review gate. These are intended steps, not a promise that unspecified policies or full engine/GAlib unification are implemented.

Contract tests cover finite wrappers, reference ownership, exact MIN/MAX survivors, zero/one/multiple elites, signed-zero ties, extreme/subnormal scores, invalid shapes, duplicate slots, immutable result structure and opaque solutions. Every valid replacement call uses a Random guard that throws on any inherited draw. A 210-case grid independently fixes elite indices and child order for sizes 2..8, every permitted elite count, both directions, and ascending/descending/tied parent patterns.
