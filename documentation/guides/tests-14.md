# Test catalog: com.rafaelgpq.jsga.optimization

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## EvaluatedSolutionTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/EvaluatedSolutionTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `keepsTheSolutionReferenceAndExactFiniteRawScore` | keeps The Solution Reference And Exact Finite Raw Score | PASS | 10 |
| `rejectsMissingSolutionsAndNonfiniteRawScores` | rejects Missing Solutions And Nonfinite Raw Scores | PASS | 21 |

## GeneticAlgorithmDomainIntegrationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmDomainIntegrationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `realVectorDefaultAndExplicitOperatorsPreserveImmutableParents` | real Vector Default And Explicit Operators Preserve Immutable Parents | PASS | 42 |
| `tspUtilityOperatorsRunIndependentlyOfProblemVariation` | tsp Utility Operators Run Independently Of Problem Variation | PASS | 57 |
| `tspDefaultAndExplicitOperatorsPreserveImmutableParents` | tsp Default And Explicit Operators Preserve Immutable Parents | PASS | 27 |

## GeneticAlgorithmEvaluationBudgetTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmEvaluationBudgetTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `unlimitedRunsKeepAllPoliciesLiteralTracesAndRandomSentinels` | unlimited Runs Keep All Policies Literal Traces And Random Sentinels | PASS | 93 |
| `completedGenerationLimitWinsAnUnsolvedExactBudgetTie` | completed Generation Limit Wins An Unsolved Exact Budget Tie | PASS | 221 |
| `objectiveCallsInsideCustomOperatorsAreOutsideTheDirectRunnerBudget` | objective Calls Inside Custom Operators Are Outside The Direct Runner Budget | PASS | 246 |
| `budgetedTspAndContinuousRunsReplayAgainstTheSameCompletedGenerationReference` | budgeted Tsp And Continuous Runs Replay Against The Same Completed Generation Reference | PASS | 305 |
| `insufficientRemainderStopsBeforePreparationSamplingOrAnyGateDraw` | insufficient Remainder Stops Before Preparation Sampling Or Any Gate Draw | PASS | 117 |
| `observerFailurePropagatesBeforeBudgetOrGenerationTermination` | observer Failure Propagates Before Budget Or Generation Termination | PASS | 259 |
| `zeroGenerationLimitPrecedesAnOtherwiseExhaustedBudget` | zero Generation Limit Precedes An Otherwise Exhausted Budget | PASS | 196 |
| `solvedFirstChildStillCompletesGenerationAndWinsBothLimitTies` | solved First Child Still Completes Generation And Wins Both Limit Ties | PASS | 204 |
| `deniedNextGenerationLeavesEveryPolicyAtTheSameRngAndPopulationBoundary` | denied Next Generation Leaves Every Policy At The Same Rng And Population Boundary | PASS | 131 |
| `invalidBudgetsAndOriginalConfigurationErrorsAreRejected` | invalid Budgets And Original Configuration Errors Are Rejected | PASS | 46 |
| `failedChildEvaluationReturnsNoPartialResultOrSnapshot` | failed Child Evaluation Returns No Partial Result Or Snapshot | PASS | 277 |
| `budgetStopPublishesOnlyTheInitialAndCompletedGenerationSnapshots` | budget Stop Publishes Only The Initial And Completed Generation Snapshots | PASS | 230 |
| `oldConstructorDefaultsToUnlimitedAndPreservesEverySetting` | old Constructor Defaults To Unlimited And Preserves Every Setting | PASS | 31 |
| `literalBudgetGridAppliesToBothDirectionsAndEverySolveOverload` | literal Budget Grid Applies To Both Directions And Every Solve Overload | PASS | 70 |
| `finiteExtremeLegacyScoresRemainAcceptedWhileObservedStatisticsCanFail` | finite Extreme Legacy Scores Remain Accepted While Observed Statistics Can Fail | PASS | 291 |
| `wholeGenerationAdmissionUsesPopulationMinusOneForDifferentSizes` | whole Generation Admission Uses Population Minus One For Different Sizes | PASS | 162 |
| `initialSolvedTakesPrecedenceOverBothLimits` | initial Solved Takes Precedence Over Both Limits | PASS | 182 |

## GeneticAlgorithmObjectiveDirectionTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmObjectiveDirectionTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `sameSeedProducesIdenticalParentTracesAndResults` | same Seed Produces Identical Parent Traces And Results | PASS | 140 |
| `tournamentSelectionUsesTheResolvedDirectionForSeededParents` | tournament Selection Uses The Resolved Direction For Seeded Parents | PASS | 38 |
| `nullDirectionIsRejectedBeforeAnyCandidateIsGenerated` | null Direction Is Rejected Before Any Candidate Is Generated | PASS | 128 |
| `equalScoresNeverReplaceTheFirstIncumbent` | equal Scores Never Replace The First Incumbent | PASS | 80 |
| `generationBestAndBestEverUpdatesRetainImprovedSolution` | generation Best And Best Ever Updates Retain Improved Solution | PASS | 58 |
| `initialBestHonorsDefaultExplicitMinimizeAndMaximize` | initial Best Honors Default Explicit Minimize And Maximize | PASS | 20 |
| `maximizationStopsOnNaturalPositiveTargetWithRawScore` | maximization Stops On Natural Positive Target With Raw Score | PASS | 114 |
| `negativeSignedZeroDoesNotReplaceFirstPositiveZeroIncumbent` | negative Signed Zero Does Not Replace First Positive Zero Incumbent | PASS | 99 |

## GeneticAlgorithmObservationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmObservationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `firstSolvedChildStillCompletesTheGenerationBeforeObservationAndStopping` | first Solved Child Still Completes The Generation Before Observation And Stopping | PASS | 139 |
| `invalidInitialSnapshotIsRejectedBeforeDeliveryOrSelection` | invalid Initial Snapshot Is Rejected Before Delivery Or Selection | PASS | 204 |
| `failedChildObjectiveDoesNotPublishAPartialGeneration` | failed Child Objective Does Not Publish APartial Generation | PASS | 234 |
| `zeroGenerationsAndInitiallySolvedRunsEmitOneFullInitialSnapshot` | zero Generations And Initially Solved Runs Emit One Full Initial Snapshot | PASS | 117 |
| `observerExceptionsPropagateUnchangedAndPreventFurtherWork` | observer Exceptions Propagate Unchanged And Prevent Further Work | PASS | 184 |
| `callbacksAreSynchronousAndRunScopedDuringAReentrantSolve` | callbacks Are Synchronous And Run Scoped During AReentrant Solve | PASS | 289 |
| `signedZeroSnapshotsRespectPopulationOrderAndResolvedDirection` | signed Zero Snapshots Respect Population Order And Resolved Direction | PASS | 270 |
| `threeLegacyOverloadsDoNotComputeAnUnrepresentableOptionalSummary` | three Legacy Overloads Do Not Compute An Unrepresentable Optional Summary | PASS | 72 |
| `permutationTspAndRealVectorRunsReplayWithAnObserver` | permutation Tsp And Real Vector Runs Replay With An Observer | PASS | 321 |
| `zeroRatesKeepMutationCallsChildEvaluationsAndLazyParentDraws` | zero Rates Keep Mutation Calls Child Evaluations And Lazy Parent Draws | PASS | 250 |
| `failedGenerationSnapshotLeavesThePriorSnapshotAsTheOnlyDeliveredOne` | failed Generation Snapshot Leaves The Prior Snapshot As The Only Delivered One | PASS | 217 |
| `nullCollaboratorsAndInvalidProblemMetadataFailBeforeInitialization` | null Collaborators And Invalid Problem Metadata Fail Before Initialization | PASS | 160 |
| `snapshotsDescribeWholePopulationsAndRemainStableAcrossGenerations` | snapshots Describe Whole Populations And Remain Stable Across Generations | PASS | 87 |
| `allPoliciesKeepLiteralParentsResultsAndRandomSentinelsWithObservation` | all Policies Keep Literal Parents Results And Random Sentinels With Observation | PASS | 32 |

## GeneticAlgorithmOperatorContractTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmOperatorContractTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `identityNoOpOperatorsRetainTheFirstIncumbentOnTies` | identity No Op Operators Retain The First Incumbent On Ties | PASS | 221 |
| `zeroCrossoverRateStillDrawsTournamentsAndGateAndCallsMutationWithZeroRate` | zero Crossover Rate Still Draws Tournaments And Gate And Calls Mutation With Zero Rate | PASS | 80 |
| `nullOperatorsAreRejectedBeforeAnyProblemCallEvenAtZeroRate` | null Operators Are Rejected Before Any Problem Call Even At Zero Rate | PASS | 155 |
| `nonfiniteScoreFromSuppliedMutationIsRejectedAfterCallbackRuns` | nonfinite Score From Supplied Mutation Is Rejected After Callback Runs | PASS | 205 |
| `oneOwnedRandomInstanceIsSuppliedToInitializationAndBothOperators` | one Owned Random Instance Is Supplied To Initialization And Both Operators | PASS | 110 |
| `twoArgumentSolveMatchesExplicitProblemOperatorsForSameSeed` | two Argument Solve Matches Explicit Problem Operators For Same Seed | PASS | 24 |
| `explicitOperatorsOverrideLegacyProblemVariationInBothDirections` | explicit Operators Override Legacy Problem Variation In Both Directions | PASS | 41 |
| `nullCrossoverResultFailsBeforeMutationAtFullRate` | null Crossover Result Fails Before Mutation At Full Rate | PASS | 177 |
| `nullMutationResultFailsBeforeChildEvaluation` | null Mutation Result Fails Before Child Evaluation | PASS | 193 |

## GeneticAlgorithmParentSelectionTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmParentSelectionTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `preparesOncePerGenerationWithFreshRawSnapshotsAndBudgets` | prepares Once Per Generation With Fresh Raw Snapshots And Budgets | PASS | 82 |
| `allOverloadsPreserveTheLiteralDefaultTraceAndRandomSentinel` | all Overloads Preserve The Literal Default Trace And Random Sentinel | PASS | 24 |
| `nullSelectionIsRejectedBeforeInitializationEvenWithNoGenerations` | null Selection Is Rejected Before Initialization Even With No Generations | PASS | 122 |
| `zeroCrossoverStillSamplesBothParentsAndDrawsEachGate` | zero Crossover Still Samples Both Parents And Draws Each Gate | PASS | 65 |
| `callbackExceptionsPropagateWithoutRetryOrWrapping` | callback Exceptions Propagate Without Retry Or Wrapping | PASS | 166 |
| `suppliedSelectionAndVariationOverrideDefaultsWithLazyEvents` | supplied Selection And Variation Override Defaults With Lazy Events | PASS | 46 |
| `zeroGenerationsAndInitiallySolvedRunsNeverPrepare` | zero Generations And Initially Solved Runs Never Prepare | PASS | 107 |
| `rejectsInvalidFirstOrSecondIndexBeforeGateOrVariation` | rejects Invalid First Or Second Index Before Gate Or Variation | PASS | 143 |
| `rngOwnershipAndFreshSolvesReproduceTheLiteralTrace` | rng Ownership And Fresh Solves Reproduce The Literal Trace | PASS | 193 |
| `nullPreparedSamplerFailsAfterInitializationBeforeAnyVariation` | null Prepared Sampler Fails After Initialization Before Any Variation | PASS | 131 |

## GeneticAlgorithmReplacementTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmReplacementTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `replacementReceivesTheSameRunRngAndItsDocumentedDrawsReplay` | replacement Receives The Same Run Rng And Its Documented Draws Replay | PASS | 164 |
| `noGenerationOrInitialSolvedSkipsPlanningAndReplacement` | no Generation Or Initial Solved Skips Planning And Replacement | PASS | 275 |
| `aDiscardedSolvedChildRemainsBestEverAndStillCompletesThePlannedBatch` | a Discarded Solved Child Remains Best Ever And Still Completes The Planned Batch | PASS | 209 |
| `opaqueSolutionsDoNotNeedEqualityHashingOrStringInspection` | opaque Solutions Do Not Need Equality Hashing Or String Inspection | PASS | 366 |
| `observationsAndNextMatingScoresUseTheExactSurvivorOrder` | observations And Next Mating Scores Use The Exact Survivor Order | PASS | 181 |
| `hugePositivePlanIsDeniedBeforeOffspringAllocationOrMating` | huge Positive Plan Is Denied Before Offspring Allocation Or Mating | PASS | 150 |
| `unobservedReplacementRetainsLegacyFiniteScoreAcceptance` | unobserved Replacement Retains Legacy Finite Score Acceptance | PASS | 355 |
| `eachEliteCountDeterminesTheActualEvaluationAndMatingBudgets` | each Elite Count Determines The Actual Evaluation And Mating Budgets | PASS | 93 |
| `allLegacySolveFormsMatchAnExplicitOneEliteReplacement` | all Legacy Solve Forms Match An Explicit One Elite Replacement | PASS | 36 |
| `nonpositivePlansFailAfterTheInitialSnapshotAndBeforeAnyMating` | nonpositive Plans Fail After The Initial Snapshot And Before Any Mating | PASS | 264 |
| `replacementExceptionsPropagateAfterAllChildrenButBeforePublication` | replacement Exceptions Propagate After All Children But Before Publication | PASS | 303 |
| `replacementAndObserverAndOtherCollaboratorsAreRequiredBeforeInitialization` | replacement And Observer And Other Collaborators Are Required Before Initialization | PASS | 249 |
| `foreignAndEqualButRewrappedSurvivorsAreRejectedByIdentity` | foreign And Equal But Rewrapped Survivors Are Rejected By Identity | PASS | 327 |
| `literalBudgetGridsUsePlannedChildrenInsteadOfTheOldPopulationMinusOne` | literal Budget Grids Use Planned Children Instead Of The Old Population Minus One | PASS | 127 |
| `nullReplacementPopulationReturnsNoPartialGenerationSnapshot` | null Replacement Population Returns No Partial Generation Snapshot | PASS | 295 |
| `zeroElitesCanLoseThePopulationBestWithoutLosingTheResultIncumbent` | zero Elites Can Lose The Population Best Without Losing The Result Incumbent | PASS | 196 |
| `typedDomainsReplayAcrossEliteCountsPoliciesSeedsAndObservationModes` | typed Domains Replay Across Elite Counts Policies Seeds And Observation Modes | PASS | 380 |
| `repeatedSurvivorSlotsAndLaterReturnListEditsDoNotCorruptThePopulation` | repeated Survivor Slots And Later Return List Edits Do Not Corrupt The Population | PASS | 227 |
| `explicitDefaultKeepsAllFourPoliciesLiteralTracesAndRngSentinels` | explicit Default Keeps All Four Policies Literal Traces And Rng Sentinels | PASS | 65 |
| `planningExceptionsPropagateWithoutSelectionOrAdditionalEvaluation` | planning Exceptions Propagate Without Selection Or Additional Evaluation | PASS | 287 |
| `variablePlansAreCalledOnceAndTheDeniedNextPlanDoesNoGenerationWork` | variable Plans Are Called Once And The Denied Next Plan Does No Generation Work | PASS | 112 |
| `observerAndChildFailuresDoNotPublishPartialResultsOrAdvanceAnotherPlan` | observer And Child Failures Do Not Publish Partial Results Or Advance Another Plan | PASS | 340 |
| `wrongSizesAndNullSurvivorSlotsAreRejected` | wrong Sizes And Null Survivor Slots Are Rejected | PASS | 311 |

## GeneticAlgorithmSteadyStateTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/GeneticAlgorithmSteadyStateTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `zeroGenerationInitialSolvedAndSolvedChildKeepTheExistingPrecedence` | zero Generation Initial Solved And Solved Child Keep The Existing Precedence | PASS | 74 |
| `allParentPoliciesAndBothDirectionsReplayWithoutObserverDraws` | all Parent Policies And Both Directions Replay Without Observer Draws | PASS | 90 |
| `oneChildAccountingWorksForDifferentPopulationSizes` | one Child Accounting Works For Different Population Sizes | PASS | 124 |
| `typedTspAndContinuousRunsMatchTheirUnobservedSeededReferences` | typed Tsp And Continuous Runs Match Their Unobserved Seeded References | PASS | 135 |
| `minimizeLiteralCyclesRejectThenReplaceAtTheFirstWorstPosition` | minimize Literal Cycles Reject Then Replace At The First Worst Position | PASS | 30 |
| `whollyRejectedCyclesStillAdvanceEvaluationsGenerationsAndMetadata` | wholly Rejected Cycles Still Advance Evaluations Generations And Metadata | PASS | 109 |
| `maximizeLiteralCyclesKeepOtherSlotsAndUseOneChildPerCycle` | maximize Literal Cycles Keep Other Slots And Use One Child Per Cycle | PASS | 45 |
| `literalBudgetGridCountsRejectedOrAcceptedChildrenEqually` | literal Budget Grid Counts Rejected Or Accepted Children Equally | PASS | 56 |

## ObjectiveDirectionTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/ObjectiveDirectionTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `maximizeAcceptsOnlyStrictlyLargerFiniteScores` | maximize Accepts Only Strictly Larger Finite Scores | PASS | 18 |
| `comparesFiniteExtremesWithoutArithmetic` | compares Finite Extremes Without Arithmetic | PASS | 34 |
| `rejectsNonfiniteArgumentsInEitherPosition` | rejects Nonfinite Arguments In Either Position | PASS | 42 |
| `signedZerosTieInBothDirections` | signed Zeros Tie In Both Directions | PASS | 26 |
| `minimizeAcceptsOnlyStrictlySmallerFiniteScores` | minimize Accepts Only Strictly Smaller Finite Scores | PASS | 11 |

## OptimizationFrameworkTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/OptimizationFrameworkTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `geneticAlgorithmSupportsNoCrossoverAndEarlySolvedInitialPopulation` | genetic Algorithm Supports No Crossover And Early Solved Initial Population | PASS | 39 |
| `validatesEveryConfigurationBoundaryAndExposesImmutableSettings` | validates Every Configuration Boundary And Exposes Immutable Settings | PASS | 14 |
| `optimizationUtilitiesKeepPermutationAndBoundInvariants` | optimization Utilities Keep Permutation And Bound Invariants | PASS | 76 |
| `rejectsInvalidProblemDefinitionsSolutionsAndFitness` | rejects Invalid Problem Definitions Solutions And Fitness | PASS | 63 |

## ProblemCatalogTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/ProblemCatalogTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `demoCliRunsASeededFamilyWithConfigurableParameters` | demo Cli Runs ASeeded Family With Configurable Parameters | PASS | 58 |
| `seededRunsAreReproducible` | seeded Runs Are Reproducible | PASS | 44 |
| `demoCliRejectsInvalidAndInconsistentParameters` | demo Cli Rejects Invalid And Inconsistent Parameters | PASS | 76 |
| `rejectsUnknownCatalogEntries` | rejects Unknown Catalog Entries | PASS | 37 |
| `catalogExposesAndRunsEveryBundledProblem` | catalog Exposes And Runs Every Bundled Problem | PASS | 17 |

## ProblemCatalogVerificationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/ProblemCatalogVerificationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `seededDiscreteDemosMatchExhaustiveOrProvenOptima` | seeded Discrete Demos Match Exhaustive Or Proven Optima | PASS | 17 |
| `continuousAndLearningDemosMeetDocumentedQualityThresholds` | continuous And Learning Demos Meet Documented Quality Thresholds | PASS | 37 |

