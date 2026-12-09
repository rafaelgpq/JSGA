# Software engineering verification

[Research center](09-verification-research-center.md) · [Individual Java tests](12-java-test-catalog.md)

## Verification strategy

Unit tests isolate contracts and edge cases; integration tests exercise cooperating modules; regression fixtures preserve previously observed behavior; independent oracles check objective, accounting and representation semantics; build verification checks compilation, test execution and coverage; consumer tests verify use of the packaged JAR. Checkpoint tests exercise continuity and rejection of invalid input. Coverage measures executed instrumentation points, not proof of correctness or scientific effectiveness.

## Fresh Windows candidate build

The December 9 Step 2 evidence contains 105 Surefire XML suites with **1,024 passing invocations**, zero failures, errors and skips. This is the optimized candidate, not the retained production baseline. The baseline has 1,022 historical passing tests (104 suites). Java 21, Maven Wrapper 3.9.6, target release 17. The fresh Maven build reported 12.967 seconds; this is build duration, not a performance benchmark.

![Candidate line and branch coverage](../research-evidence/java-coverage.svg)

| Counter | Covered | Missed | Coverage |
| --- | --- | --- | --- |
| INSTRUCTION | 28027 | 784 | 97.28% |
| BRANCH | 2984 | 330 | 90.04% |
| LINE | 4849 | 116 | 97.66% |
| COMPLEXITY | 2205 | 339 | 86.67% |
| METHOD | 836 | 29 | 96.65% |
| CLASS | 142 | 2 | 98.61% |


Gates: line ≥95%, branch ≥85%. Both passed. Test-source portability changes are isolated in the research candidate; the documentation baseline remains unchanged. See [Maven summary](../research-evidence/archives/maven-summary.json), [verification disposition](../research-evidence/archives/windows-verification-status.json), [complete suite results](../research-evidence/java-suite-results.csv) and [complete invocation results](../research-evidence/java-test-results.csv).

## Coverage by package

| Package | Line | Branch |
| --- | --- | --- |
| com.rafaelgpq.jsga.util | 94.76% | 91.91% |
| com.rafaelgpq.jsga.schema | 100.00% | 94.83% |
| com.rafaelgpq.jsga.selection | 99.05% | 92.91% |
| com.rafaelgpq.jsga.checkpoint | 94.50% | 89.16% |
| com.rafaelgpq.jsga.problem | 46.58% | 40.38% |
| com.rafaelgpq.jsga.recombine.crossover | 98.94% | 100.00% |
| com.rafaelgpq.jsga.optimization.problems | 98.86% | 91.66% |
| com.rafaelgpq.jsga.elitism | 100.00% | 100.00% |
| com.rafaelgpq.jsga.model | 98.80% | 100.00% |
| com.rafaelgpq.jsga.random | 100.00% | 91.67% |
| com.rafaelgpq.jsga | 98.12% | 80.54% |
| com.rafaelgpq.jsga.init | 96.23% | 94.12% |
| com.rafaelgpq.jsga.track | 100.00% | 84.62% |
| com.rafaelgpq.jsga.track.impl | 100.00% | 100.00% |
| com.rafaelgpq.jsga.core | 99.17% | 92.42% |
| com.rafaelgpq.jsga.dpe | 98.40% | 89.39% |
| com.rafaelgpq.jsga.recombine | 100.00% | 100.00% |
| com.rafaelgpq.jsga.optimization | 98.57% | 91.86% |
| com.rafaelgpq.jsga.recombine.mutation | 99.12% | 100.00% |
| com.rafaelgpq.jsga.evaluation | 96.15% | 84.38% |
| com.rafaelgpq.jsga.representation | 100.00% | 100.00% |
| com.rafaelgpq.jsga.measure | 98.95% | 91.07% |
| com.rafaelgpq.jsga.optimization.statistics | 100.00% | 97.73% |
| com.rafaelgpq.jsga.diversity | 99.31% | 93.14% |
| com.rafaelgpq.jsga.optimization.selection | 100.00% | 100.00% |
| com.rafaelgpq.jsga.optimization.replacement | 100.00% | 100.00% |
| com.rafaelgpq.jsga.report | 98.89% | 88.71% |
| com.rafaelgpq.jsga.config | 99.18% | 92.22% |
| com.rafaelgpq.jsga.analysis | 94.37% | 87.50% |
| com.rafaelgpq.jsga.optimization.operator.permutation | 100.00% | 100.00% |
| com.rafaelgpq.jsga.optimization.operator | N/A | N/A |


