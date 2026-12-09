# Evolution and replacement policies in JSGA

## Current scope: explicit generational and steady-state replacement

Phase 6 is accepted and closed at `b55b24aa6a5a6f23687c1cb3b8c10f9a73f2836e`. P7-A introduced evaluated-solution and replacement contracts; P7-B wired named solveWithReplacement APIs. P7-C adds a deterministic one-child SteadyStateReplacement. Existing solve entry points keep the one-elite generational default, and binary behavior/persistence remain unchanged. The B and C sections below define the current integration and steady-state rules.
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

P7-A was standalone. The legacy solve entry points retain their fixed one-elite behavior and E_direct=N+G*(N-1). P7-B adds explicit replacement with policy-planned child counts, as specified below. Binary evaluation and persistence remain separate.

P7-B uses the exact planned child count consistently for evaluation-budget admission, parent-pick budgets, production and accounting. Configurable generational E is available only through solveWithReplacement; the existing solve overloads remain one-elite defaults.

P7-C implements the specified strictly improving first-worst steady-state alternative below. P7-D supplies runnable examples and the final Phase 7 integration gate. No unspecified replacement policy, full engine/GAlib unification or original-C equivalence is claimed.

Standalone P7-A contract tests cover finite wrappers, reference ownership, exact MIN/MAX survivors, zero/one/multiple elites, signed-zero ties, extreme/subnormal scores, invalid shapes, duplicate slots, immutable result structure and opaque solutions. Every valid standalone generational replacement call in those tests uses a Random guard that throws on any inherited draw. A 210-case grid independently fixes elite indices and child order for sizes 2..8, every permitted elite count, both directions, and ascending/descending/tied parent patterns.

## P7-B — accepted explicit runner wiring

The existing solve(problem, config), four-argument variation, five-argument selection, and six-argument observer entry points all keep the one-elite GenerationalReplacement default. Their public signatures, fixed seeded traces, direct evaluation counts, solved/limit ordering and unobserved numeric acceptance remain unchanged.

To select replacement explicitly, use the named APIs:

| API | Observation |
| --- | --- |
| solveWithReplacement(problem, config, crossover, mutation, parentSelection, replacementPolicy) | Disabled; no ObjectiveStatistics construction |
| Same arguments followed by Consumer<? super ObjectiveStatistics> | Required nonnull synchronous observer |

For example, supply new GenerationalReplacement<>(0) for no retained parent elites or new GenerationalReplacement<>(2) for two elites. OptimizationConfig gains no elite field and old solve overloads are not reinterpreted. The method name avoids ambiguity with an existing solve call whose sixth Consumer argument is null.

Required collaborators and problem metadata are validated before initialization. Initialization always evaluates the full configured N-member population and delivers the optional initial snapshot before its solved check. If already solved or maxGenerations=0, neither planning nor replacement is called.

For each otherwise allowed reproduction cycle, call offspringCount(N) exactly once. Its returned int M must be positive, but may exceed N for a custom overproduction policy. A nonpositive count or planner exception fails before parent preparation or child work; its validation precedes budget denial. Check a positive maxEvaluations budget using maxEvaluations-evaluations < M. An insufficient budget stops before score-list construction, mating preparation, child allocation, variation, replacement or an extra observation. The denied plan itself was called. Plan before allocating: even Integer.MAX_VALUE can be safely denied by a small budget.

An admitted cycle requests a fresh parent sampler with exactly 2L*M picks and directly evaluates M child slots. Crossover gates and mutation-at-zero semantics remain unchanged. Only after all child evaluations succeed does replace receive unmodifiable parent/offspring lists, the direction resolved for that run and the same run-owned Random used by initialization, mating and variation. GenerationalReplacement consumes no draws; a custom policy's documented draws are part of that run's stream. No RNG is supplied to the count planner and it must not evaluate or use hidden/global randomness.

The replacement result must be nonnull, have exactly N nonnull slots, and contain only exact evaluated-wrapper identities supplied in those parent/child inputs. Foreign solutions and equal-but-rewrapped records are rejected, preventing invented cached scores from entering the run. Repeated supplied slot identities are allowed; survivor selection is not required to be without replacement. Membership uses identity, never domain equality, hashing or formatting. The runner structurally copies the result before use, so later edits to an ordinary callback-owned result list cannot alter its population. Concurrent mutation and mutation of the underlying solution-score association remain outside the contract.

Every directly evaluated child participates in the best-ever result/solved check, even if replacement discards that child. The incumbent changes only on strict directional improvement, keeping first-on-tie semantics. The new population is the validated survivor population, not an automatic insertion of that incumbent. A no-elite or custom policy may therefore lose its current population best while the run still retains that candidate in OptimizationResult. A discarded solved child still yields SOLVED after the full batch, replacement and observation complete. This is distinct from ObjectiveStatistics, whose best/worst/mean/deviation describe only the actual survivors.

After valid replacement, increment completed generations, deliver the optional survivor snapshot, then check solved using the best-ever direct score. Solved wins at that boundary; an unsolved generation limit wins before planning a further cycle. Successful observed runs still deliver G+1 snapshots. For admitted counts M1..MG, E_direct=N+sum(Mg). Fixed generational elite count E gives N+G*(N-E). The old one-elite formula remains the E=1 default. Hidden objective calls inside user operators, policies, observers or the objective are not universally metered.

