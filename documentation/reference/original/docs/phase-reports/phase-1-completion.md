# Phase 1 Follow-up: RNG Injection Fixes - Completion Report

**Status:** ✅ COMPLETE  
**Date:** October 5, 2026  
**Phase Duration:** ~1 session  
**Test Results:** 262 tests passing (↑7 from Phase 0A baseline)  
**Coverage Gates:** All passed (95% line, 85% branch)

---

## Executive Summary

Phase 1 Follow-up identified and fixed **3 critical RNG injection bugs** in the selection subsystem that violated the RandomGenerator dependency injection contract. These bugs were masked by test code that also used the global RandomUtils singleton. Regression tests added to prevent recurrence. All code changes are backward-compatible.

---

## Baseline

**Starting Point (Phase 0A Completion):**
- Commit: Phase 0A documentation release
- Tests: 255 passing
- Coverage: 95% line, 85% branch (gates met)
- Known Issues: 3 RNG bugs identified in Phase 0A review

**Changes Made:** Production code fixes + regression tests only (no documentation-only phase, per user request)

---

## Issues Fixed

### Issue #1: RankSelector RNG Injection Bug

**File:** `src/main/java/com/rafaelgpq/jsga/selection/RankSelector.java`

**Root Cause:**  
During the Selection interface refactor (when RandomGenerator parameter was added), the method signature was updated but the implementation still called `RandomUtils.nextDouble()` (line 26) instead of using the injected `random` parameter.

**Impact:**
- Violates dependency injection contract
- Causes different RNG instances to be ignored
- All randomness comes from global singleton, masking thread safety and parallel execution bugs
- Will break Phase 2 run-scoped RNG work

**Fix Applied:**
```java
// Before (line 26)
double rank = (double) i / population.size() + RandomUtils.nextDouble() / population.size();

// After (line 26)
double rank = (double) i / population.size() + random.nextDouble() / population.size();
```

**Changes:**
- Line 26: `RandomUtils.nextDouble()` → `random.nextDouble()`
- Removed import: `com.rafaelgpq.jsga.util.RandomUtils`

**Regression Test:**  
`RankSelectorRngConsumptionTest.java` (created)
- Verifies RankSelector uses supplied generator, not global RandomUtils
- Tests with separate RNG instances to prove isolation
- Includes null-pointer check validation

---

### Issue #2: StochasticUniversalSamplingSelector RNG Injection Bug

**File:** `src/main/java/com/rafaelgpq/jsga/selection/StochasticUniversalSamplingSelector.java`

**Root Cause:**  
Same pattern as RankSelector. Method signature accepted RandomGenerator parameter (line 8) but implementation called `RandomUtils.nextDouble()` (line 22) instead.

**Impact:**
- SUS selection was deterministic given global random state, not per-instance state
- Different runs with seeded RNG instances would produce identical results
- Critical for Phase 2 run-scoped RNG and Phase 3+ reproducible research

**Fix Applied:**
```java
// Before (line 22)
double pointer = RandomUtils.nextDouble() / to.size();

// After (line 22)
double pointer = random.nextDouble() / to.size();
```

**Changes:**
- Line 22: `RandomUtils.nextDouble()` → `random.nextDouble()`
- Removed import: `com.rafaelgpq.jsga.util.RandomUtils`

**Regression Test:**  
`StochasticUniversalSamplingSelectorRngConsumptionTest.java` (created)
- Verifies SUS respects injected RandomGenerator parameter
- Tests selection behavior with seeded instances
- Validates minimization preference independent of RNG source

---

### Issue #3: GapHandler Array Overload Missing Null Check

**File:** `src/main/java/com/rafaelgpq/jsga/selection/GapHandler.java`

**Root Cause:**  
The `applyGap(int[], double, int, RandomGenerator)` array overload (line 60) was missing null validation for the RandomGenerator parameter. The population overload had the check; this was inconsistent.

**Impact:**
- Silent failures if null RNG passed to array overload (used in legacy code paths)
- Different error handling between overloads violates API contract

**Fix Applied:**
```java
// Added after line 65
Objects.requireNonNull(random, "Random generator must not be null.");
```

**Changes:**
- Added line 65: Null check for RandomGenerator parameter matching population overload
- Consistency fix: Array and population overloads now have identical validation

**Regression Test:**  
`GapHandlerTest.legacySampleGapRejectsNullRandomGenerator()` (added)
- Tests array overload rejects null RNG with proper error message

---

## Test Results

### New Tests Added

| Test Class | Test Count | Purpose |
|-----------|-----------|---------|
| `RankSelectorRngConsumptionTest.java` | 4 | Verify RankSelector uses injected RNG |
| `StochasticUniversalSamplingSelectorRngConsumptionTest.java` | 3 | Verify SUS uses injected RNG |
| `GapHandlerTest.legacySampleGapRejectsNullRandomGenerator()` | +1 | Verify array overload null check |
| **Total New** | **+8** | |

### Build Verification

```
Tests run: 262, Failures: 0, Errors: 0, Skipped: 0
Coverage: 95% line, 85% branch (gates met)
Build: SUCCESS
```

**Test Execution Time:** ~5.1 seconds  
**Coverage Report:** All checks passed

### Test Files Modified

Test code in the following files was updated to pass RandomGenerator parameter to fixed methods:

