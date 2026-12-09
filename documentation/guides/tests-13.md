# Test catalog: com.rafaelgpq.jsga.model

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## PopulationFactoryTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/model/PopulationFactoryTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `copiesIndividualsWithoutSharingMutableGenomeState` | copies Individuals Without Sharing Mutable Genome State | PASS | 36 |
| `rejectsNegativePopulationSizeAndNonPositiveGeneLength` | rejects Negative Population Size And Non Positive Gene Length | PASS | 23 |
| `createsRequestedPopulationAndGeneDimensions` | creates Requested Population And Gene Dimensions | PASS | 11 |

## SimpleIndividualTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/model/SimpleIndividualTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `emptyIndividualHasEmptyGenomeAndSettersUpdateState` | empty Individual Has Empty Genome And Setters Update State | PASS | 35 |
| `rejectsNegativeAndOutOfRangeLogicalBitIndices` | rejects Negative And Out Of Range Logical Bit Indices | PASS | 49 |
| `storesFieldsFlipsLogicalBitsAndClonesAllState` | stores Fields Flips Logical Bits And Clones All State | PASS | 11 |

## SimplePopulationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/model/SimplePopulationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `setIndividualsCopiesTheSuppliedListAndAllowsEmptyPopulation` | set Individuals Copies The Supplied List And Allows Empty Population | PASS | 64 |
| `bestIndividualRejectsAnEmptyPopulation` | best Individual Rejects An Empty Population | PASS | 25 |
| `bestIndividualIsTheMinimumFitnessRegardlessOfPopulationOrder` | best Individual Is The Minimum Fitness Regardless Of Population Order | PASS | 15 |
| `mutatesAndExposesTheBackingIndividualsListAndMarksThemDirty` | mutates And Exposes The Backing Individuals List And Marks Them Dirty | PASS | 32 |
| `swapsBackingStorageWithAnotherSimplePopulationAndRejectsOtherImplementations` | swaps Backing Storage With Another Simple Population And Rejects Other Implementations | PASS | 47 |