## All 105 test suites

| Suite | Tests | Failures | Errors | Skipped | Exact candidate source |
| --- | --- | --- | --- | --- | --- |
| DeterministicCrowdingIntegrationTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/DeterministicCrowdingIntegrationTest.java) |
| GeneticOperatorIntegrationTest | 11 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/GeneticOperatorIntegrationTest.java) |
| MainSimulatorIsolationTest | 1 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/MainSimulatorIsolationTest.java) |
| MainSimulatorProblemTest | 4 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/MainSimulatorProblemTest.java) |
| MainSimulatorRngTest | 10 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/MainSimulatorRngTest.java) |
| MainSimulatorTest | 11 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/MainSimulatorTest.java) |
| PersistentIslandCheckpointTest | 30 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/PersistentIslandCheckpointTest.java) |
| PersistentIslandIntegrationTest | 8 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/PersistentIslandIntegrationTest.java) |
| PersistentIslandRunnerTest | 11 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/PersistentIslandRunnerTest.java) |
| TestPropertyFilesTest | 2 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/TestPropertyFilesTest.java) |
| ConvergenceCheckerTest | 10 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/analysis/ConvergenceCheckerTest.java) |
| CheckpointRoundTripTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/checkpoint/CheckpointRoundTripTest.java) |
| FlagConfiguratorTest | 90 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/config/FlagConfiguratorTest.java) |
| InputParserTest | 2 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/config/InputParserTest.java) |
| DoneCheckerTest | 3 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/core/DoneCheckerTest.java) |
| CrowdingRngTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/diversity/CrowdingRngTest.java) |
| DeterministicCrowdingTest | 11 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/diversity/DeterministicCrowdingTest.java) |
| DiversityStrategyTest | 14 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/diversity/DiversityStrategyTest.java) |
| RandomImmigrantsRngTest | 7 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/diversity/RandomImmigrantsRngTest.java) |
| DPEConfigurationRngTest | 5 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/dpe/DPEConfigurationRngTest.java) |
| DPEConfigurationTest | 3 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/dpe/DPEConfigurationTest.java) |
| DPEngineRngTest | 7 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/dpe/DPEngineRngTest.java) |
| DPEngineTest | 8 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/dpe/DPEngineTest.java) |
| ElitismHandlerTest | 4 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/elitism/ElitismHandlerTest.java) |
| EvaluationAccountingContractTest | 9 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/evaluation/EvaluationAccountingContractTest.java) |
| FitnessEvaluatorTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/evaluation/FitnessEvaluatorTest.java) |
| GoldenRunSphereTest | 1 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/gaucsdcompat/GoldenRunSphereTest.java) |
| ManualInitializerTest | 4 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/init/ManualInitializerTest.java) |
| RandomInitializerTest | 3 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/init/RandomInitializerTest.java) |
| MeasureEngineTest | 8 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/measure/MeasureEngineTest.java) |
| StatisticsSemanticsContractTest | 8 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/measure/StatisticsSemanticsContractTest.java) |
| PopulationFactoryTest | 3 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/model/PopulationFactoryTest.java) |
| SimpleIndividualTest | 3 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/model/SimpleIndividualTest.java) |
| SimplePopulationTest | 5 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/model/SimplePopulationTest.java) |
| EvaluatedSolutionTest | 2 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/EvaluatedSolutionTest.java) |
| GeneticAlgorithmDomainIntegrationTest | 3 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmDomainIntegrationTest.java) |
| GeneticAlgorithmEvaluationBudgetTest | 17 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmEvaluationBudgetTest.java) |
| GeneticAlgorithmObjectiveDirectionTest | 8 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmObjectiveDirectionTest.java) |
| GeneticAlgorithmObservationTest | 14 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmObservationTest.java) |
| GeneticAlgorithmOperatorContractTest | 9 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmOperatorContractTest.java) |
| GeneticAlgorithmParentSelectionTest | 10 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmParentSelectionTest.java) |
| GeneticAlgorithmReplacementTest | 23 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmReplacementTest.java) |
| GeneticAlgorithmSteadyStateTest | 8 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmSteadyStateTest.java) |
| ObjectiveDirectionTest | 5 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/ObjectiveDirectionTest.java) |
| OptimizationFrameworkTest | 4 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/OptimizationFrameworkTest.java) |
| ProblemCatalogTest | 5 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/ProblemCatalogTest.java) |
| ProblemCatalogVerificationTest | 2 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/ProblemCatalogVerificationTest.java) |
| OrderedCrossoverTest | 16 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/operator/permutation/OrderedCrossoverTest.java) |
| PartiallyMappedCrossoverTest | 12 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/operator/permutation/PartiallyMappedCrossoverTest.java) |
| SwapMutationTest | 12 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/operator/permutation/SwapMutationTest.java) |
| IntegerAssignmentConsumerContractTest | 29 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/IntegerAssignmentConsumerContractTest.java) |
| IntegerAssignmentOperatorCharacterizationTest | 43 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/IntegerAssignmentOperatorCharacterizationTest.java) |
| IntegerAssignmentOperatorsTest | 13 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/IntegerAssignmentOperatorsTest.java) |
| IntegerAssignmentRunCharacterizationTest | 7 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/IntegerAssignmentRunCharacterizationTest.java) |
| OptimizationProblemsTest | 17 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/OptimizationProblemsTest.java) |
| PermutationNQueensProblemTest | 17 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/PermutationNQueensProblemTest.java) |
| PermutationTspProblemTest | 16 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/PermutationTspProblemTest.java) |
| PermutationVehicleRoutingProblemTest | 13 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/PermutationVehicleRoutingProblemTest.java) |
| RealVectorConsumerContractTest | 18 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/RealVectorConsumerContractTest.java) |
| RealVectorContinuousProblemTest | 12 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/RealVectorContinuousProblemTest.java) |
| RealVectorNeuralNetworkProblemTest | 12 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/RealVectorNeuralNetworkProblemTest.java) |
| TspProblemLocalSearchTest | 10 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/TspProblemLocalSearchTest.java) |
| VehicleRoutingProblemCapacityTest | 5 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/problems/VehicleRoutingProblemCapacityTest.java) |
| GenerationalReplacementTest | 15 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/replacement/GenerationalReplacementTest.java) |
| SteadyStateReplacementTest | 12 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/replacement/SteadyStateReplacementTest.java) |
| LinearRankParentSelectionTest | 10 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/selection/LinearRankParentSelectionTest.java) |
| RouletteParentSelectionTest | 10 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/selection/RouletteParentSelectionTest.java) |
| StochasticUniversalParentSelectionTest | 10 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/selection/StochasticUniversalParentSelectionTest.java) |
| TournamentParentSelectionTest | 10 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/selection/TournamentParentSelectionTest.java) |
| ObjectiveStatisticsTest | 18 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/statistics/ObjectiveStatisticsTest.java) |
| ParameterizedProblemTest | 1 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/problem/ParameterizedProblemTest.java) |
| ProblemTest | 3 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/problem/ProblemTest.java) |
| StatefulRandomTest | 9 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/random/StatefulRandomTest.java) |
| RecombinationRngTest | 18 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/core/RecombinationRngTest.java) |
| RecombinationTest | 8 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/core/RecombinationTest.java) |
| CrossoverFactoryRngTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/crossover/CrossoverFactoryRngTest.java) |
| CrossoverOperatorTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/crossover/CrossoverOperatorTest.java) |
| OnePointCrossoverRngTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/crossover/OnePointCrossoverRngTest.java) |
| TwoPointCrossoverRngTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/crossover/TwoPointCrossoverRngTest.java) |
| UniformCrossoverRngTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/crossover/UniformCrossoverRngTest.java) |
| BinaryMutationRngTest | 14 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/mutation/BinaryMutationRngTest.java) |
| GaussianMutationRngTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/mutation/GaussianMutationRngTest.java) |
| MutationFactoryRngTest | 7 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/mutation/MutationFactoryRngTest.java) |
| MutationOperatorTest | 14 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/recombine/mutation/MutationOperatorTest.java) |
| GaOutputWriterTest | 4 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/report/GaOutputWriterTest.java) |
| ReportGeneratorTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/report/ReportGeneratorTest.java) |
| IntegerAssignmentTest | 24 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/representation/IntegerAssignmentTest.java) |
| PermutationTest | 13 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/representation/PermutationTest.java) |
| RealVectorTest | 9 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/representation/RealVectorTest.java) |
| SchemaAnalyzerTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/schema/SchemaAnalyzerTest.java) |
| FitnessWeightedSelectorTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/FitnessWeightedSelectorTest.java) |
| FitnessWeightsTest | 5 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/FitnessWeightsTest.java) |
| GapHandlerTest | 13 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/GapHandlerTest.java) |
| RankSelectorRngConsumptionTest | 6 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/RankSelectorRngConsumptionTest.java) |
| ScriptedRandomGeneratorTest | 17 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/ScriptedRandomGeneratorTest.java) |
| SelectionWeightsTest | 3 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/SelectionWeightsTest.java) |
| StochasticUniversalSamplingSelectorRngConsumptionTest | 7 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/selection/StochasticUniversalSamplingSelectorRngConsumptionTest.java) |
| BestSetManagerTest | 2 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/track/BestSetManagerTest.java) |
| BasicStatsTrackerTest | 3 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/track/impl/BasicStatsTrackerTest.java) |
| DummyStatsTest | 1 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/track/impl/DummyStatsTest.java) |
| BestIndividualPrinterTest | 2 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/util/BestIndividualPrinterTest.java) |
| DebugUtilsTest | 4 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/util/DebugUtilsTest.java) |
| DecodeUtilsRngTest | 8 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/util/DecodeUtilsRngTest.java) |
| EncodingUtilitiesTest | 5 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/util/EncodingUtilitiesTest.java) |
| LogManagerTest | 3 | 0 | 0 | 0 | [Source](../research-evidence/test-source/com/rafaelgpq/jsga/util/LogManagerTest.java) |