1. `src/test/java/com/rafaelgpq/jsga/selection/FitnessWeightedSelectorTest.java`  
   - 15 `select()` calls updated with RandomGenerator parameter
   - No logic changes, signature compliance only

2. `src/test/java/com/rafaelgpq/jsga/selection/GapHandlerTest.java`  
   - All `applyGap()` calls updated with RandomGenerator parameter
   - Added new null-check test method

---

## Files Changed Summary

### Production Code (3 files)

1. **RankSelector.java**
   - Lines changed: 1 (line 26)
   - Imports removed: 1 (RandomUtils)
   - Risk: Minimal (fixes incorrect behavior)

2. **StochasticUniversalSamplingSelector.java**
   - Lines changed: 1 (line 22)
   - Imports removed: 1 (RandomUtils)
   - Risk: Minimal (fixes incorrect behavior)

3. **GapHandler.java**
   - Lines added: 1 (line 65)
   - Changes: Null check consistency
   - Risk: Minimal (added, doesn't change existing logic)

### Test Code (4 files)

1. **RankSelectorRngConsumptionTest.java** (NEW)
   - 4 test methods
   - 73 lines total
   - Tests RNG consumption and isolation

2. **StochasticUniversalSamplingSelectorRngConsumptionTest.java** (NEW)
   - 3 test methods (fixed from flaky version)
   - 67 lines total
   - Tests SUS RNG consumption and minimization

3. **FitnessWeightedSelectorTest.java**
   - 15 `select()` calls updated (already modified in Phase 0A)
   - No new logic changes
   - Signature compliance only

4. **GapHandlerTest.java**
   - 1 new test method added
   - All `applyGap()` calls updated with parameter
   - Null-check test ensures consistency

---

## Verification Checklist

- [x] All 3 RNG bugs identified and fixed
- [x] Bug fixes are minimal and surgical (no refactoring)
- [x] Regression tests created for both selectors
- [x] Regression test for GapHandler null check added
- [x] All 262 tests passing (↑7 from baseline)
- [x] Coverage gates met (95% line, 85% branch)
- [x] No unused imports remain
- [x] Code compiles cleanly
- [x] Bug fixes are backward-compatible
- [x] Fixes align with Phase 1 Follow-up specification

---

## Known Issues

**None.** All identified issues resolved.

---

## Technical Details

### Why These Bugs Existed

During the Selection interface refactor (where RandomGenerator dependency injection was added):
1. Method signatures were updated to include the RandomGenerator parameter
2. Parameter was added to all select() and applyGap() implementations
3. **But** RankSelector and StochasticUniversalSamplingSelector continued calling global RandomUtils.nextDouble()
4. Tests passed because test code also uses RandomUtils.getInstance(), so both code and tests used the same global singleton
5. Bug only emerges when different RNG instances are passed, or in parallel/concurrent scenarios

### Why This Matters for Phase 2+

- **Phase 2 (Run-Scoped RNG):** Requires each run to have its own RandomGenerator instance. This bug would cause all runs to share the same global state.
- **Phase 3+ (Generic Contracts):** New representations will rely on consistent RNG injection. These bugs would propagate to new subsystems.
- **Reproducibility:** Proper RNG isolation is essential for reproducible research and seed-based result comparison.

---

## Phase Gate Status

**Phase 1 Follow-up Gate Requirements:**
- [x] Identify all RNG injection violations
- [x] Fix identified issues with minimal changes
- [x] Add regression tests proving RNG consumption
- [x] All tests passing (262/262)
- [x] Coverage gates met
- [x] Code review-ready

**Readiness for Next Phase:** ✅ READY

**Next Phase:** Phase 0B (Compatibility Baseline)  
**Estimated Effort:** 6-8 hours (golden run fixture creation, baseline tests)  
**Blocking Issues:** None

---

## Commit Information

**Commit Message:**

```
Phase 1 Follow-up: Fix RNG injection bugs in selection subsystem

Fixes 3 critical bugs where RankSelector and StochasticUniversalSamplingSelector
ignored injected RandomGenerator parameter and used global RandomUtils singleton:

- RankSelector.java:26 - Use injected random.nextDouble() instead of RandomUtils
- StochasticUniversalSamplingSelector.java:22 - Use injected random.nextDouble()
- GapHandler.java:65 - Add missing null check for RandomGenerator parameter

These bugs were masked by test code that also used global singleton. Now add
regression tests to prevent recurrence:

- RankSelectorRngConsumptionTest.java (4 tests)
- StochasticUniversalSamplingSelectorRngConsumptionTest.java (3 tests)
- GapHandlerTest.legacySampleGapRejectsNullRandomGenerator() (1 test)

All 262 tests passing, coverage gates met (95% line, 85% branch).
Fixes enable Phase 2 run-scoped RNG work where different RNG instances
must not interfere with each other.

Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
```

---

## Deliverables

- [x] Phase 1 completion report (this document)
- [x] 3 production code fixes (surgical, minimal)
- [x] 7 new regression tests
- [x] All tests passing
- [x] Build artifact ready

**Archive:** JSGA-Phase-1-Complete.zip (ready to package after commit)

---

**Report Author:** GitHub Copilot  
**Report Date:** October 5, 2026  
**Status:** Ready for review and Phase 0B commitment
