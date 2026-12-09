# JSGA development roadmap

Based on source inspection of JSGA(4).zip, GAucsd, and GAlib 2.4.7. This is a proposed implementation plan, not a claim that changes or tests have been completed. New class names below are proposals. Existing names match the supplied JSGA snapshot.

## Product goal

A reproducible Java genetic-algorithm framework in which binary, real-valued, permutation, and expression-tree problems can use shared selection, evolution, replacement, stopping, statistics, and checkpoint facilities. Preserve GAucsd-derived capabilities while adding selected GAlib capabilities. A full mechanical C++ translation is unnecessary.

All production paths below are relative to src/main/java/com/rafaelgpq/jsga/. Test paths mirror them under src/test/java/com/rafaelgpq/jsga/. Root files are identified separately. Keep Java 17 as the current baseline unless a separate compatibility decision changes it. Use constructor injection, JUnit 5, AssertJ, and Mockito where mocking is useful; no Lombok is needed.

## Phase summary and dependencies

| Phase | Result | Prerequisite |
|---|---|---|
| 1 | Compiling, reproducible baseline with run-local randomness | Current source |
| 2 | Shared generic contracts and objective direction | 1 |
| 3 | Explicit selection weights, scaling, and stopping budgets | 2 |
| 4 | Generational, steady-state, and incremental evolution | 3 |
| 5 | Reusable domains and representation-specific operators | 2; release integration after 4 |
| 6 | Persistent islands and parent-based crowding | 4 and 5 |
| 7 | Reproducible experiments, documentation, release evidence | 1–6 |

Implement in the listed order for a solo development workflow. Phase 5 operator work can be developed independently after Phase 2, but integrate it only against the stable evolution policies. Each phase should consist of small reviewable changes and finish with a tagged, verified milestone. No calendar duration is promised before the baseline is built.

## Phase 1 — Restore compilation and isolate each run

**Expected outcome:** the current binary and generic engines build and retain their documented behavior; one run cannot change another run's random sequence.

**Activities:**

- Repair unfinished select(..., ) calls in MainSimulator and selector tests. Establish a passing baseline before changing additional behavior.
- Inventory every RandomUtils reference in production and tests. Introduce an instance-owned generator and pass it into selection, initialization, recombination, crossover, mutation, and diversity operations. Avoid a partially global, partially injected design.
- Extract the existing private StatefulRandom into a proposed random/StatefulRandom.java. Add random/RunRandom.java as the run-owned facade if it provides a useful checkpoint contract. Preserve its draw counter and cached Gaussian state.
- Update interfaces and factories consistently. Keep RandomUtils only as a deprecated compatibility facade if necessary; the new execution path must not depend on its global state.
- Move OptimizationProblem<S> from Random to RandomGenerator deliberately, adjusting Collections.shuffle use where necessary with a generator-based Fisher–Yates shuffle. Record any deliberate seed-trajectory change.
- Characterize current defaults, then keep subsequent refactors behavior-preserving. A fix to the currently uncompilable snapshot cannot itself have an executable before/after baseline.

**Existing production files affected:** MainSimulator.java; util/RandomUtils.java; selection/Selection.java and all four selectors; core/Recombination.java; core/GeneticOperators.java as appropriate; recombine/crossover/Crossover.java and implementations/factory; recombine/mutation/Mutation.java and implementations/factory; init/RandomInitializer.java; diversity/DiversityStrategy.java and random-dependent implementations; optimization/GeneticAlgorithm.java, OptimizationProblem.java, OptimizationUtils.java and problem implementations; checkpoint/CheckpointWriter.java, CheckpointReader.java, CheckpointState.java, RestartManager.java.

**Existing tests to update:** selection/FitnessWeightedSelectorTest.java; init/RandomInitializerTest.java; recombine/core/RecombinationTest.java; recombine/crossover/CrossoverOperatorTest.java; recombine/mutation/MutationOperatorTest.java; diversity/DiversityStrategyTest.java; checkpoint/CheckpointRoundTripTest.java; MainSimulatorTest.java; GeneticOperatorIntegrationTest.java; optimization/OptimizationFrameworkTest.java and optimization/problems/OptimizationProblemsTest.java.

**New tests:** random/StatefulRandomTest.java and random/RunRandomTest.java for state restoration, interleaved runs, and cached Gaussian restoration; reproducibility/SeededRunIntegrationTest.java for independent and concurrent runs. Compare each concurrent result to its own serial seeded result. Do not assert that different seeds must always produce different final solutions.

