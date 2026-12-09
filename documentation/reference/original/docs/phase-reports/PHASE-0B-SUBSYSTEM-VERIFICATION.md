# Phase 0B: Subsystem Verification Classification Table

**Date:** 2026-11-25
**Phase:** 0B (Deterministic Compatibility Verification Gate)
**Packet:** 0B-R7 (evidence-based rebuild)
**Base commit:** 2c6312e (R6)
**Status:** R7 READY FOR REVIEW; Phase 0B remains pending R8/R9 and final review

---

## Scope and Method

Each row cites an existing test method and the assertion that supports the claim. The repository contains no GAucsd C source or original-C oracle, so no row is classified as `Verified equivalent`. Java self-regression, matching names, shared seeds, and hand-calculated Java sequences do not prove C/Java equivalence. Limitations are stated in the final column.

## Classification Legend

| Classification | Required meaning |
|---|---|
| **Verified equivalent** | Direct, identified GAucsd source/version/function plus an exact comparison supporting that specific behavior |
| **Characterized JSGA behavior** | Existing assertions describe JSGA behavior; equivalence to GAucsd is not established |
| **Intentional difference** | A documented, supported difference with its rationale |
| **JSGA/GAlib-inspired extension** | JSGA capability outside the verified GAucsd baseline; exact GAlib provenance is a separate, unestablished question |
| **Unverified** | The specific claim lacks adequate inspected evidence |
| **Not implemented** | Source inspection establishes that the named capability is absent |

---

## Complete Subsystem Classification Table

