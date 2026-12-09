# Test catalog: com.rafaelgpq.jsga.util

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## BestIndividualPrinterTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/util/BestIndividualPrinterTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `printsTheMinimumFitnessIndividualAndSilentlyHandlesEmptyPopulation` | prints The Minimum Fitness Individual And Silently Handles Empty Population | PASS | 25 |
| `appendsBestIndividualToFileAndDoesNothingForEmptyPopulation` | appends Best Individual To File And Does Nothing For Empty Population | PASS | 42 |

## DebugUtilsTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/util/DebugUtilsTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `printBestSetRendersRankedArchiveAndOverallChampion` | print Best Set Renders Ranked Archive And Overall Champion | PASS | 60 |
| `handlesEmptyPopulationWhenPrintingOrComparing` | handles Empty Population When Printing Or Comparing | PASS | 43 |
| `rendersLogicalBitsAndPrintsGenerationComparisons` | renders Logical Bits And Prints Generation Comparisons | PASS | 21 |
| `printBestSetHandlesAnEmptyArchive` | print Best Set Handles An Empty Archive | PASS | 84 |

## DecodeUtilsRngTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/util/DecodeUtilsRngTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `legacyAliasUsesCurrentGlobalStreamAfterReseed` | legacy Alias Uses Current Global Stream After Reseed | PASS | 85 |
| `rejectsNullBitsAndNullGeneratorWithoutConsumingDraws` | rejects Null Bits And Null Generator Without Consuming Draws | PASS | 48 |
| `emptyBitsDecodeToZeroAndAliasAddsOnlyTheSuppliedDraw` | empty Bits Decode To Zero And Alias Adds Only The Supplied Draw | PASS | 37 |
| `leavesInputBitsUnchanged` | leaves Input Bits Unchanged | PASS | 61 |
| `aliasDrawAddsExactlyOneSuppliedDouble` | alias Draw Adds Exactly One Supplied Double | PASS | 17 |
| `legacyAliasUsesRestoredAdvancedGlobalStream` | legacy Alias Uses Restored Advanced Global Stream | PASS | 99 |
| `nonAliasDecodingConsumesNoDraws` | non Alias Decoding Consumes No Draws | PASS | 27 |
| `suppliedGeneratorDoesNotAdvanceGlobalState` | supplied Generator Does Not Advance Global State | PASS | 70 |

## EncodingUtilitiesTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/util/EncodingUtilitiesTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `packsAndUnpacksBitsForFullAndPartialBytes` | packs And Unpacks Bits For Full And Partial Bytes | PASS | 13 |
| `aliasUsesTheSeededRandomGenerator` | alias Uses The Seeded Random Generator | PASS | 31 |
| `integerAndGrayConversionsUseConsistentLeastSignificantBitFirstOrder` | integer And Gray Conversions Use Consistent Least Significant Bit First Order | PASS | 23 |
| `rejectsInvalidBitShapesAndLengths` | rejects Invalid Bit Shapes And Lengths | PASS | 56 |
| `randomSnapshotRestoresPrimitiveAndGaussianSequence` | random Snapshot Restores Primitive And Gaussian Sequence | PASS | 40 |

## LogManagerTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/util/LogManagerTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `fatalThrowsWithTheFatalPrefix` | fatal Throws With The Fatal Prefix | PASS | 83 |
| `writesEnabledMessagesToTheCorrectStreams` | writes Enabled Messages To The Correct Streams | PASS | 26 |
| `quietModeSuppressesMessagesAndPropertiesConfigureBothFlags` | quiet Mode Suppresses Messages And Properties Configure Both Flags | PASS | 56 |

