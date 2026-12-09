# JSGA authoritative continuation specification

## Phase 12 private acceptance and integration — December 9, 2026

Checkpoint L accepted independently: all 236 Java files reviewed; 3,727 named declaration/component entries accounted for; 1,022 tests in 104 suites pass, 98.49% line and 90.92% branch coverage. Public, developer and test JavaDoc generated; zero actionable test warnings (118 implicit-constructor warnings). The accepted Phase 12 integration is documentation-only and retains executable Java behavior. The final local checkpoint is identified by annotated tag `phase-12-private-complete` once created and reviewed. See the [acceptance record](../documentation/maintainer/PHASE12-PRIVATE-ACCEPTANCE.md) for provenance and remaining publication gates. All earlier phase decisions below are historical where superseded. Deferred engineering and scientific projects remain separate; public distribution, final Windows verification after authorized publication, and native qualification are not approved.


## Phase 11 private closure decision — December 9, 2026

This current decision supersedes earlier Phase 11 entry/status statements below;
retain the historical record and all remaining Phase 12 and release gates.

- Accepted unchanged production baseline: `20fe84e7d86add813af17c6e6d8922b074b65df9`
  (`phase-10-private-complete`). No Java, test, configuration or build changes
  are promoted. The historical baseline evidence records 1,022 passing tests
  in 104 suites. The live historical target JAR is not a newly verified artifact.
- The separate optimized Phase 11 candidate passed fresh Windows Maven
  verification: 1,024 tests in 105 suites, no failures/errors/skips, 97.66%
  line and 90.04% branch coverage. Scientific histories were reproduced in
  the scoped experiments. These results are not baseline test counts or
  proof of a qualified performance improvement. Preserve the candidate,
  Step 1–3 evidence, Bridges A–C and negative results privately, outside Git.
- The Mac read-only audit matched the Phase 10 Git identity and all 245
  archived core paths (1 raw match, 244 LF-normalized matches, none missing
  or different). The 14 Finder metadata files were ignored and untracked;
  accept them without deleting them. Preserve the external evidence tree.
  Recheck the live repository before the documentation-only checkpoint.
  Audit ZIP SHA-256: `f0507cb3546c88d9418d28df82e99b6b80fdc11f69e60e54468603598213c6b6`.
- Native ETW, all-CPU accounting, exact disk/file attribution, ISR/DPC,
  monitoring overhead and unqualified performance changes remain deferred
  and locked. Preserve existing GAucsd-derived and GAlib-inspired supported
  scopes; no claim of a full GAlib port or universal scientific superiority.
- This is a private technical disposition only. Public redistribution remains
  blocked pending GAucsd rights, attribution and approved notices. Final
  Windows verification of the authorized Phase 12 publication remains open.
- After independent verification of the local documentation-only commit
  and annotated `phase-11-private-complete` tag, obtain explicit Phase 12
  approval. Phase 12 is comprehensive documentation (including scientific
  reproducibility), marketing and adoption planning; no runtime changes or
  public publication without the applicable approvals. Preserve the
  post-Phase-12 project-manager and numbered-roadmap requirements.


## Controlling continuation — December 1, 2026 (America/New_York)

Phase 8 is independently accepted and published at `phase-8-complete`
(`7bee1faf4af156515fbe0848547993b081ead475`). P9-A through P9-G are
independently accepted. The reviewer accepted Phase 9 closure on December 1,
2026 (America/New_York), with P9-CLOSE review archive SHA-256
`1c02aa941068c7f4ddcc82aa7fe8d0889bcdd36ad9ed3f44bc1147386460716d`.
Publication requires separate remote verification. See the
[current status](../PHASE-CONTINUATION-STATUS.md) and [packed mode usage](../README.md).
Phase 10 requires verified Phase 9 publication and separate authorization.

This continuation supersedes earlier execution, submission and sequencing
instructions below, including the October ledger, immediate Phase 0B task and
agent workflow. The [older seven-phase roadmap](JSGA-Development-Roadmap.md)
is historical and its numbering is separate. The coexistence charter,
earlier plans, accepted dispositions and historical records remain available
below. Preserve GAucsd and GAlib-inspired capabilities independently.
Comprehensive final documentation belongs exclusively to Phase 12.
Phases 10 and 11 still require accurate usage and release notes for their
authorized work.

### Phase 10 — Release readiness

- Audit supported APIs and configuration, clean checkout and build, CI,
  dependencies and plugins, packaging, release metadata, reproducibility and
  compatibility. Verify actual source licenses, attribution and redistribution
  rights, including any GAlib material. Establish a supported runtime matrix by
  running it. Java 21 is the official build/runtime. Release 17 bytecode alone
  does not certify a Java 17 runtime.
- Compile and run representative external consumers against the produced public
  JAR without a source-tree classpath. Document exact build, consumer and
  reproduction commands. Plan quality experiments with known or exact optima
  where available, fixed seeds, equal direct evaluation budgets and explicit
  objective direction and accounting. Evaluate correctness, stochastic quality
  and timing separately.
- Require green regression, existing coverage floors, golden compatibility
  and checkpoint/restart checks, reproducible consumer and release evidence,
  verified attribution and documented limitations. Obtain review and separate
  authorization before publishing a version or to any registry. Phase 10
  acceptance and the Git checkpoint precede Phase 11.

#### Phase 10 packet dispositions and release hold

Option B remains controlling. P10-E's selective audit was accepted. Exact DPE
restart (GAUCSD-19) and remaining nonessential GAucsd/GAlib enhancements are
deferred. P10-F was intentionally skipped without implementation. P10-G's
consolidated regression and compatibility preflight was accepted.

The maintainer accepted the P10-H preflight. P10-H execution passed the fresh
Maven Wrapper checksum controls and the first offline build, then stopped on
the generated root-level DPE log. P10-H-R1 stopped at synthetic control
temporary-directory setup. Preserve both original FAIL-STOP records and the
sealed verifiers. P10-H-R2 passed all 11 inventory controls, completed the
preserved lane A verification, ran the sole remaining offline lane B build,
and passed packaged consumers on Temurin 17 and 21. The accepted
P10-H-R2 review ZIP SHA-256 is
`6c5b5680095185752eea3cf48b934982b080401fc76347d40670bb6c03ab20ad`.

P10-I integrates the validated checksum pin in
`.mvn/wrapper/maven-wrapper.properties` and the fixed
`project.build.outputTimestamp` value `2026-12-02T01:04:17Z` in `pom.xml`.
Wrapper 3.3.4, Maven 3.9.6, Java compilation release 17, dependencies, plugins
and existing source and tests remain unchanged. The two isolated private
candidate JARs matched byte-for-byte on the pinned macOS/Temurin 21 toolchain
using the default offline build command. The live `target/` JAR predates this
integration and is not the validated candidate. Java 17 evidence is limited
to packaged consumers. The checksum secures fresh Wrapper downloads. Validate
existing cached distributions separately.

GAucsd redistribution rights, attribution and approved source/binary notices
remain open. Public redistribution and publication remain blocked. Keep the
GAucsd-derived packed engine and GAlib-inspired typed capabilities independently
usable and native Java, with sharing only where semantics agree. Technical
readiness, release rights, and publication decisions are separate gates.

#### P10-CLOSE verification provenance and disposition

The maintainer confirmed that the P10-I reviewer actually opened the uploaded
ZIP and inspected its checksum, 17 entries, CRC, complete 16-record manifest,
standalone report and manifest, integration diff, and preservation inventories.
That review accepted P10-I for its four-file integration scope. Earlier
conversation statements about independent archive or XML checks without actual
inspection do not establish independent verification. Packet acceptance is a
decision with a scope, and should be recorded separately from the checks
performed by Codex and any separately documented reviewer inspections.
Historical reports and original failure records remain preserved.

Codex executed the recorded private configuration builds and candidate
consumer gates in P10-H and its recoveries. P10-CLOSE rechecked stored XML,
JARs, logs and fixtures without new builds, tests or consumer execution.
The maintainer confirmed that the independent P10-CLOSE reviewer used Python
to verify the uploaded ZIP checksum, all 23 entries, CRC and all 22 manifest
records, and inspected the actual configuration diff, preservation inventories
and reconciliation reports. The maintainer accepted Phase 10 as privately
technically complete.

P10-CHECKPOINT is the authorized local-only handoff on `main`, with annotated
tag `phase-10-private-complete`. GAucsd redistribution rights, attribution,
approved notices, final Windows verification and public release approval remain
outstanding. The live target remains a historical artifact. Stop for independent
checkpoint review and explicit approval before Phase 11.

#### Standing evidence preservation exception

Only `/Users/rafaelpadron/IdeaProjects/JSGA-EVIDENCE/.DS_Store` has a standing
exception for content-only changes with mode 0644 during the remaining
completion phases, including P10-CLOSE and Phases 11 and 12. Record each
observed change separately, retain the original historical inventories, and
leave the file untouched. This exception applies to no other evidence or
repository path, Git index, reference, or live build artifact.

### Phase 11 — Measured optimization

