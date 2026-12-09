# JSGA modernization and GAlib-inspired enhancement specification

## Instructions to Copilot Auto

This document is the authoritative implementation specification for the JSGA repository. Read the entire document before editing any file. Inspect the actual repository and reconcile this specification with the current code; existing source is authoritative for filenames and behavior, while this document is authoritative for goals, constraints, ordering, and acceptance criteria.

**Do not implement all phases in one run.** Execute exactly one approved phase at a time. At the end of each phase, run its complete gate, produce the required phase report, and stop for human review. Do not begin the next phase automatically.

If the repository differs materially from the reviewed JSGA(5) snapshot and the earlier JSGA(4) observations, report the difference before making assumptions. Never discard user changes, rewrite Git history, use destructive Git commands, or edit generated build output.

## Current checkpoint and execution order — October 5, 2026

This revised handoff includes every phase and supersedes the older seven-phase execution summary. The historical phase labels are retained for traceability; use the dependency order below, not numerical sorting.

### Latest review evidence

Copilot reports 247 passing tests and restored compilation. Treat that as a reported result until reproduced with `./mvnw clean verify`. The independent review attempt could not resolve the JaCoCo plugin because Maven Central DNS/network access failed before compilation; this establishes neither a test failure nor a successful build.

Source review confirms corrected `MainSimulator` selection/gap call sites and injected randomness in `GapHandler`. However, `RankSelector` and `StochasticUniversalSamplingSelector` still call `RandomUtils.nextDouble()` instead of the supplied `RandomGenerator`. Do not describe the selection randomness migration as complete. Passing the global singleton as the test argument can conceal this defect.

The index-array `GapHandler.applyGap` overload also needs an explicit nonnull RNG check, consistent with the population overload; cover a population of size one, where no shuffle draw occurs.

### Immediate bounded task: reconcile the checkpoint

1. Inspect Git status and the actual source; preserve all unrelated changes.
2. Reproduce `./mvnw clean verify` and record test count, skipped tests, failures, line coverage, and branch coverage. Do not disable coverage to claim completion.
3. Locate existing compatibility documents/tests. Record missing evidence; do not infer GAucsd equivalence from test count.
4. Complete Phase 0A if missing, using documentation-only changes. Baseline repairs already made are historical facts; do not undo them to imitate an earlier order.
5. In a separate bounded baseline follow-up, fix Rank/SUS to consume the supplied RNG, remove their unused global imports, and validate both GapHandler overloads consistently. Preserve the algorithms and random draw order. Capture existing golden fixtures before these corrections where possible.
6. Add independent/scripted-RNG tests to `FitnessWeightedSelectorTest` or dedicated `RankSelectorTest` and `StochasticUniversalSamplingSelectorTest` if the existing test becomes unwieldy. Assert draw consumption and exact selections. Use a separate global generator and show its state cannot determine selections. Update `GapHandlerTest` for null/boundary cases.
7. Record this as a randomness-ownership correction; it preserves behavior when the same generator was previously supplied but intentionally fixes behavior when a different generator is passed. Do not hide that distinction.
8. Complete Phase 0B before broad RNG migration or feature work. Stop after each phase for review as specified below.

Do not add `RunRandom` automatically. Prefer a directly run-owned generator unless a facade has a demonstrated responsibility such as state snapshot ownership. Before extracting `StatefulRandom`, characterize sequence, draw accounting, serialization/versioning, and cached Gaussian state. Keep compatibility with existing checkpoint formats or provide a documented versioned migration.

### All-phase checklist

| Order | Phase | Prerequisite | Expected deliverable |
| --- | --- | --- | --- |
| 1 | 0A: Preservation specification | Source inventory | GAucsd behavior map, allowed differences, fixture plan, ADR |
| 2 | 1: Green baseline and bounded follow-up | 0A; retain existing repairs | Verified build, selectors consume supplied RNG, targeted regression tests |
| 3 | 0B: Executable compatibility | Green baseline | Permanent exact fixtures, generation/golden-run and checkpoint tests |
| 4 | 2: Run-scoped randomness | 0B | Independent reproducible runs and state/restart tests |
| 5 | 3: Minimum shared contracts | 2 | Typed operators, objective direction, defensive-copy contracts |
| 6 | 4: Permutations and TSP | 3 | Immutable permutation/domain, OX, PMX, swap, explicit 2-opt, TSP tests |
| 7 | 5: VRP and N-Queens | 4 | Shared permutation reuse; optional operators only with evidence |
| 8 | 6: Evaluation/scaling/stopping | Stable consumers; approved need | Consistent raw objectives, derived weights, exact evaluation budgets |
| 9 | 7: Evolution/replacement policies | 6; approved second policy | Characterized generational behavior; justified steady-state policies |
| 10 | 8: Other representations | Shared contracts; per-family approval | One consumer-backed representation at a time |
| 11 | 9: Diversity/crowding/islands | Stable lifecycle and RNG; approved need | Accurate names, justified distance, persistent sequential islands if included |
| 12 | 10: Release hardening | All included functional phases | Fair benchmarks, documentation, clean consumer and release checks |
| 13 | 11: Final optimization/refactoring | 10 correctness evidence | Measured improvements with preserved behavior and replay |

