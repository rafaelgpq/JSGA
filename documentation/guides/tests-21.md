# Test catalog: com.rafaelgpq.jsga.random

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## StatefulRandomTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/random/StatefulRandomTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `restoreDoesNotRetainInputArray` | restore Does Not Retain Input Array | PASS | 135 |
| `cachedGaussianIsReturnedWithoutConsumingPrimitiveDraws` | cached Gaussian Is Returned Without Consuming Primitive Draws | PASS | 107 |
| `reseedingResetsStateDrawCountAndGaussianCache` | reseeding Resets State Draw Count And Gaussian Cache | PASS | 60 |
| `primitiveSequenceMatchesRecordedOracle` | primitive Sequence Matches Recorded Oracle | PASS | 45 |
| `rejectsInvalidSnapshots` | rejects Invalid Snapshots | PASS | 152 |
| `legacyFacadeDelegatesToStatefulRandom` | legacy Facade Delegates To Stateful Random | PASS | 181 |
| `snapshotsAreFreshCopies` | snapshots Are Fresh Copies | PASS | 123 |
| `snapshotContinuesPrimitiveSequenceAfterRestore` | snapshot Continues Primitive Sequence After Restore | PASS | 86 |
| `independentInstancesDoNotShareState` | independent Instances Do Not Share State | PASS | 74 |

