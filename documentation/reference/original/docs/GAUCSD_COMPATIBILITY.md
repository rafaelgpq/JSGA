# GAucsd Compatibility Map

**Date:** November 25, 2026 (Phase 0B-R8A reconciliation)
**Version:** 1.1
**Status:** Current preservation specification. Compatibility claims are limited to the evidence cited here.

---

## 1. Authority and Scope

This document is the current preservation specification for the GAucsd-derived packed-binary engine in JSGA. It replaces the October 5, 2026 version (1.0), which contained unsupported equivalence labels.

| Document | Role |
|----------|------|
| `docs/GAUCSD_COMPATIBILITY.md` (this file) | Current claims, limitations, and the checkpoint evidence table (Section 9) |
| `docs/phase-reports/PHASE-0B-SUBSYSTEM-VERIFICATION.md` | Detailed dated inventory of 37 evidence rows with `Class#method` citations (R7) |
| `docs/phase-reports/phase-0B-closure-completion.md` | Current Phase 0B closure report within its stated scope |
| `docs/phase-reports/phase-0A-completion.md`, `phase-0B-completion.md` | Historical; superseded for current acceptance (see their notices) |

**Coexistence charter:**

> Preserve and support the GAucsd-derived packed-binary engine while adding compatible, strongly typed, GAlib-inspired representations, operators, and policies in later approved phases. Both capability families remain available for appropriate problems. Consolidate shared semantics gradually without destroying specialized behavior.

**Evidence limits:**

- No original GAucsd C source or executable oracle is included in this snapshot. This document therefore does not establish exact C/Java equivalence, original algorithm details, RNG lineage, or the presence or absence of any feature in GAucsd.
- Behavior described as "characterized" is what the JSGA source and tests establish. It is not a claim that GAucsd does the same thing.
- Equivalence to GAucsd is **unverified** for every row unless a future packet supplies the original source or an oracle and an exact comparison.

---

## 2. Classification Scheme

These six classifications match the R7 subsystem table.

| Classification | Meaning in this document |
|----------------|--------------------------|
| **Verified equivalent** | Direct GAucsd source/version/function plus an exact comparison. None is established in this snapshot. |
| **Characterized JSGA behavior** | Existing assertions or source inspection describe JSGA behavior. GAucsd equivalence is not established. |
| **Intentional difference** | A documented, supported difference with its rationale. |
| **JSGA/GAlib-inspired extension** | JSGA capability outside the verified GAucsd baseline. GAlib provenance is a separate question. |
| **Unverified** | The claim lacks adequate inspected evidence. |
| **Not implemented** | Source inspection shows the capability is absent. |

---

## 3. Current Preservation Summary

