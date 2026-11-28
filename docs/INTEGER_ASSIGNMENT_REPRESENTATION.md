# IntegerAssignment representation (P8-G)

Status: P8-G submitted for independent review; not accepted. Phase 8 remains open. ADR 0002 remains Proposed and unchanged.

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

These examples are tested in `IntegerAssignmentTest`. Neither consumer is migrated.

## Decisions and limits

- Bound-in-equality follows from the domain definition. Two assignments with identical values but different bounds are different values.
- Hash is `31 * bound + Arrays.hashCode(values)`. Only consistency with equality is asserted.
- The codec gate listed in the authoritative remaining-phases section 15 is not implemented. The P8-G handoff forbids codecs in this packet, so that gate item is deferred.
- Operators (crossover, mutation), GraphColoringProblem and BinPackingProblem migration, and any generic engine are deferred to later packets.
- No performance claims are made.

## Test coverage

`IntegerAssignmentTest` contains 24 JUnit 5 tests with AssertJ assertions. They cover factories, order and duplicates, endpoints, singleton and large bounds, invalid values, null and empty inputs, validation order (bound before null, first invalid element in index order), defensive copying, index boundaries, equality and hash contracts, the string form, an exhaustive small-domain loop, a 10,000-value assignment with no length limit, and graph-like and bin-like examples. The new class has 100% line and branch coverage under JaCoCo.