Before entry, independently review P10-CHECKPOINT and obtain explicit
permission to begin measured optimization. Pin the accepted source
bytes, test identities, six counters, golden fixture, JAR/class digests, replay
fixtures, toolchain and workload. Agree on the measured target and regression
bounds before implementation. Record CPU and allocation profiles and a
repeatable bottleneck before proposing any change.

- Freeze the pre-optimization baseline and profile before changing code.
  Optimize measured hotspots only. Preserve deterministic trajectories,
  ownership, evaluation accounting and APIs unless separately authorized.
  Scope architecture or build adjustments to demonstrated needs.
- Control warmup, use multiple JVM forks, fix workloads and seeds, match
  evaluation budgets and retain environment metadata and raw results. Report
  distributions and uncertainty, distinguishing runtime, allocation and
  convergence. Preserve negative results and the historical typed-path
  slowdown. Reject regressions and unjustified complexity. An unchanged outcome
  is valid when evidence does not justify optimization.
- Require full regression, golden and checkpoint equivalence, public consumer
  checks, fair before/after evidence and documented tradeoffs. Phase 11
  acceptance and the Git checkpoint precede Phase 12.

Phase 11-II comparative scientific benchmarking and Phase 11-III advanced JVM
and memory optimization are post-completion work. Keep their research and
experiments outside the current completion path. A potential later test
hygiene improvement is to direct the golden Sphere test's generated DPE log
to a scoped temporary output path, with golden and locale coverage preserved
and no silent production logging change.

### Repository hygiene immediately before Phase 12

After Phase 11 and before Phase 12, inventory unnecessary `.DS_Store` files
inside JSGA only, excluding `.git` and the external `JSGA-EVIDENCE` tree.
Distinguish tracked, untracked and ignored files. Review tracked removals,
preserve history and existing artifacts, then remove only approved paths.
Verify that the root `.gitignore` covers nested locations with representative
`git check-ignore` checks and inspect tracked exceptions. Verify source and
binary distribution exclusions independently of ignore rules.

### Phase 12 — Comprehensive documentation

This mandatory final phase is exclusively documentation. Preserve algorithm
and runtime behavior. Report defects for separate authorization. Scope
documentation tooling or build configuration changes explicitly to the needs
of this phase.

1. Retain necessary root documents. Use the central root `README.md` as a
   concise entry point and navigation hub.
   Aim for approximately six meaningful topics or pages with flexible scope:
   Getting Started, User Guide, Supported Problems and Runnable Examples,
   Architecture and Developer Guide, Scientific Evaluation, and API Reference.
   Use progressive disclosure, consistent terminology, relative links,
   previous/next/home navigation and a table of contents where helpful. Keep
   full guides out of the README. Provide beginner, intermediate and
   advanced learning paths that lead into the appropriate guides.
2. Inventory all Markdown and consolidate overlaps. Merge or split where it
   improves use, retaining unique knowledge, links and examples. Keep historical
   phase evidence separately with provenance and a retrieval index. Preserve
   sealed evidence. Remove internal packet identifiers and obsolete agent
   workflow instructions from public prose. Retain scientific provenance and
   attribution and distinguish public and maintainer material. Archive
   valuable material with provenance before removing redundant copies.
3. Document applicable packages with `package-info.java`, and cover classes,
   interfaces, enums, records, constructors, methods, fields, constants, type
   parameters, internal/private declarations, and test and helper declarations.
   Explain intent, invariants, preconditions and postconditions, parameters,
   results, exceptions, units, objective direction, ownership and mutability,
   thread safety, randomness, accounting, defaults, compatibility and restart
   limits. Test documentation explains purpose and oracle. Audit declarations
   and justify exceptions such as trivial inherited documentation. Use
   `@param`, `@return`, `@throws`, `@see`, `{@link}` and `{@inheritDoc}`
   correctly, keeping implementation detail out of public contracts where
   appropriate.
4. Generate public and complete developer Javadoc editions from the same source.
   Include nonpublic and private production declarations and applicable test
   and helper material in the developer documentation, with a separate test
   reference if useful. Link README and guide topics directly to generated
   classes and members, with links back where helpful. Verify actual member
   anchors and relative paths. Use the generated API as the reference.
   Validate doclint, navigation, links, examples and both editions. Resolve
   actionable warnings.
5. Deliver a professional searchable site with consistent navigation, accessible
   contrast, usable mobile and desktop layouts, code blocks, diagrams where
   helpful and versioned API links. Evaluate existing tooling and choose the
   simplest maintainable approach. MkDocs Material and GitHub Pages are
   candidates. Document local build and publication and verify deployment
   when authorized. Keep secrets and incidental build output out of Git.
6. Explain GAucsd heritage, GAlib-inspired design and differences, verified
   primary references and attribution, mathematical notation, algorithms,
   representation/operator compatibility, objective direction, termination and
   evaluation budgets, RNG/restart boundaries, and limitations. Explain
   motivation, theory and algorithm steps with defined mathematical notation,
   worked calculations and accessible diagrams. Reference verified Java
   classes, methods, settings and tests. Label implemented and deferred
   capabilities, and separate illustrative examples from measured results.
   Use the established QGISE definition and sources. If they are absent,
   ask for clarification before defining the term or claiming results. Include
   reproducible benchmark configurations, seeds, environment, raw-data
   provenance, scripts, and plots of convergence versus evaluations,
   distributions, success rates where defined, and runtime and scaling where
   measured. Keep uncertainty, negative results and empirical limits explicit.
7. Prefer canonical executable example source and references over duplicated
   snippets. Include complete imports, prerequisites, commands, configuration,
   seeds, expected output, interpretation, limits, troubleshooting and
   scientific references. Compile and run the examples under the approved
   Phase 12 verification and validate claims against the implementation. Keep
   the docs accessible, traceable and reproducible. Apply DRY, KISS and
   YAGNI to the documentation structure and tooling.
8. Require a documentation inventory and migration map, validated internal links
   and generated class/member anchors, no stale public phase identifiers, both
   API editions, examples tested against the released artifact, an accurate
   supported/deferred matrix, license and reference audit, reproducible
   benchmark instructions, searchable site build and navigation review, and
   full regression and coverage gates following comment or tooling changes.
   Verify Java semantics are preserved. The site build is one part of the
   gate. Independent acceptance precedes the Git checkpoint.

### Post-Phase-12 project planning

After Phase 12 is fully complete and GitHub documentation is verified when
rights permit, create the exact unnumbered
`MISSING-JSGA-FEATURES-PROJECTS-MANAGER.md` and prioritized, self-contained
numbered Markdown roadmaps. Cover deferred GAucsd/GAlib capabilities and exact
DPE restart, additional problems, scientific research, Phase 11-II benchmarking,
Phase 11-III JVM and memory work, and academic dissemination. Also plan a
separate Spring Boot REST server consuming `jsga.jar`, a React UI, cloud
deployment and native Python PSGA as distinct projects where appropriate.

Explain ordering, priorities, real dependencies, risks, quality gates,
licensing, repository boundaries and resumption. Favor scientific merit,
engineering quality and resume/interview value. Avoid artificial dependencies:
Python PSGA does not require React, and an API service can be checked before
cloud deployment. These project-management documents belong to that future
checkpoint.

### Mandatory phase-end Git governance for Phases 9–12

After independent acceptance, separate Git authorization and applicable
rights clearance, verify intended changes, the destination remote and branch,
remote ancestry and tag availability. Fetch
and inspect divergence and outgoing commits. Explicitly stage approved files
only and commit with a descriptive message. Create the corresponding annotated
tag at the accepted commit: `phase-9-complete`, `phase-10-complete`,
`phase-11-complete` or `phase-12-complete`. Stop on divergence, tag collisions
or push rejection. Preserve existing work, history and tags. Use a non-force
atomic push of the branch and explicit tag where supported. Verify local HEAD,
remote branch and remote peeled annotated tag agree, using
`git ls-remote origin 'refs/tags/<tag>^{}'` for the peeled ref. Verify a clean
index and worktree and synchronized upstream. Record actual commands, output
and hashes. Keep evidence archives, target outputs, IDE metadata, credentials
and unrelated files outside the checkpoint. Advance the public phase
checkpoint only after remote verification. While rights block publication,
use independently reviewed private technical checkpoints and obtain explicit
approval before starting any subsequent phase. Neither a private checkpoint
nor P10-I authorizes Git mutation. Phase 8 remote verification was already
established by its terminal evidence.

### Final Windows verification after authorized Phase 12 publication

Windows verification is the final cross-platform gate, with no Phase 13.
Record it as pending while public Git or distribution rights are unresolved.
On the Lenovo ThinkPad preserve local work, verify origin and branch, fetch
and fast-forward-only pull the accepted Phase 12 commit. Verify a clean
checkout and equality with the remote branch and peeled Phase 12 tag. Use
installed Temurin 21 and IntelliJ IDEA with Java language and compiler release
17, using the Maven wrapper. Record `java -version`, `javac -version`,
`.\mvnw.cmd -v` and `.\mvnw.cmd clean verify`. Verify accepted test identities,
coverage floors, the golden fixture, supported checkpoint/restart,
representative public JAR examples, README, site, Javadoc and links. Report
actual results and platform differences including path, encoding, newline and
shell assumptions. Archive bytes may vary by platform. Report defects for
separate authorization. Back up external evidence separately from Git. Final
acceptance requires review of the Windows results. If blocked, request a
bounded recovery.