**Completion gate:** ./mvnw clean verify passes; repeat runs with the same seed/configuration give the same results; uninterrupted and resumed runs agree; no global generator is used by the modern execution path. Remove ResourceLock only where tests genuinely no longer share state.

## Phase 2 — Connect the two engines through shared contracts

**Expected outcome:** one representation-independent evolution core can run binary, real-valued, permutation, and expression-tree solutions. Existing binary entry points remain usable through adapters.

**Activities:**

- Keep OptimizationProblem<S> as a convenience problem API; adapt its methods into reusable strategy interfaces rather than forcing every problem to implement a large collection of interfaces.
- Introduce proposed engine/ScoredSolution<S>, engine/RunContext, engine/EvolutionState<S>, selection/ParentSelection<S>, recombine/CrossoverOperator<S>, recombine/MutationOperator<S>, and optimization/ObjectiveDirection.
- Separate genotype/solution data from evaluated objective and selection weight. Enforce immutable solution ownership or defensive copying; the existing generic runner currently assumes immutable solutions and retains elites by reference.
- Add proposed adapter/BinaryProblemAdapter and adapter/BinaryIndividualCodec. Ensure packed bits, logical bit length, unused bits, and objective decoding remain correct.
- Make optimization/GeneticAlgorithm.java orchestrate shared contracts. Route MainSimulator through adapters incrementally. Do not run two evolution loops for a single request.
- Start with current generational behavior and tournament defaults; add new policies in later phases. Declare MINIMIZE/MAXIMIZE explicitly and make best/elite comparisons use it everywhere migrated.
- Retain DPE as a binary-specific capability; ensure changes to encoding invalidate affected evaluations. Generic support does not require DPE to work on every representation.

**Existing production files affected:** optimization/GeneticAlgorithm.java, OptimizationProblem.java, OptimizationConfig.java, OptimizationResult.java; MainSimulator.java; model/Individual.java, SimpleIndividual.java, Population.java as needed for adapters; evaluation/FitnessEvaluator.java; elitism/ElitismHandler.java; track/BestSetManager.java and relevant statistics; selection package; problem/Problem.java, ParameterizedProblem.java; dpe/DPEngine.java integration.

**Existing tests to update:** optimization/OptimizationFrameworkTest.java; optimization/ProblemCatalogTest.java; optimization/ProblemCatalogVerificationTest.java; MainSimulatorProblemTest.java; model/SimpleIndividualTest.java; evaluation/FitnessEvaluatorTest.java; elitism/ElitismHandlerTest.java; track/BestSetManagerTest.java; dpe/DPEngineTest.java.

**New tests:** adapter/BinaryProblemAdapterTest.java; adapter/BinaryIndividualCodecTest.java; optimization/ObjectiveDirectionTest.java; engine/GenericEngineIntegrationTest.java. Verify minimize and maximize on small known objectives, parent/elite ownership, encoding round trips, and equivalent old/adapted binary behavior under controlled random draws.

**Completion gate:** representative binary, real, permutation, and tree problems use the shared core; default behavior remains documented; binary DPE and checkpoint regressions pass. Do not require every problem to converge to an optimum in a unit test.

## Phase 3 — Make selection, scaling, and stopping explicit

**Expected outcome:** users can independently choose the objective direction, parent selector, scaling method, and stopping conditions across representations.

**Activities:**

- Introduce proposed scaling/FitnessScaling<S>, NoScaling, WindowScaling, SigmaScaling, LinearScaling, and PowerLawScaling. Implement them incrementally; power scaling is optional until its numeric domain and selection-pressure behavior are defined.
- Distinguish raw objective values from nonnegative selection weights. Document direction conversion and ordering preservation. NoScaling still needs a defined conversion when a probability selector receives signed or minimizing objectives.
- Port existing roulette, tournament, rank, and SUS behavior to ParentSelection<S> adapters. Add selection/UniformParentSelection<S> as a simple baseline. Stochastic remainder and deterministic sampling can follow if benchmarks justify them.
- Decide explicitly how MeasureEngine's GAucsd window/sigma baseline contributes to weights; avoid computing a baseline that selectors ignore or applying scaling twice.
- Add proposed termination/TerminationCriterion, GenerationLimit, EvaluationLimit, TargetObjective, StagnationLimit, and AnyOfTermination. Define initialization budget behavior and evaluation counting, including cached objectives and rejected candidates.
- Integrate FitnessSharingStrategy as a deliberate adjustment with representation-specific distance support introduced in Phase 6.

