# Test catalog: com.rafaelgpq.jsga.init

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## ManualInitializerTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/init/ManualInitializerTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `rejectsNullAndMalformedGenesAndDoesNotPartiallyModifyPopulation` | rejects Null And Malformed Genes And Does Not Partially Modify Population | PASS | 40 |
| `rejectsAnEmptyGeneListAndMismatchedPopulationLength` | rejects An Empty Gene List And Mismatched Population Length | PASS | 29 |
| `initializesConfiguredGenes` | initializes Configured Genes | PASS | 17 |
| `rejectsNullAndEmptyPopulations` | rejects Null And Empty Populations | PASS | 57 |

## RandomInitializerTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/init/RandomInitializerTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `initializationIsRepeatableAndClearsUnusedPaddingBits` | initialization Is Repeatable And Clears Unused Padding Bits | PASS | 15 |
| `rejectsNullInputsAndInvalidIndividualGeneLength` | rejects Null Inputs And Invalid Individual Gene Length | PASS | 51 |
| `producesExactlyTheRequestedNumberOfBitsForAlignedAndUnalignedLengths` | produces Exactly The Requested Number Of Bits For Aligned And Unaligned Lengths | PASS | 31 |