## Historical independent review — uploaded `JSGA.zip`, October 7, 2026 (America/New_York)

**Verdict: changes required; remain in Phase 0B closure. Do not start Phase 2 yet.**

This document is the complete current handoff to Copilot Auto. It contains the latest evidence, the non-negotiable GAucsd–GAlib coexistence charter, the immediate corrective work, every remaining phase, affected files, tests, gates, and the mandatory review stop after each phase. It supersedes all earlier execution instructions where they conflict.

### What the uploaded snapshot actually contains

- Git `HEAD` is `246034a` (`Phase 0B: Capture golden run fixture for Sphere problem (seed 42)`).
- Earlier committed checkpoints are `deba3ce` (selection RNG fixes), `7fb6108` (Phase 0A documents), and `3d3d983` (selection-call compilation repair).
- The only worktree change visible in the archive is the untracked prior review document `docs/JSGA-7-Review-and-Updated-All-Phases.md`.
- There is no committed Phase 2 implementation, immutable permutation subsystem, PMX class, shared typed operator contract, or objective-direction contract yet.
- Compared with the preceding JSGA(7) review archive, the four weak Phase-0C test files are absent and `SelectionWeights` is package-private again. Retaining internal visibility is appropriate absent a real public consumer. Do not recreate those weak tests verbatim; replace them with evidence-bearing tests described below.
- The Phase 1 production corrections remain: Rank and SUS consume the supplied `RandomGenerator`, and both GapHandler overloads reject a null generator.

### Verification evidence and its limitations

The archive contains `target/`, Git metadata, IDE data, `.DS_Store`, and a complete `__MACOSX` mirror; it is not a clean review or release archive. The bundled `target` XML reports 48 suites, 318 tests, zero failures/errors/skips, 3272/3343 covered lines (97.88%), and 2114/2358 covered branches (89.65%). **Those artifacts do not correspond to the current source tree:** they include suites for four compatibility test sources that are absent. They are stale and cannot certify this snapshot.

The current source contains 95 main Java files, 46 test Java/helper files, 44 files containing JUnit test annotations, and 238 visible test/parameterized-test method annotations. Annotation counts are not an execution count, but they confirm that the bundled 318-result state came from a different source snapshot.

Independent command attempted:

```bash
bash mvnw clean verify
```

It stopped before compilation because Maven Central DNS could not resolve the JaCoCo plugin. This is an environmental verification block, not evidence of a code failure or success. Copilot must produce a fresh `./mvnw clean verify` result from the exact source commit it packages, plus readable Surefire and JaCoCo summaries generated by that run.

### Historical October phase ledger

| Work | Source status | Review status | Required next action |
| --- | --- | --- | --- |
| Phase 0A preservation documentation | Present | Partially acceptable; factual errors remain | Correct DPE, selection lineage, best-direction and initialization claims |
| Phase 1 baseline/RNG corrections | Production fixes present | Fixes accepted in principle; tests insufficiently prove injection | Replace probabilistic/weak assertions with scripted draw-count tests |
| Phase 0B executable compatibility | Faulty golden test/fixture present | **Not accepted** | Complete the bounded closure below |
| Phase 2 run-scoped randomness | Not implemented | Not started | Wait for Phase 0B approval |
| Phases 3–11 | Not implemented under this plan | Not started | Follow their prerequisites and review gates |

### Historical immediate task: Phase 0B closure only

1. Correct `docs/GAUCSD_COMPATIBILITY.md` and phase reports. DPE means **Dynamic Parameter Encoding**, not Deme-Parallel Evaluation. Separate original GAucsd capabilities from JSGA extensions and GAlib-inspired candidates. Replace unsupported “equivalent” claims with `characterized`, `intentional difference`, or `unverified` and cite source/test evidence.
2. Replace `GoldenRunSphereTest` rather than repairing its private pseudo-engine. The current test never reads its fixture, implements an evolution loop different from `MainSimulator`, uses ceil/max-one replacement while production GapHandler truncates, compares the final population with itself as “initial versus final,” and never updates its `best` variable. Its fixture therefore contains `Best: Infinity`. Exercise the real production lifecycle through `MainSimulator` or the smallest existing production boundary; do not duplicate GA behavior inside the test.
3. Create an immutable, UTF-8, locale-stable fixture generated from a reviewed production run. A normal test must read and compare it automatically. Capture sufficient state to detect lifecycle drift: configuration/version, generation, ordered genomes, raw and derived fitness as applicable, evaluation flags/count, best state, replacement count, RNG snapshot/draw state, and stopping reason. Document full-precision versus tolerance rules.
4. Strengthen Rank/SUS/Gap randomness tests with a small test-only scripted/counting `RandomGenerator`. Assert exact selected genomes and exact draw counts. Hold the supplied script fixed while changing global `RandomUtils` state and prove output is unchanged. Never assert merely that two arbitrary seeds “usually” differ.
5. Map existing evidence before adding tests. Cover packed-bit orientation/partial bytes, binary/Gray encoding where supported, initialization, SUS/weights, gap, bit mutation, two-point crossover, elitism, evaluation cache/counts, measurement/window/sigma, convergence, Dynamic Parameter Encoding, schema analysis, best-set, lifecycle ordering, report state, and checkpoint/resume. Reuse exact existing test methods where sufficient; add hand-calculated or scripted tests only for genuine gaps.
6. Preserve `MainSimulatorProblemTest.checkpointRestartReplaysTheSameNextGenerationAsAnUninterruptedRun` and state its actual scope. Add broader uninterrupted-versus-resumed state comparison only where the implementation claims support. Preserve and document intentional restrictions on restart with state that is not serialized.
7. Demonstrate test effectiveness safely: locally alter one fixture value and one selector RNG source, show the relevant focused tests fail, then restore both deliberate changes. Record commands and results; never package the deliberate defects.
8. Run `./mvnw clean verify`, `git diff --check`, and `git status --short`. Report exact commit/worktree identity, test counts, skipped tests, JaCoCo counters, and any blocked check. Do not reuse old `target` evidence.
9. Create `docs/phase-reports/phase-0B-closure-completion.md`. Amend the old Phase-0B report to say it was incomplete; do not invent an optional Phase 0C to move mandatory acceptance work out of the gate.
10. Package `JSGA-Phase-0B-Closure-Review.zip` from explicit source paths. Include sources, tests, resources, Maven Wrapper/configuration, licenses/attribution, documentation, fixture manifest, completion report, and small readable verification summaries. Exclude `.git/`, `.idea/`, `target/`, `__MACOSX/`, `.DS_Store`, `jacoco.exec`, credentials, and private configuration.
11. Stop. Rafael uploads the package here for ChatGPT review and decides whether Phase 2 is approved. Do not begin Phase 2, permutation work, server controllers, or PSGA work automatically.

### Acceptance gate for Phase 0B closure

- The production lifecycle—not a test reimplementation—creates the asserted state.
- The committed fixture is consumed automatically and a deliberate fixture corruption fails the test.
- Selector/gap tests prove injected RNG ownership and exact draw behavior.
- GAucsd mapping uses accurate terminology and traceable evidence.
- Checkpoint claims match tested serialized state and documented restrictions.
- The exact packaged source passes the Maven/coverage gate, or the phase is explicitly `Blocked` rather than `Complete`.
- No GAucsd binary behavior/default is silently removed or replaced.
- Review archive is clean and the phase report matches its contents.

## Non-negotiable GAucsd–GAlib coexistence charter

JSGA does **not** choose GAucsd over GAlib or GAlib over GAucsd. It must make both capability families first-class and suitable for the engineering problems to which they apply.

> **JSGA shall preserve, verify and support its GAucsd-derived packed-binary genetic-algorithm engine while adding compatible, strongly typed, GAlib-inspired representations, operators and evolution policies. Both capability families shall remain independently available and usable for their appropriate engineering problems. Representation-independent semantics—including randomness ownership, objective direction, evaluation accounting, termination, statistics and reporting—shall be consolidated gradually behind verified contracts, without destroying specialized behavior, changing established defaults silently or forcing incompatible representations through artificial abstractions. Every new capability must have a justified use case, explicit invariants, deterministic tests, compatibility evidence and accurate documentation.**

### Meaning of the charter

| Capability family | Must remain available for | Must preserve or add |
| --- | --- | --- |
| GAucsd-derived packed binary | Encoded variables, bit-string problems and legacy GA experiments | Packed bits, encoding/decoding, DPE, schema, generation gap, binary operators, measurement, checkpoint and established lifecycle behavior |
| GAlib-inspired typed capabilities | Permutation, real/integer vector and later justified domains | Type-safe domains, compatible initialization/operators, evolution/replacement policies and accurate algorithm definitions |
| Shared JSGA semantics | Both families where meanings genuinely coincide | Run-owned RNG, objective direction, evaluation accounting, termination vocabulary, statistics/reporting and versioned persistence |