Decision-gated phases may conclude with a documented deferral rather than new classes. All required baseline and compatibility work remains mandatory. No finite roadmap or coverage percentage guarantees the absence of bugs; each gate supplies concrete evidence and reduces identifiable risks.

## Mandatory review with ChatGPT after every phase

Rafael wants to return to this conversation with a fresh JSGA ZIP after every phase. This is a required implementation checkpoint, including baseline follow-ups, conditional phases, and final optimization. Copilot must not automatically continue to the next phase.

### Copilot's end-of-phase steps

1. Complete only the currently approved phase and run its required verification gates.
2. Write `docs/phase-reports/phase-<id>-completion.md` using the report template below. Include exact commands/results, changed production and test files, coverage, behavior changes, compatibility evidence, outstanding issues, and any blocked checks. Clearly distinguish reported results from verified results.
3. Identify the baseline and resulting commit hashes when available. Provide a diff summary and, where useful, a text patch. Do not invent a hash or require a commit if unrelated user changes make one inappropriate.
4. Prepare a clean source ZIP containing the complete current project, source/tests/resources, Maven Wrapper and configuration, documentation, phase report, compatibility fixtures, and relevant readable test/coverage summaries. Include attribution/license files. Exclude Git metadata, IDE/build output, operating-system archive metadata, credentials, private configuration, and unrelated personal files. Preserve the contents of the working repository; exclusions apply to the review archive.
5. In the report, state exactly which phase was completed, which baseline was used, and the suggested next phase. If verification was blocked, report the phase as blocked or partially completed rather than complete.
6. Stop. Tell Rafael to upload the ZIP and report in this conversation for ChatGPT review. Do not implement the next phase while awaiting review.

Suggested archive names: `JSGA-Phase-0A-Review.zip`, `JSGA-Phase-0B-Review.zip`, `JSGA-Phase-2-Review.zip`. For follow-up fixes, use a revision suffix such as `JSGA-Phase-2-Review-r2.zip`.

### Rafael's upload message

Use this message with each archive:

> Please review the attached JSGA ZIP for Phase <id/name> against this implementation specification and the previous accepted baseline. Check the implementation, affected files and tests, GAucsd preservation, randomness and checkpoint behavior where applicable, and all phase acceptance criteria. Identify blockers and required fixes. Tell me whether the phase is ready for my approval before Copilot begins the next phase.

Upload the current handoff specification too if the conversation or its files are unavailable. Upload the last accepted source ZIP when needed for comparison. Do not rely on the reviewer retaining earlier attachments indefinitely.

### Expected ChatGPT review

The review should establish what changed, inspect implementation and test quality, attempt the appropriate build/tests where the environment permits, check phase scope and compatibility, and report findings by severity with concrete files and suggested corrections. A passing test count alone does not establish acceptance.

The conclusion should be one of:

- **Ready for Rafael's approval:** required evidence supports the phase gate; no unresolved blocker.
- **Changes required:** concrete defects or missing acceptance evidence must be corrected in the same phase and a revised ZIP submitted.
- **Verification blocked:** an environmental or evidence limitation prevents a reliable acceptance decision; state what must be supplied or rerun.

ChatGPT must distinguish source inspection, independently executed checks, and Copilot-provided evidence. It must not promise bug-free software or claim checks passed when dependencies or tools prevented execution.

### Rule for starting the next phase

Review feedback does not itself authorize unrelated changes or the next phase. Rafael decides when to approve advancement. Copilot may start the next phase only after Rafael explicitly communicates that approval and any conditions. If review requires fixes, remain in the current phase, implement the bounded corrections, repeat verification, and submit a revised ZIP. Even when a phase is deferred, document the reason and obtain Rafael's acceptance of that deferral.

## 1. User objectives

The user wants JSGA to become a high-quality, reproducible Java genetic-algorithm framework while preserving and strengthening its GAucsd foundation. Selected capabilities inspired by GAlib may be added only when they make architectural and practical sense.

Primary objectives:

1. Preserve the GAucsd-derived binary genetic-algorithm behavior; do not destroy or silently replace it.
2. Restore a clean compiling/tested baseline.
3. Remove global mutable randomness from modern execution while preserving deterministic replay and checkpoint state.
4. Prevent the legacy binary path and generic optimization path from developing contradictory semantics.
5. Support strongly validated permutation chromosomes for TSP, VRP, and N-Queens, including PMX.
6. Make objective direction, evaluation, selection, scaling, elitism, replacement, statistics, and stopping understandable and consistent.
7. Add steady-state, incremental, persistent islands, deterministic crowding, or additional representations/operators only after explicit need and evidence.
8. Maintain strict tests, documentation, checkpoint compatibility, attribution, and release hygiene.
9. After all approved functional phases are complete, perform a separate evidence-based optimization and refactoring phase.
10. Prepare a clean, credible public GitHub release—not merely a large catalog of classes.

Success is judged by correctness, reproducibility, compatibility, cohesion, and evidence—not by the number of algorithms implemented.

## 2. Known repository facts from the reviewed snapshot

The inspected project uses Java 17, Maven Wrapper, JUnit 5, Mockito, AssertJ, Make-It-Easy test builders, and JaCoCo with 95% line and 85% branch bundle thresholds. It does not use Lombok.

The snapshot contains:

- A GAucsd-derived packed-binary engine centered on `MainSimulator`
- A separate generic `optimization.GeneticAlgorithm` using `OptimizationProblem<S>`
- DPE, schema analysis, convergence, checkpoints, statistics, reports, selection, generation gap, elitism, binary crossover/mutation, and initialization
- Generic problems including TSP, VRP, N-Queens, continuous optimization, neural-network weights, symbolic regression, graph coloring, scheduling, knapsack, set cover, MaxSAT, MaxCut, and OneMax
- Existing permutation helpers in `OptimizationUtils`: random permutation, ordered crossover, and swap mutation
- `TspProblem`, `VehicleRoutingProblem`, and `NQueensProblem` using permutation-like `List<Integer>` solutions
- Historical JSGA(4) compilation blockers in RNG call sites; JSGA(5) repairs these calls, while Rank/SUS still use global draws
- Remaining production dependencies on global `RandomUtils`
- A `CrowdingStrategy` based on population-consensus similarity and random replacement, not classic parent-based deterministic crowding
- An `IslandModelStrategy` that partitions/rejoins a population rather than clearly maintaining persistent independently evolving demes

Verify these observations in the actual repository before acting.

## 3. Non-negotiable engineering rules

### 3.1 Preserve GAucsd behavior

- Do not delete the legacy packed-binary execution path.
- Do not remove DPE, schema analysis, checkpoint/restart, generation gap, elitism, convergence, reporting, or best-set behavior.
- Do not change existing defaults silently.
- Do not replace the legacy engine with the generic engine in one large rewrite.
- Extract shared concepts only behind characterization/compatibility tests.
- Keep new representations and policies opt-in until verified.

### 3.2 Keep scope evidence-driven

Before adding a class or algorithm, identify its concrete consumer/defect, why existing code is insufficient, the smallest abstraction, invariant owner, tests, persistence/config/reporting impact, compatibility impact, and benchmark evidence for any performance claim. If these cannot be answered, defer it.

### 3.3 Design standards

- Prefer composition over inheritance.
- Prefer immutable solutions/configuration and defensive copies at boundaries.
- Use constructor injection; avoid global service locators.
- Do not use Lombok.
- Use `java.util.random.RandomGenerator` in new randomized contracts.
- Keep raw objective values separate from derived selection weights/ranks.
- Keep parent selection separate from survivor replacement.
- Treat elitism as survivor preservation, not crossover.
- Fail fast on invalid configuration/representation pairings.
- Do not silently repair invalid offspring unless an explicit policy is configured and documented.
- Avoid representation `instanceof`/switch logic in the engine.
- Avoid factories that merely wrap constructors without a configuration need.
- Do not add a plugin registry, `ServiceLoader`, graph framework, composite-genome DSL, generalized ND arrays, or multiobjective engine without an approved real use case.

### 3.4 Repository safety

- Inspect `git status` before editing and preserve unrelated user changes.
- Never use destructive Git commands or rewrite history.
- Do not edit generated output.
- Do not commit `.idea/`, `.DS_Store`, `__MACOSX/`, nested `.git/`, `target/`, `jacoco.exec`, temporary checkpoints, credentials, or generated binaries.
- Use the Maven Wrapper.

### 3.5 License and attribution

- Preserve GAucsd notices where derived code requires them.
- Preserve GAlib attribution when translating/adapting its implementation.
- Do not copy GAlib GNU-derived example portions without deliberate license review.
- Prefer independently written Java implementations from documented algorithms where practical, while accurately acknowledging lineage.

## 4. Required phase workflow

At each phase start:

```bash
git status --short
./mvnw clean verify
```

If failure is expected in Phase 1, record the exact failure first. During work use focused tests; at completion run:

