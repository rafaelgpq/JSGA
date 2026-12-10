# Verification, support and further reference

[Overview](../README.md) | [Getting started & examples](01-getting-started.md) | [Genetic algorithms explained](02-genetic-algorithms.md) | [Architecture & API](03-architecture-and-api.md) | [Research & results](04-research-and-results.md)

## Quality in plain language

An automated test is a small program that checks whether another part of the software behaves as expected. Test coverage measures how much code those checks exercised. Both are valuable evidence of engineering discipline, but neither guarantees that a complex program has no defects. The table below summarizes the recorded accepted Java build; the source links let a technical reader investigate the checks.

## 1. What the tested implementation achieved

| Recorded check | Result |
|---|---:|
| Automated Java regression tests | 1,022 passing in 104 suites |
| Failures / errors / skipped | 0 / 0 / 0 |
| Class coverage | 100% (138/138) |
| Line coverage | 98.49% (4,754/4,827) |
| Branch coverage | 90.92% (2,894/3,183) |
| Instruction coverage | 98.42% (26,935/27,367) |

![Recorded retained-baseline coverage](../documentation/research-evidence/java-coverage.svg)

**How to read this figure.** Coverage shows which code was exercised by the recorded regression suite. A higher percentage means more measured code was exercised; it does not guarantee correct behavior.

The measurements apply to the retained validated implementation, not every future revision. Coverage indicates which code was exercised; it is not proof of correctness.

## 2. What was tested?

The following table groups the accepted regression test invocations by the package of their test suite. Each source link opens the relevant Java test directory at the validated commit. Counts include parameterized test invocations, not just distinct test methods.

| Test area | Purpose (what the checks establish within tested cases) | Passed invocations | Java test source |
|---|---|---:|---|
| Simulator and integration | Checks coordinated execution, isolation and integration. | 92 | [integration](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga) |
| Configuration, initialization and data models | Checks accepted settings, starting populations and data ownership. | 110 | [config](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/config) · [init](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/init) · [model](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/model) |
| Selection and elitism | Checks parent choice and retention of selected good answers. | 101 | [selection](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/selection) · [elitism](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/elitism) · [selection](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/optimization/selection) |
| Crossover and mutation | Checks combining and changing answers, including seeded behavior. | 137 | [recombine.core](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/recombine/core) · [recombine.crossover](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/recombine/crossover) · [recombine.mutation](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/recombine/mutation) · [operator.permutation](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/optimization/operator/permutation) |
| Representations and optimization problems | Checks valid answer formats, known scores and problem rules. | 262 | [representation](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/representation) · [problem](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/problem) · [problems](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/optimization/problems) |
| Optimization engine and replacement | Checks run control, replacement, evaluation limits and operator contracts. | 140 | [core](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/core) · [optimization](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/optimization) · [replacement](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/optimization/replacement) |
| Diversity, dynamic encoding and schema analysis | Checks preservation of differences, encoding adjustments and pattern reports. | 67 | [diversity](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/diversity) · [dpe](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/dpe) · [schema](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/schema) |
| Evaluation, measurement and convergence | Checks score computation, statistics and stopping rules. | 59 | [evaluation](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/evaluation) · [measure](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/measure) · [analysis](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/analysis) · [statistics](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/optimization/statistics) |
| Restart, reproducibility and compatibility | Checks saved state, random sequences and retained compatibility fixtures. | 16 | [checkpoint](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/checkpoint) · [random](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/random) · [gaucsdcompat](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/gaucsdcompat) |
| Reports, tracking and utilities | Checks reporting, tracking and helper behavior. | 38 | [report](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/report) · [track](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/track) · [track.impl](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/track/impl) · [util](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/src/test/java/com/rafaelgpq/jsga/util) |
| **Total** | All listed suites passed | **1,022** | **104 suites; zero failures, errors or skipped tests** |

[All 104 suite totals (CSV)](../documentation/evidence/checkpoint-L/prior-baseline-suites.csv) · [Full test results (CSV)](../documentation/evidence/checkpoint-L/prior-baseline-tests.csv) · [Verification record (JSON)](../documentation/evidence/checkpoint-L/verification.json)

To reproduce the regression suite locally, use JDK 21 and run `./mvnw clean verify` from the repository root (Windows: `mvnw.cmd clean verify`). The separate research candidate is not the implementation summarized above. Its historical test catalog is available in the archived technical evidence.

## 3. Limitations and support

- The packed-binary simulator and typed optimization engine have distinct configuration, random-stream, persistence and accounting contracts. Generic persistence and unified engines are not implemented.
- A legacy graph-coloring solved-predicate limitation remains recorded. Check solution feasibility independently. The objective quality depends on configuration, seed and problem size.
- The original GAucsd C equivalence, redistribution rights and final native Windows qualification remain unverified. The Java regression suite cannot establish these. See the repository license and attribution notice.
- The examples are illustrative optimization instances, not general industrial input-data loaders.

## 4. Optional reference

All three JavaDoc editions are retained as optional reference material, outside the six-document learning path:

| Reference | Who should use it |
|---|---|
| [Public Java API](https://rafaelgpq.github.io/JSGA/api/public/index.html) | Developers using the library: public classes, methods and contracts. |
| [Developer JavaDoc](https://rafaelgpq.github.io/JSGA/api/developer/index.html) | Developers maintaining or extending the implementation: internal classes and methods. |
| [Test JavaDoc](https://rafaelgpq.github.io/JSGA/api/test/index.html) | Readers investigating test purposes, fixtures and assertions. |

These links require successful website deployment. The original generated files and all Java source comments are preserved unchanged in Git; the hosted copies only adjust navigation back to the new homepage. Detailed research data are linked directly from [Research & results](04-research-and-results.md).

The [preserved technical archive](https://github.com/rafaelgpq/JSGA/tree/592562f8346369e583a857870423b5566c005d73/documentation) includes earlier development records, full test catalogs, native instrumentation research, and future proposals. It is optional and is not part of the learning path.

## 5. How to report a problem or contribute

Provide the exact source version, Java version, problem, configuration and seed, expected versus observed behavior, and a small reproducible test. For scientific findings, include raw data, actual evaluation accounting, feasibility, and a clearly defined independent oracle when possible. Preserve historical evidence and respect the project's attribution and rights restrictions.
