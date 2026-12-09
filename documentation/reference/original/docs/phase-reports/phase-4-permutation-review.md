# Phase 4 Permutation Review

**Status: READY FOR FINAL PHASE 4 REVIEW.** This report does not approve Phase 4 and does not start Phase 5.

## Scope and baseline

- Last accepted packet: P4-D2 at `07b0fa56d1210bf03de185249ef69f87d1cfd371`.
- This packet (P4-E) changes only:
  - `docs/PERMUTATION_GUIDE.md` (new)
  - `docs/phase-reports/phase-4-permutation-review.md` (new, this file)
  - Class Javadoc paragraph in `PermutationTspProblem.java`. No executable statement, signature, import, field, test, build input, or fixture changed.
- Final commit identity is recorded in the external run record, not in this file.

## Claim-to-evidence table

Each row cites a real `Class#method` and the assertion it checks.

| Claim | Evidence (`Class#method`) | Inspected assertion |
| --- | --- | --- |
| `Permutation` copies its input and is immutable in ordered equality | `PermutationTest#constructorCopiesInputSoLaterMutationCannotChangeOrDuplicateStoredValue` | Mutating the source array (including creating a duplicate) leaves `toArray()` equal to the original, with equal `hashCode` and `hasSameElementsAs`. |
| PMX exact mapping chains | `PartiallyMappedCrossoverTest#explicitCutsProduceExactOffspringIncludingMappingChains` | Exact child arrays for explicit cuts, including chained mappings and extreme `int` identifiers. |
| PMX empty and full intervals | `PartiallyMappedCrossoverTest#emptyAndFullIntervalsReturnSecondAndFirstParents` | Empty interval returns `second`; full interval `[0,7)` returns `first`; singleton and empty parents return equal permutations. |
| OX exact cyclic behavior | `OrderedCrossoverTest#explicitCutsProduceExactCyclicOffspring` | Exact child arrays for explicit cuts, including wrap-around and extreme identifiers. |
| OX empty and full intervals | `OrderedCrossoverTest#emptyAndFullIntervalsReturnSecondAndFirstParents` | Empty returns `second`; full returns `first`. |
| OX order and universe grid | `OrderedCrossoverTest#smallExhaustiveGridPreservesUniverseSegmentAndCyclicOutsideOrder` | Exhaustive grid over all permutations of size 3 and all intervals; checks universe, segment, and cyclic outside order. |
| Swap exact outputs and draws | `SwapMutationTest#fixedSwapsUseExactPositionsEventOrderAndBounds` | Exact outputs for fixed position pairs, event order `D`, `I(7)`, `I(6)`. |
| Swap rate gate | `SwapMutationTest#gateAtRateIsRejectedAndOnlyTheGateIsDrawn`, `#gateJustBelowRateSwapsAndJustAboveRateDoesNot` | A gate equal to the rate does not swap; a gate just below swaps and just above does not. |
| Legacy TSP preservation | `TspProblemLocalSearchTest#frozenTracesAndSentinelsMatchForDefaultAndExplicitTwoOpt` | Frozen traces and sentinels match for the default constructor and explicit `TWO_OPT`; `NONE` matches the initial random permutation. |
| Legacy TSP crossover and mutation | `TspProblemLocalSearchTest#legacyCrossoverUsesInclusiveFullSpanCutsForEachPolicy`, `#legacyRateZeroMutationDrawsFourDoublesForEachPolicy` | Per-policy legacy crossover results and four draws for rate-zero mutation. |
| Typed operator and policy composition | `PermutationTspProblemTest#typedCrossoverRowsMatchExactChildrenAndDistances` | Exact child and distance for OX and PMX under `NONE` and `TWO_OPT`, for example OX/TWO_OPT gives `[1, 0, 3, 2]` at 14.0. |
| Typed swap zero and one rate | `PermutationTspProblemTest#typedSwapMutationHonorsZeroAndOneRateContracts` | Rate zero (`0.0`, `-0.0`) draws nothing; rate one with a scripted gate and draws produces the exact swap. |
| Runner counts and RNG ownership | `PermutationTspProblemTest#runnerCallbackCountsAndSharedRngIdentityAreExact` | 8 initializations, 43 evaluations, 35 crossover calls, 35 mutation calls, and a single shared `Random` identity for each policy. |
| Four-argument runner replacement | `PermutationTspProblemTest#configuredOperatorsMatchFourArgumentRunnerWithRawOperatorsUnderNone` | Configured callbacks under `NONE` match the four-argument runner with raw operators. |
| Two-argument delegation under TWO_OPT | `PermutationTspProblemTest#twoArgumentSolveMatchesExplicitDelegationUnderTwoOpt` | Implicit two-argument `solve` matches explicit `problem::crossover` and `problem::mutate`. |
| Binary regression and locale invariance | `GoldenRunSphereTest#goldenRunProducesExactFixtureOutputInUsAndGermanLocales` | Complete canonical output under `Locale.GERMANY` equals `Locale.US` output, and both equal the fixture. |

## Verification results

- Command: `bash ./mvnw clean verify` (Maven 3.9.6, JDK 25.0.1, `--release 17`). Exit code: 0, `BUILD SUCCESS`.
- Surefire XML (fresh): 71 suites, 519 tests, 0 failures, 0 errors, 0 skips.
- JaCoCo global counters:
  - LINE: 3,577 covered, 66 missed (98.19%), above the 95% gate.
  - BRANCH: 2,247 covered, 220 missed (91.08%), above the 85% gate.
- Relevant class counters (LINE covered/missed, BRANCH covered/missed):

| Class | LINE | BRANCH |
| --- | --- | --- |
| `PermutationTspProblem` | 36 / 0 | 14 / 0 |
| `TspProblem` | 49 / 0 | 40 / 0 |
| `Permutation` | 29 / 0 | 16 / 0 |
| `OrderedCrossover` | 40 / 0 | 20 / 0 |
| `PartiallyMappedCrossover` | 36 / 0 | 22 / 0 |
| `SwapMutation` | 21 / 0 | 14 / 0 |

- Golden fixture SHA-256 (`src/test/resources/gaucsd/golden-run-sphere-seed-42.txt`): `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`, unchanged.

## Guide example verification

- The example in `docs/PERMUTATION_GUIDE.md` is byte-identical to the extracted copy used for the run.
- `javac --release 17` against `target/jsga-1.0-SNAPSHOT.jar`: exit 0.
- Runs (exit codes): US 0, US repeat 0, German host 0.
- Complete-output comparisons: US vs US repeat identical; US vs German host identical (`cmp` exit 0 for both).
- Output:

```text
OX/NONE tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
PMX/NONE tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
OX/TWO_OPT tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
PMX/TWO_OPT tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
```

Matching outcomes on this rectangle do not establish equivalent operators or comparative performance.

## Practical limits

- Java characterization is not equivalence to the original C implementation.
- This is not a mechanical GAlib port, not completion of all representations, and not universal thread safety.
- No generic checkpoint support is added, and no release certification is claimed.
- Compilation with `--release 17` does not certify runtime behavior on a Java 17 JVM. Actual Java 17 runtime checks remain a release task.
- The accepted Phase 4 scope is permutation values, the PMX/OX/swap operators, and the typed TSP adapter with preserved legacy behavior. Other capabilities follow their remaining phases.

## Tool versions

- Maven 3.9.6 (`bc0240f3c744dd6b6ec2920b3cd08dcc295161ae`)
- JDK 25.0.1 for build and javac; compiler target 17 (`--release 17`)