```bash
./mvnw clean verify
git diff --check
git status --short
```

Every phase report must include outcome, baseline result, changed files, preserved behavior, intentional behavior changes, GAucsd compatibility impact, exact test results/coverage, deferred work, risks/decisions, and the suggested next phase. Do not start that next phase.

## 5. Target conceptual architecture

The framework retains the GAucsd-compatible packed-binary path and adds typed permutation and justified vector/problem paths. These paths share semantic contracts where compatibility evidence permits extraction.

Unity of semantics matters more than forcing everything through one implementation. The legacy path may keep specialized DPE/schema/packing while sharing randomness ownership, objective direction, evaluation accounting, and reporting vocabulary.

Representation-independent concerns: ordinary parent selection, objective direction, evaluation accounting, scalar scaling, elitism/replacement comparison, termination, statistics, and reporting.

Representation-dependent concerns: initialization, structural validation, crossover, mutation, distance for diversity, checkpoint encoding, and some problem constraints/decoding/local search.

## 6. Phase 0A — GAucsd preservation specification

**Status:** Mandatory blocker. Inspect only; do not edit production code.

Create:

```text
docs/GAUCSD_COMPATIBILITY.md
docs/adr/0001-preserve-gaucsd-binary-engine.md
```

Map and classify every core behavior:

| GAucsd source | Expected JSGA area |
|---|---|
| `generate.c` | `MainSimulator` lifecycle |
| packed structures | model/population classes |
| `init.c` | manual/random initialization; document super-uniform status |
| `encode.c`, `decode.c` | encoding/decoding utilities and parameterized problems |
| `select.c` | SUS/selection weights; prove semantic relationship |
| `gap.c` | `GapHandler` |
| `mutate.c` | bit mutation/recombination |
| `cross.c` | two-point crossover/recombination |
| `elitist.c` | `ElitismHandler` |
| `evaluate.c` | evaluator/statistics/best-set behavior |
| `measure.c` | `MeasureEngine`, measurement utilities |
| `converge.c` | `ConvergenceChecker` |
| `dpe.c` | DPE classes |
| `schema.c` | `SchemaAnalyzer` |
| `best.c` | `BestSetManager` and output |
| `checkpt.c`, `restart.c` | checkpoint/restart package |
| `report.c` | reporting classes |
| `input.c`, `setflag.c`, `inset.c` | parser/configurator/constants/properties |
| `random.c` | current/future run-owned RNG |

Classify each as equivalent, intentional Java modernization, JSGA extension, known incompatibility, or unverified.

Plan readable fixtures under `src/test/resources/gaucsd/` and tests under `src/test/java/com/rafaelgpq/jsga/gaucsdcompat/`. Cover pure functions, scripted randomness, generation order, statistics, convergence, DPE, schema, generation gap, elitism, best-set, and checkpoints.

**Gate:** complete map, allowed-difference policy, fixtures/assertions, and compilation-blocker inventory; no production code changed; stop and report.

## 7. Phase 1 — Restore compilation and green baseline only

**Status:** Committed after Phase 0A approval.

Repair incomplete `RandomGenerator` call sites and directly related compilation failures using the current run generator. Likely affected: `MainSimulator.java`, `FitnessWeightedSelectorTest.java`, and other selector call sites found by search.

Do not add representations/operators, change selection/scaling, unify engines, redesign checkpoints, or perform unrelated cleanup.

**Gate:** `./mvnw clean verify` succeeds; test count/coverage recorded; no algorithm change; stop and report.

## 8. Phase 0B — Executable GAucsd compatibility baseline

**Status:** Mandatory before features/refactors.

Suggested tests:

```text
PackedBinaryCompatibilityTest
EncodingCompatibilityTest
SelectionCompatibilityTest
GenerationGapCompatibilityTest
MutationCompatibilityTest
TwoPointCrossoverCompatibilityTest
ElitismCompatibilityTest
EvaluationCompatibilityTest
MeasureCompatibilityTest
ConvergenceCompatibilityTest
DpeCompatibilityTest
SchemaCompatibilityTest
CheckpointCompatibilityTest
LegacyGenerationPipelineTest
LegacyGoldenRunTest
```

Required evidence: hand-calculated pure functions, scripted `RandomGenerator` operator results, tiny end-to-end generation fixtures, seeded current-JSGA golden runs, and uninterrupted versus checkpoint/resume equivalence. An original-C oracle is optional if it compiles reproducibly and remains test-only.

Verify the intended GAucsd-derived generation ordering around selection, mutation, crossover, elitism, DPE, evaluation, measurement, and checkpointing. Do not assume equivalence from method names.

**Gate:** all core behaviors mapped/tested/documented; golden fixture manifest versioned; checkpoint equivalence passes; no relevant unexplained item; full verification passes; stop and report.