| Area | JSGA implementation | Current status | Evidence and limits |
|------|---------------------|----------------|---------------------|
| Packed binary genes | `model/Individual`, `util/EncodeUtils`, `util/DecodeUtils` | Characterized JSGA behavior | Bit packing and padding are asserted by `EncodingUtilitiesTest` and mutation/initialization padding tests. Matching GAucsd packing is unverified. |
| Random initialization | `init/RandomInitializer` | Characterized JSGA behavior; GAucsd super-uniform initialization **unverified** | `initialize` fills each gene with an injected `java.util.Random.nextBytes` and clears unused padding bits. Tests: `RandomInitializerTest#initializationIsRepeatableAndClearsUnusedPaddingBits`, `#producesExactlyTheRequestedNumberOfBitsForAlignedAndUnalignedLengths`. The "super-uniform" description is not verified against GAucsd. Cross-language same-seed equality is unverified. |
| Manual initialization | `init/ManualInitializer` | Characterized JSGA behavior | Values are supplied externally; no GAucsd comparison exists. |
| Global RNG utilities | `util/RandomUtils` | Characterized JSGA behavior | `RandomUtils` uses a nested `StatefulRandom` (derived from `java.util.Random`) that also caches Gaussian state. Its four-value `snapshot` and `restore` are used by checkpointing. It is **not** an unchanged standard Java `Random` stream, and no GAucsd RNG algorithm is assigned to it. Tests: `EncodingUtilitiesTest#randomSnapshotRestoresPrimitiveAndGaussianSequence`. |
| Selection | `selection/*` | Characterized JSGA behavior | See Section 4. |
| Generation gap | `selection/GapHandler` | Characterized JSGA behavior | See Section 5. |
| Mutation and crossover | `recombine/mutation/*`, `recombine/crossover/*` | Characterized JSGA behavior | See Section 6. |
| Elitism | `elitism/ElitismHandler` | Characterized JSGA behavior | See Section 7. |
| Evaluation and measurement | `evaluation/FitnessEvaluator`, `measure/MeasureEngine` | Characterized JSGA behavior | Minimization and sigma-window behavior are asserted by `MeasureEngineTest#tracksMinimizationMetricsAndCumulativeObjectiveEvaluationCount` and `#implicitTrialCountsAndNegativeWindowUseTheSigmaFormula`. |
| DPE | `dpe/DPEngine` | Characterized JSGA behavior | See Section 8. |
| Convergence and stopping | `analysis/ConvergenceChecker`, `core/DoneChecker` | Characterized JSGA behavior | See Section 10. |
| Schema analysis | `schema/SchemaAnalyzer` | Characterized JSGA behavior | Validated by `SchemaAnalyzerTest#analyzesSchemaCountsAndDoesNotOverwriteTheInputSchema` and `#rejectsInvalidSchemaFilesFitnessAndPopulationShapes`. GAucsd schema output is unverified. |
| Best-set tracking | `track/BestSetManager` | Characterized JSGA behavior | Minimization direction. See Section 10. |
| Checkpoint and restart | `checkpoint/*` | Partially verified | See Section 9 (R6 evidence table, retained). |
| Configuration and output | `config/*`, `report/*` | Characterized JSGA behavior | Output contract below. GAucsd report-format equivalence is unverified. |

**Output and locale contract:** Human-readable output uses American English and `Locale.US` formatting. The German locale is a hostile regression environment: `GoldenRunSphereTest#goldenRunProducesExactFixtureOutputInUsAndGermanLocales` asserts that the complete golden-run output is identical under US and German JVM defaults and matches the fixture after line-ending normalization. Other reporting modes are not universally certified by this one configuration. The German locale is a hostile regression environment, not an alternative output format. `Locale.ROOT` may be used for deterministic technical formatting (for example, `DebugUtils`). Production code does not change the JVM locale.

---

## 4. Selection

### 4.1 Mapping

| JSGA | Current behavior | Classification | Evidence |
|------|------------------|----------------|----------|
| `selection/StochasticUniversalSamplingSelector` | Draws one initial offset with `random.nextDouble()` divided by the number of selections, then walks the pointers. Null generator rejected. | Characterized JSGA behavior | `StochasticUniversalSamplingSelectorRngConsumptionTest#susSelectorConsumesOneInitialDrawFromSuppliedGenerator`, `#susSelectorNonDegeneratePopulationProducesHandCalculatedSequence`, `#rejectsNullRandomGenerator`. Equivalence with GAucsd SUS is **unverified**. |
| `selection/SelectionWeights` | Converts fitness to nonnegative weights for minimization. | Characterized JSGA behavior | Used by SUS and roulette selection. |
| `selection/RankSelector` | Rank-based selection (JSGA/GAlib-inspired extension). Consumes the supplied generator. | JSGA/GAlib-inspired extension | `RankSelectorRngConsumptionTest#rankSelectorIgnoresGlobalRandomUtilsState` (the exact-sequence test asserts 10 double draws and zero integer draws). |
| `selection/TournamentSelector` | Sample size is `max(1, ceil(pressure * populationSize))`. Samples are drawn without replacement within one tournament. The lower fitness wins (minimization). On a tie, the earlier sampled candidate is retained. | JSGA/GAlib-inspired extension | Source inspection of `TournamentSelector`. Cited test: `FitnessWeightedSelectorTest#rankAndTournamentSelectionPreferTheMinimumFitness`. The sample-size and tie rules are not isolated by a dedicated test. |
| `selection/RouletteSelector` | Cumulative fitness spin. | JSGA/GAlib-inspired extension | Source inspection; no GAucsd comparison. |