| # | Subsystem | GAucsd behavior | JSGA implementation | Classification | Evidence class#method | Exact assertion or fixture | Remaining limitation |
|---|---|---|---|---|---|---|---|
| 1 | Packed bits/codecs | Not inspected (no C source) | `EncodeUtils.pack` and `DecodeUtils.unpack` convert logical bits to packed bytes and back | Characterized JSGA behavior | `EncodingUtilitiesTest#packsAndUnpacksBitsForFullAndPartialBytes` | Asserts packed bytes and unpacked bits for full and partial bytes | No GAucsd comparison |
| 2 | Integer and Gray codecs | Not inspected | `EncodeUtils.intToBinary`, `binaryToInt`, `binaryToGray`, `grayToBinary`, and `DecodeUtils.degray`; LSB-first order | Characterized JSGA behavior | `EncodingUtilitiesTest#integerAndGrayConversionsUseConsistentLeastSignificantBitFirstOrder` | Asserts integer and Gray conversion values in LSB-first order | No GAucsd comparison |
| 3 | Initialization | Not inspected | `RandomInitializer` fills bytes via injected `Random.nextBytes`, then masks padding | Characterized JSGA behavior | `RandomInitializerTest#initializationIsRepeatableAndClearsUnusedPaddingBits` | Same seed gives same bytes; unused padding bits are cleared | Does not establish GAucsd super-uniform initialization or cross-language seed equality |
| 4 | Initialization (GAucsd super-uniform) | Claimed in older docs, not verified | Not applicable | Unverified | None | None | No direct GAucsd source or test |
| 5 | Rank selection | Not inspected | `RankSelector` sorts by fitness; linear rank weights from injected RNG | JSGA/GAlib-inspired extension | `RankSelectorRngConsumptionTest#rankSelectorProducesHandCalculatedExactSequence`; `RankSelectorRngConsumptionTest#rankSelectorIgnoresGlobalRandomUtilsState` | Exact-sequence test asserts 10 double draws, zero integer draws, and the hand-calculated selections; the independence test asserts the global `RandomUtils` state does not affect the result | Not a line-by-line GAlib or GAucsd port |
| 6 | Tournament selection | Not inspected | `max(1, ceil(selectionPressure * size))` candidates sampled without replacement; lower fitness wins; ties keep the earlier sampled candidate | JSGA/GAlib-inspired extension | `FitnessWeightedSelectorTest#rankAndTournamentSelectionPreferTheMinimumFitness` | Asserts the lower-fitness individual is preferred | No dedicated tie-break test; no exact-sequence test |
| 7 | Roulette selection | Not inspected | `RouletteSelector` uses `SelectionWeights.forMinimization` and one pointer draw per selection | JSGA/GAlib-inspired extension | `FitnessWeightedSelectorTest#rouletteSelectionHandlesNegativeFitnessAndFavorsMinimum` | Asserts negative-fitness minimization preference | No exact-sequence test; no GAucsd comparison |
| 8 | Fitness weights (Roulette and SUS) | Not inspected | `SelectionWeights.forMinimization` normalized weights | Characterized JSGA behavior | `SelectionWeightsTest#producesNormalizedWeightsForZeroTiedAndExtremeFitnessValues` | Asserts normalized weights for zero, tied, and extreme fitness values | Weight formula is not proven to match GAucsd |
| 9 | SUS selection (non-degenerate) | Not inspected | `StochasticUniversalSamplingSelector` with one initial draw and equally spaced pointers | Characterized JSGA behavior | `StochasticUniversalSamplingSelectorRngConsumptionTest#susSelectorNonDegeneratePopulationProducesHandCalculatedSequence`; `StochasticUniversalSamplingSelectorRngConsumptionTest#susIgnoresGlobalRandomUtilsState` | Exact-sequence test asserts one double draw, zero integer draws, and a hand-calculated three-parent sequence with 7 × parent 1, 3 × parent 2; the independence test asserts the global `RandomUtils` state does not affect the result | Describes JSGA behavior only; original GAucsd SUS semantics are not established |
| 10 | SUS selection (degenerate) | Not inspected | Same implementation with extreme fitness gap | Characterized JSGA behavior | `StochasticUniversalSamplingSelectorRngConsumptionTest#susSelectorDegeneratePopulationSelectsAllFromBetterParent` | Asserts all selections come from the better parent | Two-parent case only |
| 11 | SUS selection semantics vs original GAucsd | Not available locally | Not applicable | Unverified | None | None | Requires GAucsd source or oracle |
| 12 | Gap handling (population overload) | Not inspected | `GapHandler` population overload; Fisher-Yates via `nextInt(bound)` | Characterized JSGA behavior | `GapHandlerTest#populationGapHandlerFisherYatesExactSequence`; `GapHandlerTest#populationGapResultIsIndependentOfGlobalRandomUtilsSeed` | Exact-sequence test asserts population `[22,24,3,1,2]`, bounds `{5,4,3,2,5,4,3,2}`, eight integer draws, zero double draws, clone identity against original parents and original selected offspring, unchanged input genes, and unchanged global RNG snapshot; the independence test asserts the global seed does not affect the result | Survivor indexing differs from the array overload; no GAucsd comparison |
| 13 | Gap handling (array overload) | Not inspected | `GapHandler` array overload | Characterized JSGA behavior | `GapHandlerTest#arrayGapHandlerFisherYatesExactSequence`; `GapHandlerTest#arrayGapResultIsIndependentOfGlobalRandomUtilsSeed` | Exact-sequence test asserts array `[12,14,2,0,4,99]`, exact bounds, eight integer draws, zero double draws, and an unchanged global RNG snapshot; the independence test asserts the global seed does not affect the result | Survivor indexing differs from the population overload |
| 14 | Gap fractional truncation and singletons | Name cites GAucsd; not verified | Fractional gap truncates; singleton populations supported | Characterized JSGA behavior | `GapHandlerTest#fractionalGapTruncatesLikeGAucsdAndSupportsSingletonPopulations` | Asserts replacement counts for fractional gaps and singleton inputs | Test name claims GAucsd; the assertions do not prove it |
| 15 | Gap null validation | Not applicable | Both overloads reject a null generator | Characterized JSGA behavior | `GapHandlerTest#nullGeneratorIsRejectedForSingletonPopulationsOnBothOverloads` and `GapHandlerTest#gapHandlerRejectsNullRandomGenerator` | Null generator throws on both overloads, including singleton populations | Validation only |
| 16 | Mutation (bit flip) | Not inspected | `BitFlipMutation` implementing the `Mutation` contract, bit-flip at configured rate | Characterized JSGA behavior | `MutationOperatorTest#bitFlipAtRateOneFlipsEveryLogicalBitAndKeepsPaddingClear` | Rate 1 flips every logical bit and keeps padding clear | No GAucsd comparison |
| 17 | Mutation (swap) | Not inspected | Swap mutation preserves set-bit count | Characterized JSGA behavior | `MutationOperatorTest#swapMutationPreservesTheNumberOfSetBitsAndSourceGenome` | Asserts set-bit count and source genome preserved | No GAucsd comparison |
| 18 | Crossover (one- and two-point) | Not inspected | One- and two-point crossover on logical loci | Characterized JSGA behavior | `CrossoverOperatorTest#onePointAndTwoPointCrossoverPreserveTheirExpectedSegmentShapes` | Asserts expected segment shapes | No GAucsd comparison |
| 19 | Elitism | Not inspected | `ElitismHandler` preserves the lowest-fitness individual | Characterized JSGA behavior | `ElitismHandlerTest#preservesLowestFitnessIndividualRegardlessOfItsPositionAndReplacesWorstChild` | Elite survives and replaces the worst child | No GAucsd comparison |
| 20 | Evaluation, cache, and counting | Not inspected | `FitnessEvaluator` evaluates only dirty individuals and returns the call count | Characterized JSGA behavior | `FitnessEvaluatorTest#evaluatesOnlyDirtyIndividualsAndReturnsTheNumberOfObjectiveCalls` | Asserts only dirty individuals are evaluated and the count is returned | No GAucsd comparison |
| 21 | Fitness sharing | Not inspected; presence/absence in original GAucsd unverified | Adjusted fitness recalculated from cached raw fitness | JSGA/GAlib-inspired extension | `FitnessEvaluatorTest#fitnessSharingRecalculatesEveryAdjustedScoreFromCachedRawFitness` | Asserts each adjusted score is recomputed from raw fitness | Classification describes the project's extension scope only; it does not prove original GAucsd lacked fitness sharing or that GAlib supplied this implementation |
| 22 | Measurement | Not inspected | `MeasureEngine` minimization metrics and cumulative objective evaluation count | Characterized JSGA behavior | `MeasureEngineTest#tracksMinimizationMetricsAndCumulativeObjectiveEvaluationCount` | Asserts metrics and cumulative evaluation count | No GAucsd comparison |
| 23 | Best-set | Not inspected | `BestSetManager` keeps unique best genotypes in ascending fitness order | Characterized JSGA behavior | `BestSetManagerTest#retainsBestUniqueGenotypesInAscendingFitnessOrder` | Asserts unique, ascending best entries | Archive is not restored by checkpoint (row 31) |
| 24 | Convergence | Not inspected | `ConvergenceChecker` identifies lost and converged bits | Characterized JSGA behavior | `ConvergenceCheckerTest#analyze_ShouldIdentifyLostAndConvergedBits` | Asserts counts only: lost count 1, converged count 1, bias within [0,1]; does not assert bit sets | Not exercised in the golden fixture |
| 25 | Done and stopping | Not inspected | `DoneChecker` plateau and trial limits | Characterized JSGA behavior | `DoneCheckerTest#plateauCountsFromFirstObservedBestAndResetsOnMinimizingImprovement`; `DoneCheckerTest#trialLimitTerminatesAtOrAboveLimitAndZeroDisablesIt` | Plateau test asserts counting from the first observed best and reset on minimizing improvement; trial-limit test asserts limit 3 terminates at 3 and not at 2, and zero disables the limit | Not exercised in the golden fixture |
| 26 | DPE decoding | Not inspected | `DPEngine` decodes contiguous segments with configured scales | Characterized JSGA behavior | `DPEngineTest#decodesContiguousParameterSegmentsUsingConfiguredScales` | Asserts decoded values for contiguous segments | No GAucsd comparison |
| 27 | DPE zoom | Not inspected | `DPEngine` zooms rare alleles and writes the adjusted range | Characterized JSGA behavior | `DPEngineTest#zoomsRareAllelesAndWritesTheAdjustedRange` | Asserts the adjusted range after zooming | No GAucsd comparison |
| 28 | Schema analysis | Not inspected | `SchemaAnalyzer` counts schemata and does not overwrite the input | Characterized JSGA behavior | `SchemaAnalyzerTest#analyzesSchemaCountsAndDoesNotOverwriteTheInputSchema` | Asserts counts and unchanged input schema | No GAucsd comparison |
| 29 | Checkpoint population, generation, and evaluations | Not inspected | Writer and reader store population data, generation, and evaluation count | Characterized JSGA behavior | `CheckpointRoundTripTest#roundTripsPackedGenomesFitnessAndEvaluationState`; `CheckpointRoundTripTest#roundTripsRandomSnapshotAndEvaluationCount` | First test asserts index-by-index population and fitness state; second asserts generation 4, evaluation count 19, and four snapshot values | Population size and gene length are supplied by the caller, not stored |
| 30 | Checkpoint RNG snapshot (file) | Not inspected | Four-value snapshot written and restored | Characterized JSGA behavior | `CheckpointRoundTripTest#roundTripsRandomSnapshotAndEvaluationCount` | Asserts restored four-value snapshot and evaluation count | Serialization only; no multi-generation stream test |
| 31 | Checkpoint archived state | Not applicable | Best-set and measurement/stopping histories are not restored | Not implemented | None (source inspection of `CheckpointReader`) | None | Restart does not restore archived best-set or measurement histories |
| 32 | Checkpoint restart next-generation replay | Not applicable | Restart from checkpoint at generation 1 | Characterized JSGA behavior | `MainSimulatorProblemTest#checkpointRestartReplaysTheSameNextGenerationAsAnUninterruptedRun` | Compares the printed Generation 2 block, including ordered genomes and fitness formatted to two decimals | Compares only the printed Generation 2 block. Does not compare full-precision fitness, raw fitness, evaluation flags/counts, best-set history, statistics, or complete lifecycle state. The helper returns an empty string when the block is missing, and the test does not explicitly assert non-empty blocks |
| 33 | In-memory RNG snapshot | Not inspected | `RandomUtils.snapshot` and `RandomUtils.restore`, backed by the nested `StatefulRandom` generator | Characterized JSGA behavior | `EncodingUtilitiesTest#randomSnapshotRestoresPrimitiveAndGaussianSequence` | Restored integer, cached Gaussian, and double sequence matches | In-memory only; no multi-generation lifecycle |
| 34 | Golden lifecycle (Sphere) | Fixture is not a GAucsd oracle | Rank selection, seed 42, 4 individuals, 13-bit genes, snapshots 0, 1, 2, gap 0.25, mutation 0.01, crossover 0, elitism and DPE enabled | Characterized JSGA behavior | `GoldenRunSphereTest#goldenRunProducesExactFixtureOutputInUsAndGermanLocales` | Complete captured text equals the fixture after CRLF-to-LF normalization, under US and German locales | Covers only the golden path; not raw byte equality or full-precision internal state |
| 35 | Configuration and reporting validation | Not inspected | `MainSimulator` validates configuration before printing or running | Characterized JSGA behavior | `MainSimulatorTest#mainRejectsInvalidConfigurationBeforePrintingOrStartingTheRun` | Asserts rejection before output | No GAucsd comparison |
| 36 | Scripted RNG infrastructure | Not applicable | `ScriptedRandomGenerator` is test support | Characterized JSGA behavior | `ScriptedRandomGeneratorTest#nextIntBoundReturnsScriptedValues` | Scripted int-bound values are returned in order | Test support only, not a GAucsd algorithm |
| 37 | Cross-language same-seed equality | Not available locally | Not applicable | Unverified | None | None | Requires GAucsd oracle |