“Independently available” does not mean maintaining two contradictory frameworks. It means users can choose the GAucsd-compatible binary path or a typed GAlib-inspired path without either being removed or forced through an unsuitable universal chromosome. Shared contracts are extracted only after characterization proves that the semantics match.

Rules:

- Do not replace or delete the GAucsd binary engine.
- Do not copy every GAlib class. Add a capability when a real consumer/problem and invariant justify it.
- Do not treat “GAlib-inspired” as proof of compatibility or correctness. Define the precise algorithm variant, lineage, license/attribution, inputs, outputs, complexity and tests.
- Selection, evaluation accounting and reporting may be representation-independent; initialization, validation, crossover, mutation, distance and codecs usually are representation-dependent.
- PMX/OX must accept permutations and preserve permutation invariants. Bit-flip must accept binary genomes. Invalid pairings fail before execution with an actionable message.
- Do not use `Object`, unchecked casts, representation switches in the engine, or a universal mutable chromosome to simulate type safety.
- Keep new behavior opt-in until compatibility, determinism, checkpoint and migration evidence exists.
- Preserve original source notices where required and perform deliberate license review before adapting GAlib code. Prefer independently written Java implementations from documented algorithms when practical.
- Advertised algorithm names are contracts. Rename misleading current crowding/island strategies or implement accurately under new names without silently changing existing semantics.

The intended user outcome is a framework for constructing a **tailored genetic algorithm**: representation, initialization, selection, crossover, mutation, elitism/replacement, evaluation and termination are selected because they fit the engineering problem, and JSGA prevents invalid combinations.

### Future ecosystem boundaries

These are valuable follow-on projects, not permission to expand the current core phase:

- **`jsga-server`** should be a separate Spring Boot project that depends on the released normal `jsga.jar`. Its eventual primary workflow is asynchronous: `POST /api/v1/runs` → `202 Accepted` with Run ID → `GET /runs/{id}` → `GET /runs/{id}/result`. Keep HTTP, persistence, security and DTOs out of `jsga-core`.
- **PSGA** should begin only after JSGA is stable. It should be an idiomatic Python sibling based on a language-neutral behavioral specification and shared deterministic fixtures, not a line-by-line Java translation.
- Neither follow-on project is part of Phase 0B–11 unless Rafael separately approves it after the JSGA core release gate.

## Historical JSGA(7) review findings retained for traceability

## Review update: JSGA(7) — October 5, 2026, America/New_York

**Verdict: Changes required. Phase 0B is not accepted as complete.** This document is the updated complete handoff, including the review, bounded correction plan, and every subsequent phase. It supersedes older execution summaries. No Java code was changed during this review.

### Scope and evidence limits

Reviewed the archive inventory, all source/test additions and modifications relative to JSGA(5), compatibility documents, ADR, phase reports, bundled test/coverage XML, and relevant unchanged production and checkpoint paths. JSGA(6) was not separately compared. The project contains 95 main Java files and 50 test Java files; unchanged files were inventoried and searched, not exhaustively proven correct. This is a focused change and phase-gate review, not a guarantee that every existing algorithm is correct.

Independent command: `bash mvnw clean verify`. It failed before compilation because Maven Central could not resolve/download `org.jacoco:jacoco-maven-plugin:0.8.13`. A Java 17 runtime exists here, but a standalone javac compiler is absent. No successful fresh compilation or test run is claimed.

The ZIP includes 48 Surefire XML suites totaling **318 tests, 0 failures, 0 errors, 0 skipped**. Bundled JaCoCo root counters show **3272/3343 lines (97.88%)** and **2114/2358 branches (89.65%)**. These are supplied artifacts, not independently reproduced results or proof they correspond exactly to all current source files. Reports listing 264 or 273 tests are historical/stale relative to the bundled aggregate and must identify their snapshot.

### Findings and required corrections

| Priority | Finding | Evidence and required action |
| --- | --- | --- |
| Blocker | Golden fixture is never asserted | `gaucsdcompat/GoldenRunSphereTest.java` writes/logs output but never reads the resource or compares against it. Add a normal test that reads an immutable UTF-8 fixture and asserts the production run's canonical state exactly. Deliberately corrupt a fixture field locally and demonstrate failure, then restore it. |
| Blocker | Golden test implements a different algorithm | Its private evolution loop sorts parents and mutates their clones instead of invoking the actual simulator pipeline. It uses ceil/max-one replacement: pop=4, gap=.4 produces two offspring, while the header says one and production GapHandler truncates to one. Replace the test-only GA with actual `MainSimulator` execution or a minimal existing production boundary. Do not alter production semantics to match the faulty fixture. |
| High | Improvement assertion is tautological | Both initial/final best helpers inspect the final population and are called after evolution. Capture the initial value before evolution if retaining this secondary assertion. Exact production fixtures are the primary gate. |
| High | Invalid golden statistics | `logGenerationState` initializes best to infinity and never updates it; every fixture generation says `Best: Infinity`. Regenerate only after reviewing a correct production capture. Use deterministic locale/UTF-8, explicit rounding/tolerance rules, and include finite-state assertions. Keep full-precision numeric state or an explicit justified tolerance rather than claiming six decimal digits are double precision. |
| High | Phase 0B prematurely marked complete | The completion report promises automatic byte-for-byte verification absent in code. Core subsystem compatibility mapping/evidence is unfinished. Reclassify as partially completed and close its original acceptance gate. Do not rebrand required work as optional Phase 0C or bypass it. Existing genuine tests may be mapped and reused rather than duplicated. |
| High | RNG regression tests do not prove consumption | Rank/SUS consumption tests check nonempty cloned output; these assertions can pass when injection is ignored. Replace with scripted/counting RNGs, exact selected genomes and draw counts. For Rank expect one nextDouble per destination; for nonempty SUS one initial nextDouble. Hold supplied script constant while varying global seed and require identical output. Avoid requiring unequal outcomes for unequal seeds. |
| High | Compatibility documentation contains factual errors | DPE is Dynamic Parameter Encoding, as production DPEngine states, not Deme-Parallel Evaluation. Tournament samples candidates without replacement and minimizes; its documented win-probability formula is incorrect. BestSetManager uses minimization, so 'highest fitness' is misleading. Classify tournament/rank/roulette extensions separately from original GAucsd SUS; do not mark equivalence without a source/formula/fixture reference. Ordinary nextBytes initialization is not demonstrated to be GAucsd super-uniform initialization. |
| Medium | Public API widened only for tests | SelectionWeights and its method were made public. Place its tests in `com.rafaelgpq.jsga.selection` and retain package-private visibility unless a real external consumer and an approved API decision justify exposure. Testing convenience is insufficient. If newly public API has already been released, assess migration before reducing visibility. |
| Medium | New compatibility tests provide weak evidence | PackedBinary tests often exercise Java byte/XOR/clone operations rather than production bit access, mutation or decoding. Use actual flipBit, clone, packing/decoding boundaries, partial bytes and dirty-state behavior. Gap tests should assert exact survivor identities/counts and clone independence using scripted draws. Tournament size-one/full-size tests can assert exact results; a variation assertion does not establish its size formula. |
| Medium | Reports do not track delivered source accurately | Phase-0C report says three tests are deferred, but their source exists in this ZIP; Phase-1 Rank code example differs from actual pointer algorithm; test counts conflict. Update reports with current commit/worktree evidence and exact files. Do not infer lack of permission from missing approvals in ZIP; Rafael says he authorized continuation. Future advancement must honor phase-review checkpoints. |
| Medium | Review archive is not clean | The archive contains Git metadata, target output, IDE files and macOS metadata. Counts overlap because macOS metadata mirrors other paths. Produce a clean source archive with separately selected readable verification summaries; do not delete working repository metadata. |

### Positive findings

- Rank and SUS now use their supplied random generator and no longer import RandomUtils.
- Both GapHandler overloads validate the random generator.
- Most production Java files and the POM are unchanged from JSGA(5); changes are bounded, not a replacement of the legacy engine.
- GAucsd mapping, preservation ADR, phase reports, and compatibility tests were added.
- Existing `MainSimulatorProblemTest.checkpointRestartReplaysTheSameNextGenerationAsAnUninterruptedRun` supplies a real production replay test. Preserve it and map its exact scope. It checks a next-generation output block; it does not prove all statistics, best-set history, stopping history, DPE/schema restart state, or every operator mode. Existing configuration rejects some unsupported restart combinations; document and test those limits rather than advertise them as supported.
- No permutation subsystem or broad GAlib feature implementation has yet been added. That is appropriate while the baseline remains unaccepted.

### Historical immediate phase: 0B closure, in reviewable increments

