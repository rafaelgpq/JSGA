# API reference

**Current status:** Checkpoint L independently accepted; the Phase 12 private integration records this verified documentation edition. Public redistribution and native qualification remain locked. Historical statements below describe earlier checkpoints, not current outstanding editorial work. See [private acceptance](../maintainer/PHASE12-PRIVATE-ACCEPTANCE.md) and [test JavaDoc](../../api/test/index.html).

[Home](../README.md) · [Previous](05-scientific-evaluation.md)

The actual generated API is the reference, not a manually replicated signature listing. Checkpoint L regenerated [public API JavaDoc](../../api/public/index.html) and [developer JavaDoc](../../api/developer/index.html) from a comment-only source snapshot. Both are local searchable working editions. The source-level editorial batches and declaration reconciliation are recorded; final Maven-backed test-scope generation is pending. See [review and gates](../maintainer/JAVADOC-REVIEW-AND-GATES.md).

| Entry point | What to learn |
|---|---|
| `com.rafaelgpq.jsga.MainSimulator#main` | Packed configuration-driven execution |
| `com.rafaelgpq.jsga.optimization.OptimizationProblem<S>` | Domain and variation contract |
| `com.rafaelgpq.jsga.optimization.GeneticAlgorithm` | `solve` and `solveWithReplacement` overloads |
| `OptimizationConfig`, `OptimizationResult`, `ObjectiveDirection` | Settings, termination, score direction, result and accounting |
| `ParentSelection`, `ParentSampler`, `ReplacementPolicy`, `ObjectiveStatistics` | Custom mating/survival, preparation, cached score snapshots |
| `Permutation`, `RealVector`, `IntegerAssignment` | Representation ownership and invariants |
| `CheckpointReader`, `CheckpointWriter`, `PersistentIslandCheckpoint` | Exact supported persistence boundaries |

The [source inventory](../maintainer/SOURCE-INVENTORY.tsv) lists production and test/helper files to document. For each applicable declaration write its intent, contract, parameter/result/exception semantics, range/units, ownership and mutability, RNG behavior, accounting, ties, restart and compatibility limitations. For tests, explain the fixture, expected oracle and behavior it guards. Cover package-info, nested declarations, records/components, fields, constants, constructors and private helpers. Use inherited docs only where the inherited contract really matches. Avoid comments that merely restate names.

Use JDK 21 Javadoc in strict doclint mode; public edition should contain public API, developer edition includes private production members, and a separate test edition can use the actual test-scope classpath. Record and resolve actionable warnings. Link to actual generated anchors, not guessed URL fragments. No production method or signature changes are authorized. A Java token/AST comparison, build and full test/coverage run are required after source-comment changes. Adding package-info with no runtime annotations is within scope; changing annotations or build behavior is not automatically authorized.

## Core contracts before writing an extension

- [GeneticAlgorithm](../../api/public/com/rafaelgpq/jsga/optimization/GeneticAlgorithm.html): initializes and scores every population slot once, admits a complete offspring batch or no batch, requests two parent indices per child, validates survivor identity, tracks the best evaluated candidate even if a replacement policy discards it. The observer sees actual survivors, not a separate best-ever archive.
- [OptimizationProblem](../../api/public/com/rafaelgpq/jsga/optimization/OptimizationProblem.html): provide non-null immutable candidates, finite objective scores, an explicit direction if maximizing, and variation that respects domain invariants. Return a valid immutable result even when no mutation occurs.
- [OptimizationConfig](../../api/public/com/rafaelgpq/jsga/optimization/OptimizationConfig.html): population at least two, tournament size in range, finite probability rates, direct evaluation cap zero or at least the initial population size. The cap does not include user-operator work.
- [ReplacementPolicy](../../api/public/com/rafaelgpq/jsga/optimization/replacement/ReplacementPolicy.html): select supplied evaluated wrapper identities, not newly constructed copies; keep exactly N slots. Plan a positive offspring count.
- [ParentSelection](../../api/public/com/rafaelgpq/jsga/optimization/selection/ParentSelection.html) and [ParentSampler](../../api/public/com/rafaelgpq/jsga/optimization/selection/ParentSampler.html): snapshot scores in population order, sample valid indices lazily, use supplied RNG and enforce the pick budget.
- [Permutation](../../api/public/com/rafaelgpq/jsga/representation/Permutation.html), [IntegerAssignment](../../api/public/com/rafaelgpq/jsga/representation/IntegerAssignment.html), [RealVector](../../api/public/com/rafaelgpq/jsga/representation/RealVector.html): immutable typed representations; domain constraints beyond representation invariants belong to the problem.

The generic API does not automatically inherit packed-engine DPE, schema tracking or checkpoint semantics. Read the separate [architecture guide](04-architecture.md) and [advanced examples](07-advanced-examples.md).