## 9. Phase 2 — Run-scoped deterministic randomness

**Status:** Committed after Phase 0B.

Inventory `RandomUtils`, `new Random`, `Math.random`, shuffling, and random draws. Eliminate global mutable RNG dependence from modern execution while preserving seeded/checkpoint replay, including draw position and cached Gaussian state.

Use `RandomGenerator` in randomized contracts. A stateful instance may look like:

```java
public final class StatefulRandom extends Random {
    // deterministic state, draw count, cached Gaussian state
}
```

Potentially affected: `RandomUtils`, `MainSimulator`, selection, recombination, crossover/mutation, random initialization/diversity, the generic optimizer/problem/utilities, and checkpoint classes.

If a public interface would break, use an adapter/deprecated overload or a new contract after documenting the tradeoff. Do not add parallel RNG splitting.

Tests: state snapshot/restore, same-seed runs, interleaved independent runs, Gaussian cache, checkpoint equivalence, updated operators/selectors/initializers, and full GAucsd compatibility.

**Gate:** no global RNG in the modern path; deterministic/restart guarantees pass; compatibility/full verification pass; stop and report.

## 10. Phase 3 — Minimum generic contracts and objective direction

**Status:** Committed but minimal.

Suggested contracts:

```java
@FunctionalInterface
public interface CrossoverOperator<S> {
    S crossover(S first, S second, RandomGenerator random);
}

@FunctionalInterface
public interface MutationOperator<S> {
    S mutate(S solution, RandomGenerator random);
}

public enum ObjectiveDirection {
    MINIMIZE,
    MAXIMIZE;

    public boolean better(double candidate, double incumbent) {
        return this == MINIMIZE ? candidate < incumbent : candidate > incumbent;
    }
}
```

Define finite-value and tie behavior. Preserve `OptimizationProblem<S>` initially; use an overload/adapter to accept reusable strategies rather than abruptly removing its existing methods. Introduce an immutable evaluated-candidate value only when required to separate solution, raw objective, and selection state. Never overwrite raw objectives with weights.

Likely affected: generic optimization/config/result classes, best/elitism comparisons, new generic operator package or existing recombine package, and minimal adapters.

Do not create representation registries, plugin managers, or service loading.

Tests: minimize/maximize, parent immutability/aliasing, existing generic problems, binary compatibility, and absence of runtime representation switches.

**Gate:** type-safe minimal design, existing behavior preserved, compatibility/full verification pass; stop and report.

## 11. Phase 4 — Immutable permutation subsystem and TSP vertical slice

**Status:** Committed.

Add only:

```text
model/permutation/Permutation.java
model/permutation/PermutationDomain.java
init/permutation/RandomPermutationInitializer.java
recombine/permutation/OrderCrossover.java
recombine/permutation/PartiallyMappedCrossover.java
recombine/permutation/SwapMutation.java
recombine/permutation/CutPoints.java (only if materially useful)
localsearch/permutation/TwoOptLocalSearch.java
```

Illustrative model shapes:

```java
public final class Permutation<T> {
    private final List<T> alleles;

    Permutation(List<T> validatedAlleles) {
        this.alleles = List.copyOf(validatedAlleles);
    }

    public int size() { return alleles.size(); }
    public T get(int index) { return alleles.get(index); }
    public List<T> asList() { return alleles; }

    // value-based equals, hashCode, toString
}
```

```java
public final class PermutationDomain<T> {
    private final List<T> allowedOrder;
    private final Set<T> allowed;

    public PermutationDomain(Collection<T> alleles) {
        // reject null collection, nulls, duplicates, and invalid empty policy
    }

    public Permutation<T> create(List<T> candidate) {
        // require exactly the same allele set and length
        return new Permutation<>(candidate);
    }
}
```

Do not expose mutable lists or redundantly store a large domain in every value without evidence.

Operator invariants:

- Parents use compatible domains.
- Every child contains every allele exactly once.
- No duplicate, missing, null, or unexpected allele.
- Inputs are unchanged.
- RNG is injected.
- Invalid input fails fast; no silent repair.
- The engine owns mutation application probability; a mutation operator performs one documented mutation.

Document PMX orientation and cut convention. Acceptance example:

```text
Parent A: [3, 5, 7, 2, 1, 4, 6]
Parent B: [1, 3, 2, 6, 7, 5, 4]
Cut range: zero-based [2, 5), human positions 3–5
Copied from A: [7, 2, 1]
One documented orientation: [6, 3, 7, 2, 1, 5, 4]
```

Migrate `TspProblem` while keeping coordinates/distance in that problem. Extract its automatic private 2-opt improvement so OX/PMX can be tested and benchmarked independently. Make local search explicit without creating a boolean-configuration explosion. Distinguish 0-based internal IDs from 1-based documentation examples.

