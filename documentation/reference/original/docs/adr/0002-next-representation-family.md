# ADR 0002: Next representation family after real vectors

**Status:** Accepted as a decision (independent P8-E-R1 acceptance at `733e5eae41aa146411e9a1a97e37daf86ab0c8e4`). Implementation requires separate authorization. The original decision, scoring and provisional P8-F scope below are historical. See the Phase 8 disposition at the end of this ADR.

## Context

The real-vector family (P8-B, P8-C, P8-D-R2) is accepted and closed at `c8e505038c8161d926b10371194fedd6ec407a0a`. Phase 8 remains open. Per the authoritative remaining-phases document (`docs/JSGA-Current-Review-and-Authoritative-Remaining-Phases.md`, section 15), each further family is decision-gated and must have a concrete consumer before implementation. ADR 0001 keeps the GAucsd binary engine unchanged.

## Verified inventory summary

Each row was checked against source at HEAD `c8e5050`. Line numbers refer to `src/main/java/com/rafaelgpq/jsga/optimization/problems/`.

| Encoding | Consumers | Notes |
|---|---|---|
| `List<Boolean>` | OneMax, Knapsack, MaxSat, MaxCut, SetCover, FeatureSelection | Shared helpers exist: `OptimizationUtils.randomBits` (line 15), `uniformBits` (21), `mutateBits` (28). Validation is repeated per class (for example OneMax line 47, Knapsack lines 18–33), but operators are already shared |
| `List<Integer>` bounded assignment | GraphColoring (domain 0..3 fixed, crossover 53, mutate 62, validate 73); BinPacking (domain 0..n−1, crossover 61, mutate 70, validate 81) | Same uniform crossover and per-gene mutation, duplicated in each class; domains differ |
| `List<Integer>` priority permutation | JobShopScheduling (crossover 89, mutate 95, validate 100) | Distinct-value permutation decoded to schedule; uses `OptimizationUtils.orderedCrossover` (43) and `swapMutation` (71) |
| `List<Integer>` permutation | NQueens, TSP, VehicleRouting; typed `Permutation` counterparts exist | Already served by the permutation family |
| `List<Double>` / `RealVector` | ContinuousFunction, NeuralNetworkWeight; typed adapters accepted | Accepted real-vector family |
| `Expression` | SymbolicRegression (`Expression.java`, `replaceAt` line 83, `random` line 31; `SymbolicRegressionProblem` lines 37–66) | Immutable tree with depth checks; one consumer |
| GAucsd binary engine | Separate golden-run engine | Not migrated |

GAlib reference: version 2.4.7 (`~/Genetic_Algorithms/GALib/galib247 2/VERSION`, SHA-256 `b45053a060dd216b…`). License: BSD-style terms in `COPYRIGHT` (SHA-256 `3f625626cf127f69…`), referenced by `LICENSE` (SHA-256 `79474668cb8f57bc…`). The MIT name in `COPYRIGHT` is the institution, not a license grant. Native GAlib families: 1D/2D/3D binary string, 1D/2D/3D array and allele, list, tree, and bin-to-decimal (`ga/` declarations at lines cited in `inventory/galib-mapping.md`, external evidence). Graph and mixed genomes are not native GAlib classes. No GAlib code is copied; no full GAlib compatibility is claimed.

## Weighted decision matrix

Rubric (integer 0–3 per criterion, higher is better): consumer demand ×3, semantic cohesion ×3, compatibility safety ×3, deterministic test feasibility ×2, implementation simplicity ×2. Maximum 39. Machine-readable matrix and validator: `inventory/decision-matrix.json` and `tools/validate_matrix.py` (external P8-E-R1 evidence).

Correction: the withdrawn P8-E table recorded 11/39. Its raw scores (3, 2, 2, 2, 2) weight to 9 + 6 + 6 + 4 + 4 = 29/39. Re-assessment below lowers demand to 2 because only two consumers exist.

| Candidate | Eligible? | Demand (×3) | Cohesion (×3) | Safety (×3) | Feasibility (×2) | Simplicity (×2) | Total |
|---|---|---|---|---|---|---|---|
| Bounded integer assignment vector | Yes: GraphColoring and BinPacking consume `List<Integer>` (repeated values); operators duplicated; opt-in adapter possible; characterization needed | 2 → 6 (two consumers) | 2 → 6 (identical operator structure; domain 0..3 vs 0..n−1, lines 32 and 37) | 2 → 6 (adapter preserves `List<Integer>` API; draw order must be kept) | 2 → 4 (validation tests exist; no seeded exact-output test) | 2 → 4 (small type; domain bound becomes configuration) | **26/39** |
| Typed Boolean vector | No: six consumers, but operators already shared; repeated validation is not a capability gap | — | — | — | — | — | not scored |
| Expression / tree generalization | No: the one existing consumer (SymbolicRegression) satisfies the consumer criterion, but no capability gap is demonstrated; `Expression` is already immutable with depth checks | — | — | — | — | — | not scored |
| Variable-length list | No: no consumer with variable length | — | — | — | — | — | not scored |
| Multidimensional array genome | No: matrix inputs (for example FeatureSelection `features`) are data, not genomes | — | — | — | — | — | not scored |
| Graph genome | No: GraphColoring and MaxCut take graphs as input; their genomes are not graphs | — | — | — | — | — | not scored |
| Mixed / composite genome | No: no consumer mixes value types | — | — | — | — | — | not scored |
| JobShop priority permutation | Not an integer-assignment candidate: distinct-value permutation (`JobShopSchedulingProblem` lines 100–106); belongs to the permutation family | — | — | — | — | — | not scored |
| No new representation (fallback) | Not a candidate; retained if review rejects the selected candidate | — | — | — | — | — | compared explicitly |

