# Advanced examples: operators, constraints, observation and restart

[Home](../README.md) · [API reference](06-api-reference.md) · [Basic examples](03-problems-and-examples.md)

Use a JDK 21 installation and the library JAR. The commands below run in scratch directories and never modify your existing repository. Each included fixture is deliberately small and has explicit assertions. It is a learning example, not a general performance claim.

## 1. Compare policies with the same evaluation budget

[PolicyComparison.java](../examples/PolicyComparison.java) contrasts one-elite generational replacement and steady-state replacement, both with linear-rank selection and three identical seeds. Population 24, budget 254, OneMax length 64. A generational cycle evaluates 23 children; a steady-state cycle evaluates one child. Both spend 254 direct calls, including 24 initial evaluations.

| Seed | Generational ones | Steady-state ones |
|---|---:|---:|
| 17 | 53 | 61 |
| 18 | 52 | 57 |
| 19 | 54 | 58 |

The generation counts differ (10 and 230) precisely because cycles have different meanings. These three small fixtures are not sufficient for a scientific ranking. [Raw output](../evidence/step2/examples/PolicyComparison.txt). Try replacing `LinearRankParentSelection` with a `TournamentParentSelection(3)` and keep the budget fixed. To compare rigorously, retain seed-paired outcomes and budget admission details.

## 2. Use PMX on a typed permutation

[PermutationTour.java](../examples/PermutationTour.java) constructs a four-city unit square, chooses `PartiallyMappedCrossover` and `SwapMutation`, and disables local search through the problem constructor. The result `[3, 0, 1, 2]` has closed distance 4.00, which is known optimal for the square. The assertion checks the complete identifier universe and recomputes the distance. [Raw output](../evidence/step2/examples/PermutationTour.txt).

Use PMX or OX on orderings of distinct identifiers; do not use these operators on assignments where repeated values are meaningful. Change `TspProblem.LocalSearch.NONE` to `TWO_OPT` only as a separate experiment. Supplying raw operators directly to `solve` bypasses the problem's configured callbacks, including its local search.

## 3. Model a constraint, then verify it independently

[KnapsackConstraints.java](../examples/KnapsackConstraints.java) defines four items, capacity seven and a penalized minimization score. It sums actual selected weights and values and enumerates all 16 subsets as a small exact oracle. The observed solution uses weight seven and value eleven. [Raw output](../evidence/step2/examples/KnapsackConstraints.txt).

A low penalized score is not a general proof of feasibility. For larger instances where exhaustive enumeration is expensive, validate constraints independently and report bounds or known optima only when available.

## 4. Dynamic Parameter Encoding (DPE)

[dpe-sphere.properties](../examples/dpe-sphere.properties) enables the packed Sphere objective and two parameter segments with cumulative endpoints 7 and 13, initial factors 0.1 and bases -1. It sets `dpe.frequency=2`, `dpe.few.threshold=2`, and disables Gray encoding. Run the properties-driven simulator in a scratch directory. The input genome is interpreted as real parameters by the DPE decoder; the evaluator scores their squared norm. Range adaptation is not equivalent to mutation or to a generic real-vector representation.

The run produced a [DPE log](../evidence/step2/examples/dpe-example.log) with five range-adjustment rows; see the [complete output](../evidence/step2/examples/dpe-sphere.txt). DPE is a packed-engine feature; exact DPE restart is deferred. This fixture demonstrates configured range changes, not faster convergence.

## 5. Track a schema without altering the objective

[schema-onemax.properties](../examples/schema-onemax.properties) uses the same packed OneMax settings as the introductory example, plus schema input and analysis output. Copy [schema-example.txt](../examples/schema-example.txt) into the scratch working directory before invoking the simulator. The pattern `1#1#############` fixes loci zero and two and leaves other loci unconstrained. The analyzer records matching counts and derived statistics. [Actual table](../evidence/step2/examples/schema-example-analysis.txt).

In the observed run generation zero has four matches, generation one six, generation two twelve. These are observations, not a proof that schema frequency must increase. The `#` symbol is a wildcard in this file, not a Boolean gene. The configured worst fitness is zero; fitness values must be finite and not exceed it. Do not interpret the report's transformed population average as the generic raw-score mean. See the detailed [compatibility guide](../reference/original/docs/GAUCSD_COMPATIBILITY.md).

## 6. Persistent islands: exact supported checkpoint restart

Run the [restart verifier](../tools/run_restart_example.py):

```sh
python3 tools/run_restart_example.py /absolute/path/to/jsga.jar /path/to/new-restart-output
```

The verifier creates three isolated configurations from [persistent-islands.properties](../examples/persistent-islands.properties): uninterrupted four epochs, stop after two epochs, resume to epoch four. It enables checkpointing and uses separate output files, never rewriting the incoming checkpoint. It compares all 15 boundary records (9 prefix + 6 resumed) and final checkpoint bytes, and verifies the input hash before and after resume. [Verification receipt](../evidence/step2/restart/verification.json).

The fixture uses fixed packed MaxOnes, two sequential islands and the supported persistent checkpoint format. It is not general checkpoint support for typed optimization, DPE or arbitrary stateful callbacks. The preserved receipt supports this exact scenario.

## 7. Run everything

```sh
python3 tools/run_examples.py /absolute/path/to/jsga.jar /path/to/new-example-output
```

The runner compiles eight standalone Java sources, runs the fifteen catalog problems and all four properties fixtures. Run the restart verifier separately. See [Step 2 evidence](../evidence/step2/step2-verification.json). The JAR used in this checkpoint was compiled with `javac`, not Maven; final Maven-backed verification remains required.