---

## Summary by Classification

| Classification | Count |
|---|---|
| **Verified equivalent** | 0 |
| **Characterized JSGA behavior** | 29 |
| **Intentional difference** | 0 |
| **JSGA/GAlib-inspired extension** | 4 |
| **Unverified** | 3 |
| **Not implemented** | 1 |
| **Total rows** | 37 |

---

## Factual Contradictions Outside R7 (not repaired here)

R8A status: items below were reconciled or explicitly superseded in R8A, with the authoritative current statements in `docs/GAUCSD_COMPATIBILITY.md` (v1.1). Historical reports carry superseded banners and their bodies are preserved.

1. Reconciled in R8A: the golden fixture is Rank-selection based, not SUS (`GAUCSD_COMPATIBILITY.md` Section 11).
2. Reconciled in R8A: the array Gap overload null-check claim is withdrawn; both overloads reject null RNG. The stale statement in `phase-0A-completion.md` is superseded by its banner.
3. Reconciled in R8A: unsupported "Equivalent" and "Original GAucsd" labels were removed from the compatibility map; unverified provenance is stated explicitly.
4. Superseded by banner in R8A: `phase-0B-completion.md` "COMPLETE", "byte-for-byte", and "Documentation complete" claims. The fixture comparison is CRLF-to-LF normalized text.
5. Superseded by banner in R8A: `phase-0A-completion.md` "COMPLETE" and "READY FOR EXTERNAL REVIEW" claims.
6. Remaining for R8B: `phase-0B-coverage-summary.txt` and `phase-0B-test-summary.txt` (stale 296-test counts) remain pending fresh clean-build metrics. They are not current evidence.