Notes:

- Binary comparisons minimize fitness. This is the actual default. No shared maximize/minimize contract is claimed.
- The `FitnessWeightedSelector` class named in earlier versions of this document does not exist. The weighted test is `FitnessWeightedSelectorTest`, which exercises the selectors listed above.

---

## 5. Generation Gap

`selection/GapHandler` provides two overloads with different survivor-indexing behavior. Neither is claimed to be identical to the other, and neither was changed in R8A.

| Overload | Current behavior | Evidence |
|----------|------------------|----------|
| Population overload (`GapHandler.java`, lines 21–24 region) | Rejects a null RNG, including singleton cases. Shuffles and replaces with the population-based survivor selection. | `GapHandlerTest#gapHandlerRejectsNullRandomGenerator`; `#populationGapHandlerFisherYatesExactSequence`; `#populationGapResultIsIndependentOfGlobalRandomUtilsSeed`. |
| Array overload (`GapHandler.java`, lines 64–66 region) | Rejects a null RNG. Uses index-array survivor indexing. Its exact sequence is asserted for six values and eight integer draws, with zero doubles. | `GapHandlerTest#arrayGapHandlerFisherYatesExactSequence`; `#arrayGapResultIsIndependentOfGlobalRandomUtilsSeed`. |

GAucsd `gap.c` equivalence is **unverified**. The former "array overload missing null check" issue is resolved and is not a current defect.

---

## 6. Genetic Operators

| JSGA | Current behavior | Classification | Evidence |
|------|------------------|----------------|----------|
| `recombine/mutation/BitFlipMutation` (implements `Mutation`) | Per-bit flip with the configured intermediate probability. Clears padding. | Characterized JSGA behavior | `MutationOperatorTest#bitFlipAtRateOneFlipsEveryLogicalBitAndKeepsPaddingClear`, `#bitFlipMutationUsesTheConfiguredIntermediatePerBitProbability`. GAucsd `mutate.c` equivalence and per-bit RNG draw order are **unverified**. |
| `recombine/mutation/AdaptiveBitFlipMutation` | Adaptive rate, capped at 1 (JSGA extension). | JSGA/GAlib-inspired extension | `MutationOperatorTest#adaptiveBitFlipCapsTheAdjustedRateAtOne`, `#disabledAdaptiveFlagUsesExactlyTheBaseBitFlipRate`. |
| `recombine/mutation/SwapMutation`, `GaussianMutation` | Extension operators. | JSGA/GAlib-inspired extension | `MutationOperatorTest#swapMutationPreservesTheNumberOfSetBitsAndSourceGenome`; `#gaussianMutationProducesValidDirtyOffspringWhenTheSeededPerturbationChangesBits`. |
| Crossover (`OnePointCrossover`, `TwoPointCrossover`, `UniformCrossover`) | Standard binary crossover operators. | Characterized JSGA behavior | Source inspection; GAucsd `cross.c` equivalence is **unverified**. |
| `core/Recombination` / `core/GeneticOperators` | Applies crossover and mutation at configured rates. | Characterized JSGA behavior | Golden configuration uses crossover rate 0 and mutation rate 0.01. |

---

## 7. Elitism

| JSGA | Current behavior | Classification | Evidence |
|------|------------------|----------------|----------|
| `elitism/ElitismHandler` | Preserves the lowest-fitness individual (minimization) and replaces the worst child. Disabled elitism leaves the population unchanged. | Characterized JSGA behavior | `ElitismHandlerTest#preservesLowestFitnessIndividualRegardlessOfItsPositionAndReplacesWorstChild`, `#doesNotReplaceExistingEliteOrModifyPopulationWhenDisabled`, `#restoresEliteFitnessWhenMatchingGenomeHasWorseAdjustedFitness`, `#rejectsNullAndEmptyPopulationsWhenEnabled`. GAucsd `elitist.c` equivalence is **unverified**. |

---

## 8. DPE (Dynamic Parameter Encoding)

**Terminology:** DPE means **Dynamic Parameter Encoding**. It is not Deme-Parallel Evaluation.