Scores are justified from source evidence only. Missing evidence is not positive evidence. The matrix selects the assignment candidate with 26/39. It is the only eligible candidate with a demonstrated gap. Integer assignment is preferred over no-new-representation because the four eligibility conditions are met. Review may still reject it; in that case the fallback applies.

## Alternatives

1. **Select bounded integer assignment vector (chosen as the proposed next family).**
2. Boolean typed wrapper: rejected; shared utilities already cover the gap.
3. Expression generalization: rejected; one existing consumer satisfies the eligibility criterion, but no capability gap is demonstrated (`Expression` is already immutable with depth checks).
4. JobShop as an integer family: rejected; it is a permutation decoder and belongs with the permutation semantics.
5. No new representation: retained as the fallback if P8-E review rejects the candidate.

## Decision

The **bounded integer assignment vector** is the next family (score 26/39), to be introduced only as an opt-in typed value consumed first by GraphColoring and BinPacking. Independent acceptance of this decision is recorded above. No implementation is authorized by this ADR. Characterization is documented in `docs/INTEGER_ASSIGNMENT_CHARACTERIZATION.md`.

## Consequences

- Phase 8 stays open. The real-vector family stays closed.
- P8-F is the characterization-only step before any implementation. It is submitted for review, not accepted.
- Existing `List<Integer>` public APIs remain unchanged. Migration is per consumer and opt-in.

## Rejected options

Boolean wrapper, Expression generalization, JobShop-as-integer, variable-length lists, matrices, graphs, mixed genomes, and any generic engine or registry.

## Compatibility guarantees

- No change to runner contracts, default traces, RNG draw order, evaluation counts or stopping.
- No change to the GAucsd binary engine or its golden fixture.
- Existing `GraphColoringProblem` and `BinPackingProblem` public signatures remain unchanged until a later packet explicitly migrates them.

## Explicit non-goals

No production or test code, no codecs, no new interfaces, no generic engine, no API/controller, no operators, no dependency or build change. No performance claim. No full GAlib compatibility claim.

## Historical recommendation (provisional P8-F)

1. Consumer characterization: record current GraphColoring and BinPacking behavior with seeded runs.
2. Invariants: fixed length, per-position domain bound, immutability of results.
3. Test scenarios: valid and invalid inputs (null, wrong length, out-of-domain, null element), immutability, seeded parity with `List<Integer>` results, RNG consumption, operator boundaries, evaluation accounting.
4. Likely impacted files (provisional): a new typed integer-vector value under `representation/`, GraphColoringProblem, BinPackingProblem, and their tests.
5. Stop conditions: any change to existing public signatures, default traces, RNG draws, or evaluation counts.

## Reconsideration triggers

- A third concrete assignment consumer with a shared domain rule.
- A confirmed shared bounded-domain operator that differs from the current per-problem duplication.
- Evidence that Boolean or Expression consumers need a new typed rule not covered by existing helpers.

## Clarification (2026-11-28, P8-H)

Appended after the original decision text; the historical text above is preserved unchanged.

- Length is intrinsic to `IntegerAssignment`. Consumer-required length and per-position bound are enforced by the typed adapters `IntegerAssignmentGraphColoringProblem` (bound 4) and `IntegerAssignmentBinPackingProblem` (bound equal to item count), not by the value type.
- Shared loops for uniform initialization, uniform crossover and per-position mutation live in the package-private `IntegerAssignmentOperators` helper. Legacy `List<Integer>` consumers delegate to it with unchanged RNG draw methods, order and bounds.
- Typed adapters reject null values or RNG, wrong length, wrong bound, and non-finite or out-of-`[0,1]` mutation rates before any draw. Legacy consumers keep their existing direct behavior for those rate inputs.
- Codecs remain deferred to P8-I. P8-H does not complete family acceptance.
- Expression rejection in the decision matrix rests on the absence of a demonstrated capability gap. One existing consumer satisfies the consumer eligibility criterion.

## Phase 8 disposition (P8-CLOSE acceptance)

The reviewed P8-K historical trace audit supports use of P8-F-series characterization for present Phase 8 closure. Separate historical acceptance records and dates remain unestablished. Real vector and bounded integer assignment are satisfied. ADR 0002 remains an accepted decision with its original scoring.

The reviewer accepted P8-K's binary compatibility decision under amended CODEX-10. Retain the GAucsd packed engine, the six Boolean-list consumers and their existing helpers. Compatibility covers explicitly aligned logical indices and count with logical extent, orientation and padding accounted for. Storage, RNG scheduling and trajectories retain separate contracts. No adapter, typed Boolean wrapper or shared engine is introduced. Public APIs and specialized semantics are preserved.

Keep permutation and symbolic regression. Defer subset generalization absent demonstrated benefit, expression-tree generalization until a second authentic consumer or shared operator, and persistent checkpoint codecs. Phase 8 closure was independently accepted on December 1, 2026. Phase 9 has not started.