1. **Correct records:** amend compatibility mapping and phase reports, label hypothesis versus demonstrated equivalence, and fold invented Phase 0C work into Phase 0B closure. Update the authoritative roadmap link. Do not discard useful tests.
2. **Strengthen RNG tests:** add small test-only scripted/counting helpers in the relevant package; verify Rank, SUS and Gap exact draws/results/parent independence. Cover null RNG with population size one in both gap overloads. Avoid production API expansion.
3. **Replace false golden run:** execute actual simulator with explicit properties, seed and temporary files. Capture canonical generation state: genomes, raw/derived fitness as relevant, evaluation flags/counts, replacement count, best-set/state, and RNG state. Use existing simulator output/checkpoint boundaries where sufficient; propose a minimal observation boundary only if needed. No duplicate GA implementation in tests.
4. **Map subsystem evidence:** encoding/Gray modes, initialization, SUS/weights, generation gap, bit mutation, two-point crossover, elitism, evaluation caching/counts, measurement/window/sigma, convergence, DPE, schema, best-set, lifecycle ordering and checkpoints. Cite exact existing test methods or add small hand-calculated/scripted fixtures. Classify intentional C-to-Java differences. Tests generated from current JSGA establish characterization, not original-C equivalence by themselves.
5. **Expand replay evidence where supported:** compare actual state after uninterrupted and resumed runs. Cover Gaussian cache and draw position for applicable operators; preserve existing unsupported restart restrictions unless a separately reviewed fix is necessary. Record statistics/history limitations instead of making blanket equivalence claims.
6. **Verification and clean package:** run `./mvnw clean verify`, preserve 95% line/85% branch gates, record exact counters, run `git diff --check`, include source/checksum/commit identity and readable results. Deliberately regress one selector RNG use and one fixture field locally to demonstrate relevant test failure; revert those deliberate changes before packaging. This is targeted test effectiveness checking, not a new mandatory mutation-testing dependency.
7. **Stop and submit:** upload `JSGA-Phase-0B-Closure-Review.zip` and completion report here. ChatGPT reviews, Rafael decides whether to approve Phase 2. Do not start Phase 2 automatically.

### Proposed affected files for this closure

Production: prefer no algorithm changes. Reconsider SelectionWeights visibility; fix production defects only if a new exact test demonstrates one and report the behavior impact. Preserve Rank/SUS and Gap fixes.

Tests: `GoldenRunSphereTest`, both `*RngConsumptionTest`, `GapHandlerTest`, the four other `gaucsdcompat` test classes, existing `MainSimulatorProblemTest`, checkpoint tests, and selected existing operator/DPE/schema/measurement tests only where missing evidence requires additions. Add `LegacyGenerationPipelineTest` and a readable fixture manifest if they supply missing lifecycle evidence. Keep tests next to package-private subjects; do not add a production class simply to make tests compile.

Documents: `GAUCSD_COMPATIBILITY.md`, ADR where factual corrections are needed, Phase-0B and 0C reports, Phase-1 report accuracy, roadmap/status, fixture manifest. New completion report: `docs/phase-reports/phase-0B-closure-completion.md`.

### Next phases after closure acceptance

Use this dependency order: **0A documentation corrections → Phase 1 fix verification → 0B closure → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9 → 10 → 11**. Historical labels are retained to match existing reports. Below, 'committed' means planned scope, not already implemented or accepted. Conditional phases require a consumer/defect and may be deferred with documented approval.

Phase 2: instance-owned StatefulRandom, RNG inventory/migration, interleaved-run isolation and snapshot/replay; RunRandom facade only with a responsibility. Phase 3: minimal typed operators/objective direction. Phase 4: immutable permutations, OX/PMX/swap, explicit local search, TSP. Phase 5: VRP/N-Queens reuse and evidence-gated extra operators. Phases 6–9: justified shared semantics, evolution policies, other representations and accurate diversity/islands. Phase 10: fair benchmarks/release. Phase 11: measured optimization/refactoring. Detailed activities, class shapes, tests, dependencies and gates follow in the complete specification.

## Historical instructions to Copilot Auto

This document is the authoritative implementation specification for the JSGA repository. Read the entire document before editing any file. Inspect the actual repository and reconcile this specification with the current code; existing source is authoritative for filenames and behavior, while this document is authoritative for goals, constraints, ordering, and acceptance criteria.

**Do not implement all phases in one run.** Execute exactly one approved phase at a time. At the end of each phase, run its complete gate, produce the required phase report, and stop for human review. Do not begin the next phase automatically.

If the repository differs materially from the reviewed October 7, 2026 `JSGA.zip` snapshot at commit `246034a`, report the differences before making assumptions. Never discard user changes, rewrite Git history, use destructive Git commands, or edit generated build output.

## Historical phase review instructions

Rafael wants to return to this conversation with a fresh JSGA ZIP after every phase. This is a required implementation checkpoint, including baseline follow-ups, conditional phases, and final optimization. Copilot must not automatically continue to the next phase.

### Copilot's end-of-phase steps

1. Complete only the currently approved phase and run its required verification gates.
2. Write `docs/phase-reports/phase-<id>-completion.md` using the report template below. Include exact commands/results, changed production and test files, coverage, behavior changes, compatibility evidence, outstanding issues, and any blocked checks. Clearly distinguish reported results from verified results.
3. Identify the baseline and resulting commit hashes when available. Provide a diff summary and, where useful, a text patch. Do not invent a hash or require a commit if unrelated user changes make one inappropriate.
4. Prepare a clean source ZIP containing the complete current project, source/tests/resources, Maven Wrapper and configuration, documentation, phase report, compatibility fixtures, and relevant readable test/coverage summaries. Include attribution/license files. Exclude Git metadata, IDE/build output, operating-system archive metadata, credentials, private configuration, and unrelated personal files. Preserve the contents of the working repository; exclusions apply to the review archive.
5. In the report, state exactly which phase was completed, which baseline was used, and the suggested next phase. If verification was blocked, report the phase as blocked or partially completed rather than complete.
6. Stop. Tell Rafael to upload the ZIP and report in this conversation for ChatGPT review. Do not implement the next phase while awaiting review.

Suggested archive names: `JSGA-Phase-0A-Review.zip`, `JSGA-Phase-0B-Review.zip`, `JSGA-Phase-2-Review.zip`. For follow-up fixes, use a revision suffix such as `JSGA-Phase-2-Review-r2.zip`.

### Rafael's upload message

Use this message with each archive:

> Please review the attached JSGA ZIP for Phase <id/name> against this implementation specification and the previous accepted baseline. Check the implementation, affected files and tests, GAucsd preservation, randomness and checkpoint behavior where applicable, and all phase acceptance criteria. Identify blockers and required fixes. Tell me whether the phase is ready for my approval before Copilot begins the next phase.

Upload the current handoff specification too if the conversation or its files are unavailable. Upload the last accepted source ZIP when needed for comparison. Do not rely on the reviewer retaining earlier attachments indefinitely.

### Expected ChatGPT review

The review should establish what changed, inspect implementation and test quality, attempt the appropriate build/tests where the environment permits, check phase scope and compatibility, and report findings by severity with concrete files and suggested corrections. A passing test count alone does not establish acceptance.

The conclusion should be one of:

- **Ready for Rafael's approval:** required evidence supports the phase gate; no unresolved blocker.
- **Changes required:** concrete defects or missing acceptance evidence must be corrected in the same phase and a revised ZIP submitted.
- **Verification blocked:** an environmental or evidence limitation prevents a reliable acceptance decision; state what must be supplied or rerun.

ChatGPT must distinguish source inspection, independently executed checks, and Copilot-provided evidence. It must not promise bug-free software or claim checks passed when dependencies or tools prevented execution.

### Rule for starting the next phase

Review feedback does not itself authorize unrelated changes or the next phase. Rafael decides when to approve advancement. Copilot may start the next phase only after Rafael explicitly communicates that approval and any conditions. If review requires fixes, remain in the current phase, implement the bounded corrections, repeat verification, and submit a revised ZIP. Even when a phase is deferred, document the reason and obtain Rafael's acceptance of that deferral.

## 1. User objectives

The user wants JSGA to become a high-quality, reproducible Java genetic-algorithm framework while preserving and strengthening its GAucsd foundation. Selected capabilities inspired by GAlib may be added only when they make architectural and practical sense.

Primary objectives:

1. Preserve the GAucsd-derived binary genetic-algorithm behavior; do not destroy or silently replace it.
2. Restore a clean compiling/tested baseline.
3. Remove global mutable randomness from modern execution while preserving deterministic replay and checkpoint state.
4. Prevent the legacy binary path and generic optimization path from developing contradictory semantics.
5. Support strongly validated permutation chromosomes for TSP, VRP, and N-Queens, including PMX.
6. Make objective direction, evaluation, selection, scaling, elitism, replacement, statistics, and stopping understandable and consistent.
7. Add steady-state, incremental, persistent islands, deterministic crowding, or additional representations/operators only after explicit need and evidence.
8. Maintain strict tests, documentation, checkpoint compatibility, attribution, and release hygiene.
9. After all approved functional phases are complete, perform a separate evidence-based optimization and refactoring phase.
10. Prepare a clean, credible public GitHub release—not merely a large catalog of classes.

Success is judged by correctness, reproducibility, compatibility, cohesion, and evidence—not by the number of algorithms implemented.