Likely existing impacts:

```text
optimization/OptimizationUtils.java
optimization/problems/TspProblem.java
optimization/OptimizationConfig.java if truly required
ProblemCatalog, reporting, configuration only as needed
existing optimization problem tests
```

Deprecate/delegate existing permutation helpers; do not remove them abruptly.

Required tests:

```text
PermutationTest
PermutationDomainTest
RandomPermutationInitializerTest
OrderCrossoverTest
PartiallyMappedCrossoverTest
SwapMutationTest
TwoOptLocalSearchTest
TspPermutationIntegrationTest
PermutationReproducibilityTest
PermutationCheckpointTest when persistence is in scope
```

Use exact examples and deterministic loops across many parents/cuts. A property-testing dependency is optional, not mandatory.

**Gate:** TSP runs through the new type; OX/PMX/swap preserve invariants; two-opt is independent; GAucsd/full verification pass; do not add ERX/CX/PBX or extra mutations; stop and report.

## 12. Phase 5 — Migrate VRP and N-Queens; evidence-gate more operators

**Status:** Migration committed; expansion decision-gated.

For VRP, the shared permutation represents customer order while capacity, route splitting, fleet count, distance, and penalties remain inside `VehicleRoutingProblem`. Do not duplicate depots merely to force representation semantics.

For N-Queens, permutation uniqueness supplies one queen per row/column; diagonal conflicts remain in `NQueensProblem`.

Additional candidates only:

- ERX for routing adjacency
- CX for cycle/position inheritance
- PBX for position-sensitive assignments
- Inversion/insertion mutation for routes
- Scramble/displacement only with evidence

Approve one only with a decision note naming consumer, definition, complexity, tests, and multi-seed equal-evaluation-budget evidence.

Tests: exact problem objectives, cross-problem permutation integration, early binary/permutation operator incompatibility, checkpoint/reproducibility, and no duplicated validity logic.

**Gate:** all three problems reuse the subsystem; defaults/migrations documented; every added operator justified; compatibility/full verification pass; stop and report.

## 13. Phase 6 — Objective, weight, scaling, statistics, and stopping consolidation

**Status:** Decision-gated. First prove inconsistency or duplication.

Inspect:

```text
selection/SelectionWeights.java
measure/MeasureEngine.java
evaluation/FitnessEvaluator.java
core/DoneChecker.java
analysis/ConvergenceChecker.java
track/*
```

Determine whether GAucsd window/sigma measurement affects selection or is separately recomputed. Never scale twice.

End-state vocabulary:

```text
raw objective = immutable problem result used for reporting
selection weight/rank = derived reproductive value
objective direction = comparison rule
```

Selection remains representation-independent. Begin with current justified GAucsd window/sigma behavior and defined direction conversion/no-scaling behavior. Linear/power-law scaling remain backlog absent a consumer.

Add an exact evaluation-budget stopping condition for fair comparison. Consolidate stopping only where overlap is demonstrated.

Tests: equal/signed/extreme finite objectives, both directions, nonfinite rejection, zero-weight fallback, window rollover, sigma formulas, evaluation budgets including initialization, target/stagnation/convergence boundaries, and proof that scaling never changes raw objectives.

**Gate:** one responsibility owner, exact counters/reasons, no unused scaler, compatibility/full verification pass; stop and report.

## 14. Phase 7 — Evolution and survivor-replacement policies

**Status:** Decision-gated. GAlib’s feature list alone is not justification.

Order:

1. Characterize current generational behavior and `GapHandler`.
2. Introduce an abstraction only when implementing a real second policy.
3. Add steady-state evolution if approved.
4. Add only required survivor strategies (worst, parent, random, or custom).
5. Add incremental evolution only after steady-state is stable and needed.

Rules:

- Parent selection and survivor replacement are separate.
- Elitism is explicit and direction-aware.
- Define whether worse children survive, tie behavior, and replacement count/percentage.
- Report generations and individual steps accurately.
- Stop exactly at evaluation budget, including partial generations.

Tests: tiny exact populations/survivors, size invariants, odd-size and one/two-child cases, ties, elite protection, counters, mid-generation termination, seed/restart replay.

**Gate:** approved consumer exists, semantics/reporting exact, no legacy regression, full verification passes; stop and report.

## 15. Phase 8 — Consolidate additional representations one at a time

**Status:** Decision-gated per family. Never implement all families together.

Candidate order:

1. Real vector for continuous functions and neural-network weights
2. Binary/Boolean compatibility between packed and Boolean-list problems
3. Integer vector only if graph coloring/bin packing/scheduling genuinely share domains/operators
4. Subset only if clearer than binary for knapsack/set cover/feature selection
5. Expression tree only when a second consumer/shared operator justifies generalization

