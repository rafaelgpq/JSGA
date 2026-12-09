# JSGA Phase 0B mandatory correction prompt for Copilot Auto

## Purpose and authority

This file is the complete, executable assignment for the next Copilot Auto session in the JSGA repository. Read the entire file before editing anything.

The objective is to **finish Phase 0B correctly**, preserve the GAucsd-derived packed-binary engine, and produce evidence strong enough for Rafael and ChatGPT to decide whether Phase 2 may begin.

This assignment supersedes any repository document that currently declares Phase 0B complete. The latest independently reviewed repository was:

```text
HEAD: 6c5d39310948e8ddab6017e8e33b825cefb1ff42
Tree: a9ee9dd5b4433219a92c6d7220de3632dc90623e
Branch: main, eight commits ahead of origin/main
Worktree: clean
```

If the repository differs from that state, do not reset, discard, overwrite, or rewrite history. Report the difference first, reconcile it safely, and preserve all user work.

## Non-negotiable phase decision

**Phase 0B is not accepted. Phase 2 is not authorized.**

Do not implement run-scoped randomness, `RunRandom`, `ObjectiveDirection`, generic crossover/mutation contracts, permutation genomes, PMX, OX, TSP, controllers, PSGA, or any later-phase capability during this assignment.

Do not respond by creating another status-only document or by repackaging commit `6c5d393`. Actual Java test changes and corrected evidence are required.

## Preservation charter

JSGA shall preserve and support its GAucsd-derived packed-binary genetic-algorithm engine while later adding compatible, strongly typed, GAlib-inspired representations, operators, and evolution policies. Both capability families shall remain independently available for appropriate engineering problems. Shared semantics shall be consolidated gradually without silently replacing specialized behavior.

For this phase:

- Do not delete or replace the GAucsd binary engine.
- Do not change established algorithm defaults.
- Do not change production algorithm behavior merely to make a fixture pass.
- Prefer test-only changes and documentation corrections.
- A minimal read-only production observation seam is allowed only if required state cannot be observed through existing production output/checkpoint APIs. It must not alter selection, mutation, crossover, gap, evaluation, elitism, stopping, or RNG behavior.
- Every production change, if any, must be separately identified and justified in the completion report.

## Why the current submission failed review

The following facts were independently verified in both `JSGA(2)` and `JSGA(3)`:

1. `GoldenRunSphereTest` reads the fixture in one test and runs `MainSimulator` in another test, but never compares actual production state with the fixture.
2. Fixture validation checks only a few substrings. Many corruptions would not fail.
3. The fixture is loaded through `src/test/resources/...` rather than as a classpath resource.
4. Output uses the JVM default locale; a German locale produces decimal commas and breaks the decimal-point assertions.
5. Rank and SUS tests prove draw counts and repeatability but do not assert hand-calculated expected selected genomes.
6. `ScriptedRandomGenerator.nextInt(int bound)` throws `UnsupportedOperationException`, so it cannot verify GapHandler shuffling.
7. `GapHandlerTest` has no scripted bounded-integer test for either overload.
8. Compatibility documentation contains contradictions and unsupported `Equivalent` classifications.
9. Phase reports claim that fixture equality and corruption detection exist when they do not.
10. The supplied ZIP contains Git, IDE, build, and macOS metadata and no auditable JaCoCo XML/HTML/CSV report.

Passing 268 weak or incomplete tests does not satisfy the phase gate. Tests must prove the required behavior.

---

# Required implementation sequence

Perform the following work in order. Do not skip a section and do not mark an item complete without its required evidence.

## Step 1 — Confirm the baseline and create a bounded working branch/checkpoint

Run and record:

```bash
git status --short --branch
git log --oneline -12
git rev-parse HEAD
git rev-parse 'HEAD^{tree}'
```

Expected starting commit is `6c5d393`. The worktree should be clean.

Do not pull, rebase, reset, force-push, delete branches, or discard local work automatically. Do not push anything during this assignment unless Rafael separately requests it.

## Step 2 — Inventory the exact affected files

At minimum, inspect these files before editing:

