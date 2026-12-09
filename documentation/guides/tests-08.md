# Test catalog: com.rafaelgpq.jsga.elitism

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## ElitismHandlerTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/elitism/ElitismHandlerTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `doesNotReplaceExistingEliteOrModifyPopulationWhenDisabled` | does Not Replace Existing Elite Or Modify Population When Disabled | PASS | 34 |
| `preservesLowestFitnessIndividualRegardlessOfItsPositionAndReplacesWorstChild` | preserves Lowest Fitness Individual Regardless Of Its Position And Replaces Worst Child | PASS | 17 |
| `rejectsNullAndEmptyPopulationsWhenEnabled` | rejects Null And Empty Populations When Enabled | PASS | 64 |
| `restoresEliteFitnessWhenMatchingGenomeHasWorseAdjustedFitness` | restores Elite Fitness When Matching Genome Has Worse Adjusted Fitness | PASS | 50 |

