# Missing JSGA features and projects manager

**Maintainer/AI handoff — deferred; no execution authorization**

[Home](../README.md) · [Phase 12 plan](PHASE12-PLAN.md) · [Evidence index](EVIDENCE-INDEX.md)

## Starting point for any future AI or engineer

The retained production implementation is the accepted Phase 10 baseline, frozen by documentation-only commit `c8a581e7a0016b2e0aa30a5afa028ece8e92225a`, annotated tag `phase-11-private-complete`. Parent `20fe84e7d86add813af17c6e6d8922b074b65df9`, tag object `4d2332388226970f74561cc3bc94b1ec32eb54ab`. Private acceptance dated December 9, 2026. No push. Phase 12 documents this baseline; when resuming **use the later accepted Phase 12 tag if it exists**, first verifying that only approved documentation changes were made. The optimized Phase 11 candidate is a separate research branch/artifact, not the supported release. Do not merge it automatically.

Retrieve the current repository, exact master roadmap, phase status, final acceptance receipt and cited archive manifests. Confirm clean Git state, source identity and rights, then choose **one** roadmap with explicit maintainer approval. Reproduce the relevant baseline gates before modifying code. If evidence is absent, ask for that named archive rather than inventing results. Record dependencies, changed paths, raw logs, new digest and stop conditions. Preserve negative results; never rewrite sealed historical evidence. Never disable Windows Application Control or weaken tests to advance. No automatic network, Git mutation, profiling, publication or execution authorization is implied by this handoff.

| Priority/order | Project roadmap | Resume when |
|---|---|---|
| P0 release dependency | [01 — rights and release](future/01-rights-and-release.md) | Before any public code/artifact distribution |
| P1 | [02 — compatibility and persistence](future/02-compatibility-and-persistence.md) | After explicit scope selection; requires baseline and provenance |
| P1 research | [03 — scientific comparative evaluation](future/03-scientific-evaluation.md) | After documentation; no dependence on UI or native ETW unless research question requires it |
| P2 | [04 — measured JVM and memory optimization](future/04-measured-optimization.md) | When a defensible baseline and measured bottleneck exist |
| P2 specialist | [05 — native Windows measurement](future/05-native-windows.md) | Only with approved safe acquisition plan and environment |
| P2 | [06 — representations, operators and problems](future/06-representations-and-problems.md) | One real consumer per vertical slice |
| P3 portfolio | [07 — REST service, UI and cloud](future/07-rest-ui-cloud.md) | Separate projects; library artifact and respective release/legal gates |
| P3 research | [08 — Python PSGA](future/08-psga.md) | Independently scoped Python work, not contingent on frontend |
| P3 adoption | [09 — marketing, academic and commercial roadmap](future/09-adoption.md) | Private planning during Phase 12; external actions after approval |

These are priorities, not mandatory serial dependencies. The user intends to start ERMS after initial stable JSGA release; do not make these optional research projects prerequisites for ERMS. Keep this master inventory versioned, update completed items with exact evidence and add newly deferred work without erasing history. Detailed original roadmap remains the authority for historical obligations; the new manager is a resumable index. No Phase 13 is invented: future work is project-based.

## Restart protocol

Start from the latest independently accepted private tag, not a working documentation ZIP. Read the chosen numbered roadmap and its named evidence. State the exact baseline, selected work item, non-goals, prerequisites, expected outputs, acceptance tests and rollback/stop conditions before changing anything. At each checkpoint record executed commands, raw output, changed paths, unresolved findings, artifact names/hashes and the next action. Maintain separate research and release branches; do not turn deferred work into a documentation requirement.

## Finding from the Phase 12 source review

The graph-coloring stopping-score threshold can accept a conflicting two-vertex assignment. This is an existing runtime limitation, not a documentation change: see `GraphColoringProblem.isSolved()` and [roadmap 06](future/06-representations-and-problems.md). Future work should specify feasibility independently, add the small graph counterexample as a regression and assess compatibility before changing the stopping contract. No runtime fix is included in Phase 12.