```text
src/test/java/com/rafaelgpq/jsga/gaucsdcompat/GoldenRunSphereTest.java
src/test/resources/gaucsd/golden-run-sphere-seed-42.txt
src/test/java/com/rafaelgpq/jsga/selection/ScriptedRandomGenerator.java
src/test/java/com/rafaelgpq/jsga/selection/RankSelectorRngConsumptionTest.java
src/test/java/com/rafaelgpq/jsga/selection/StochasticUniversalSamplingSelectorRngConsumptionTest.java
src/test/java/com/rafaelgpq/jsga/selection/GapHandlerTest.java
src/main/java/com/rafaelgpq/jsga/MainSimulator.java
src/main/java/com/rafaelgpq/jsga/selection/RankSelector.java
src/main/java/com/rafaelgpq/jsga/selection/StochasticUniversalSamplingSelector.java
src/main/java/com/rafaelgpq/jsga/selection/GapHandler.java
src/main/java/com/rafaelgpq/jsga/selection/SelectionWeights.java
src/main/java/com/rafaelgpq/jsga/util/RandomUtils.java
src/test/java/com/rafaelgpq/jsga/MainSimulatorProblemTest.java
src/test/java/com/rafaelgpq/jsga/checkpoint/CheckpointRoundTripTest.java
docs/GAUCSD_COMPATIBILITY.md
docs/phase-reports/phase-0B-completion.md
docs/phase-reports/phase-0B-closure-completion.md
PHASE-CONTINUATION-STATUS.md
pom.xml
.github/workflows/ci.yml
```

Search for existing tests before adding duplicates. Reuse strong existing tests and cite their exact class and method names in the evidence map.

## Step 3 — Replace the false golden-run verification with one exact comparison

### Required result

There must be one normal CI test that:

1. Loads the expected fixture from the test classpath.
2. Executes the real production lifecycle through `MainSimulator` or the smallest existing production boundary.
3. Produces one deterministic, canonical UTF-8 representation of the observed run.
4. Compares the complete canonical actual representation with the complete expected fixture using exact equality after normalizing only line endings.
5. Fails when any ordinary fixture genome, generation entry, state field, or best record is changed.

Do not implement a second GA inside the test. Do not recreate selection, crossover, mutation, gap, elitism, evaluation, or stopping logic in test code.

### Classpath resource loading

Do not use:

```java
Paths.get("src/test/resources/...")
```

Use a classpath resource, for example:

```java
private static String readFixture() throws IOException {
    try (InputStream input = GoldenRunSphereTest.class
            .getResourceAsStream("/gaucsd/golden-run-sphere-seed-42.txt")) {
        assertThat(input).as("golden fixture").isNotNull();
        return new String(input.readAllBytes(), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
    }
}
```

Use the project's established assertion conventions and avoid duplicating assertions inside utility classes.

### Exact equality

The completed test must contain an assertion equivalent to:

```java
assertThat(actualCanonicalState).isEqualTo(expectedCanonicalState);
```

Substring-only checks may remain as diagnostic preconditions, but they are not the regression oracle and cannot replace exact equality.

### Locale stability

The fixture must behave identically regardless of the machine's default locale.

Choose the smallest safe solution:

- Produce canonical numeric fields with `Locale.ROOT`; or
- Set `Locale.ROOT` for the test, restore the previous locale in `finally`, and protect the global locale with an appropriate JUnit resource lock.

Add a test or parameterized assertion demonstrating that the canonical snapshot is not changed by a locale such as `Locale.GERMANY`.

Do not leave global locale or `System.out` modified after the test, even when the simulator throws.

### Canonical state content

The fixture must be versioned and sufficiently complete to detect lifecycle drift. Capture these fields through existing production output/checkpoint/state boundaries where available:

- Fixture format version
- JSGA configuration relevant to the run
- Seed and initial RNG state/identifier
- Generation number
- Ordered population
- Complete genomes
- Full-precision raw fitness and derived/scaled fitness where both exist
- `needsEvaluation` or equivalent evaluation-cache state
- Evaluation/trial count
- Replacement count or gap result
- Elite injection/state
- Best-set entries and discovery generation/trial
- Final RNG snapshot where available
- Stopping reason and final generation