## 2. Known repository facts from the reviewed snapshot

The inspected project uses Java 17, Maven Wrapper, JUnit 5, Mockito, AssertJ, Make-It-Easy test builders, and JaCoCo with 95% line and 85% branch bundle thresholds. It does not use Lombok.

The snapshot contains:

- A GAucsd-derived packed-binary engine centered on `MainSimulator`
- A separate generic `optimization.GeneticAlgorithm` using `OptimizationProblem<S>`
- DPE, schema analysis, convergence, checkpoints, statistics, reports, selection, generation gap, elitism, binary crossover/mutation, and initialization
- Generic problems including TSP, VRP, N-Queens, continuous optimization, neural-network weights, symbolic regression, graph coloring, scheduling, knapsack, set cover, MaxSAT, MaxCut, and OneMax
- Existing permutation helpers in `OptimizationUtils`: random permutation, ordered crossover, and swap mutation
- `TspProblem`, `VehicleRoutingProblem`, and `NQueensProblem` using permutation-like `List<Integer>` solutions
- Historical RNG call-site compilation blockers; JSGA(7) includes the Rank/SUS injected-RNG corrections. Full run-scoped migration remains future work
- Remaining production dependencies on global `RandomUtils`
- A `CrowdingStrategy` based on population-consensus similarity and random replacement, not classic parent-based deterministic crowding
- An `IslandModelStrategy` that partitions/rejoins a population rather than clearly maintaining persistent independently evolving demes

Verify these observations in the actual repository before acting.

## 3. Non-negotiable engineering rules

### 3.1 Preserve GAucsd behavior

- Do not delete the legacy packed-binary execution path.
- Do not remove DPE, schema analysis, checkpoint/restart, generation gap, elitism, convergence, reporting, or best-set behavior.
- Do not change existing defaults silently.
- Do not replace the legacy engine with the generic engine in one large rewrite.
- Extract shared concepts only behind characterization/compatibility tests.
- Keep new representations and policies opt-in until verified.

### 3.2 Keep scope evidence-driven

Before adding a class or algorithm, identify its concrete consumer/defect, why existing code is insufficient, the smallest abstraction, invariant owner, tests, persistence/config/reporting impact, compatibility impact, and benchmark evidence for any performance claim. If these cannot be answered, defer it.

### 3.3 Design standards

- Prefer composition over inheritance.
- Prefer immutable solutions/configuration and defensive copies at boundaries.
- Use constructor injection; avoid global service locators.
- Do not use Lombok.
- Use `java.util.random.RandomGenerator` in new randomized contracts.
- Keep raw objective values separate from derived selection weights/ranks.
- Keep parent selection separate from survivor replacement.
- Treat elitism as survivor preservation, not crossover.
- Fail fast on invalid configuration/representation pairings.
- Do not silently repair invalid offspring unless an explicit policy is configured and documented.
- Avoid representation `instanceof`/switch logic in the engine.
- Avoid factories that merely wrap constructors without a configuration need.
- Do not add a plugin registry, `ServiceLoader`, graph framework, composite-genome DSL, generalized ND arrays, or multiobjective engine without an approved real use case.

### 3.4 Repository safety

- Inspect `git status` before editing and preserve unrelated user changes.
- Never use destructive Git commands or rewrite history.
- Do not edit generated output.
- Do not commit `.idea/`, `.DS_Store`, `__MACOSX/`, nested `.git/`, `target/`, `jacoco.exec`, temporary checkpoints, credentials, or generated binaries.
- Use the Maven Wrapper.

### 3.5 License and attribution

- Preserve GAucsd notices where derived code requires them.
- Preserve GAlib attribution when translating/adapting its implementation.
- Do not copy GAlib GNU-derived example portions without deliberate license review.
- Prefer independently written Java implementations from documented algorithms where practical, while accurately acknowledging lineage.

## 4. Required phase workflow

At each phase start:

```bash
git status --short
./mvnw clean verify
```

If failure is expected in Phase 1, record the exact failure first. During work use focused tests; at completion run:

```bash
./mvnw clean verify
git diff --check
git status --short
```

Every phase report must include outcome, baseline result, changed files, preserved behavior, intentional behavior changes, GAucsd compatibility impact, exact test results/coverage, deferred work, risks/decisions, and the suggested next phase. Do not start that next phase.

## 5. Target conceptual architecture

The framework retains the GAucsd-compatible packed-binary path and adds typed permutation and justified vector/problem paths. These paths share semantic contracts where compatibility evidence permits extraction.

Unity of semantics matters more than forcing everything through one implementation. The legacy path may keep specialized DPE/schema/packing while sharing randomness ownership, objective direction, evaluation accounting, and reporting vocabulary.

Representation-independent concerns: ordinary parent selection, objective direction, evaluation accounting, scalar scaling, elitism/replacement comparison, termination, statistics, and reporting.

Representation-dependent concerns: initialization, structural validation, crossover, mutation, distance for diversity, checkpoint encoding, and some problem constraints/decoding/local search.

## 6. Phase 0A — GAucsd preservation specification

**Status:** Mandatory blocker. Inspect only; do not edit production code.

Create:

```text
docs/GAUCSD_COMPATIBILITY.md
docs/adr/0001-preserve-gaucsd-binary-engine.md
```

Map and classify every core behavior:

| GAucsd source | Expected JSGA area |
|---|---|
| `generate.c` | `MainSimulator` lifecycle |
| packed structures | model/population classes |
| `init.c` | manual/random initialization; document super-uniform status |
| `encode.c`, `decode.c` | encoding/decoding utilities and parameterized problems |
| `select.c` | SUS/selection weights; prove semantic relationship |
| `gap.c` | `GapHandler` |
| `mutate.c` | bit mutation/recombination |
| `cross.c` | two-point crossover/recombination |
| `elitist.c` | `ElitismHandler` |
| `evaluate.c` | evaluator/statistics/best-set behavior |
| `measure.c` | `MeasureEngine`, measurement utilities |
| `converge.c` | `ConvergenceChecker` |
| `dpe.c` | DPE classes |
| `schema.c` | `SchemaAnalyzer` |
| `best.c` | `BestSetManager` and output |
| `checkpt.c`, `restart.c` | checkpoint/restart package |
| `report.c` | reporting classes |
| `input.c`, `setflag.c`, `inset.c` | parser/configurator/constants/properties |
| `random.c` | current/future run-owned RNG |

Classify each as equivalent, intentional Java modernization, JSGA extension, known incompatibility, or unverified.

Plan readable fixtures under `src/test/resources/gaucsd/` and tests under `src/test/java/com/rafaelgpq/jsga/gaucsdcompat/`. Cover pure functions, scripted randomness, generation order, statistics, convergence, DPE, schema, generation gap, elitism, best-set, and checkpoints.

**Gate:** complete map, allowed-difference policy, fixtures/assertions, and compilation-blocker inventory; no production code changed; stop and report.

## 7. Phase 1 — Restore compilation and green baseline only

**Status:** Committed after Phase 0A approval.

Repair incomplete `RandomGenerator` call sites and directly related compilation failures using the current run generator. Likely affected: `MainSimulator.java`, `FitnessWeightedSelectorTest.java`, and other selector call sites found by search.

Do not add representations/operators, change selection/scaling, unify engines, redesign checkpoints, or perform unrelated cleanup.

**Gate:** `./mvnw clean verify` succeeds; test count/coverage recorded; no algorithm change; stop and report.

## 8. Phase 0B — Executable GAucsd compatibility baseline

**Status:** Mandatory before features/refactors; JSGA(7) is partially completed and requires closure as specified above.

Suggested tests:

```text
PackedBinaryCompatibilityTest
EncodingCompatibilityTest
SelectionCompatibilityTest
GenerationGapCompatibilityTest
MutationCompatibilityTest
TwoPointCrossoverCompatibilityTest
ElitismCompatibilityTest
EvaluationCompatibilityTest
MeasureCompatibilityTest
ConvergenceCompatibilityTest
DpeCompatibilityTest
SchemaCompatibilityTest
CheckpointCompatibilityTest
LegacyGenerationPipelineTest
LegacyGoldenRunTest
```

Required evidence: hand-calculated pure functions, scripted `RandomGenerator` operator results, tiny end-to-end generation fixtures, seeded current-JSGA golden runs, and uninterrupted versus checkpoint/resume equivalence. An original-C oracle is optional if it compiles reproducibly and remains test-only.

Verify the intended GAucsd-derived generation ordering around selection, mutation, crossover, elitism, DPE, evaluation, measurement, and checkpointing. Do not assume equivalence from method names.

**Gate:** all core behaviors mapped/tested/documented; golden fixture manifest versioned; checkpoint equivalence passes; no relevant unexplained item; full verification passes; stop and report.

## 9. Phase 2 — Run-scoped deterministic randomness

**Status:** Committed after Phase 0B.

Inventory `RandomUtils`, `new Random`, `Math.random`, shuffling, and random draws. Eliminate global mutable RNG dependence from modern execution while preserving seeded/checkpoint replay, including draw position and cached Gaussian state.