**Existing production files affected:** selection/SelectionWeights.java and selectors/factory; measure/MeasureEngine.java; core/DoneChecker.java; analysis/ConvergenceChecker.java; diversity/FitnessSharingStrategy.java; optimization/OptimizationConfig.java, GeneticAlgorithm.java, OptimizationResult.java; config/FlagConfigurator.java; MainSimulator.java; root jsga.properties.

**Existing tests to update:** selection/SelectionWeightsTest.java; selection/FitnessWeightedSelectorTest.java; measure/MeasureEngineTest.java; core/DoneCheckerTest.java; analysis/ConvergenceCheckerTest.java; config/FlagConfiguratorTest.java; optimization/OptimizationFrameworkTest.java.

**New tests:** one focused test class per concrete scaler and stopping criterion, plus scaling/ScalingSelectionIntegrationTest.java. Check equal objectives, signed objectives, extreme finite inputs, invalid parameters, both directions, target comparison, stagnation resets, and exact evaluation limits. Use scripted random draws and exact expected weights for selector tests, rather than fragile frequency assertions.

**Completion gate:** objective reporting remains unmodified by scaling; selection weights are finite and nonnegative; zero-total weights follow a documented fallback; stopping reasons and objective counts are accurate. A scaling strategy is accepted only after its valid numeric domain is tested.

## Phase 4 — Add evolution and survivor replacement policies

**Expected outcome:** a problem can use full-generation, steady-state, or incremental evolution without changing its representation or objective.

**Activities:**

- Introduce proposed evolution/EvolutionPolicy<S>, GenerationalEvolution, SteadyStateEvolution, IncrementalEvolution; replacement/ReplacementPolicy<S>, ReplaceWorst, ReplaceRandom, ReplaceParent, and ElitistReplacement.
- Define whether replacement permits worse children, how ties work, the number of generated/evaluated children, and elite protection. Use stable ordering where replay requires it.
- Adapt GapHandler's useful behavior into an explicit policy; generation gap is not automatically equivalent to every steady-state replacement scheme.
- Distinguish evolution steps from full generations in results and reporting. Keep evaluation budgets comparable across algorithms.
- Ensure mutation without crossover still obeys solution ownership rules. Validate odd population sizes, one/two-child contracts, and replacement counts.

**Existing production files affected:** optimization/GeneticAlgorithm.java, OptimizationConfig.java, OptimizationResult.java; selection/GapHandler.java; elitism/ElitismHandler.java; core/Recombination.java; MainSimulator.java; selection/SelectionFactory.java and configuration; report/GaOutputWriter.java, ReportGenerator.java; track/StatisticsTracker.java.

**Existing tests to update:** selection/GapHandlerTest.java; elitism/ElitismHandlerTest.java; optimization/OptimizationFrameworkTest.java; GeneticOperatorIntegrationTest.java; report/GaOutputWriterTest.java and ReportGeneratorTest.java.

**New tests:** evolution/GenerationalEvolutionTest.java, SteadyStateEvolutionTest.java, IncrementalEvolutionTest.java; replacement/ReplaceWorstTest.java, ReplaceRandomTest.java, ReplaceParentTest.java, ElitistReplacementTest.java; evolution/EvolutionPolicyIntegrationTest.java.

**Completion gate:** population size and representation validity remain invariant; objective-call counts match the contract; the chosen survivors are correct on small explicit populations; retained best objective never worsens only for policies promising elitism. All policies stop correctly at their evaluation budgets.

## Phase 5 — Extract reusable domains and operators

**Expected outcome:** problem authors reuse tested operators and per-gene domains instead of reimplementing them for every problem.

**Activities:**