Per-family vertical slice:

```text
document consumer
→ characterize existing behavior
→ define invariant/domain
→ add smallest initializer/operators
→ migrate one problem
→ verify
→ migrate second real consumer
→ benchmark
→ stop
```

Deferred: general categorical genomes, variable-length sequences, matrices/ND arrays, composites, graphs, runtime module registry, and multiobjective optimization.

**Gate:** authentic consumer, no engine type switch, validity/immutability/reproducibility/codec tests, no unused catalog, compatibility/full verification pass; stop and report.

## 16. Phase 9 — Correct diversity, crowding, and islands

**Status:** Decision-gated, except misleading advertised behavior is a correctness issue.

The current consensus-based strategy must be accurately named/documented. Do not silently transform it under the same name.

If adding deterministic parent-based crowding, declare the precise variant, inject a suitable distance, compare a child with the closest designated parent, respect direction, and test ties/exact replacements.

If advertising true islands/demes:

- Persist separate island populations.
- Restrict selection locally between migration barriers.
- Maintain per-island RNG/counters/state.
- Snapshot all outgoing migrants before changing destinations.
- Preserve island sizes.
- Implement sequentially before threads.
- Checkpoint migration/island state.

Distances only when needed: Hamming for binary; normalized Euclidean for real vectors; edge/position/Kendall for permutations according to problem meaning; tree distance only after semantics are justified.

**Gate:** names match algorithms, exact crowding/migration tests, non-cascading migration, independent islands, deterministic restart, no unsupported claims; stop and report.

## 17. Phase 10 — Benchmark, harden, document, and prepare release

**Status:** Committed for a public release.

Use supported problems with exact small cases and representative larger cases. Predeclare seeds and use equal objective-evaluation budgets.

Report algorithm/config/version, seed set, best objective, median/distribution, success rate where known, evaluation count, runtime/JVM/environment, and stopping reason. Keep long experiments out of ordinary unit-test CI.

Documentation/release requirements:

- README with actual public API examples
- GAucsd compatibility document
- Architecture decisions
- Operator/representation compatibility table
- Configuration reference
- Checkpoint compatibility/version policy
- Reproducibility limits
- `CHANGELOG.md`
- Contribution guide
- Semantic version/migration notes
- GAucsd/GAlib attribution
- Clean source archive

Build a minimal separate consumer project against the JAR.

Exclude `target/`, `.idea/`, `.DS_Store`, `__MACOSX/`, nested `.git/`, `jacoco.exec`, temporary checkpoints/reports, and credentials.

**Gate:** clean checkout verification, compatibility suite, consumer build, accurate docs, reproducible benchmark artifacts, and no deferred feature advertised; stop for release review.

## 18. Phase 11 — Post-implementation optimization and final refactoring

**Status:** Only after all approved functional phases and Phase 10 correctness evidence. Do not change algorithms without evidence.

### 18.1 Baseline before optimization

Select released binary/permutation/other workloads. Record runtime, evaluations/second, allocation rate, peak memory, checkpoint time/size, and total execution time. Warm up the JVM. Prefer JFR/profiler evidence; add JMH only for stable isolated hotspots where a microbenchmark is meaningful.

### 18.2 Optimize measured hotspots only

Candidates to investigate, not pre-approved changes:

- Unnecessary deep copies while preserving immutability
- Packed-bit operations
- Selection-weight allocation
- Repeated permutation validation/set construction
- Population sorting/ranking
- Fitness/distance caches with correct invalidation
- Checkpoint buffering
- Temporary collections in operators

Never trade correctness or replay for small unmeasured gains.

### 18.3 Architecture audit

Review duplicate concepts, dependency direction, public/internal types, deprecation windows, unjustified abstractions, unused configuration, misleading names, dead code, excessive interfaces, mutable exposure, exception consistency, and documentation mismatch.

Remove code only when tests prove it unused or removal/migration is approved. Do not use a final refactor to erase compatibility behavior.

### 18.4 Build/dependency audit

Update dependencies/plugins separately. Consider Enforcer/static analysis only if actionable and maintainable. Verify reproducible builds and source/Javadoc artifacts if publishing. Do not introduce frameworks for appearances.

### 18.5 Proof

After every optimization/refactor run compatibility, full tests, checkpoint equivalence, seeded golden runs, and identical before/after benchmarks. Accept only behaviorally equivalent changes (unless separately approved) that are measurably useful and maintainable.

**Gate:** no compatibility/determinism regression, measured performance improved or unchanged within explained noise, complexity reduced or justified, APIs/docs consistent, clean consumer/release checks, and final before/after report.

## 19. Proposed package/file impact overview

Create proposed files only in approved phases.

