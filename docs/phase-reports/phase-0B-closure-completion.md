# Phase 0B Closure Completion Report

**Status:** Packet 0B-R4 complete, pending Rafael/ChatGPT review. This is not a phase approval.
**Start commit for R4:** ff9a75145151127fd58b8e3dfc8de08678b2c69a

## Scope of this report

This report replaces earlier closure claims that were not re-verified. Earlier statements such as "All 268 tests pass", "JaCoCo gates passed", and "Fixture captured from production" are **not** asserted here; they were not re-run in packet R4.

## Regression-evidence corrections (Packet 0B-R4)

- **Removed** `src/test/java/com/rafaelgpq/jsga/gaucsdcompat/FixtureRegressionDetectionTest.java`. Its six tests only compared local strings and never invoked production code, so they provided no regression evidence.
- Regression evidence now comes from `GoldenRunSphereTest` (real `MainSimulator` output compared to the fixture under Locale.US and Locale.GERMANY) and `RankSelectorRngConsumptionTest` (exact selected-gene sequence and RNG draw counts).

## Temporary mutation checks

Both mutations were temporary, were not committed, and were reverted with `git checkout --`.

### A. Golden-fixture mutation

- **Command:** `./mvnw -q test -Dtest=GoldenRunSphereTest`
- **Changed field:** generation-0 population genome of individual `[1]`, in `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt`, from `1111111111111` to `1111111111110` (Fitness 164.98 unchanged).
- **Failing test:** `GoldenRunSphereTest.goldenRunProducesExactFixtureOutputInUsAndGermanLocales`
- **Failure reason:** `complete output under Locale.US matches the golden fixture exactly` failed. The complete actual output did not equal the mutated fixture.
- **Restore:** `git checkout -- src/test/resources/gaucsd/golden-run-sphere-seed-42.txt`; rerun passed (`tests=1, failures=0, errors=0`).

### B. Rank RNG expectation mutation

- **Command:** `./mvnw -q test -Dtest=RankSelectorRngConsumptionTest`
- **Changed expectation:** first expected gene in `rankSelectorProducesHandCalculatedExactSequence`, from `(byte) 1` to `(byte) 2`.
- **Failing test:** `RankSelectorRngConsumptionTest.rankSelectorProducesHandCalculatedExactSequence`
- **Failure reason:** `Expecting actual [1, 2, 1, 1, 2, 1, 2, 1, 1, 2] to contain exactly [2, 2, 1, 1, 2, 1, 2, 1, 1, 2]`; element `2` was missing and `1` was unexpected.
- **Restore:** `git checkout -- src/test/java/com/rafaelgpq/jsga/selection/RankSelectorRngConsumptionTest.java`; rerun passed (`tests=6, failures=0, errors=0`).

## Final verification (R4)

- `./mvnw -q test -Dtest='GoldenRunSphereTest,RankSelectorRngConsumptionTest'` exited 0 on the final tree.
- `git diff --check` and `git status --short` as recorded in the R4 packet report.

## Checkpoint and restart evidence (Packet 0B-R6)

The authoritative per-field evidence table is in `docs/GAUCSD_COMPATIBILITY.md` (section 12, "Checkpoint and Restart Evidence Table"). Verified by `./mvnw -q test -Dtest='CheckpointRoundTripTest,MainSimulatorProblemTest'` (6 + 4 tests, 0 failures).

- **Verified:** population size and order, packed genomes, fitness, raw fitness, needsEvaluation, generation counter, and the 4-value RNG snapshot (serialization round trip).
- **Partially verified:** evaluation count serialization (post-restart total not asserted), and one-generation printed-output replay (`checkpointRestartReplaysTheSameNextGenerationAsAnUninterruptedRun`).
- **Not serialized:** best-set history, measurement/statistics history, DPE state, schema state, convergence and stopping counters. Fitness window and non-snapshot RNG form are written but not restored.
- **Not claimed:** full-run or full-lifecycle replay. The planned 50-generation fixture does not exist.

## Known open items (not closed by this packet)

- Phase 0A documentation corrections (DPE terminology, selection lineage, tournament formula, initialization classification) are still outstanding.
- Subsystem evidence mapping (Encoding/Gray, SUS weights, gap behavior, DPE/schema lifecycle, full checkpoint state) is not complete.
- A full-suite run and JaCoCo gate check must be re-executed before any closure claim.
- Phase 2 remains unauthorized until Phase 0B is approved.