If a required field is genuinely unavailable, do not invent it and do not duplicate GA logic. Either:

1. Use an existing checkpoint/report/state API; or
2. Add the smallest read-only observation seam with no behavioral effect; or
3. Document the exact unavailable field, why it is unavailable, and the existing evidence that covers it.

The fixture must document whether numeric comparisons are exact full-precision text or use an explicitly justified tolerance. Prefer locale-independent full-precision output (`Double.toHexString`, `%.17g` with `Locale.ROOT`, or an existing canonical checkpoint encoding).

### Fixture configuration consistency

The current production configuration is:

```text
Problem: Sphere
Seed: 42
Population: 4
Gene length: 13
Generations: 3 (snapshots 0, 1, 2)
Selection: Rank
Gap: 0.25
Elitism: enabled
Mutation rate: 0.01
Crossover rate: 0.0
DPE: enabled
```

All fixture headers, reports, and compatibility documentation must match these facts. Do not describe this run as SUS-based, five generations, gap `0.4`, or DPE-disabled.

## Step 4 — Strengthen `ScriptedRandomGenerator`

Keep this helper under `src/test`. It is not production API.

Required properties:

- Prefer package-private and `final` unless another test package has a demonstrated need.
- Defensively copy supplied scripts.
- Reject null scripts.
- Support scripted `nextDouble()`.
- Support scripted `nextInt(int bound)`.
- For every bounded integer draw, assert `0 <= value < bound`; fail with a diagnostic message containing the draw index, value, and bound.
- Record the number of double draws.
- Record the number of bounded-integer draws.
- Optionally record the requested bounds so tests can assert the exact Fisher–Yates bound sequence.
- Throw clearly when a script is exhausted.
- Do not silently generate fallback values.

A reasonable bounded implementation shape is:

```java
@Override
public int nextInt(int bound) {
    if (bound <= 0) {
        throw new IllegalArgumentException("bound must be positive");
    }
    int value = nextScriptedInt();
    if (value < 0 || value >= bound) {
        throw new IllegalStateException(
                "Scripted value " + value + " is outside [0," + bound + ")");
    }
    requestedBounds.add(bound);
    return value;
}
```

Use AssertJ/JUnit assertions in tests to check helper state. Do not make the helper itself a general assertion library.

Add focused helper tests for:

- Defensive copying
- Exhausted double script
- Exhausted bounded-integer script
- Invalid scripted bounded value
- Exact consumption counts
- Exact requested-bound sequence

## Step 5 — Add hand-calculated Rank selection assertions

The existing two-parent test population is:

```text
gene 1, fitness -10.0 (better)
gene 2, fitness  -2.0 (worse)
```

For RankSelector, two parents have rank weights `2` and `1`, total `3`. With this scripted draw sequence:

```java
double[] draws = {0.10, 0.90, 0.50, 0.20, 0.80,
                  0.30, 0.70, 0.40, 0.60, 0.99};
```

the exact expected genes are:

```text
1, 2, 1, 1, 2, 1, 2, 1, 1, 2
```

Add an assertion equivalent to:

```java
assertThat(children.getAll())
        .extracting(individual -> individual.getGene()[0])
        .containsExactly(
                (byte) 1, (byte) 2, (byte) 1, (byte) 1, (byte) 2,
                (byte) 1, (byte) 2, (byte) 1, (byte) 1, (byte) 2);
```

Also assert exactly ten `nextDouble()` calls and zero bounded-integer calls.

Keep the global-state isolation test, but assert the exact expected result in both runs. “Run A equals Run B” alone is insufficient because both could be identically wrong.

## Step 6 — Add hand-calculated SUS assertions

Use a population whose weights can be calculated explicitly. For the current two-parent population (`-10.0`, `-2.0`), `SelectionWeights.forMinimization` makes the better parent's probability approximately one and the worse parent's probability approximately the minimum epsilon.

