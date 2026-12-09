# ADR 0001: Preserve GAucsd Binary Engine and Add Typed Generic Contracts

**Date:** October 5, 2026  
**Status:** Accepted (Phase 0A)  
**Supercedes:** None  
**Superceded by:** None  

---

## Context

JSGA is derived from GAucsd, a packed-binary genetic algorithm framework from UC San Diego. Users have built systems around JSGA's binary engine, checkpoint formats, and operator behavior. Simultaneously, the need to support permutation (TSP, VRP, N-Queens) and vector problems alongside binary optimization has become clear.

Two opposing forces drive this decision:

1. **Pressure to unify:** Create a single generic engine; translate binary internals to pluggable representations.
2. **Need to preserve:** Existing binary code, checkpoint compatibility, and user-built applications must continue working unchanged.

The repository currently has two incomplete paths:
- **Binary path:** `MainSimulator` (GAucsd-derived, packed bits)
- **Generic path:** `optimization.GeneticAlgorithm` (typed, polymorphic, incomplete)

### Problems with a "unified approach"

- Rewriting the binary engine to use generics introduces risk of silent behavior changes
- Checkpoint format changes break existing saved runs
- DPE, schema analysis, and measurement are tightly coupled to packing; extracting them is non-trivial
- Testing GAucsd equivalence becomes impossible if the path no longer exists
- A single large rewrite violates "incremental, reviewable changes"

### Problems with running two separate engines

- Code duplication; divergent selection semantics could cause confusion
- Unclear which path gets used for which problems
- Double maintenance burden

### The hybrid solution

Keep the binary engine as-is (with modernization where safe), share representation-independent concepts through carefully designed contracts, and add new representations as opt-in extensions to the typed path.

---

## Decision

**JSGA will retain and enhance the GAucsd-derived binary engine as a preserved reference implementation while introducing typed generic contracts for new representations.**

Specifically:

1. **Binary Path (Preserved):** 
   - Keep `MainSimulator` and its entire call chain (selection, gap, elitism, DPE, schema, measurement, reporting, checkpoint)
   - Modernize only at boundaries: inject RandomGenerator, enforce contracts, document behavior
   - Commit GAucsd compatibility tests to prove behavior preservation
   - Do not delete or refactor these classes

2. **Generic Path (Enhanced):**
   - Introduce strongly-typed operator contracts (`CrossoverOperator<S>`, `MutationOperator<S>`)
   - Add explicit `ObjectiveDirection` enum (MINIMIZE/MAXIMIZE)
   - Define immutable `ScoredSolution<S>` separating genotype, raw objective, and selection weight
   - Keep `OptimizationProblem<S>` initially; adapt its methods into reusable strategies
   - Add representation-specific subpackages as needed: `permutation/`, `vector/`, etc.

3. **Shared Semantic Layer (New):**
   - Both paths respect: 
     - `ObjectiveDirection` for best/elite comparisons
     - `RandomGenerator` for reproducibility
     - Immutability contracts at solution boundaries
     - Evaluation counting (including cached results)
   - These are *extracted* from observed behavior, not imposed top-down

4. **Path Selection:**
   - Binary problems (OneMax, Sphere on bits, MaxSAT, etc.) → binary `MainSimulator`
   - Permutation problems (TSP, VRP, N-Queens) → typed `GeneticAlgorithm<List<Integer>>`
   - Continuous problems (sphere on reals, symbolic regression) → typed `GeneticAlgorithm<double[]>`
   - User decides based on representation; no runtime dispatch

---

## Rationale

### Why Preserve the Binary Engine?

**Compatibility:** Users have checkpoints, problem solvers, and documentation based on `MainSimulator`. Breaking this forces migration on them. Preservation is cheap (it already works); deletion is costly and non-recoverable.

**Testing:** The only way to *prove* GAucsd compatibility is to keep the path and test it. Extracting "the idea" but not the code loses traceability.

**DPE/Schema:** These are tightly specialized to packed bits. Generalizing them (if even possible) adds scope. Keeping them in their native context is simpler and correct.

**Reference:** The binary engine becomes a reference implementation for GA theory; users can study it, cite it, understand deterministic packing/selection/gap exactly as GAucsd intended.

### Why Introduce Typed Generic Contracts?

**New Problems:** Permutations and real vectors are not binary. Forcing them into bits (encoding overhead, loss of semantics) is wrong. New representations demand new types.