Planner, selection, child, replacement, snapshot or observer failures propagate. No partial OptimizationResult or partial-generation snapshot is published; earlier snapshots remain valid. A replacement failure occurs after its admitted children have already been evaluated. No rollback or attempted-call result ledger is promised. Legacy and explicit unobserved paths do not acquire optional snapshot numeric restrictions.

P7-C adds the strictly improving, first-worst, one-child steady-state policy below. P7-D remains the examples/integration/final Phase 7 gate. Generic checkpoints, configurable stopping families, full engine/GAlib unification and original-C equivalence are not added here.

## P7-C — accepted deterministic one-child steady-state replacement

SteadyStateReplacement<S> is a stateless ReplacementPolicy selected through the existing solveWithReplacement APIs. It adds no runner method, configuration field or change to any legacy solve default. new GenerationalReplacement<>() remains the default for all solve calls.

For every valid N>=2, offspringCount(N) returns exactly one without allocating by N. replace requires nonnull parent and offspring lists, direction and run Random, valid N, exactly one nonnull child slot, and no null parent slots. EvaluatedSolution already enforces finite raw scores and nonnull solutions. Structural snapshots protect list ownership; solutions and wrappers are not deep-cloned.

The victim is the first worst parent slot in original population order. Under MINIMIZE it has the largest cached raw score; under MAXIMIZE it has the smallest. Strict directional comparisons preserve first-on-tie order, including signed zeros. The child is accepted only if its cached score is strictly better than that victim's score. An equal child, including an opposite-sign zero, is rejected. A better-than-worst child need not improve the current best to be accepted.

On acceptance, the child occupies only the victim's original index. Every other parent keeps its original position and wrapper identity. On rejection, all parent slots remain in their original order. Return a complete, structurally unmodifiable N-member list in either case. Repeated references remain slots and are not deduplicated. No sorting, objective call, RNG draw, retained run state or domain equality/hashing/formatting occurs.

| Direction | Parents | Child | Result |
| --- | --- | --- | --- |
| MIN | p0:4, p1:1, p2:4, p3:2 | c0:3 | c0, p1, p2, p3 |
| MIN | Same parents | c0:4 or c0:5 | p0, p1, p2, p3 |
| MAX | p0:1, p1:4, p2:1, p3:3 | c0:2 | c0, p1, p2, p3 |
| MAX | Same parents | c0:1 or c0:0 | p0, p1, p2, p3 |

The inherited P7-B runner plans M=1, requests two parent picks, directly evaluates one child and then applies replacement. Rejection does not undo that evaluation or skip the completed cycle. For G completed cycles the direct ledger is N+G, and an observed successful run emits G+1 snapshots. A rejected cycle can have identical fitness metrics to the preceding snapshot while generation/evaluation metadata advances. No automatic stop-on-rejection or stagnation policy is added.

For N=4, cap=7 and maxGenerations>3, exactly three one-child cycles fit and the next plan is denied: G=3, evaluations=7, EVALUATION_BUDGET. With the default one-elite generational policy the same cap fits one three-child cycle instead. Equal cycle counts are therefore not equal objective work across policies. Report direct evaluations as well as cycles; hidden local-search/callback work may require separate timing. These fixtures are contract examples, not performance benchmarks or convergence guarantees.

Zero-generation, initial-solved, solved/limit tie precedence, shared RNG ownership, cached-score observations, best-ever tracking, failure boundaries and binary behavior remain the accepted P7-B rules. The supplied Random is required but unused and unretained by this policy. Fresh seeded observed/unobserved TSP and continuous runs are checked across all four mating policies. The unit grid independently fixes victim indices and accepted/rejected output identities in 126 cases.

P7-C is accepted at `4122e2d49fd58753464fa5624897c081b0f702e3`. P7-D is the examples/integration/final Phase 7 gate. This is one precisely defined JSGA steady-state variant, not every possible steady-state algorithm or verified original-C/GAlib behavior. No tournament victim choice, probabilistic acceptance, replacement fraction, archive injection, new persistence or full engine unification is added.

## P7-D — runnable examples and final integration gate

[REPLACEMENT_EXAMPLES.md](REPLACEMENT_EXAMPLES.md) contains a complete public-JAR example with generational E=0/1/2 and deterministic one-child steady-state. It reports actual direct evaluations and completed cycles separately, demonstrates unused evaluation-cap remainders, and retains the distinction between current population observations and the best-ever result. Its small fixtures do not constitute comparative benchmarks.

The gate leaves all Java source, tests, old example blocks, binary behavior, fixtures, build inputs and thresholds unchanged. It performs a configured clean verify, inspects fresh XML/gates, compiles the new example and both existing permutation-guide programs against only the built JAR, and runs exact-output checks in two repeated English/US JVMs and a German/DE JVM. A separate external consumer checks MIN/MAX slot ordering and ties, RNG ownership, admission/counts, discarded best-ever candidates, solved/limit precedence and all four prepared parent selectors across typed TSP, N-Queens, VRP and continuous runs. Repeated observed/unobserved runs must preserve result/trace/RNG behavior; legacy solve remains the one-elite default.

See [the Phase 7 review report](phase-reports/phase-7-evolution-policies-review.md) for actual gate commands, current measurements and limits. Passing this gate submits Phase 7 for review; it does not self-accept the phase or start Phase 8. Generic checkpoints, additional representation families, diversity/islands, Java 17 runtime certification, release benchmarks, original-C parity and full engine/GAlib unification remain separately scoped work.