| JSGA | Current behavior | Classification | Evidence |
|------|------------------|----------------|----------|
| `dpe/DPEngine.decodeParameters` | Decodes contiguous parameter segments using configured scales and base values. Skips disabled segments. | Characterized JSGA behavior | `DPEngineTest#decodesContiguousParameterSegmentsUsingConfiguredScales`, `#disabledSegmentsAreSkippedAndZoomHandlesCrossByteSegments`, `#decodingRejectsInvalidSegmentsAndNonFiniteDecodedValues`. |
| `dpe/DPEngine.apply` (range zoom) | Detects rare alleles and zooms the configured parameter range, writing the adjusted range. | Characterized JSGA behavior | `DPEngineTest#zoomsRareAllelesAndWritesTheAdjustedRange`, `#zoomsBothRareAlleleDirectionsAndTheAlternateAllele`, `#applyRejectsIndividualsWithInvalidConfiguredGenomeShape`. |
| `DPEngine.getLastZoomGeneration` | Reports the last generation in which a zoom was applied. | Characterized JSGA behavior | Source inspection. |
| Configuration validation | Rejects incomplete configuration and mismatched populations. | Characterized JSGA behavior | `DPEngineTest#validatesEveryConfigurationAndRuntimeStateBoundary`, `#rejectsIncompleteConfigurationAndMismatchedPopulations`; `DPEConfigurationTest`. |

Not claimed: adaptive bit reallocation, parallel evaluation, GAucsd `dpe.c` equivalence, cache-invalidation timing, and ordering relative to gap filling. These are **unverified**.

Golden evidence: the sphere golden run enables DPE with positions 7 and 13, factors 0.1 and 0.1, and bases -1 and -1 (see Section 11).

---

## 9. Checkpoint and Restart

### 9.1 Current status

| GAucsd | JSGA | Classification | Limit |
|--------|------|----------------|-------|
| Checkpoint write (`checkpt.c`) | `checkpoint/CheckpointWriter` | Partially verified | Writes generation, population, RNG snapshot when present, and evaluation count when at least zero. Optional sections are written only when the caller supplies them. |
| Checkpoint read (`restart.c`) | `checkpoint/CheckpointReader` | Partially verified | Restores generation, population, evaluation count (when present), and the four-value RNG snapshot. |
| RNG state | `checkpoint/CheckpointState` | Verified (serialization) | Four-value file snapshot round trip is asserted. In-memory integer/cached-Gaussian/double restoration is separately asserted by `EncodingUtilitiesTest#randomSnapshotRestoresPrimitiveAndGaussianSequence`. The file round-trip test does not itself compare a subsequent generator stream, and complete lifecycle replay is not established. |
| Statistics, best set, DPE, schema, convergence, done state | Various | Not serialized | Recreated on restart. See Section 9.2. |

### 9.2 Evidence table (R6, retained)

Scope: the checkpoint file produced by `MainSimulator`. "Serialized" describes what `CheckpointWriter` writes and `CheckpointReader` restores. Status definitions:
- **Verified:** an exact-value test asserts the restored state.
- **Partially verified:** some aspect is asserted, with a stated limitation.
- **Unverified:** may be stored or reconstructed, but no cited test proves it.
- **Not serialized:** the checkpoint format does not store or restore the state.