With ten targets and scripted offset draw `0.25`, the exact expected selected gene sequence is:

```text
1, 1, 1, 1, 1, 1, 1, 1, 1, 1
```

Assert that exact sequence and exactly one `nextDouble()` call.

Add at least one small hand-calculated case with three or more parents and non-degenerate weights so the pointer crosses cumulative boundaries. In the test or Javadoc, show the calculated normalized weights, pointer, step, selection points, and expected parent indices. Do not rely only on a seeded `java.util.Random` and an assertion such as “count greater than 900.”

Keep global-state isolation evidence, but pair it with exact expected output.

## Step 7 — Add exact scripted GapHandler tests

Test both GapHandler overloads with `ScriptedRandomGenerator.nextInt(int bound)`.

### Population overload — required worked example

Use:

```text
parents genes:  0, 1, 2, 3, 4
selected genes: 20, 21, 22, 23, 24
gap: 0.4
population size: 5
replacement count: 2
```

Use these eight bounded draws:

```text
First shuffle:  0, 1, 1, 0    requested bounds: 5, 4, 3, 2
Second shuffle: 4, 0, 2, 1    requested bounds: 5, 4, 3, 2
```

For the current Fisher–Yates implementation, the exact expected next-generation genes are:

```text
22, 24, 3, 1, 2
```

Assert:

- Returned replacement count is `2`.
- Exact ordered genes are `22, 24, 3, 1, 2`.
- Exactly eight bounded integers were consumed.
- Requested bounds are exactly `5,4,3,2,5,4,3,2`.
- Zero doubles were consumed.
- Every result individual is a clone, not an alias of the original selected/parent object.
- Changing global `RandomUtils` state while keeping the script fixed does not alter the exact result.

### Array overload — required worked example

Use:

```java
int[] sample = {10, 11, 12, 13, 14, 99};
gap = 0.4;
populationSize = 5;
```

With the same eight bounded draws, the exact expected array is:

```text
12, 14, 2, 0, 4, 99
```

Assert:

- Exact entire array, including unchanged tail `99`.
- Exactly eight bounded integers.
- Bounds `5,4,3,2,5,4,3,2`.
- Zero doubles.
- Global `RandomUtils` state does not affect the result.

### Null and boundary behavior

Retain existing gap validation tests and add any missing evidence that both overloads reject a null generator before doing work. Include a population-size-one case so an early return cannot accidentally bypass generator ownership validation.

Do not change production GapHandler behavior unless an exact test reveals a defect. If a defect is discovered, stop, document it, and make the smallest independently reported correction.

## Step 8 — Preserve and accurately map checkpoint/restart evidence

Preserve:

```text
MainSimulatorProblemTest.checkpointRestartReplaysTheSameNextGenerationAsAnUninterruptedRun
```

Document exactly what that test proves and what it does not prove.

Inspect existing checkpoint tests and map evidence for:

- Population/genomes
- Fitness and evaluation state
- Generation counter
- RNG snapshot/replay
- Best-set history
- Measurement/statistics history
- DPE/schema state
- Stopping state

Do not claim full-state replay for fields not serialized and asserted. Existing intentional restart restrictions should be documented and tested rather than silently removed.

## Step 9 — Create the subsystem evidence map

Add a table to `docs/GAUCSD_COMPATIBILITY.md` or a dedicated linked evidence file with these columns:

```text
Subsystem | GAucsd behavior | JSGA implementation | Classification |
Evidence class#method | Exact assertion/fixture | Remaining limitation
```

Include at least:

- Packed bits and partial bytes
- Binary/Gray encoding, where actually supported
- Manual and random initialization
- SUS and selection weights
- Rank/Tournament/Roulette as JSGA/GAlib-inspired extensions, not original GAucsd equivalence
- Generation gap, both overloads
- Bit mutation
- Two-point crossover
- Elitism
- Evaluation cache/count
- Measurement/window/sigma
- Convergence/stopping
- Dynamic Parameter Encoding
- Schema analysis
- Best-set tracking
- Lifecycle ordering/reporting
- Checkpoint/restart

Use only these classifications:

- `Verified equivalent` — only with direct GAucsd reference and exact evidence
- `Characterized JSGA behavior` — exact current Java behavior protected, but original-C equivalence not proven
- `Intentional difference` — difference documented and tested
- `JSGA/GAlib-inspired extension` — not part of original GAucsd path
- `Unverified` — evidence absent
- `Not implemented`

Do not use `Equivalent` merely because class names or intentions appear similar.

## Step 10 — Correct all known documentation contradictions

Correct at least these items:

1. DPE means **Dynamic Parameter Encoding**.
2. The current golden run uses Rank selection, not SUS.
3. The current golden run has three snapshots (`0`, `1`, `2`), not four or five generations.
4. The current golden run uses gap `0.25`, not `0.4`.
5. The current golden run has DPE enabled.
6. The GapHandler array overload already validates a null generator.
7. Same seed does not imply the same GAucsd and Java random sequence when RNG algorithms differ.
8. Do not call unsupported C-to-Java behavior equivalent.
9. Lower fitness is currently better on the binary engine's minimization path.
10. Correct the real package/location of checkpoint tests.
11. Remove or rewrite the invented Phase 0C deferral; mandatory acceptance evidence belongs to Phase 0B closure.
12. Update all obsolete test counts (`262`, `264`, etc.) to the exact final run count or label them explicitly as historical counts tied to a commit.
13. Update commit IDs after the actual correction commit exists.

Affected documents include:

```text
docs/GAUCSD_COMPATIBILITY.md
docs/phase-reports/phase-0B-completion.md
docs/phase-reports/phase-0B-closure-completion.md
PHASE-CONTINUATION-STATUS.md
```

`PHASE-CONTINUATION-STATUS.md` must say `CHANGES REQUIRED` while work is incomplete. Change it to `READY FOR REVIEW` only after every acceptance check in this document passes. Only Rafael/ChatGPT may mark Phase 0B accepted.

## Step 11 — Demonstrate that the tests can detect regressions

Perform two temporary, local mutation checks. Do not commit the deliberate defects.

### Fixture mutation

1. Change one ordinary genome or non-key state field in the golden fixture.
2. Run the focused golden test.
3. Confirm it fails specifically because actual and expected canonical states differ.
4. Restore the fixture.
5. Rerun and confirm it passes.

Changing only one of the three old key strings (`2.00`, `1.42`, `1.21`) is insufficient; prove that a field previously ignored is now protected.

### RNG ownership/output mutation

1. Temporarily make RankSelector use the global generator, or temporarily alter one expected scripted output.
2. Run the focused Rank RNG test.
3. Confirm it fails for the intended exact-output/global-isolation reason.
4. Restore the source/test.
5. Rerun and confirm it passes.

Record commands, failing test names, brief failure reasons, restoration, and final passing result in the completion report. End with a clean worktree. Do not retain screenshots or huge raw logs in Git.

## Step 12 — Run the complete verification gate

Run from the repository root using the supported Java version:

```bash
./mvnw clean verify
git diff --check
git status --short --branch
```

Also run focused tests during development:

```bash
./mvnw test -Dtest=GoldenRunSphereTest
./mvnw test -Dtest='RankSelectorRngConsumptionTest,StochasticUniversalSamplingSelectorRngConsumptionTest,GapHandlerTest'
./mvnw test -Dtest='MainSimulatorProblemTest,CheckpointRoundTripTest'
```

Required full-gate result:

- Compilation succeeds.
- Zero failing tests.
- Zero test errors.
- Zero skipped tests unless explicitly approved and explained.
- JaCoCo line coverage is at least 95%.
- JaCoCo branch coverage is at least 85%.
- Coverage configuration is not weakened.
- No tests are disabled, excluded, or converted into meaningless assertions.
- `git diff --check` is clean.
- Final `git status --short` is empty after the commit.

Record exact—not approximate—values:

```text
Commit ID
Java version
Maven version
Test suites
Tests
Failures
Errors
Skipped
Covered/missed lines and percentage
Covered/missed branches and percentage
```

