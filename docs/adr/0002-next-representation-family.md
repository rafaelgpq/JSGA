# ADR 0002: Next representation family after real vectors

**Status:** Proposed — pending independent P8-E acceptance

## Context

The real-vector family (P8-B, P8-C, P8-D-R2) is accepted and closed at `c8e505038c8161d926b10371194fedd6ec407a0a`. Phase 8 remains open. Per the authoritative remaining-phases document (`docs/JSGA-Current-Review-and-Authoritative-Remaining-Phases.md`, section 15), each further family is decision-gated and must have a concrete consumer before implementation. ADR 0001 keeps the GAucsd binary engine unchanged.

## Verified inventory summary

Each row was checked against source at HEAD `c8e5050`. Line numbers refer to `src/main/java/com/rafaelgpq/jsga/optimization/problems/`.

| Encoding | Consumers | Notes |
|---|---|---|
| `List<Boolean>` | OneMax, Knapsack, MaxSat, MaxCut, SetCover, FeatureSelection | Shared helpers exist: `OptimizationUtils.randomBits` (line 15), `uniformBits` (21), `mutateBits` (28) |
| `List<Integer>` bounded assignment | GraphColoring (domain 0..3 fixed, crossover 53, mutate 62, validate 73); BinPacking (domain 0..n−1, crossover 61, mutate 70, validate 81) | Same uniform crossover and per-gene mutation, duplicated in each class; domains differ |
| `List<Integer>` priority permutation | JobShopScheduling (crossover 89, mutate 95, validate 100) | Distinct-value permutation decoded to schedule; uses `OptimizationUtils.orderedCrossover` (43) and `swapMutation` (71) |
| `List<Integer>` permutation | NQueens, TSP, VehicleRouting; typed `Permutation` counterparts exist | Already served by the permutation family |
| `List<Double>` / `RealVector` | ContinuousFunction, NeuralNetworkWeight; typed adapters accepted | Accepted real-vector family |
| `Expression` | SymbolicRegression (`Expression.java`, `replaceAt` line 83, `random` line 31) | Tree with depth limits; one consumer |
| GAucsd binary engine | Separate golden-run engine | Not migrated |

GAlib reference: version 2.4.7 (`~/Genetic_Algorithms/GALib/galib247 2/VERSION`), BSD-style license in `COPYRIGHT`/`LICENSE`. GAlib-specific mapping is therefore not provisional for license purposes; no external code is copied.

## Weighted decision matrix

Rubric (0–3 each, higher better): consumer demand ×3, semantic cohesion ×3, compatibility safety ×3, deterministic test feasibility ×2, implementation simplicity ×2. Maximum 39.

| Candidate | Eligible? | Demand | Cohesion | Safety | Feasibility | Simplicity | Total |
|---|---|---|---|---|---|---|---|
| Bounded integer assignment vector | Yes: two concrete consumers, demonstrated duplicated operators, opt-in adapter possible, seeded parity testable | 3 (GraphColoring, BinPacking) | 2 (identical operators; domains differ per problem) | 2 (adapter must preserve `List<Integer>` API) | 2 | 2 | **11** |
| Boolean typed wrapper | No: operators already shared through `OptimizationUtils`; a wrapper would duplicate existing capability | — | — | — | — | — | not scored |
| Expression / tree generalization | No: only SymbolicRegression consumes `Expression`; the existing type already covers tree needs | — | — | — | — | — | not scored |
| Priority permutation (JobShop) | Deferred to permutation family: distinct-value decoder semantics, not a plain assignment | — | — | — | — | — | not scored |
| Variable-length list, matrix/ND array, graph genome, mixed/composite genome | No: no second consumer | — | — | — | — | — | not scored |
| No new representation | Always available | — | — | — | — | — | baseline |

Scores are justified from source evidence only. Missing evidence is not scored positively. The single eligible candidate is selected; no other candidate has a concrete gap.

## Alternatives

1. **Select bounded integer assignment vector (chosen as the proposed next family).**
2. Boolean typed wrapper: rejected; shared utilities already cover the gap.
3. Expression generalization: rejected; one consumer.
4. JobShop as an integer family: rejected; it is a permutation decoder and belongs with the permutation semantics.
5. No new representation: retained as the fallback if P8-E review rejects the candidate.

## Decision

Propose the **bounded integer assignment vector** as the next family, to be introduced only as an opt-in typed value consumed first by GraphColoring and BinPacking. The decision is pending independent review. No implementation is authorized by this ADR.

## Consequences

- Phase 8 stays open. The real-vector family stays closed.
- The next packet (provisionally P8-F) would be a characterization-only step before any implementation.
- Existing `List<Integer>` public APIs remain unchanged. Migration is per consumer and opt-in.

## Rejected options

Boolean wrapper, Expression generalization, JobShop-as-integer, variable-length lists, matrices, graphs, mixed genomes, and any generic engine or registry.

## Compatibility guarantees

- No change to runner contracts, default traces, RNG draw order, evaluation counts or stopping.
- No change to the GAucsd binary engine or its golden fixture.
- Existing `GraphColoringProblem` and `BinPackingProblem` public signatures remain unchanged until a later packet explicitly migrates them.

## Explicit non-goals

No production or test code, no codecs, no new interfaces, no generic engine, no API/controller, no operators, no dependency or build change. No performance claim. No full GAlib compatibility claim.

## Proposed next packet (provisional P8-F)

1. Consumer characterization: record current GraphColoring and BinPacking behavior with seeded runs.
2. Invariants: fixed length, per-position domain bound, immutability of results.
3. Test scenarios: valid and invalid inputs (null, wrong length, out-of-domain, null element), immutability, seeded parity with `List<Integer>` results, RNG consumption, operator boundaries, evaluation accounting.
4. Likely impacted files (provisional): a new typed integer-vector value under `representation/`, GraphColoringProblem, BinPackingProblem, and their tests.
5. Stop conditions: any change to existing public signatures, default traces, RNG draws, or evaluation counts.

## Reconsideration triggers

- A third concrete assignment consumer with a shared domain rule.
- A confirmed shared bounded-domain operator that differs from the current per-problem duplication.
- Evidence that Boolean or Expression consumers need a new typed rule not covered by existing helpers.