| # | Lifecycle state | Serialized | Evidence (test method) | Status | Precise limitation |
|---|-----------------|-----------|------------------------|--------|--------------------|
| 1 | Population size and ordering | Yes | `CheckpointRoundTripTest.roundTripsPackedGenomesFitnessAndEvaluationState` (index-by-index); `rejectsMissingTruncatedAndMalformedPopulationRecords` ("expected 2"); `rejectsInvalidCheckpointHeadersPopulationAndRandomState` ("more individuals") | Verified | Size is not stored in the file; the caller supplies `populationSize` and `geneLength`. Tested at sizes 1, 2, and 4. |
| 2 | Packed genomes | Yes (written as bit strings, repacked on read) | `roundTripsPackedGenomesFitnessAndEvaluationState` (13-bit genes); `readsLegacyThreeFieldPopulationRecords` (3-bit gene) | Verified | Only the tested gene lengths and bit patterns are asserted. |
| 3 | Fitness | Yes (`%.17g`) | `roundTripsPackedGenomesFitnessAndEvaluationState` (`isEqualTo`) | Verified | Two fitness values asserted. |
| 4 | Raw fitness | Yes (fourth field; legacy 3-field records default to fitness) | `roundTripsPackedGenomesFitnessAndEvaluationState`; `readsLegacyThreeFieldPopulationRecords` (-2.5) | Verified | Legacy default covered by one record. |
| 5 | needsEvaluation / evaluation state | Yes (0/1 flag) | `roundTripsPackedGenomesFitnessAndEvaluationState` (false and true) | Verified | The replay test's printed output does not include this flag. |
| 6 | Generation counter | Yes | `roundTripsRandomSnapshotAndEvaluationCount` (generation 4); `MainSimulatorProblemTest.simulatorWritesCheckpointAndResumesAtSavedGeneration` (resume starts at Generation 1) | Verified | None beyond the tested runs. |
| 7 | Evaluation count | Yes when ≥ 0 (`Evaluations:` line; absent reads as -1) | `roundTripsRandomSnapshotAndEvaluationCount` (19); `simulatorWritesCheckpointAndResumesAtSavedGeneration` (4) | Partially verified | Serialization is asserted. The post-restart total (restored count plus evaluations on load) is not asserted by any test. |
| 8 | Complete RNG snapshot | Yes (4-value `StatefulRandom` snapshot, written when `rngPosition` is 0 and length is 4) | `roundTripsRandomSnapshotAndEvaluationCount` (`containsExactly`); `checkpointRestartReplaysTheSameNextGenerationAsAnUninterruptedRun` (indirect, one generation) | Verified (serialization) | Generator-level stream continuity beyond one replayed generation is not tested. The non-snapshot `Random State:` form is written but not read (row 15). Checkpoints without a snapshot leave RNG unrestored. |
| 9 | Same-next-generation replay | Derived from rows 1–8 | `MainSimulatorProblemTest.checkpointRestartReplaysTheSameNextGenerationAsAnUninterruptedRun` | Partially verified | Compares only the printed `Generation 2 population` block from one restart (checkpoint at generation 1; seed 193; 4 × 13-bit; rank selection; crossover 1.0; mutation 0.2; no elitism, DPE, convergence, or done termination). The printed block shows genes and fitness to two decimals, so `needsEvaluation`, raw fitness, exact fitness, evaluation count, best set, and statistics are not compared. The test does not assert that the compared block is non-empty. |
| 10 | Best-set history | No (history). `Best:` block holds only the current population best and is not read back | None | Not serialized | `BestSetManager` history is not restored; restart creates a fresh best set. |
| 11 | Measurement / statistics history | No | None | Not serialized | `MeasureEngine` online, offline, and average counters restart. Report output is not resumed. |
| 12 | DPE state | No (`DPE State:` section is optional; `MainSimulator` passes `null`; reader ignores it) | None. `roundTripsPackedGenomesFitnessAndEvaluationState` writes a DPE row but does not read it back | Not serialized | `DPEngine` is recreated on restart. |
| 13 | Schema state | No | None | Not serialized | `SchemaAnalyzer` is recreated on restart. |
| 14 | Convergence / stopping state | No | None | Not serialized | `ConvergenceChecker` and `DoneChecker` counters restart at zero. |
| 15 | Other lifecycle state | Partial or No | None | Not serialized (restart) / Unverified | Fitness window: written as `Window:` when non-null, but `MainSimulator` passes `null` and the reader ignores it. Non-snapshot `Random State:` with position: written, not read. Config-derived parameters (selection, crossover and mutation rates, elitism, gap, diversity, recombination schedule): not stored and not validated against the restart configuration. |

**Replay claim boundary:** The evidence supports restoring population, generation, evaluation count (when available), and the 4-value RNG snapshot, plus one-generation printed-output replay for one configuration. It does **not** support full-run or full-lifecycle replay. Full uninterrupted-versus-resumed equivalence over state, best set, statistics, DPE, schema, and stopping logic is unverified.

