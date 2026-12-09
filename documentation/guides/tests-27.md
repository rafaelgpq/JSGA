# Test catalog: com.rafaelgpq.jsga.schema

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## SchemaAnalyzerTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/schema/SchemaAnalyzerTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `requiresStrictlyIncreasingGenerationNumbers` | requires Strictly Increasing Generation Numbers | PASS | 106 |
| `analyzesSchemaCountsAndDoesNotOverwriteTheInputSchema` | analyzes Schema Counts And Does Not Overwrite The Input Schema | PASS | 23 |
| `expectedCountFallsBackToObservedCountWhenAllFitnessMatchesWorstValue` | expected Count Falls Back To Observed Count When All Fitness Matches Worst Value | PASS | 135 |
| `rejectsInvalidSchemaFilesFitnessAndPopulationShapes` | rejects Invalid Schema Files Fitness And Population Shapes | PASS | 58 |
| `emitsZeroMatchRowsAndUsesTheExplicitOutputPath` | emits Zero Match Rows And Uses The Explicit Output Path | PASS | 42 |
| `firstObservedSchemaCountHasUnitIncrementEvenAfterEmptyGenerations` | first Observed Schema Count Has Unit Increment Even After Empty Generations | PASS | 122 |

