# JSGA — Phase 12 documentation — final verification candidate

**Current status:** Checkpoint L independently accepted; the Phase 12 private integration records this verified documentation edition. Public redistribution and native qualification remain locked. Historical statements below describe earlier checkpoints, not current outstanding editorial work. See [private acceptance](maintainer/PHASE12-PRIVATE-ACCEPTANCE.md) and [test JavaDoc](../api/test/index.html).

**By Rafael Padron**

[Visual atlas](../site/visual-atlas.html) · [Design edition guide](DESIGN-EDITION.md)

**Private review only · Checkpoint L verification candidate · Frozen implementation**

JSGA (Java Simple Genetic Algorithm) is a Java genetic algorithm framework with a GAucsd-derived packed-binary simulator and a separate typed, GAlib-inspired optimization API. Start with a simple problem, learn how an evolutionary run is measured, and progress to your own representation, operators and objective.

This working edition targets the retained Phase 10 implementation at private checkpoint `phase-11-private-complete`, commit `c8a581e7a0016b2e0aa30a5afa028ece8e92225a`. The optimized research candidate is **not** the supported library. This package is a private documentation draft with a separate documented source snapshot and runnable teaching examples. It is not a replacement for the live repository or a public release. Do not push it or publish the library until redistribution rights and approved notices have been resolved.

## Verification & Research Center

Explore the two complementary perspectives in the [Verification & Research Center](guides/09-verification-research-center.md): software engineering test catalog and scientific experiment register with individual outcomes.

## Choose a learning path

| Reader | Recommended order |
|---|---|
| New to genetic algorithms | [Getting started](guides/01-getting-started.md) → [Concepts and usage](guides/02-user-guide.md) → [Examples](guides/03-problems-and-examples.md) |
| Java developer | [Getting started](guides/01-getting-started.md) → [Examples](guides/03-problems-and-examples.md) → [Architecture](guides/04-architecture.md) → [API reference](guides/06-api-reference.md) |
| Researcher | [Concepts](guides/02-user-guide.md) → [Scientific evaluation](guides/05-scientific-evaluation.md) → [Architecture](guides/04-architecture.md) |
| Maintainer or AI coding agent | [Phase 12 scope and gates](maintainer/PHASE12-PLAN.md) → [Future projects manager](maintainer/MISSING-JSGA-FEATURES-PROJECTS-MANAGER.md) → [Evidence index](maintainer/EVIDENCE-INDEX.md) |

The [glossary](guides/glossary.md) defines terminology. The [supported/deferred matrix](guides/support-matrix.md) separates actual capabilities from research plans. Existing detailed technical guides are indexed in [reference](reference/INDEX.md). The [configuration inventory](guides/configuration.md) records the supplied sample values, not universal parser defaults.

## Reproduce these examples

The build requires a local copy of the frozen JSGA source and JDK 21. The official private build uses the pinned Maven Wrapper (`./mvnw clean verify` or `mvnw.cmd clean verify`), compiles for Java 17, and produces `target/jsga-1.0-SNAPSHOT.jar`. The examples in this package also work with a separate `javac`/`jar` build for documentation checks; that does not replace Maven acceptance. See [commands](guides/01-getting-started.md) and the [example runner](tools/run_examples.py).

## Review status

- Step 1: initial technical/scientific guides, complete file-level source and Markdown inventory, example results, and a separately maintained future-project inventory.
- Step 2: comment-only working source, both generated API editions, expanded executable examples and editorial review inventory. File-level editorial review completed in A–K and declaration reconciliation completed in L. Final revised test-scope JavaDoc and Maven acceptance are pending.
- Step 3: documentation reconciliation against the exact Git checkpoint, searchable site, link/member-anchor validation, final full regression and coverage, documentation-only checkpoint and publication preparation.

No algorithm changes, repository edits, or release actions are authorized by this package. The current documented Java core has been checked against the archived baseline manifest; the exact post-Phase-11 controlling Markdown must be reconciled from the live Git repository before installation.

## Step 2 resources

- [Advanced examples and restart](guides/07-advanced-examples.md)
- [Core API contracts and API navigation](guides/06-api-reference.md)
- [Step 2 evidence](evidence/step2/step2-verification.json)
- [Editorial handoff](maintainer/JAVADOC-REVIEW-AND-GATES.md)

## Step 3 resources

- [Algorithm workbook](guides/08-algorithm-workbook.md) — worked mathematical examples and source contracts.
- [Publication preparation](maintainer/PUBLICATION-PREPARATION.md) — private positioning and adoption materials.
- [Final integration status](maintainer/STEP3-STATUS.md) — remaining gates and verification instructions.
