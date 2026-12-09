# IntegerAssignment representation (P8-G, P8-H, P8-I)

Status: P8-G accepted for continuation, P8-H accepted for advancement, and P8-I accepted with corrections. P8-I-R1 corrected the benchmark wording and omitted required final artifacts. P8-I-R2 supplied the sealed artifact recovery. Bounded integer assignment is satisfied. ADR 0002 remains accepted as a decision, and Phase 8 closure was independently accepted on December 1, 2026.

## Purpose

`IntegerAssignment` is a final, immutable, ordered value of integers that each lie in `[0, upperBoundExclusive)`. It is a standalone value type. It does not run a genetic algorithm, generate random values, evaluate an objective, repair values, or depend on any consumer.

## Contract

- The bound must be positive. The value sequence must be non-null and non-empty.
- Every value must satisfy `0 <= value < upperBoundExclusive`. Repeated values are valid.
- The bound is part of equality and hash because it defines the legal domain.
- Length is intrinsic to the value. Consumer-specific required lengths are checked by future adapters, not by this type.
- There is no uniqueness, canonicalization, repair, objective, RNG, or consumer dependency.

## API

| Member | Behavior |
| --- | --- |
| `static of(int, int...)` | Copies the array in order. |
| `static copyOf(int, List<Integer>)` | Copies the list in order. |
| `size()` | Number of values. |
| `get(int)` | Value at index; `IndexOutOfBoundsException` if out of range. |
| `upperBoundExclusive()` | The exclusive bound. |
| `toArray()` | Fresh array copy. |
| `toList()` | Independent unmodifiable list. |
| `equals`, `hashCode` | Same bound and same ordered values. |
| `toString` | `IntegerAssignment[bound=4, values=[0, 3, 1]]`. |

No public constructor is provided. The internal array is never exposed.

## Validation order

For both factories, the first failing check determines the exception:

1. Bound not positive: `IllegalArgumentException`.
2. Sequence null, or list null: `NullPointerException`.
3. Sequence empty: `IllegalArgumentException`.
4. Per element, in index order: null element `NullPointerException`; out-of-range value `IllegalArgumentException`.

Tests do not depend on message wording.

## Examples

- Graph coloring style (bound 4, one value per vertex): `IntegerAssignment.copyOf(4, List.of(0, 1, 2, 3, 0))`. A color of 4 is rejected.
- Bin packing style (bound equal to item count): `IntegerAssignment.of(3, 2, 0, 2)`. A bin index of 3 is rejected.

The bound is a per-consumer domain invariant. The characterized graph-coloring fixture uses colors 0–3, and bin packing with `n` items uses indices 0–`n−1`.

These examples are tested in `IntegerAssignmentTest`. Neither consumer is migrated.

## Decisions and limits

- Bound-in-equality follows from the domain definition. Two assignments with identical values but different bounds are different values.
- Hash is `31 * bound + Arrays.hashCode(values)`. Only consistency with equality is asserted.
- The codec gate listed in the authoritative remaining-phases section 15 is not implemented. The P8-G handoff forbids codecs in this packet, so that gate item is deferred.
- Codecs are deferred to P8-I.
- No generic engine, registry, or new evolutionary engine is introduced.
- No performance claims are made.

## Operators and consumers (P8-H)

`IntegerAssignmentOperators` is a package-private helper with three loops, all operating on validated list inputs:

- Initialization: `nextInt(bound)` once per gene, in order.
- Uniform crossover: `nextBoolean()` once per gene. `true` selects the first parent's gene.
- Per-position mutation: `nextDouble()` once per gene, even at rate 0 or 1. `nextInt(bound)` is drawn only when the draw is below the rate. Same-value redraws are permitted.

Results are independent, unmodifiable lists.

Legacy `GraphColoringProblem` and `BinPackingProblem` keep their public signatures, constructors, names, objectives, solved predicates, and exception behavior. Their loops are delegated to the helper. Their direct behavior for invalid rates is unchanged, including negative, greater than 1, NaN and infinite values.

Two opt-in typed adapters implement `OptimizationProblem<IntegerAssignment>`:

| Adapter | Bound | Length |
| --- | --- | --- |
| `IntegerAssignmentGraphColoringProblem` | 4 | vertex count |
| `IntegerAssignmentBinPackingProblem` | item count | item count |

Each adapter validates both parents, the RNG, and the mutation rate before any draw. The adapter rejects null values or RNG, wrong length, wrong bound (including otherwise valid genes), and any non-finite or out-of-`[0,1]` rate. Rejection happens before any draw.

Delegation: each adapter forwards name, objective direction, solved predicate, objective, and random solution to its legacy consumer. The adapter wraps the results with `IntegerAssignment.copyOf`. Objective and variation logic is not duplicated.

Typed and legacy paths are equivalent for all 18 sealed P8-F-R2 scenarios. Each scenario runs once per consumer, giving 36 executions. The parity tests check the full ordered trace against SHA-256 digests of the sealed literal arrays.

## Public examples and benchmark (P8-I)

`examples/integer-assignment/` holds a public-JAR consumer example, a correctness and timing benchmark, and a README. They compile against only the built JAR. The example checks the contract, conversion, defensive copies and consumer validation. A new assertion requires the direct objective call count to equal the runner's reported evaluation count.

- Correctness: all 18 scenarios × 2 consumers (36 executions) match the sealed literal results and digests.
- Timing: 60 measured pairs across two forks (120 solves). The legacy/typed median ratio across the six configurations was 0.7397–0.9112 (bin packing seed 2026 was highest), so the typed path was slower in every configuration in this run. Corrected by P8-I-R1; see the P8-I-R1 errata for the historical summary correction. Ranges are wide (0.50–1.13). No speedup claim is made.
- Persistent checkpoint codecs remain deferred. "Codec" here means lossless conversion between `IntegerAssignment` and arrays or lists only. Section 15's codec gate is not declared implemented.


## Test coverage

`IntegerAssignmentTest` contains 24 JUnit 5 tests with AssertJ assertions. They cover factories, order and duplicates, endpoints, singleton and large bounds, invalid values, null and empty inputs, validation order (bound before null, first invalid element in index order), defensive copying, index boundaries, equality and hash contracts, the string form, an exhaustive small-domain loop, a 10,000-value assignment with no length limit, and graph-like and bin-like examples. The 29 `IntegerAssignmentConsumerContractTest` tests cover adapter validation, objective and solved-predicate parity, random-solution parity, and 18 scenario parity tests (36 executions). The 13 `IntegerAssignmentOperatorsTest` tests cover exact RNG draw methods, order, bounds and mutation semantics against a scripted random source.