If Maven Central, credentials, permissions, or another environment dependency blocks the run, mark the phase `BLOCKED`; do not say `COMPLETE`, do not reuse stale `target` evidence, and do not proceed to Phase 2.

## Step 13 — Write accurate review evidence

Create or update:

```text
docs/phase-reports/phase-0B-closure-completion.md
docs/review-evidence/phase-0B-test-summary.txt
docs/review-evidence/phase-0B-coverage-summary.txt
docs/review-evidence/phase-0B-fixture-manifest.md
docs/review-evidence/phase-0B-source-manifest.txt
```

The summaries must be small, readable, and generated from the exact final clean run. Do not commit `target/`, `jacoco.exec`, HTML coverage trees, binary logs, IDE data, or secrets.

The completion report must contain:

1. Starting and ending commit IDs
2. Exact files changed
3. Production behavior changed or explicit `none`
4. Golden canonical format and fields
5. Exact Rank/SUS/Gap expected outcomes
6. Checkpoint evidence scope and limitations
7. Fixture mutation demonstration
8. RNG regression demonstration
9. Full test and coverage counters
10. Compatibility classifications corrected
11. Deferred items with justification
12. Archive-generation command
13. Final clean Git status
14. Explicit statement: `Phase 2 not started`

Do not claim more than the tests prove.

## Step 14 — Commit one bounded Phase 0B correction

Review the diff before committing:

```bash
git diff --check
git diff --stat
git diff -- src/test src/main docs PHASE-CONTINUATION-STATUS.md
```

Commit the completed correction with a clear message such as:

```text
Complete Phase 0B deterministic compatibility gate
```

Do not amend or rewrite the existing user commits unless Rafael explicitly requests it.

After committing:

```bash
git status --short --branch
git log --oneline -5
git rev-parse HEAD
git rev-parse 'HEAD^{tree}'
```

The new `HEAD` must be later than and different from `6c5d393`. A repackaged archive at `6c5d393` will be rejected again.

## Step 15 — Produce a genuinely clean review archive

The primary review archive must correspond exactly to the final commit. Prefer `git archive` after all required evidence files are committed:

```bash
git archive \
  --format=zip \
  --prefix=JSGA/ \
  --output=../JSGA-Phase-0B-Corrected-Review.zip \
  HEAD
```

Validate it:

```bash
unzip -t ../JSGA-Phase-0B-Corrected-Review.zip
unzip -Z1 ../JSGA-Phase-0B-Corrected-Review.zip \
  | grep -E '(^|/)(\.git|\.idea|target|__MACOSX|\.DS_Store)(/|$)|(^|/)\._|jacoco\.exec$'
```

The second command must produce no matches.

The clean archive must include:

- `src/main/`
- `src/test/`
- test fixtures
- `pom.xml`
- Maven Wrapper files
- `.github/workflows/ci.yml`
- license and attribution
- corrected compatibility documentation
- completion report
- readable test/coverage summaries
- fixture manifest
- source manifest

It must exclude:

- `.git/`
- `.idea/`
- `target/`
- `__MACOSX/`
- `.DS_Store`
- `._*`
- `jacoco.exec`
- credentials
- tokens
- private configuration
- absolute local paths

Generate a SHA-256 checksum for the archive as a separate small text file.

## Step 16 — Stop for independent review

After producing the archive and checksum:

1. Report the new commit and exact verification results.
2. Provide the clean archive and checksum to Rafael.
3. Stop.

Do not start Phase 2 automatically. Rafael will upload the archive to ChatGPT. ChatGPT will review it, and Rafael will make the approval decision.

---

# Expected affected files

## Required test changes

```text
src/test/java/com/rafaelgpq/jsga/gaucsdcompat/GoldenRunSphereTest.java
src/test/java/com/rafaelgpq/jsga/selection/ScriptedRandomGenerator.java
src/test/java/com/rafaelgpq/jsga/selection/RankSelectorRngConsumptionTest.java
src/test/java/com/rafaelgpq/jsga/selection/StochasticUniversalSamplingSelectorRngConsumptionTest.java
src/test/java/com/rafaelgpq/jsga/selection/GapHandlerTest.java
src/test/resources/gaucsd/golden-run-sphere-seed-42.txt
```

