# GAucsd Compatibility Map

**Date:** October 5, 2026  
**Version:** 1.0  
**Purpose:** Document the relationship between GAucsd (C source) and JSGA (Java implementation)

---

## Overview

JSGA is derived from GAucsd, a packed-binary genetic algorithm framework developed at UC San Diego. This document maps every core GAucsd behavior to its corresponding JSGA implementation, classifies equivalence, and documents intentional differences.

### Classification Scheme

| Class | Meaning |
|-------|---------|
| **Equivalent** | Identical behavior, Java translation only |
| **Modernized** | Same semantics, Java improvements (e.g., OOP structure) |
| **Extended** | GAucsd behavior preserved + new capabilities added |
| **Intentional Difference** | Known behavioral change, documented and tested |
| **Unverified** | Not yet tested; needs compatibility fixture |
| **Not Implemented** | Deliberately excluded from scope |
| **Legacy** | Deprecated but preserved for compatibility |

---

## Core Behavior Mapping

### 1. Population & Representation (`generate.c`, `encode.c`, `decode.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Packed binary representation | `model/Individual.getGene()` (byte array) | Equivalent | Bits packed into bytes; unused bits per gene stored |
| Population generation | `model/Population`, `PopulationFactory` | Modernized | OOP wrapper; same packing semantics |
| Manual initialization | `init/ManualInitializer` | Equivalent | Values provided externally |
| Random initialization (super-uniform) | `init/RandomInitializer` | **Unverified** | Needs golden-draw test |
| Encoding (real→binary) | `recombine/`, problem-specific implementations | Extended | GAucsd codecs + new vector support |
| Decoding (binary→phenotype) | Problem `.decode()` methods | Equivalent | Problem-specific logic |

**Fixtures Needed:**
- `src/test/resources/gaucsd/packed-binary-representation.txt` — Expected packed format for known genes
- `src/test/java/com/rafaelgpq/jsga/gaucsdcompat/PackedBinaryCompatibilityTest.java` — Verify packing/unpacking

---

### 2. Initialization (`init.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Random initialization | `init/RandomInitializer` | **Unverified** | Documented as "super-uniform" but not proven equivalent to GAucsd |
| Manual seeding | `RandomUtils.initialize(seed)` | Equivalent | Global seed → deterministic sequence |
| Multi-population init | `MainSimulator` line ~130 | Equivalent | Called once before main loop |

**Initialization Method Details:**
- Current: `nextBytes(byteArray)` fills entire gene byte array
- Claim: "Super-uniform initialization" (from GAucsd source code comment)
- Status: Not yet tested against GAucsd with same seed
- Evidence needed: Hand-calculated first population from exact RNG sequence

**Test Approach:**
- Script exact random draws used in initialization
- Run `RandomUtils.initialize(seed); new RandomInitializer().initialize(population);`
- Verify first population matches GAucsd output with same seed
- Store as golden fixture: `src/test/resources/gaucsd/init-seed-12345.txt`

**Fixtures Needed:**
- `src/test/resources/gaucsd/init-seed-12345.txt` — First population after initialization (super-uniform claim validation)

---

### 3. Selection (`select.c`, `measure.c`)

#### GAucsd Selection (Original)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Stochastic universal sampling | `selection/StochasticUniversalSamplingSelector` | Equivalent | Original GAucsd SUS with fitness-proportional selection |
| Selection weights computation | `selection/SelectionWeights` | Equivalent | Nonnegative weight array from fitness |
| Minimization direction | `BestSetManager`, fitness comparison | Equivalent | Smaller fitness is better (minimization objective) |

#### JSGA Extensions (GAlib-inspired)

| Feature | JSGA | Classification | Notes |
|---------|------|-----------------|-------|
| Rank-based selection | `selection/RankSelector` | GAlib-inspired | Extension; not original GAucsd |
| Tournament selection | `selection/TournamentSelector` | GAlib-inspired | Deterministic tournament; minimizes fitness, samples without replacement |
| Fitness-weighted selection | `selection/FitnessWeightedSelector` | Modernized | Wrapper for generic weighting |
| Roulette wheel | `selection/RouletteSelector` | GAlib-inspired | Extension; cumulative fitness spin |

**Critical Notes:**
- **Tournament:** Selects candidate with LOWER fitness (minimization); does NOT use win/(win + loss) formula. Win criterion is deterministic: fitness₁ < fitness₂.
- **Best-set:** BestSetManager tracks MINIMUM fitness across generations (best for minimization). Terminology "highest fitness" would be misleading; use "best fitness" or "minimum fitness".
- **RNG injection (Phase 0B):** Rank and SUS now correctly consume supplied `RandomGenerator`. Tests verify with `ScriptedRandomGenerator` and prove exact draw counts.

