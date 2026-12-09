# Phase 12 accelerated documentation scope and gates

[Home](../README.md) · [Deferred work](MISSING-JSGA-FEATURES-PROJECTS-MANAGER.md)

Authorization: Rafael requested immediate private Phase 12 documentation, comprehensive explanations, complete JavaDoc, abundant examples and an AI-readable inventory of deferred work. The original authoritative roadmap sequences future-project planning after Phase 12; the user has now explicitly requested that inventory early. This is a scheduling decision only, not permission to execute those projects. Preserve their separate roadmap and evidence. Phase 11 is closed privately, not reopened.

## Three steps

1. **Technical and scientific narrative**: six-topic structure, learner paths, concepts and definitions, architecture and history, inventory and reconciliation plan, supported/deferred matrix, traceable scientific evidence and first runnable examples. Step 1 deliverable is a private working edition for review. No source mutation.
2. **JavaDoc and examples**: inspect all production and test/helper files; cover applicable declarations at member level; generate public and developer documentation (including test edition if appropriate); add runnable examples, including explicit selection/replacement, permutation, constraints, DPE and schema, compatible checkpoint/restart, custom problem, and multiple seeds. Use canonical existing examples where possible. Keep declarations and executable logic unchanged. Compare lexical tokens/ASTs of original vs documented source (do not strip comments using a naive regex). Record exceptions with rationale, validate doclint and member anchors. Verify full test/coverage gates in Step 3.
3. **Consolidate, verify and freeze**: retrieve exact Git checkpoint Markdown and compare all paths; migrate without discarding historical knowledge; choose simplest searchable local site tooling (evaluate MkDocs Material vs lighter alternatives); verify search/navigation, relative links, generated anchor targets, responsiveness, accessibility, syntax highlighting, reference citations, examples against actual Maven JAR, Java semantic equivalence, full regression and existing coverage. Preserve benchmark scripts/data; make figures from existing results and state uncertainty. Produce private acceptance and separately authorized local Git checkpoint. Prepare marketing and public distribution plan without executing publication while rights are unresolved.

## Explicitly out of scope

All new runtime features, measured optimization acceptance, native acquisition qualification, additional research campaigns, ETW/ISR/DPC/CPU/file attribution, JVM tuning, source redistribution, GitHub push, Maven Central release, ERMS implementation. Document limits and retain resume paths; do not delay documentation for these items. Report actual release-blocking documentation defects. Public claims and licensing must be resolved before publication; private documentation does not clear legal gates.

## Acceptance checklist

- [x] Verified source authority and file-level inventory, initial docs and examples.
- [x] Deferred work manager and numbered restart plans drafted now.
- [x] Exact post-checkpoint Markdown recovered and checked; historical material preserved. Live path integration remains pending.
- [ ] Member-level Javadoc audit and meaningful coverage; both API editions; test documentation.
- [ ] Doclint and actual anchor/relative link validation; searchable site and usability review.
- [ ] All supported examples compile/run against Maven-produced JAR; no stale claims.
- [ ] Full regression, coverage floors, golden compatibility and supported restart; executable semantics unchanged.
- [ ] Reference/provenance audit, rights and notices explicitly dispositioned; QGISE source if supplied.
- [ ] Independent review and separate authorization for local documentation checkpoint.
- [ ] Public publication and subsequent ThinkPad verification only when applicable rights permit.

No fixed public release date is promised. Reduce scope creep by treating documentation completeness, accuracy and usable examples as the immediate acceptance criteria and placing future engineering into the manager file.