- Introduce proposed domain/GeneDomain<T>, BoundedRealDomain, IntegerRangeDomain, EnumeratedDomain, and ChromosomeDomain<T> for per-position constraints. Define clamp, reflection, rejection, or resampling policies explicitly.
- Extract existing real-valued variation into proposed recombine/real/ArithmeticCrossover, BlendCrossover, and GaussianMutation. Preserve current defaults through adapters. Define blend semantics carefully; existing convex interpolation is not necessarily GAlib's blend algorithm.
- Extract existing ordered crossover and swap mutation into recombine/permutation/OrderCrossover and SwapMutation. Add PartialMatchCrossover, CycleCrossover, and InversionMutation as separate implementations.
- Reuse Expression and SymbolicRegressionProblem for proposed recombine/tree/SubtreeCrossover and SubtreeMutation. Preserve maximum-depth constraints and immutable trees.
- Update TspProblem, VehicleRoutingProblem, ContinuousFunctionProblem, NeuralNetworkWeightProblem, and SymbolicRegressionProblem to delegate variation.
- Add generic constraints/Constraint<S> and repair only when a concrete problem needs it. Per-position allele domains cannot establish global permutation, capacity, or schedule constraints.
- Defer general 2D/3D genome classes until an example requires their shape-aware behavior. Existing generic representations can hold matrices without a new inheritance hierarchy.

**Existing production files affected:** optimization/OptimizationUtils.java, OptimizationProblem.java; optimization/problems/TspProblem.java, VehicleRoutingProblem.java, ContinuousFunctionProblem.java, NeuralNetworkWeightProblem.java, SymbolicRegressionProblem.java, Expression.java; other problems adopting domains; recombine factories as applicable.

**Existing tests to update:** optimization/problems/OptimizationProblemsTest.java; optimization/ProblemCatalogVerificationTest.java; optimization/ProblemCatalogTest.java.

**New tests:** domain/BoundedRealDomainTest.java, IntegerRangeDomainTest.java, EnumeratedDomainTest.java, ChromosomeDomainTest.java; one separate test class per new real, permutation, and tree operator. Check controlled crossover examples, hundreds of seeded validity cases, unequal-length parents, empty/single-element policy, bounds, exact permutation membership, parent immutability, and tree depth/structure validity. Do not require crossover or mutation to improve fitness.

**Completion gate:** all operators maintain their documented constraints and ownership contract; example problems reuse the implementations; quality comparisons use experiment tests, not probabilistic unit-test success thresholds.

## Phase 6 — Add persistent islands and parent-based crowding

**Expected outcome:** multiple populations evolve independently between migrations, and distance-based parent competition becomes available across representations.

**Activities:**

- Introduce proposed island/IslandState<S>, IslandEngine<S>, MigrationPolicy<S>, and RingMigration<S>. Maintain each island's population, RNG state, statistics, and local step counter throughout a run.
- Restrict parent selection to its island between migrations. Specify interval, topology, migrant choice, recipient choice, copying, and ties. Support sequential islands first.
- Snapshot outgoing migrants before applying migrations so ring movement does not cascade within one migration event. A ring event must preserve island sizes.
- Introduce proposed diversity/GenomeDistance<S>, distance/HammingDistance, EuclideanDistance, PermutationEdgeDistance, and an optional TreeDistance only after defining its semantics.
- Add diversity/ParentBasedCrowdingEvolution<S> matching the chosen child/closest-parent contract. If calling it DeterministicCrowdingEvolution, document whether it reproduces the supplied GAlib variant or a classic two-child pairing variant. Do not conflate their semantics.
- Keep existing CrowdingStrategy behavior available under a descriptive name: it uses consensus similarity and random replacement, not closest-parent competition. Deprecate rather than silently change it.
- Version checkpoint state to capture island populations, RNG states including Gaussian caches, counters, objective metadata, policies, scaling history, and termination history. Supply codecs for each supported representation.
- Optional later extension: parallel islands with deterministic derived seeds and fixed migration barriers. GAlib deme behavior does not require threads.

**Existing production files affected:** diversity/IslandModelStrategy.java, CrowdingStrategy.java, DiversityStrategy.java, FitnessSharingStrategy.java; optimization/GeneticAlgorithm.java and OptimizationConfig.java; checkpoint/CheckpointState.java, CheckpointReader.java, CheckpointWriter.java, RestartManager.java; statistics and reports; configuration; MainSimulator.java.

**Existing tests to update:** diversity/DiversityStrategyTest.java; checkpoint/CheckpointRoundTripTest.java; report tests; optimization/OptimizationFrameworkTest.java.

