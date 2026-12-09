# Test catalog: com.rafaelgpq.jsga.optimization.selection

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## LinearRankParentSelectionTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/selection/LinearRankParentSelectionTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `changingMagnitudesWithoutChangingOrderKeepsLiteralChoices` | changing Magnitudes Without Changing Order Keeps Literal Choices | PASS | 143 |
| `hugeLongBudgetDoesNotAllocateByCountAndSingletonStillDrawsEachTime` | huge Long Budget Does Not Allocate By Count And Singleton Still Draws Each Time | PASS | 125 |
| `independentBudgetsAndNullZeroExhaustionNeverConsumeExtraDraws` | independent Budgets And Null Zero Exhaustion Never Consume Extra Draws | PASS | 94 |
| `finiteExtremesAndSubnormalDifferencesAreRankedWithoutMagnitudeScaling` | finite Extremes And Subnormal Differences Are Ranked Without Magnitude Scaling | PASS | 63 |
| `literalDistinctRanksUseOriginalIndexOrderInBothDirections` | literal Distinct Ranks Use Original Index Order In Both Directions | PASS | 44 |
| `snapshotSurvivesScoreReplacementAndClearingWithoutChangingInput` | snapshot Survives Score Replacement And Clearing Without Changing Input | PASS | 79 |
| `nontrivialTieGroupsReceiveTheirMeanOrdinalWeights` | nontrivial Tie Groups Receive Their Mean Ordinal Weights | PASS | 135 |
| `equalScoresAndSignedZerosAreUniformWithExactBoundaries` | equal Scores And Signed Zeros Are Uniform With Exact Boundaries | PASS | 52 |
| `validatesArgumentsEvenWithZeroBudget` | validates Arguments Even With Zero Budget | PASS | 23 |
| `sharedPolicyIntegratesWithTheRunnerAndReplaysFrozenTraces` | shared Policy Integrates With The Runner And Replays Frozen Traces | PASS | 152 |

## RouletteParentSelectionTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/selection/RouletteParentSelectionTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `zeroBudgetAndNullRandomNeverConsumeAValidPickOrDraw` | zero Budget And Null Random Never Consume AValid Pick Or Draw | PASS | 104 |
| `literalMinAndMaxChoicesConsumeExactlyOneDoublePerPick` | literal Min And Max Choices Consume Exactly One Double Per Pick | PASS | 44 |
| `hugeLongBudgetDoesNotAllocateByCountAndSingletonStillDrawsEachTime` | huge Long Budget Does Not Allocate By Count And Singleton Still Draws Each Time | PASS | 123 |
| `equalAndSignedZeroScoresHaveExactHalfOpenBoundaryBehavior` | equal And Signed Zero Scores Have Exact Half Open Boundary Behavior | PASS | 51 |
| `preparationsHaveIndependentBudgetsAndNoDrawOnExhaustion` | preparations Have Independent Budgets And No Draw On Exhaustion | PASS | 88 |
| `sharedMappingHandlesNegativeExtremeAndSubnormalScores` | shared Mapping Handles Negative Extreme And Subnormal Scores | PASS | 60 |
| `snapshotSurvivesScoreReplacementAndClearingWithoutChangingInput` | snapshot Survives Score Replacement And Clearing Without Changing Input | PASS | 73 |
| `roundedUniformTailFallsBackToTheLastIndex` | rounded Uniform Tail Falls Back To The Last Index | PASS | 135 |
| `validatesArgumentsEvenWithZeroBudget` | validates Arguments Even With Zero Budget | PASS | 23 |
| `sharedPolicyIntegratesWithTheRunnerAndReplaysFrozenTraces` | shared Policy Integrates With The Runner And Replays Frozen Traces | PASS | 143 |

## StochasticUniversalParentSelectionTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/selection/StochasticUniversalParentSelectionTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `snapshotSurvivesCallerMutationAndClearingAcrossPicks` | snapshot Survives Caller Mutation And Clearing Across Picks | PASS | 86 |
| `nullAndExhaustionNeverDrawOrAdvanceTheRound` | null And Exhaustion Never Draw Or Advance The Round | PASS | 112 |
| `uniformRoundKeepsOnePhaseIncludingTheUpperEndpointNeighbor` | uniform Round Keeps One Phase Including The Upper Endpoint Neighbor | PASS | 44 |
| `sharedMappingHandlesNegativeExtremeAndSubnormalScores` | shared Mapping Handles Negative Extreme And Subnormal Scores | PASS | 59 |
| `preparationsOwnDifferentWeightsBudgetsAndPhases` | preparations Own Different Weights Budgets And Phases | PASS | 102 |
| `longMaxBudgetAndSingletonUseOnlyTheFirstPhaseDraw` | long Max Budget And Singleton Use Only The First Phase Draw | PASS | 136 |
| `weightedMinAndMaxProduceLiteralCorrelatedSequences` | weighted Min And Max Produce Literal Correlated Sequences | PASS | 53 |
| `sharedPolicyIntegratesWithTheRunnerAndReplaysFrozenTraces` | shared Policy Integrates With The Runner And Replays Frozen Traces | PASS | 153 |
| `validatesArgumentsEvenForZeroBudget` | validates Arguments Even For Zero Budget | PASS | 23 |
| `singlePickHonorsExactBoundariesSignedZerosAndEpsilonTail` | single Pick Honors Exact Boundaries Signed Zeros And Epsilon Tail | PASS | 71 |

## TournamentParentSelectionTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/selection/TournamentParentSelectionTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `seededInterleavedTraceMatchesAcceptedRunnerParentIds` | seeded Interleaved Trace Matches Accepted Runner Parent Ids | PASS | 167 |
| `sameSeedReplaysAndExhaustedZeroBudgetDoesNotDraw` | same Seed Replays And Exhausted Zero Budget Does Not Draw | PASS | 124 |
| `largeBudgetAcceptsSamplesWithoutCountBasedAllocation` | large Budget Accepts Samples Without Count Based Allocation | PASS | 154 |
| `prepareRejectsInvalidArgumentsEvenWithZeroBudget` | prepare Rejects Invalid Arguments Even With Zero Budget | PASS | 24 |
| `constructorRejectsNonPositiveTournamentSizes` | constructor Rejects Non Positive Tournament Sizes | PASS | 16 |
| `prepareCopiesScoresSoMutatingTheSourceListHasNoEffect` | prepare Copies Scores So Mutating The Source List Has No Effect | PASS | 83 |
| `signedZeroTieKeepsFirstSampledWinnerAndSubnormalIsNotZero` | signed Zero Tie Keeps First Sampled Winner And Subnormal Is Not Zero | PASS | 71 |
| `scriptedMinimizeAndMaximizeChooseLiteralIndicesWithDrawCounts` | scripted Minimize And Maximize Choose Literal Indices With Draw Counts | PASS | 53 |
| `nullRandomIsRejectedWithoutConsumingBudget` | null Random Is Rejected Without Consuming Budget | PASS | 143 |
| `separatePreparationsHaveIndependentBudgets` | separate Preparations Have Independent Budgets | PASS | 104 |