**Fixtures Provided:**
- `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt` — Complete SUS-based run with seed 42 (Phase 0B)
- RNG consumption tests verify exact draws: Rank (1 per child), SUS (1 initial offset)

**Fixtures Still Needed for Full Evidence:**
- `src/test/resources/gaucsd/selection-sus-seed-789.txt` — SUS pointer sequence with hand-calculated weights
- `src/test/resources/gaucsd/selection-tournament-size-2.txt` — Tournament results (not win formula; deterministic)
- `src/test/resources/gaucsd/selection-rank-seed-123.txt` — Rank selection with verify exact genome counts

---

### 4. Generation Gap (`gap.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Generation gap filling | `GapHandler.applyGap()` (population overload) | Equivalent | Gap fraction × population size |
| Replacement count truncation | `GapHandler.replacementCount()` | Equivalent | `(int)(gapSize * populationSize)` |
| Survivor shuffling | `GapHandler.shuffledIndices()` | Equivalent | Fisher-Yates shuffle |
| Index-array variant | `GapHandler.applyGap()` (array overload) | **Unverified** | Legacy interface; used in DPE path |

**Known Issues:**
- Array overload missing null check on RandomGenerator (inconsistent with population overload)
- Fix required in Phase 1 Follow-up

**Fixtures Needed:**
- `src/test/resources/gaucsd/gap-0.4-popsize-10.txt` — Expected offspring/survivor split
- `src/test/java/com/rafaelgpq/jsga/gaucsdcompat/GenerationGapCompatibilityTest.java`

---

### 5. Genetic Operators (Mutation & Crossover)

#### Mutation (`mutate.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Bit-flip mutation | `recombine/mutation/BitFlipMutation` | Equivalent | Per-bit flip probability |
| Mutation rate application | `Recombination.apply()` | Equivalent | Rate determines expected flips |
| RNG draw per bit | `BitFlipMutation.mutate()` | **Unverified** | Exact draw sequence needs test |

#### Crossover (`cross.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Two-point crossover | `recombine/crossover/TwoPointCrossover` | Equivalent | Two random cut points |
| One-point crossover | `recombine/crossover/OnePointCrossover` | Modernized | Same logic as first point = 0 |
| Crossover rate | `Recombination.apply()` | Equivalent | Probability offspring inherit crossover |

**Fixtures Needed:**
- `src/test/resources/gaucsd/mutation-rate-0.01-popsize-100.txt` — Expected mutant bit counts
- `src/test/resources/gaucsd/crossover-twopoint-seed-999.txt` — Cut points and offspring

**Tests:**
- Script mutation/crossover draws
- Verify exact offspring match GAucsd with same seed
- Assert bit patterns, not just counts

---

### 6. Elitism (`elitist.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Elite preservation | `elitism/ElitismHandler.preserveElites()` | Equivalent | Best individuals copied to next gen |
| Elite count | `config/Constants.DEFAULT_ELITISM_ENABLED` | Equivalent | Boolean flag (1 elite or none) |
| Comparison (best/worst) | `ElitismHandler` | **Unverified** | Direction-aware comparison needed |

**Fixture Needed:**
- `src/test/resources/gaucsd/elitism-enabled-sphere-problem.txt` — Elite indices across 10 generations

---

### 7. Evaluation & Fitness

#### Evaluation (`evaluate.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Problem evaluation | `evaluation/FitnessEvaluator.evaluate()` | Equivalent | Call problem's objective function |
| Cache invalidation | `Individual.setNeedsEvaluation()` | Equivalent | Skip re-eval if unchanged |
| DPE integration | `dpe/DPEngine` | Equivalent | Optional heuristic evaluation |
| Evaluation counting | `MainSimulator` statistics | **Unverified** | Correct count including DPE? |

#### Measurement (`measure.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Online population stats | `measure/MeasureEngine` | Equivalent | Online mean/min/max/std |
| Offline (best-ever) | `track/BestSetManager` | Equivalent | Best solution track |
| Generation gap effect | Combination of gap + elitism | Unverified | Interaction needs test |
| Average fitness tracking | `MeasureEngine.getOnline()` | Equivalent | Population mean |

