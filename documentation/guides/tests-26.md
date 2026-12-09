# Test catalog: com.rafaelgpq.jsga.representation

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## IntegerAssignmentTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/representation/IntegerAssignmentTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `listInputIsCopiedAndOutputIsUnmodifiable` | list Input Is Copied And Output Is Unmodifiable | PASS | 150 |
| `inequalityIsDetectedForBoundOrderLengthValueTypeAndNull` | inequality Is Detected For Bound Order Length Value Type And Null | PASS | 186 |
| `stringFormIsDeterministicAndIncludesBoundAndOrderedValues` | string Form Is Deterministic And Includes Bound And Ordered Values | PASS | 208 |
| `negativeAndBoundValuesAreRejectedInBothFactories` | negative And Bound Values Are Rejected In Both Factories | PASS | 55 |
| `endpointsZeroAndBoundMinusOneAreAccepted` | endpoints Zero And Bound Minus One Are Accepted | PASS | 31 |
| `nullArrayAndNullListAreRejected` | null Array And Null List Are Rejected | PASS | 66 |
| `indexAccessCoversBoundariesAndRejectsInvalidIndexes` | index Access Covers Boundaries And Rejects Invalid Indexes | PASS | 164 |
| `largeBoundAcceptsIntegerMaxValueMinusOne` | large Bound Accepts Integer Max Value Minus One | PASS | 45 |
| `arrayFactoryKeepsOrderAndDuplicates` | array Factory Keeps Order And Duplicates | PASS | 15 |
| `longAssignmentKeepsEveryValueWithoutLengthLimit` | long Assignment Keeps Every Value Without Length Limit | PASS | 122 |
| `firstInvalidElementDeterminesTheException` | first Invalid Element Determines The Exception | PASS | 104 |
| `invalidBoundIsReportedBeforeNullArguments` | invalid Bound Is Reported Before Null Arguments | PASS | 98 |
| `nullElementInListIsRejected` | null Element In List Is Rejected | PASS | 72 |
| `equalityIsReflexiveSymmetricAndTransitive` | equality Is Reflexive Symmetric And Transitive | PASS | 174 |
| `arrayInputIsCopiedAndOutputsAreIndependent` | array Input Is Copied And Outputs Are Independent | PASS | 137 |
| `binPackingStyleAssignmentUsesItemCountBound` | bin Packing Style Assignment Uses Item Count Bound | PASS | 252 |
| `emptyValuesAreRejected` | empty Values Are Rejected | PASS | 80 |
| `singletonBoundOneAcceptsOnlyZero` | singleton Bound One Accepts Only Zero | PASS | 38 |
| `nonPositiveBoundsAreRejectedInBothFactories` | non Positive Bounds Are Rejected In Both Factories | PASS | 87 |
| `listFactoryKeepsOrderAndDuplicates` | list Factory Keeps Order And Duplicates | PASS | 24 |
| `exhaustiveSmallDomainRoundTripsAndStaysInRange` | exhaustive Small Domain Round Trips And Stays In Range | PASS | 215 |
| `everyBoundFromOneToEightRejectsExactlyTheBoundValue` | every Bound From One To Eight Rejects Exactly The Bound Value | PASS | 232 |
| `graphColoringStyleAssignmentUsesFourColorBound` | graph Coloring Style Assignment Uses Four Color Bound | PASS | 243 |
| `hashCodeIsConsistentWithEquality` | hash Code Is Consistent With Equality | PASS | 198 |

## PermutationTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/representation/PermutationTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `emptyAndSingletonAreValidWithDistinctValues` | empty And Singleton Are Valid With Distinct Values | PASS | 66 |
| `nullInputAndNullComparisonAreRejected` | null Input And Null Comparison Are Rejected | PASS | 119 |
| `exportsAreFreshArraysThatCannotChangeTheValue` | exports Are Fresh Arrays That Cannot Change The Value | PASS | 53 |
| `indexAccessRejectsOutOfRangeIndexes` | index Access Rejects Out Of Range Indexes | PASS | 129 |
| `equalityFollowsOrderSensitiveValueContract` | equality Follows Order Sensitive Value Contract | PASS | 142 |
| `sameUniverseComparisonIgnoresOrderAndDetectsDifferentMembership` | same Universe Comparison Ignores Order And Detects Different Membership | PASS | 178 |
| `textFormIsDeterministic` | text Form Is Deterministic | PASS | 206 |
| `negativeAndIntegerLimitIdentifiersAreRetainedExactly` | negative And Integer Limit Identifiers Are Retained Exactly | PASS | 85 |
| `universeComparisonLeavesBothOperandsUnchanged` | universe Comparison Leaves Both Operands Unchanged | PASS | 194 |
| `constructorCopiesInputSoLaterMutationCannotChangeOrDuplicateStoredValue` | constructor Copies Input So Later Mutation Cannot Change Or Duplicate Stored Value | PASS | 37 |
| `sevenCityExamplesKeepExactOrderAndShareUniverseButNotValue` | seven City Examples Keep Exact Order And Share Universe But Not Value | PASS | 19 |
| `duplicateIdentifiersAreRejectedAndInputIsNotModified` | duplicate Identifiers Are Rejected And Input Is Not Modified | PASS | 97 |
| `hashLookupStillFindsEqualValueAfterAttemptedMutations` | hash Lookup Still Finds Equal Value After Attempted Mutations | PASS | 161 |

## RealVectorTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/representation/RealVectorTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `everyNonfiniteCoordinateIsRejectedThroughBothFactories` | every Nonfinite Coordinate Is Rejected Through Both Factories | PASS | 46 |
| `equalityAndHashAreOrderedValueSemanticsWithDistinctSignedZero` | equality And Hash Are Ordered Value Semantics With Distinct Signed Zero | PASS | 65 |
| `emptyAndSingletonAreValidValuesWithoutImposingConsumerDimensions` | empty And Singleton Are Valid Values Without Imposing Consumer Dimensions | PASS | 32 |
| `finiteExtremesSubnormalsAndSignedZeroBitsSurviveAllConversions` | finite Extremes Subnormals And Signed Zero Bits Survive All Conversions | PASS | 54 |
| `stringFormIsAPlainOrderedCoordinateList` | string Form Is APlain Ordered Coordinate List | PASS | 84 |
| `listInputAndOutputPreserveOrderAndDoNotExposeMutableState` | list Input And Output Preserve Order And Do Not Expose Mutable State | PASS | 22 |
| `indexedAccessRejectsBothOutsideBounds` | indexed Access Rejects Both Outside Bounds | PASS | 76 |
| `nullInputsAndNullListCoordinatesAreRejected` | null Inputs And Null List Coordinates Are Rejected | PASS | 39 |
| `arrayInputAndOutputAreIndependentDefensiveCopies` | array Input And Output Are Independent Defensive Copies | PASS | 14 |

