# Test catalog: com.rafaelgpq.jsga.checkpoint

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## CheckpointRoundTripTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/checkpoint/CheckpointRoundTripTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `readsLegacyThreeFieldPopulationRecords` | reads Legacy Three Field Population Records | PASS | 44 |
| `rejectsInvalidCheckpointWriterState` | rejects Invalid Checkpoint Writer State | PASS | 132 |
| `rejectsMissingTruncatedAndMalformedPopulationRecords` | rejects Missing Truncated And Malformed Population Records | PASS | 75 |
| `roundTripsPackedGenomesFitnessAndEvaluationState` | round Trips Packed Genomes Fitness And Evaluation State | PASS | 23 |
| `rejectsInvalidCheckpointHeadersPopulationAndRandomState` | rejects Invalid Checkpoint Headers Population And Random State | PASS | 96 |
| `roundTripsRandomSnapshotAndEvaluationCount` | round Trips Random Snapshot And Evaluation Count | PASS | 56 |