Use `RandomGenerator` in randomized contracts. A stateful instance may look like:

```java
public final class StatefulRandom extends Random {
    // deterministic state, draw count, cached Gaussian state
}
```

Potentially affected: `RandomUtils`, `MainSimulator`, selection, recombination, crossover/mutation, random initialization/diversity, the generic optimizer/problem/utilities, and checkpoint classes.

If a public interface would break, use an adapter/deprecated overload or a new contract after documenting the tradeoff. Do not add parallel RNG splitting.

Tests: state snapshot/restore, same-seed runs, interleaved independent runs, Gaussian cache, checkpoint equivalence, updated operators/selectors/initializers, and full GAucsd compatibility.

**Gate:** no global RNG in the modern path; deterministic/restart guarantees pass; compatibility/full verification pass; stop and report.

## 10. Phase 3 — Minimum generic contracts and objective direction

**Status:** Committed but minimal.

Suggested contracts:

```java
@FunctionalInterface
public interface CrossoverOperator<S> {
    S crossover(S first, S second, RandomGenerator random);
}

@FunctionalInterface
public interface MutationOperator<S> {
    S mutate(S solution, RandomGenerator random);
}

public enum ObjectiveDirection {
    MINIMIZE,
    MAXIMIZE;

    public boolean better(double candidate, double incumbent) {
        return this == MINIMIZE ? candidate < incumbent : candidate > incumbent;
    }
}
```

Define finite-value and tie behavior. Preserve `OptimizationProblem<S>` initially; use an overload/adapter to accept reusable strategies rather than abruptly removing its existing methods. Introduce an immutable evaluated-candidate value only when required to separate solution, raw objective, and selection state. Never overwrite raw objectives with weights.

Likely affected: generic optimization/config/result classes, best/elitism comparisons, new generic operator package or existing recombine package, and minimal adapters.

Do not create representation registries, plugin managers, or service loading.

Tests: minimize/maximize, parent immutability/aliasing, existing generic problems, binary compatibility, and absence of runtime representation switches.

**Gate:** type-safe minimal design, existing behavior preserved, compatibility/full verification pass; stop and report.

## 11. Phase 4 — Immutable permutation subsystem and TSP vertical slice

**Status:** Committed.

Add only:

```text
model/permutation/Permutation.java
model/permutation/PermutationDomain.java
init/permutation/RandomPermutationInitializer.java
recombine/permutation/OrderCrossover.java
recombine/permutation/PartiallyMappedCrossover.java
recombine/permutation/SwapMutation.java
recombine/permutation/CutPoints.java (only if materially useful)
localsearch/permutation/TwoOptLocalSearch.java
```

Illustrative model shapes:

```java
public final class Permutation<T> {
    private final List<T> alleles;

    Permutation(List<T> validatedAlleles) {
        this.alleles = List.copyOf(validatedAlleles);
    }

    public int size() { return alleles.size(); }
    public T get(int index) { return alleles.get(index); }
    public List<T> asList() { return alleles; }

    // value-based equals, hashCode, toString
}
```

```java
public final class PermutationDomain<T> {
    private final List<T> allowedOrder;
    private final Set<T> allowed;

    public PermutationDomain(Collection<T> alleles) {
        // reject null collection, nulls, duplicates, and invalid empty policy
    }

    public Permutation<T> create(List<T> candidate) {
        // require exactly the same allele set and length
        return new Permutation<>(candidate);
    }
}
```

Do not expose mutable lists or redundantly store a large domain in every value without evidence.

Operator invariants:

- Parents use compatible domains.
- Every child contains every allele exactly once.
- No duplicate, missing, null, or unexpected allele.
- Inputs are unchanged.
- RNG is injected.
- Invalid input fails fast; no silent repair.
- The engine owns mutation application probability; a mutation operator performs one documented mutation.

Document PMX orientation and cut convention. Acceptance example:

```text
Parent A: [3, 5, 7, 2, 1, 4, 6]
Parent B: [1, 3, 2, 6, 7, 5, 4]
Cut range: zero-based [2, 5), human positions 3–5
Copied from A: [7, 2, 1]
One documented orientation: [6, 3, 7, 2, 1, 5, 4]
```

Migrate `TspProblem` while keeping coordinates/distance in that problem. Extract its automatic private 2-opt improvement so OX/PMX can be tested and benchmarked independently. Make local search explicit without creating a boolean-configuration explosion. Distinguish 0-based internal IDs from 1-based documentation examples.

Likely existing impacts:

```text
optimization/OptimizationUtils.java
optimization/problems/TspProblem.java
optimization/OptimizationConfig.java if truly required
ProblemCatalog, reporting, configuration only as needed
existing optimization problem tests
```

Deprecate/delegate existing permutation helpers; do not remove them abruptly.

Required tests:

```text
PermutationTest
PermutationDomainTest
RandomPermutationInitializerTest
OrderCrossoverTest
PartiallyMappedCrossoverTest
SwapMutationTest
TwoOptLocalSearchTest
TspPermutationIntegrationTest
PermutationReproducibilityTest
PermutationCheckpointTest when persistence is in scope
```

Use exact examples and deterministic loops across many parents/cuts. A property-testing dependency is optional, not mandatory.

**Gate:** TSP runs through the new type; OX/PMX/swap preserve invariants; two-opt is independent; GAucsd/full verification pass; do not add ERX/CX/PBX or extra mutations; stop and report.

## 12. Phase 5 — Migrate VRP and N-Queens; evidence-gate more operators

**Status:** Migration committed; expansion decision-gated.

For VRP, the shared permutation represents customer order while capacity, route splitting, fleet count, distance, and penalties remain inside `VehicleRoutingProblem`. Do not duplicate depots merely to force representation semantics.

For N-Queens, permutation uniqueness supplies one queen per row/column; diagonal conflicts remain in `NQueensProblem`.

Additional candidates only:

- ERX for routing adjacency
- CX for cycle/position inheritance
- PBX for position-sensitive assignments
- Inversion/insertion mutation for routes
- Scramble/displacement only with evidence

Approve one only with a decision note naming consumer, definition, complexity, tests, and multi-seed equal-evaluation-budget evidence.

Tests: exact problem objectives, cross-problem permutation integration, early binary/permutation operator incompatibility, checkpoint/reproducibility, and no duplicated validity logic.

**Gate:** all three problems reuse the subsystem; defaults/migrations documented; every added operator justified; compatibility/full verification pass; stop and report.

## 13. Phase 6 — Objective, weight, scaling, statistics, and stopping consolidation

**Status:** Decision-gated. First prove inconsistency or duplication.

Inspect:

```text
selection/SelectionWeights.java
measure/MeasureEngine.java
evaluation/FitnessEvaluator.java
core/DoneChecker.java
analysis/ConvergenceChecker.java
track/*
```

Determine whether GAucsd window/sigma measurement affects selection or is separately recomputed. Never scale twice.

End-state vocabulary:

```text
raw objective = immutable problem result used for reporting
selection weight/rank = derived reproductive value
objective direction = comparison rule
```

Selection remains representation-independent. Begin with current justified GAucsd window/sigma behavior and defined direction conversion/no-scaling behavior. Linear/power-law scaling remain backlog absent a consumer.

Add an exact evaluation-budget stopping condition for fair comparison. Consolidate stopping only where overlap is demonstrated.

Tests: equal/signed/extreme finite objectives, both directions, nonfinite rejection, zero-weight fallback, window rollover, sigma formulas, evaluation budgets including initialization, target/stagnation/convergence boundaries, and proof that scaling never changes raw objectives.

**Gate:** one responsibility owner, exact counters/reasons, no unused scaler, compatibility/full verification pass; stop and report.

## 14. Phase 7 — Evolution and survivor-replacement policies

**Status:** Decision-gated. GAlib’s feature list alone is not justification.

Order:

1. Characterize current generational behavior and `GapHandler`.
2. Introduce an abstraction only when implementing a real second policy.
3. Add steady-state evolution if approved.
4. Add only required survivor strategies (worst, parent, random, or custom).
5. Add incremental evolution only after steady-state is stable and needed.

Rules:

- Parent selection and survivor replacement are separate.
- Elitism is explicit and direction-aware.
- Define whether worse children survive, tie behavior, and replacement count/percentage.
- Report generations and individual steps accurately.
- Stop exactly at evaluation budget, including partial generations.

Tests: tiny exact populations/survivors, size invariants, odd-size and one/two-child cases, ties, elite protection, counters, mid-generation termination, seed/restart replay.

**Gate:** approved consumer exists, semantics/reporting exact, no legacy regression, full verification passes; stop and report.

## 15. Phase 8 — Consolidate additional representations one at a time

**Status:** Decision-gated per family. Never implement all families together.

Candidate order:

1. Real vector for continuous functions and neural-network weights
2. Binary/Boolean compatibility between packed and Boolean-list problems
3. Integer vector only if graph coloring/bin packing/scheduling genuinely share domains/operators
4. Subset only if clearer than binary for knapsack/set cover/feature selection
5. Expression tree only when a second consumer/shared operator justifies generalization

Per-family vertical slice:

```text
document consumer
→ characterize existing behavior
→ define invariant/domain
→ add smallest initializer/operators
→ migrate one problem
→ verify
→ migrate second real consumer
→ benchmark
→ stop
```

Deferred: general categorical genomes, variable-length sequences, matrices/ND arrays, composites, graphs, runtime module registry, and multiobjective optimization.

**Gate:** authentic consumer, no engine type switch, validity/immutability/reproducibility/codec tests, no unused catalog, compatibility/full verification pass; stop and report.

## 16. Phase 9 — Correct diversity, crowding, and islands

**Status:** Decision-gated, except misleading advertised behavior is a correctness issue.

The current consensus-based strategy must be accurately named/documented. Do not silently transform it under the same name.

If adding deterministic parent-based crowding, declare the precise variant, inject a suitable distance, compare a child with the closest designated parent, respect direction, and test ties/exact replacements.

If advertising true islands/demes:

- Persist separate island populations.
- Restrict selection locally between migration barriers.
- Maintain per-island RNG/counters/state.
- Snapshot all outgoing migrants before changing destinations.
- Preserve island sizes.
- Implement sequentially before threads.
- Checkpoint migration/island state.

Distances only when needed: Hamming for binary; normalized Euclidean for real vectors; edge/position/Kendall for permutations according to problem meaning; tree distance only after semantics are justified.

**Gate:** names match algorithms, exact crowding/migration tests, non-cascading migration, independent islands, deterministic restart, no unsupported claims; stop and report.

## 17. Phase 10 — Benchmark, harden, document, and prepare release

**Status:** Committed for a public release.

Use supported problems with exact small cases and representative larger cases. Predeclare seeds and use equal objective-evaluation budgets.

Report algorithm/config/version, seed set, best objective, median/distribution, success rate where known, evaluation count, runtime/JVM/environment, and stopping reason. Keep long experiments out of ordinary unit-test CI.

Documentation/release requirements:

- README with actual public API examples
- GAucsd compatibility document
- Architecture decisions
- Operator/representation compatibility table
- Configuration reference
- Checkpoint compatibility/version policy
- Reproducibility limits
- `CHANGELOG.md`
- Contribution guide
- Semantic version/migration notes
- GAucsd/GAlib attribution
- Clean source archive

Build a minimal separate consumer project against the JAR.

Exclude `target/`, `.idea/`, `.DS_Store`, `__MACOSX/`, nested `.git/`, `jacoco.exec`, temporary checkpoints/reports, and credentials.

**Gate:** clean checkout verification, compatibility suite, consumer build, accurate docs, reproducible benchmark artifacts, and no deferred feature advertised; stop for release review.

## 18. Phase 11 — Post-implementation optimization and final refactoring

**Status:** Only after all approved functional phases and Phase 10 correctness evidence. Do not change algorithms without evidence.

### 18.1 Baseline before optimization

Select released binary/permutation/other workloads. Record runtime, evaluations/second, allocation rate, peak memory, checkpoint time/size, and total execution time. Warm up the JVM. Prefer JFR/profiler evidence; add JMH only for stable isolated hotspots where a microbenchmark is meaningful.

### 18.2 Optimize measured hotspots only

Candidates to investigate, not pre-approved changes:

- Unnecessary deep copies while preserving immutability
- Packed-bit operations
- Selection-weight allocation
- Repeated permutation validation/set construction
- Population sorting/ranking
- Fitness/distance caches with correct invalidation
- Checkpoint buffering
- Temporary collections in operators

Never trade correctness or replay for small unmeasured gains.

### 18.3 Architecture audit

Review duplicate concepts, dependency direction, public/internal types, deprecation windows, unjustified abstractions, unused configuration, misleading names, dead code, excessive interfaces, mutable exposure, exception consistency, and documentation mismatch.

Remove code only when tests prove it unused or removal/migration is approved. Do not use a final refactor to erase compatibility behavior.

### 18.4 Build/dependency audit

Update dependencies/plugins separately. Consider Enforcer/static analysis only if actionable and maintainable. Verify reproducible builds and source/Javadoc artifacts if publishing. Do not introduce frameworks for appearances.

### 18.5 Proof

After every optimization/refactor run compatibility, full tests, checkpoint equivalence, seeded golden runs, and identical before/after benchmarks. Accept only behaviorally equivalent changes (unless separately approved) that are measurably useful and maintainable.

**Gate:** no compatibility/determinism regression, measured performance improved or unchanged within explained noise, complexity reduced or justified, APIs/docs consistent, clean consumer/release checks, and final before/after report.

## 19. Proposed package/file impact overview

Create proposed files only in approved phases.

```text
src/main/java/com/rafaelgpq/jsga/
├── analysis/                         existing convergence behavior
├── checkpoint/                       existing; extend state/codecs carefully
├── config/                           existing; validate options
├── core/                             existing lifecycle contracts
├── diversity/                        rename/correct only in Phase 9
├── dpe/                              preserve GAucsd behavior
├── elitism/                          preserve/standardize comparison
├── evaluation/                       raw objective/accounting
├── init/
│   └── permutation/                  Phase 4 initializer
├── localsearch/
│   └── permutation/                  Phase 4 two-opt extraction
├── measure/                          preserve/consolidate measurement
├── model/
│   └── permutation/                  Phase 4 immutable model/domain
├── optimization/                     existing generic engine/facade
├── problem/                          existing GAucsd-style problems
├── recombine/
│   ├── crossover/                    existing binary operators
│   ├── mutation/                     existing binary operators
│   └── permutation/                  Phase 4 OX/PMX/swap
├── report/                           report configuration accurately
├── schema/                           preserve GAucsd analysis
├── selection/                        representation-independent selection
├── track/                            statistics/best-set semantics
└── util/                             remove global RNG reliance; avoid dumping abstractions here
```

Tests/resources:

```text
src/test/java/com/rafaelgpq/jsga/
├── gaucsdcompat/                     Phase 0B permanent suite
├── model/permutation/                Phase 4
├── init/permutation/                 Phase 4
├── recombine/permutation/            Phase 4+
├── localsearch/permutation/          Phase 4
└── optimization/                     integration/problem tests

src/test/resources/gaucsd/            readable compatibility fixtures
```

## 20. Testing doctrine

Use applicable layers:

1. Unit tests
2. Shared contract tests only after multiple implementations justify them
3. Hand-worked exact examples
4. Deterministic invariant loops
5. Real-problem integration
6. GAucsd compatibility
7. Checkpoint/restart equivalence
8. Public consumer smoke test
9. Multi-seed experiments for performance/quality claims

Avoid fragile assertions: every seed need not find the optimum; different seeds can converge to the same answer; crossover/mutation need not improve fitness; exact scripted randomness is preferred over frequency-only tests where possible.

Every randomized implementation tests invalid/null input, boundaries, input immutability, output validity, determinism, and compatibility.

## 21. Definition of “do not destroy GAucsd”

Continue to support and verify packed binary semantics, encoding/Gray behavior where supported, initialization, selection/generation gap, bit mutation/two-point crossover, dirty flags/evaluation accounting, elitism, window/sigma measurement, convergence, DPE, schema analysis, best-set, checkpoint/restart, statistics/report information, and existing defaults/public API where practical.

JSGA need not preserve obsolete C pointer layouts, unsafe input APIs, Unix shell tooling, or byte-identical reports unless publicly promised.

No unverified GAucsd-derived behavior may be refactored. Characterize and test first.

## 22. Final project acceptance criteria

- Permanent green GAucsd compatibility contract
- Clean build and coverage gates
- Isolated reproducible randomness
- Checkpoint/restart equals uninterrupted execution
- Consistent objective direction/accounting
- Shared validated permutations for TSP, VRP, N-Queens
- Advertised names match algorithms
- Included optional phases pass gates
- Deferred features are not advertised
- Separate public API consumer works
- Clean repository/archive
- Correct license/attribution
- Fair reproducible benchmarks
- Phase 11 introduces no behavioral drift

## 23. Copilot phase-completion response template

```markdown
# Phase <number/name> completion report

## Outcome
Completed / Blocked / Partially completed

## Files changed
- path: purpose

## Behavior preserved
- ...

## Behavior changed intentionally
- old → new; reason; compatibility treatment

## GAucsd compatibility
- tests run
- result
- unresolved items

## Verification
- command
- result/test count/coverage

## Deferred work
- ...

## Risks or decisions requiring Rafael's approval
- ...

## Review package
- ZIP filename
- baseline and resulting commit identifiers if available
- included phase report, fixtures, and readable verification evidence

## Review checkpoint
- Awaiting ChatGPT review and Rafael approval
- Required follow-up corrections, if any

## Recommended next phase
- identify only; do not begin
```

If blocked, stop. Do not bypass tests, weaken assertions, disable coverage, delete compatibility behavior, or silently change defaults.

## 24. Historical immediate instruction

Execute only the Phase 0B closure work in the review update at the beginning of this document. Preserve the completed selector fixes. Do not begin Phase 2 or GAlib-inspired features until this closure is reviewed and Rafael approves advancement.
