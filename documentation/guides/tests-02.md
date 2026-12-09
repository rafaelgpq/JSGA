# Test catalog: com.rafaelgpq.jsga.analysis

[All Java tests](12-java-test-catalog.md)

Recorded candidate Surefire invocation identities and results. The readable description is derived from the method name, not an independent semantic review of every assertion. For exact setup, inputs, expected values and assertions, open the linked candidate source; parameterized cases are retained as separate invocations. Approximate line locators are advisory.

## ConvergenceCheckerTest

[Exact candidate test source](../research-evidence/test-source/com/rafaelgpq/jsga/analysis/ConvergenceCheckerTest.java)

| Invocation | Readable test intent (from name) | Result | Source line |
| --- | --- | --- | --- |
| `analyze_ShouldSkipIfDisabled` | analyze Should Skip If Disabled | PASS | 58 |
| `analyzeRejectsNullPopulation` | analyze Rejects Null Population | PASS | 113 |
| `analyze_ShouldHandleEdgeCases` | analyze Should Handle Edge Cases | PASS | 71 |
| `constructorRejectsInvalidConfiguration` | constructor Rejects Invalid Configuration | PASS | 100 |
| `rejectsInvalidThresholdsGenerationsAndPopulationFitness` | rejects Invalid Thresholds Generations And Population Fitness | PASS | 136 |
| `analyzeRejectsPopulationWithGenesShorterThanConfiguredLength` | analyze Rejects Population With Genes Shorter Than Configured Length | PASS | 89 |
| `analyze_ShouldHandleNoConvergence` | analyze Should Handle No Convergence | PASS | 44 |
| `analyze_ShouldIdentifyLostAndConvergedBits` | analyze Should Identify Lost And Converged Bits | PASS | 15 |
| `analyze_ShouldHandleFullyConvergedPopulation` | analyze Should Handle Fully Converged Population | PASS | 31 |
| `configuredStagnationThresholdControlsConvergenceAndZeroDisablesIt` | configured Stagnation Threshold Controls Convergence And Zero Disables It | PASS | 122 |