## Other recovered verification

| Check | Evidence and result |
|---|---|
| Candidate source compilation | 132 production files; baseline 129, JDK 21 targeting 17 |
| Fixture portability | 12 LF + 12 simulated CRLF assertions passed; initial POSIX locale probe failed, UTF-8 corrected environment |
| GAucsd golden fixture | US and German locale output exact after correction; bounded compatibility only |
| JAR external consumer | 30 configurations, JAR-only classpath, matching archived result |
| Offline suites | 175 R12 + bridge tests and 73 R16 tests, overlapping suites, not additive unique coverage |
| Documentation behavior | 236 original executable token streams and 155 compiled class files matched without debug metadata in Step 3; not fresh Maven acceptance |

For historical phase reports see [development history](13-verification-history.md). Native instrumentation is separately classified in [native research](14-native-instrumentation-evidence.md). No tests were rerun in this evidence-documentation addition.

## Retained production baseline — prior DOCFIX verification

On December 9 the MacBook verification of the DOCFIX documentation edition passed 1,022 tests in 104 suites, with zero failures, errors and skips; 4,754/4,827 lines (98.49%) and 2,894/3,183 branches (90.92%) were covered. This differs from the optimized-candidate figures above. The [prior baseline suite register](../evidence/checkpoint-L/prior-baseline-suites.csv), [individual invocation register](../evidence/checkpoint-L/prior-baseline-tests.csv) and [local status](../evidence/checkpoint-L/previous-docfix-local-status.json) preserve that result. The final L revised source requires its own fresh local run; these are not new results.
