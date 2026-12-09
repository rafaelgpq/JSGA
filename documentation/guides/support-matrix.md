# Supported capabilities and boundaries

[Home](../README.md) · [Future projects (maintainer)](../maintainer/MISSING-JSGA-FEATURES-PROJECTS-MANAGER.md)

| Capability | Frozen baseline status |
|---|---|
| Packed binary and typed optimization | Implemented; separate loops. |
| Packed MIN and typed MIN/MAX | Implemented; signed score interpretation matters. |
| Tournament, roulette, rank, SUS | Implemented in appropriate engine-specific APIs; definitions differ. |
| Binary, permutations, real-vector and integer-assignment families | Implemented; typed adapters coexist with list variants. |
| Problem-specific expression trees, subset masks | Implemented in bundled problems; general representation frameworks not established. |
| Generic generational and steady-state replacement | Implemented; explicit named API for custom policies. |
| Typed direct objective evaluation cap and observer | Implemented with complete-cycle admission, no automatic history. |
| Packed evaluation caching, gap, DPE, schema, reporting | Implemented within characterized configuration boundaries. |
| Packed standard restart | Supported subset only; excludes DPE/schema and unsupported history. |
| Deterministic crowding | Supported packed MaxOnes integration; no checkpoint in that mode. |
| Transient island strategy and persistent sequential islands | Both implemented; different semantics; persistent scoped checkpoint. |
| Generic typed checkpoint, broad engine unification | Deferred. |
| Parallel or distributed persistent islands | Not certified or part of supported current scope. |
| General categorical/variable-length/matrix/composite/graph genomes, runtime registry, multiobjective GA | Deferred proposals; not advertised. |
| Optimized Phase 11 candidate, thesis objectives and Windows test patch | Preserved separately; not adopted into frozen baseline. |
| Native ETW measurement | Partial historical research; native locks retained. |
| General speedup, universal optimum, complete original-C equivalence | Not established. |
| REST server, React UI, cloud deployment, Python PSGA | Separate future projects; not included. |
| Public publishing, Maven Central | Blocked until applicable rights/notices and release approval. |