**New tests:** island/IslandEngineTest.java, RingMigrationTest.java, IslandCheckpointIntegrationTest.java; diversity/ParentBasedCrowdingEvolutionTest.java; separate distance implementation tests; checkpoint/RepresentationCheckpointCodecTest.java. Check local selection, unchanged islands before migration, exact recipients at migration, non-cascading movement, independent streams, closest-parent selection, direction-aware competition, and resumed/uninterrupted equivalence. If parallel execution is added, compare it with the same logical sequential schedule.

**Completion gate:** islands are persistent and independent; migration timing and state restoration are deterministic; parent competition follows the documented variant. Do not claim crowding or islands necessarily outperform a single population.

## Phase 7 — Demonstrate quality and prepare a usable release

**Expected outcome:** a documented framework whose correctness, reproducibility, and measured strengths are reviewable by users.

**Activities:**

- Introduce proposed benchmark/ExperimentRunner, ExperimentConfig, ExperimentResult, and ResultExporter. Record version, configuration, seed, algorithm, objective direction, evaluation budget, stopping reason, and timing environment.
- Cover OneMax, continuous Sphere/Rastrigin through ContinuousFunctionProblem, small knapsack, small exact-solvable TSP, graph coloring, and symbolic regression. Use exact or known optima where available.
- Run a predeclared set of seeds (for example, 30) with equal evaluation budgets. Report median/distribution, success rate where a target is defined, best objective, objective calls, and runtime. Warm up JVM measurements and separate runtime evidence from convergence evidence.
- Compare baseline JSGA, scaling variants, evolution policies, added operators, and islands/crowding as controlled ablations. C++/Java comparisons use matching objectives and budgets, not assumed identical seed trajectories.
- Keep GAucsd/GAlib-derived attribution with translated code. Inventory source origins and notices before distribution.
- Document binary compatibility, Java requirements, small runnable examples, objective direction, strategy compatibility, checkpoints, and reproducibility limits. Add configuration examples for all supported policies.
- Confirm CI runs clean verify and that a fresh consumer project can use the produced JAR. Preserve the current POM's JaCoCo gates: 95% line and 85% branch coverage. Coverage complements algorithm tests; it is not proof of correctness.

**Existing production files affected:** optimization/ProblemCatalog.java, ProblemDemoMain.java, OptimizationResult.java; report/ReportGenerator.java and GaOutputWriter.java; root README.md, pom.xml, jsga.properties; docs/; CI workflow under .github/workflows/; attribution files if code is translated.

**Existing tests to update:** optimization/ProblemCatalogTest.java and ProblemCatalogVerificationTest.java; report/ReportGeneratorTest.java and GaOutputWriterTest.java; MainSimulatorProblemTest.java.

**New tests:** benchmark/ExperimentRunnerTest.java for exact seed/budget/configuration handling; ResultExporterTest.java for correct metadata and round trips; integration/PublicApiSmokeTest.java; checkpoint/CheckpointCompatibilityTest.java. Run long statistical experiments separately from unit tests/ordinary CI. Add Maven Failsafe or a separate profile if using *IT naming, because Surefire does not automatically run every naming convention.

**Completion gate:** fresh-build verification passes; examples run from public APIs; saved experiment results are reproducible; documentation matches supported behavior. Publish only measured gains with their conditions, rather than a universal performance claim.

## Testing and implementation rules for every phase

1. Modify existing tests when an existing contract changes. Add a dedicated test class for each substantial new concrete implementation. Group integration scenarios around a capability, not just class names.
2. Test interfaces through their implementations and shared contract suites where useful; an empty test for every interface adds no evidence.
3. Start with a tiny hand-worked example; then test invariants across deterministic seeds; finish with integration and separate quality experiments.
4. Test invalid values and boundary cases, objective direction, ownership/aliasing, RNG isolation, stopping counts, and checkpoint state where applicable.
5. During development run focused tests, for example ./mvnw -Dtest=FitnessWeightedSelectorTest test. At the phase gate run ./mvnw clean verify. These are planned commands, not tests already performed.
6. Avoid arbitrary stochastic assertions such as every seed finding the optimum or different seeds always producing different answers. Fixed-seed regression fixtures should be versioned deliberately when algorithm semantics change.
7. Keep old adapters until callers migrate. Remove obsolete paths only after compatibility checks pass. Do not implement all seven phases in one change.

## Recommended first change

Complete the missing RandomGenerator arguments and establish a passing build. Then extract the existing stateful RNG into an instance-owned component, preserving checkpoint semantics. This is the smallest concrete step toward the broader product and unlocks every later phase.