**Planned fixture (not implemented):** Run 50 generations, checkpoint at generation 25, then compare with an uninterrupted run. No such fixture or test exists yet.

**Test locations:** `src/test/java/com/rafaelgpq/jsga/checkpoint/CheckpointRoundTripTest.java` and `src/test/java/com/rafaelgpq/jsga/MainSimulatorProblemTest.java`.

---

## 10. Convergence, Stopping, Measurement, and Best Set

| JSGA | Current behavior | Classification | Evidence |
|------|------------------|----------------|----------|
| `analysis/ConvergenceChecker` | Counts lost and converged bits from the population. Thresholds of 0 disable stagnation detection. | Characterized JSGA behavior | `ConvergenceCheckerTest#analyze_ShouldIdentifyLostAndConvergedBits` (asserts lost count = 1, converged count = 1, bias within [0, 1]); `#configuredStagnationThresholdControlsConvergenceAndZeroDisablesIt`. GAucsd `converge.c` equivalence is **unverified**. |
| `core/DoneChecker` | Plateau counts from the first observed best and resets on minimizing improvement. Trial limit terminates at or above the limit, and zero disables it. | Characterized JSGA behavior | `DoneCheckerTest#plateauCountsFromFirstObservedBestAndResetsOnMinimizingImprovement`; `#trialLimitTerminatesAtOrAboveLimitAndZeroDisablesIt`. |
| `measure/MeasureEngine` | Minimization metrics, implicit trial counts, sigma window, cumulative evaluation count. | Characterized JSGA behavior | `MeasureEngineTest#tracksMinimizationMetricsAndCumulativeObjectiveEvaluationCount`; `#implicitTrialCountsAndNegativeWindowUseTheSigmaFormula`. GAucsd `measure.c` equivalence is **unverified**. |
| `track/BestSetManager` | Maintains a bounded archive with configurable duplicate handling (`allowDuplicates`; when false, a candidate with an identical genotype is rejected). Eligible candidates are cloned into available slots. Once full, the highest-fitness (worst) archived entry is replaced only when the candidate has lower fitness. Results are returned in ascending fitness order. A candidate can enter the archive without beating its best entry. Minimization is the only supported direction; the archive is not serialized in checkpoints (Section 9.1). | Characterized JSGA behavior | `BestSetManagerTest#retainsBestUniqueGenotypesInAscendingFitnessOrder`; `#supportsDuplicatesOnlyWhenRequestedAndValidatesInputs`. |

Terminology: "best fitness" means the lowest value (minimization). Do not use "highest fitness" for this objective.

Interaction between elites and the best set, and the effect of the generation gap on measurements, are **unverified**.

---

## 11. Golden Run and Testing Strategy

The golden configuration is the one used by `GoldenRunSphereTest` (`src/test/java/com/rafaelgpq/jsga/gaucsdcompat/GoldenRunSphereTest.java`, lines 98–116):

| Setting | Value |
|---------|-------|
| Problem | Sphere |
| Selection | Rank |
| Seed | 42 |
| Population | 4 individuals |
| Gene length | 13 bits |
| Max generations | 3 (snapshots at 0, 1, and 2) |
| Generation gap | 0.25 |
| Mutation rate | 0.01 |
| Crossover rate | 0 |
| Elitism | Enabled |
| Convergence | Disabled |
| Done termination | Disabled |
| DPE | Enabled (positions 7 and 13; factors 0.1 and 0.1; bases -1 and -1) |

**Comparison:** The test compares the complete captured text, after CRLF-to-LF normalization, against `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt`. It runs under `Locale.US` and `Locale.GERMANY`. This is a regression check of JSGA's captured output. It is **not** proof of full-precision equality of every internal field, and it is not proof of equivalence with original GAucsd output.

**Not exercised by the golden run:** convergence and done-termination. Restart and resume are covered only by the R6 evidence in Section 9.

**Planned (not implemented):** Cross-language same-seed comparison with GAucsd, GAucsd super-uniform initialization golden draws, and a 50-generation checkpoint/restart comparison.

---

## 12. Configuration and I/O