Additional tests may be added only when they close a named evidence gap. Prefer focused classes over a giant mixed compatibility test.

## Documents requiring correction

```text
docs/GAUCSD_COMPATIBILITY.md
docs/phase-reports/phase-0B-completion.md
docs/phase-reports/phase-0B-closure-completion.md
PHASE-CONTINUATION-STATUS.md
docs/review-evidence/*
```

## Production files

Production changes should normally be none. If canonical lifecycle state cannot be observed otherwise, propose or implement only a minimal read-only observation seam. List it explicitly and prove no GA behavior/default changed.

Do not modify selection probabilities, GapHandler ordering, mutation/crossover behavior, evaluation direction, DPE behavior, stopping behavior, or checkpoint format just to satisfy a test.

---

# Definition of done

Phase 0B may be marked `READY FOR REVIEW` only when every item below is true:

- [ ] Actual production canonical state is exactly equal to the classpath fixture.
- [ ] A previously ignored fixture-field corruption demonstrably fails the test.
- [ ] Locale differences do not change the canonical fixture.
- [ ] Rank has a hand-calculated exact selected-genome assertion.
- [ ] SUS has hand-calculated exact selected-genome assertions, including a non-degenerate case.
- [ ] Scripted bounded `nextInt(bound)` is implemented and validated in test scope.
- [ ] Both GapHandler overloads have exact scripted output and draw-count tests.
- [ ] Global `RandomUtils` state cannot influence Rank, SUS, or scripted Gap results.
- [ ] Checkpoint claims match the exact tested serialized state.
- [ ] Compatibility classifications are evidence-based and non-contradictory.
- [ ] Obsolete Phase 0B/Phase 0C claims are corrected.
- [ ] Deliberate fixture and RNG regressions were demonstrated and restored.
- [ ] `./mvnw clean verify` passes on the exact final source.
- [ ] Exact Surefire and JaCoCo counters are recorded.
- [ ] Coverage gates remain at least 95% line and 85% branch.
- [ ] No GAucsd binary behavior or default is silently removed or replaced.
- [ ] Completion report is accurate.
- [ ] Final worktree is clean.
- [ ] New commit is different from `6c5d393`.
- [ ] Review archive is produced from the exact commit and contains no forbidden metadata.
- [ ] Phase 2 and later work have not started.

If any box is false, the phase is `CHANGES REQUIRED` or `BLOCKED`, not complete.

---

# Required Copilot final response format

Copilot must finish with this structure:

```markdown
# Phase 0B corrected submission

## Outcome
- READY FOR REVIEW | BLOCKED | CHANGES STILL REQUIRED

## Source identity
- Starting commit:
- Final commit:
- Final tree:
- Branch:
- Worktree status:

## Files changed
- Production:
- Tests:
- Fixtures:
- Documentation/evidence:

## Behavior preserved
- GAucsd packed-binary behavior:
- Defaults:
- Public API:

## Exact deterministic evidence
- Golden equality:
- Locale stability:
- Rank expected sequence:
- SUS expected sequences:
- Gap population expected sequence and draws:
- Gap array expected sequence and draws:
- Checkpoint scope:

## Test-effectiveness demonstrations
- Fixture corruption failure:
- RNG regression failure:
- Restoration confirmation:

## Verification
- Java:
- Maven:
- Suites/tests/failures/errors/skipped:
- Line coverage counters/percentage:
- Branch coverage counters/percentage:
- git diff --check:
- git status --short:

## Documentation corrections
- Compatibility classifications:
- Old report corrections:
- Remaining unverified behavior:

## Review artifacts
- Clean archive:
- SHA-256:
- Forbidden-entry scan:

## Deferred work
- Phase 2 not started

## Review checkpoint
- STOPPED for ChatGPT review and Rafael approval
```

Do not recommend beginning Phase 2 unless and until ChatGPT reviews the new archive and Rafael explicitly approves the transition.

