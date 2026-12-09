# Phase 0B Closure Completion Report

**Current status:** R8B READY FOR REVIEW; Phase 0B final review pending. This is not a phase approval and does not accept Phase 0B.
**Tested commit for R8B:** 8698498e8aa02514cb1ec722ce3085990ec1fc8a (tree 1221e3b7db24602279bca1f443ec501a6811641e). The evidence commit that records these results is reported externally.

**Reviewed packets in this chat:** R1–R5 approved; R6 accepted for its bounded checkpoint-evidence purpose; R7 (subsystem classification) and R8A (compatibility documentation reconciliation) reviewed and approved. R4's temporary mutation evidence remains below.

## Scope of this report

Earlier closure claims ("All 268 tests pass", "JaCoCo gates passed", "Fixture captured from production") were not re-verified and are superseded. The current measured results are in the R8B section and in `docs/review-evidence/`.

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

The authoritative per-field evidence table is in `docs/GAUCSD_COMPATIBILITY.md` (Section 9.2, "Checkpoint and Restart Evidence Table"). Verified by `./mvnw -q test -Dtest='CheckpointRoundTripTest,MainSimulatorProblemTest'` (6 + 4 tests, 0 failures).

- **Verified:** population size and order, packed genomes, fitness, raw fitness, needsEvaluation, generation counter, and the 4-value RNG snapshot (serialization round trip).
- **Partially verified:** evaluation count serialization (post-restart total not asserted), and one-generation printed-output replay (`checkpointRestartReplaysTheSameNextGenerationAsAnUninterruptedRun`).
- **Not serialized:** best-set history, measurement/statistics history, DPE state, schema state, convergence and stopping counters. Fitness window and non-snapshot RNG form are written but not restored.
- **Not claimed:** full-run or full-lifecycle replay. The planned 50-generation fixture does not exist.

## R7 and R8A documentation reconciliation (reviewed)

- R7 rebuilt the subsystem table in `docs/phase-reports/PHASE-0B-SUBSYSTEM-VERIFICATION.md`. R8A reconciled `docs/GAUCSD_COMPATIBILITY.md` and added superseded notices to the Phase 0A and 0B completion reports. Both are reviewed; these are documentation claims, not equivalence proofs.

## R8B clean build and generated evidence

- **Command and result:** `./mvnw clean verify`, exit code 0, BUILD SUCCESS, "All coverage checks have been met."
- **Environment:** Java 25.0.1 (Oracle Corporation; Java(TM) SE Runtime Environment) with compiler `release 17`; Maven 3.9.6. Configured: Surefire 3.2.5, JaCoCo 0.8.13, JUnit 5.9.3, Mockito 5.2.0, AssertJ 3.24.2, make-it-easy 4.0.1. No other runtime is certified by this run.
- **Tests:** 45 suites, 293 tests, 0 failures, 0 errors, 0 skipped (`docs/review-evidence/phase-0B-test-summary.txt`).
- **Coverage:** LINE 3272 covered / 71 missed (ratio 0.97876, gate ≥ 0.95, pass); BRANCH 2115 covered / 243 missed (ratio 0.89695, gate ≥ 0.85, pass) (`docs/review-evidence/phase-0B-coverage-summary.txt`).
- **Fixture:** SHA-256 `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`, 1315 bytes (`docs/review-evidence/phase-0B-fixture-manifest.md`).
- **Source manifest:** `docs/review-evidence/phase-0B-source-manifest.txt`, SHA-256 `3559357d07d275ac69095c02f26f7bf59a47f89f9890a1a15f6a20c94c8a7fd4`.
- **Superseded:** the older `docs/phase-reports/phase-0B-test-summary.txt` and `phase-0B-coverage-summary.txt` (their counts, including 296 tests and 264-era claims, are not current). Both are removed; the `docs/review-evidence/` files above replace them.
- **Limits:** this is observed verification of the tested commit within its scope. It does not establish original-C equivalence or complete checkpoint replay. R4 mutation checks and the R6 checkpoint limits above still apply.

## Known open items (not closed by this packet)

- The R7 inventory is complete for its documented scope. Original-C equivalence, complete lifecycle replay, and unsupported checkpoint state remain explicit limitations; they are not missing claims to be silently upgraded. R9 exact-commit verification/packaging and final Phase 0B approval remain pending.
- Phase 2 remains unauthorized until Phase 0B is approved.