| GAucsd | JSGA | Classification | Evidence / limit |
|--------|------|----------------|------------------|
| Properties file parsing (`input.c`, `setflag.c`) | `config/FlagConfigurator`, `config/InputParser` | Characterized JSGA behavior | Source inspection; GAucsd key and default equivalence is **unverified**. |
| Command-line path | `MainSimulator.main()` | Characterized JSGA behavior | Accepts a path or uses the default. |
| Configuration defaults | `config/Constants` | Characterized JSGA behavior | Values are JSGA defaults; equivalence to GAucsd fallbacks is **unverified**. |
| Report generation (`report.c`) | `report/GaOutputWriter`, `report/ReportGenerator` | Characterized JSGA behavior | `ReportGeneratorTest#computesColumnMeansAndSampleVariancesAndIgnoresHeader`. GAucsd report format is **unverified**. Human-readable output follows the locale contract in Section 3. |

---

## 13. Known Gaps and Unimplemented Behaviors

| Feature | Status | Reason |
|---------|--------|--------|
| Island-model / multi-population | Partial | Incomplete; `diversity/IslandModelStrategy` exists but is not part of the verified baseline. |
| Constraint handling | Unverified | Problem-specific; not generic. |
| Local search (2-opt) | Present as private TSP helper; reusable operator planned | Private TSP 2-opt improvement is already implemented in `TspProblem.improve` and invoked by its crossover and mutation. A separately reusable, explicitly configurable local-search operator remains planned for the permutation phase. This inspection establishes source presence; it does not certify an independently tested reusable operator. Not part of the verified GAucsd baseline. |
| Symbolic regression | Unverified | Generic engine; not a GAucsd path. |
| Steady-state evolution | Deferred | Later phase scope. |
| Multi-objective | Not planned | Distinct problem; different algorithm. |
| Full-state checkpoint support | Partial | See Section 9. |

---

## 14. Implementation choices and unverified comparisons

| Difference | GAucsd | JSGA | Status |
|-----------|--------|------|--------|
| Output locale | Not verified in the original | `Locale.US` for human-readable output | Documented and tested by the US/Germany golden test. |
| Random generator | Not verified in the original | Nested `StatefulRandom` in `RandomUtils`, with a `java.util.Random`-derived stream and cached Gaussian state | Documented in Section 3. Original lineage is unverified. |
| Object model | Unverified; original representation/allocation not inspected | Java objects (a JSGA implementation choice) | Not an established difference. No equivalence claim. |
| Error handling | Original behavior not re-inspected | Java exceptions | Implementation choice. The GAucsd side is unverified. |

**Rule:** A divergence must be documented here, tested, and consciously chosen. A claimed difference requires evidence for both sides. Any difference whose GAucsd side is not verified stays **unverified**. Do not infer original GAucsd behavior from C as a language.

---

## 15. Verification Status (Phase 0B Gate)

Counts, coverage, and pass/fail status are intentionally not stated here. They are stale or unmeasured until R8B produces fresh evidence.

- [x] Current compatibility map reconciled with R7 and source (this document, R8A)
- [x] Historical Phase 0A and 0B completion reports marked superseded (R8A)
- [ ] One clean build and generated test/coverage evidence (R8B)
- [ ] Final Phase 0B review and approval (not started)
- [ ] `adr/0001-preserve-gaucsd-binary-engine.md` reviewed against this document
- [ ] Unverified entries resolved or explicitly accepted as limitations

---

## 16. References

- **GAucsd source:** Not included in this snapshot. Not inspected for R8A.
- **R7 subsystem table:** `docs/phase-reports/PHASE-0B-SUBSYSTEM-VERIFICATION.md`
- **Closure report:** `docs/phase-reports/phase-0B-closure-completion.md`
- **ADR:** `docs/adr/0001-preserve-gaucsd-binary-engine.md`

---

## Document History

| Version | Date | Author | Change |
|---------|------|--------|--------|
| 1.0 | 2026-10-05 | Copilot | Initial mapping (superseded; contained unsupported equivalence labels) |
| 1.1 | 2026-11-25 | Copilot | Phase 0B-R8A reconciliation with R7 evidence and source; checkpoint table retained |