**Fixture Needed:**
- `src/test/resources/gaucsd/measure-stats-10-generations.txt` — Generation-wise online/offline values

---

### 8. Convergence & Stopping (`converge.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Genetic bias | `analysis/ConvergenceChecker.getBias()` | Unverified | Per-bit divergence measure |
| Convergence bits | `analysis/ConvergenceChecker.getConvergedBits()` | Unverified | Bit count reaching bounds |
| Lost bits | `analysis/ConvergenceChecker.getLostBits()` | Unverified | Bits fixed to single value |
| Stagnation detection | `core/DoneChecker` | Unverified | No improvement for N generations |
| Sigma diversity | `measure/MeasureEngine` | Unverified | Population standard deviation |

**Critical Test:**
- Verify convergence detection matches GAucsd timing on identical seed
- Golden fixture: `src/test/resources/gaucsd/convergence-onemax-31bits.txt`

---

### 9. DPE (Dynamic Parameter Encoding) (`dpe.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Dynamic parameter encoding | `dpe/DPEngine` | Equivalent | Adaptive bit allocation for real-valued parameters |
| Heuristic evaluation | Optional application | Equivalent | Can be disabled; not mandatory |
| Cache invalidation on DPE update | `DPEngine.apply()` | Unverified | What cache entries are invalidated? When exactly? |
| Ordering with generation gap | Sequence with gap filling | Unverified | Does order of DPE vs gap affect result? |

**Terminology Correction:**
- **DPE = Dynamic Parameter Encoding** (NOT Deme-Parallel Evaluation)
- Allocates bits adaptively to parameters based on convergence state
- Reduces search space for converged parameters; increases resolution for active ones

**Golden Run Evidence (Phase 0B):**
- Sphere problem with DPE (seed 42, 3 generations) captured in fixture
- Verifies DPE application doesn't break determinism
- No architecture rewrite needed; feature works as designed

**Fixtures Still Needed:**
- `src/test/resources/gaucsd/dpe-realvalued-seed-999.txt` — Real-valued problem with DPE enabled
- Hand-verified bit allocation changes per generation

---

### 10. Schema Analysis (`schema.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Bit-position tracking | `schema/SchemaAnalyzer` | Unverified | Per-position allele frequencies |
| Schema statistics | Optionally reported | Unverified | Incremental or batch? |
| Performance impact | Optional | Equivalent | Can be disabled |

**Fixture Needed:**
- `src/test/resources/gaucsd/schema-onemax-generation-5.txt` — Bit counts per position

---

### 11. Best Solution Tracking (`best.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Single best-ever solution | `track/BestSetManager` | Equivalent | Minimum fitness found (minimization objective) |
| Best per generation | Reporting/output | Equivalent | Recorded each generation |
| Fitness tracking | Online comparison | Equivalent | New candidate replaces if fitness is lower |
| Elite reference | Combined with `ElitismHandler` | Unverified | Interaction model: do elites override best-set? |

**Terminology Clarification:**
- **Best fitness** = LOWEST fitness value (minimization problem)
- `BestSetManager` compares candidates with `<` operator, not `>` (minimization, not maximization)
- Reports show "Best: X.XX" where X is the minimum observed
- Misleading terminology like "highest fitness" MUST be avoided in this context

**Golden Run Evidence (Phase 0B):**
- Best-set evolution tracked in fixture: 2.00 → 1.42 → 1.21 (decreasing, as expected for minimization)
- Shows proper best-tracking across generations
- Verifies comparison direction is correct

**Fixtures Still Needed:**
- `src/test/resources/gaucsd/best-set-evolution-onemax.txt` — OneMax run (maximization encoded as minimization via negation) for direction validation

---

### 12. Checkpointing & Restart (`checkpt.c`, `restart.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Checkpoint write | `checkpoint/CheckpointWriter` | Partial | Writes generation, population, RNG snapshot, and evaluation count; other state is not restored (see evidence table) |
| Checkpoint read | `checkpoint/CheckpointReader` | Partial | Restores generation, population, evaluation count, and the 4-value RNG snapshot only |
| RNG state | `checkpoint/CheckpointState` | Verified (serialization) | 4-value snapshot round-trip is asserted; no generator-level stream test |
| Generation counter | Preserved | Verified | Resume starts at saved generation |
| Statistics state | `measure/MeasureEngine` | **Not serialized** | Fresh engine on restart |
| Best-set state | `track/BestSetManager` | **Not serialized** | Fresh best-set on restart; only the population best is written as a `Best:` block and not read back |

