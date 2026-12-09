# Test catalog: com.rafaelgpq.jsga.optimization.replacement

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## GenerationalReplacementTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/replacement/GenerationalReplacementTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `defaultAndExplicitEliteCountsDetermineExactOffspringSlots` | default And Explicit Elite Counts Determine Exact Offspring Slots | PASS | 18 |
| `defaultMaximizeKeepsOneParentThenEveryOffspringEvenWhenWorse` | default Maximize Keeps One Parent Then Every Offspring Even When Worse | PASS | 57 |
| `rejectsPopulationAndOffspringShapesIncludingAnAllElitePopulation` | rejects Population And Offspring Shapes Including An All Elite Population | PASS | 142 |
| `finiteExtremesAndSubnormalsAreOrderedWithoutScoreSubtraction` | finite Extremes And Subnormals Are Ordered Without Score Subtraction | PASS | 103 |
| `multipleElitesAreBestParentsInStableOrderAndChildrenAreNotSorted` | multiple Elites Are Best Parents In Stable Order And Children Are Not Sorted | PASS | 77 |
| `independentSmallGridPinsDownEliteOrderOffspringOrderAndCardinality` | independent Small Grid Pins Down Elite Order Offspring Order And Cardinality | PASS | 181 |
| `randomCollaboratorIsRequiredEvenForAZeroElitePolicy` | random Collaborator Is Required Even For AZero Elite Policy | PASS | 208 |
| `resultStructureIsIndependentOfLaterInputListEditsAndIsUnmodifiable` | result Structure Is Independent Of Later Input List Edits And Is Unmodifiable | PASS | 113 |
| `rejectsNullListsDirectionAndSlots` | rejects Null Lists Direction And Slots | PASS | 129 |
| `signedZerosTieWithoutChangingTheFirstParentsRawBits` | signed Zeros Tie Without Changing The First Parents Raw Bits | PASS | 86 |
| `duplicateReferencesRemainDistinctPopulationSlots` | duplicate References Remain Distinct Population Slots | PASS | 156 |
| `opaqueSolutionsAreNotInspectedAndOnePolicyCanBeReusedInBothDirections` | opaque Solutions Are Not Inspected And One Policy Can Be Reused In Both Directions | PASS | 166 |
| `zeroElitesUsesOnlyOffspringInTheirOriginalOrder` | zero Elites Uses Only Offspring In Their Original Order | PASS | 66 |
| `defaultMinimizeKeepsOneParentThenEveryOffspringEvenWhenWorse` | default Minimize Keeps One Parent Then Every Offspring Even When Worse | PASS | 47 |
| `validatesEliteCountsAndSizesWithoutAllocatingByTheCount` | validates Elite Counts And Sizes Without Allocating By The Count | PASS | 29 |

## SteadyStateReplacementTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/optimization/replacement/SteadyStateReplacementTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `minimizeAcceptsAChildBetterThanTheWorstEvenIfWorseThanTheBest` | minimize Accepts AChild Better Than The Worst Even If Worse Than The Best | PASS | 28 |
| `tiesAndWorseChildrenPreserveEveryParentInEitherDirection` | ties And Worse Children Preserve Every Parent In Either Direction | PASS | 43 |
| `nullArgumentsSlotsAndInvalidShapesAreRejected` | null Arguments Slots And Invalid Shapes Are Rejected | PASS | 110 |
| `acceptedAndRejectedResultsAreIndependentUnmodifiableStructures` | accepted And Rejected Results Are Independent Unmodifiable Structures | PASS | 83 |
| `victimIsTheFirstWorstSlotAndThePopulationIsNotSorted` | victim Is The First Worst Slot And The Population Is Not Sorted | PASS | 54 |
| `signedZeroTiesRejectTheChildAndKeepVictimTieOrder` | signed Zero Ties Reject The Child And Keep Victim Tie Order | PASS | 60 |
| `plansOneChildForEveryValidPopulationWithoutAllocatingBySize` | plans One Child For Every Valid Population Without Allocating By Size | PASS | 18 |
| `maximizeAcceptsAChildBetterThanTheWorstEvenIfWorseThanTheBest` | maximize Accepts AChild Better Than The Worst Even If Worse Than The Best | PASS | 37 |
| `finiteExtremesAndSubnormalsUseDirectionalComparisonsWithoutSubtraction` | finite Extremes And Subnormals Use Directional Comparisons Without Subtraction | PASS | 75 |
| `reusablePolicyNeverInspectsOpaqueSolutionsOrOwnsRandomState` | reusable Policy Never Inspects Opaque Solutions Or Owns Random State | PASS | 130 |
| `independentGridPinsDownStrictAcceptanceAndExactlyOnePosition` | independent Grid Pins Down Strict Acceptance And Exactly One Position | PASS | 140 |
| `repeatedReferencesAreSlotsRatherThanUniquenessKeys` | repeated References Are Slots Rather Than Uniqueness Keys | PASS | 101 |