**Correctness:** `CrossoverOperator<S>` makes immutability *checked* (return a new S, don't mutate in-place). Generic types prevent mixing Permutation crossover with Binary mutation.

**Clarity:** Explicit `ObjectiveDirection` instead of hardcoded comparisons makes minimization/maximization intent clear and testable.

**Incremental Adoption:** Users can move representations incrementally. Binary stays unchanged. Permutation is opt-in. No forced migration.

### Why Not Merge Everything into Generics?

**Risk:** Rewriting `MainSimulator` to be generic introduces hidden behavior changes. GAucsd tests become useless if the path changes.

**Complexity:** Generic packing is hard. Extracting it from binary-specific DPE/schema is scope creep and introduces bugs.

**Commitment:** The binary engine is proven; leveraging it as-is is lower-risk than reimplementation.

---

## Consequences

### Positive

- **Preserved:** Existing checkpoints, configurations, user code continue working.
- **Tested:** GAucsd compatibility can be proven with golden fixtures.
- **Flexible:** New representations don't need to fit a binary mold.
- **Manageable:** Each phase adds one capability; no mega-refactor risk.
- **Transparent:** Code paths are clear; users know what they're getting.

### Negative

- **Two engines:** Maintenance burden; both must stay correct.
- **Learning curve:** Users must learn which path to use for their problem.
- **Duplication:** Some concepts (selection weights, scaling) may exist in both paths until full unification.
- **Longer timeline:** Doing this incrementally takes more phases than a forced rewrite.

### Mitigations

1. **Shared semantics:** Extract testable, documented contracts both paths respect (in Phase 3).
2. **Clear documentation:** Each problem recommends its path; no confusion about "which GA to use."
3. **Gradual convergence:** Each phase reduces duplication; later phases (Phase 11) do final optimization.
4. **Automated tests:** Regressions caught early; no silent divergence.

---

## How Decisions Fit Together

| Phase | Uses This Decision | Outcome |
|-------|-------------------|---------|
| 0A (now) | Documents binary engine, starting point | Compatibility map created |
| 0B | Tests binary engine equivalence | Proof that preservation works |
| 1 (follow-up) | Fixes RNG injection in binary path | Modern architecture without behavior change |
| 2 | Run-scoped RNG, applied uniformly | Both paths use same RNG semantics |
| 3 | Generic `ObjectiveDirection`, contracts | Shared semantics extracted |
| 4 | Permutation subsystem (typed) | New representation, old binary untouched |
| 5+ | Vector, constraints, policies | Expanding generics; binary stable |
| 10 | Unified testing, clear paths | Users choose binary or typed based on problem |

---

## Alternatives Considered

### Alternative 1: Complete Rewrite to Generics
- **Pros:** Single code path, cleaner architecture
- **Cons:** Breaks existing users, impossible to prove GAucsd compatibility, high risk, long timeline
- **Rejected:** Incompatible with user objectives

### Alternative 2: Two Fully Independent Frameworks
- **Pros:** No shared code, no coupling
- **Cons:** Massive duplication, impossible to avoid divergent semantics, testing burden
- **Rejected:** Poor engineering practice

### Alternative 3: Adapter Layer Over Generics
- **Pros:** Generics-first design, binary is an adapter
- **Cons:** Binary path becomes translation, breaks checkpoint compatibility, requires rewriting all binary internals
- **Rejected:** Too invasive; violates preservation requirement

### Alternative 4 (Chosen): Hybrid Preservation + Generic Extension
- **Pros:** Preserves binary, enables new reps, incremental, testable
- **Cons:** Two paths, coordination overhead
- **Accepted:** Best balance of risk/capability/timeline

---

## Implementation Notes

### Phase 0A (Now)
- Document binary engine behavior (this document's purpose)
- Map every GAucsd feature to JSGA equivalent
- Create golden fixtures for round-trip testing

### Phase 1 (Follow-up)
- Fix RNG injection (selectors still use global RandomUtils)
- Ensure both paths inject RandomGenerator consistently
- No algorithm changes, no behavior changes

### Phase 0B
- Write compatibility tests
- Prove checkpoint round-trip equivalence
- Prove generation behavior matches

### Phase 2
- Implement run-scoped RNG (per-run instance, not global)
- Update both paths uniformly
- No path-specific behavior

### Phase 3
- Extract `ObjectiveDirection` enum
- Create `CrossoverOperator<S>`, `MutationOperator<S>` interfaces
- Both paths respect these contracts
- Binary path uses adapters if needed (not required; can stay specialized)

### Phases 4+
- Add typed generic paths (permutation, vector, etc.)
- Binary path remains unchanged
- New paths use typed contracts
- Users choose based on representation

---

## How to Verify This Decision

### Short-term (Phase 0B gate)
- [ ] `PackedBinaryCompatibilityTest` passes with golden fixtures
- [ ] Checkpoint write → restore produces identical population
- [ ] Same seed, same results for first 10 generations
- [ ] No behavior changes to binary engine from Phase 1 follow-up

### Medium-term (Phase 2+ gate)
- [ ] Both paths use same `RandomGenerator` semantics
- [ ] Different RNG instances produce different (but deterministic) results
- [ ] Same seed gives same results across resume points

### Long-term (Phase 10+ gate)
- [ ] Binary problems solved correctly by binary path
- [ ] Permutation problems solved correctly by typed path
- [ ] No cross-contamination (binary logic not in permutation, vice versa)
- [ ] Documentation clearly recommends path for each problem type

---

## Related Decisions

- **ADR 0002 (future):** Run-scoped randomness and checkpoint evolution
- **ADR 0003 (future):** Generic typed operator contracts

---

## Questions & Clarifications

**Q: Won't this create a "two-tier" codebase?**  
A: Yes, intentionally. Both tiers serve distinct purposes: binary is reference + stability; typed is flexibility + new reps. Over time (Phase 11), they converge through shared semantics.

**Q: What if users want permutation problems on the binary path?**  
A: They can encode permutations as ordinal indices and bit-pack them (e.g., Gray code). But the typed path is cleaner; we recommend it.

**Q: Does this guarantee no bugs?**  
A: No. But it maximizes the chance of catching them: binary has golden fixtures, typed has strong types, both have tests.

**Q: When do we delete the binary path?**  
A: Never by default. If users no longer use it and maintenance becomes a burden, that's a Phase 12+ discussion (after Phase 11 completes and evidence shows equivalence). For now: preserve.

---

## Approval Chain

- **Proposed:** Copilot (Phase 0A, 2026-10-05)
- **Reviewed by:** ChatGPT + Rafael (external review, pending)
- **Approved by:** Rafael (when ready to proceed)

---

## Document History

| Version | Date | Author | Status | Notes |
|---------|------|--------|--------|-------|
| 1.0 | 2026-10-05 | Copilot | Draft | Created for Phase 0A review |