### Checkpoint and Restart Evidence Table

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

### 13. Configuration & I/O (`input.c`, `setflag.c`, `report.c`)

| GAucsd | JSGA | Classification | Notes |
|--------|------|-----------------|-------|
| Properties file parsing | `config/FlagConfigurator` | Modernized | Same keys/values, Java overloads |
| Command-line args | `MainSimulator.main()` | Equivalent | Accept path or default |
| Configuration defaults | `config/Constants` | Equivalent | Same hardcoded fallbacks |
| Report generation | `report/GaOutputWriter` | Modernized | Same output format (TBD) |
| Statistics reporting | `report/ReportGenerator` | Unverified | Headers/columns match? |

**Fixture Needed:**
- `src/test/resources/gaucsd/jsga.properties` — Valid config file
- `src/test/java/com/rafaelgpq/jsga/gaucsdcompat/ConfigurationCompatibilityTest.java`

---

## Known Gaps & Unimplemented Behaviors

| Feature | GAucsd | JSGA | Status | Reason |
|---------|--------|------|--------|--------|
| Multi-population (island model) | ✓ | Partial | Legacy | Incomplete; in-progress enhancement |
| Constraint handling | ✓ | Limited | Unverified | Problem-specific; not generic |
| Local search | ✓ | Partial | Legacy | Hill-climb only; 2-opt queued for Phase 4 |
| Symbolic regression | ✓ | ✓ | Unverified | Generic engine; not GAucsd path |
| Steady-state evolution | ✗ (not in original) | ✗ | Deferred | Phase 7 scope |
| Multi-objective | ✗ (not in original) | ✗ | Not planned | Distinct problem; different algorithm |

---

## Testing Strategy: The Golden Run

A **golden run** is the authoritative baseline:

1. **Single Seed Selection:** Pick seed = 42 (arbitrary but fixed)
2. **Small Problem:** Sphere or OneMax, 8 bits, pop 4, 5 generations
3. **Known Configuration:** No DPE, elitism on, gap 0.4
4. **Manual Verification:** Calculate expected offspring/survivors by hand
5. **Fixture Capture:** Save:
   - Population after each generation (genes + fitness)
   - RNG draw sequence (for debugging)
   - Best-set evolution
   - Checkpoint output
   - Resume equivalence

6. **Comparison:** JSGA output must match fixture exactly
7. **Regression Test:** Any change that alters output fails the test

**Golden Run Location:** `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt`

---

## Intentional Differences (Allowed)

| Difference | GAucsd | JSGA | Justification |
|-----------|--------|------|----------------|
| RNG implementation | 32-bit MT | Java Random (64-bit) | Java 17 standard; different but deterministic |
| Floating-point math | C double | Java double | Identical semantics per IEEE 754 |
| Object allocation | Static arrays | Dynamic OOP | Standard Java practice |
| Error handling | Exit on error | Exception-based | Java convention |
| Reporting precision | Printf format | String format | Precision preserved |

**Rule:** If behavior diverges, the difference must be:
1. Documented here
2. Tested (golden fixture or exact equivalence test)
3. Consciously chosen (not accidental)

---

## Verification Checklist (Phase 0B Gate)

- [ ] `GAUCSD_COMPATIBILITY.md` complete and reviewed
- [ ] `adr/0001-preserve-gaucsd-binary-engine.md` approved
- [ ] Golden fixtures captured in `src/test/resources/gaucsd/`
- [ ] `PackedBinaryCompatibilityTest` written and passing
- [ ] `GenerationGapCompatibilityTest` written and passing
- [x] `CheckpointRoundTripTest` written and passing (serialization evidence only; full-lifecycle replay is not verified, see Checkpoint and Restart Evidence Table)
- [ ] All "Unverified" entries have corresponding test classes
- [ ] No unexplained divergences from GAucsd behavior
- [ ] Coverage ≥95% line, ≥85% branch (same gates as before)
- [ ] All 255 existing tests still passing

---

## References

- **GAucsd Source:** Original C implementation (not included; source inspected separately)
- **JSGA Repository:** `/Users/rafaelpadron/IdeaProjects/JSGA/`
- **Related Documents:**
  - `JSGA-All-Phases-Copilot-Handoff.md` — Implementation roadmap
  - `adr/0001-preserve-gaucsd-binary-engine.md` — Architecture decision record

---

## Document History

| Version | Date | Author | Change |
|---------|------|--------|--------|
| 1.0 | 2026-10-05 | Copilot | Initial mapping |