```text
src/main/java/com/rafaelgpq/jsga/
├── analysis/                         existing convergence behavior
├── checkpoint/                       existing; extend state/codecs carefully
├── config/                           existing; validate options
├── core/                             existing lifecycle contracts
├── diversity/                        rename/correct only in Phase 9
├── dpe/                              preserve GAucsd behavior
├── elitism/                          preserve/standardize comparison
├── evaluation/                       raw objective/accounting
├── init/
│   └── permutation/                  Phase 4 initializer
├── localsearch/
│   └── permutation/                  Phase 4 two-opt extraction
├── measure/                          preserve/consolidate measurement
├── model/
│   └── permutation/                  Phase 4 immutable model/domain
├── optimization/                     existing generic engine/facade
├── problem/                          existing GAucsd-style problems
├── recombine/
│   ├── crossover/                    existing binary operators
│   ├── mutation/                     existing binary operators
│   └── permutation/                  Phase 4 OX/PMX/swap
├── report/                           report configuration accurately
├── schema/                           preserve GAucsd analysis
├── selection/                        representation-independent selection
├── track/                            statistics/best-set semantics
└── util/                             remove global RNG reliance; avoid dumping abstractions here
```

Tests/resources:

```text
src/test/java/com/rafaelgpq/jsga/
├── gaucsdcompat/                     Phase 0B permanent suite
├── model/permutation/                Phase 4
├── init/permutation/                 Phase 4
├── recombine/permutation/            Phase 4+
├── localsearch/permutation/          Phase 4
└── optimization/                     integration/problem tests

src/test/resources/gaucsd/            readable compatibility fixtures
```

## 20. Testing doctrine

Use applicable layers:

1. Unit tests
2. Shared contract tests only after multiple implementations justify them
3. Hand-worked exact examples
4. Deterministic invariant loops
5. Real-problem integration
6. GAucsd compatibility
7. Checkpoint/restart equivalence
8. Public consumer smoke test
9. Multi-seed experiments for performance/quality claims

Avoid fragile assertions: every seed need not find the optimum; different seeds can converge to the same answer; crossover/mutation need not improve fitness; exact scripted randomness is preferred over frequency-only tests where possible.

Every randomized implementation tests invalid/null input, boundaries, input immutability, output validity, determinism, and compatibility.

## 21. Definition of “do not destroy GAucsd”

Continue to support and verify packed binary semantics, encoding/Gray behavior where supported, initialization, selection/generation gap, bit mutation/two-point crossover, dirty flags/evaluation accounting, elitism, window/sigma measurement, convergence, DPE, schema analysis, best-set, checkpoint/restart, statistics/report information, and existing defaults/public API where practical.

JSGA need not preserve obsolete C pointer layouts, unsafe input APIs, Unix shell tooling, or byte-identical reports unless publicly promised.

No unverified GAucsd-derived behavior may be refactored. Characterize and test first.

## 22. Final project acceptance criteria

- Permanent green GAucsd compatibility contract
- Clean build and coverage gates
- Isolated reproducible randomness
- Checkpoint/restart equals uninterrupted execution
- Consistent objective direction/accounting
- Shared validated permutations for TSP, VRP, N-Queens
- Advertised names match algorithms
- Included optional phases pass gates
- Deferred features are not advertised
- Separate public API consumer works
- Clean repository/archive
- Correct license/attribution
- Fair reproducible benchmarks
- Phase 11 introduces no behavioral drift

## 23. Copilot phase-completion response template

```markdown
# Phase <number/name> completion report

## Outcome
Completed / Blocked / Partially completed

## Files changed
- path: purpose

## Behavior preserved
- ...

## Behavior changed intentionally
- old → new; reason; compatibility treatment

## GAucsd compatibility
- tests run
- result
- unresolved items

## Verification
- command
- result/test count/coverage

## Deferred work
- ...

## Risks or decisions requiring Rafael's approval
- ...

## Review package
- ZIP filename
- baseline and resulting commit identifiers if available
- included phase report, fixtures, and readable verification evidence

## Review checkpoint
- Awaiting ChatGPT review and Rafael approval
- Required follow-up corrections, if any

## Recommended next phase
- identify only; do not begin
```

If blocked, stop. Do not bypass tests, weaken assertions, disable coverage, delete compatibility behavior, or silently change defaults.

## 24. Immediate instruction

Begin with the bounded checkpoint-reconciliation task at the start of this document. If Phase 0A is absent, complete its documentation-only deliverables first; retain baseline fixes already made. Then close the Phase 1 verification and selector-injection gaps in a separate reviewed change, complete Phase 0B, and only then begin Phase 2. Do not jump directly to extracting random classes or adding representations.

Read the entire document, inspect actual paths before editing, execute one phase at a time, report evidence, and stop for review. Never mark a phase complete solely because its classes exist.
