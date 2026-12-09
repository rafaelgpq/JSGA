# Supported problems and runnable examples

[Home](../README.md) · [Previous](02-user-guide.md) · [Next](04-architecture.md)

## Catalog: choose a problem and formulate the score

Run `java -cp "$JAR" com.rafaelgpq.jsga.optimization.ProblemDemoMain ID` from a scratch directory. Replace `ID` with a value below; use `all` to run the entire catalog. The catalog constructs small, deterministic illustrative instances; it is not a loader for arbitrary industry datasets.

| ID | What a candidate represents | Objective and interpretation |
|---|---|---|
| `onemax` | Boolean list | Minimize negative count of ones. |
| `knapsack` | Item selection | Maximize value via negative score; penalize excess weight. |
| `tsp` | City ordering | Minimize closed-tour length. The list implementation includes local 2-opt improvement; typed permutation variant is distinct. |
| `graph-coloring` | One color per vertex | Reduce color usage while penalizing adjacent same-color conflicts. A feasible 3-coloring is not necessarily minimum. |
| `continuous` | Bounded real list | Minimize Sphere in catalog; other function variants are available in the problem class. |
| `n-queens` | Queen row permutation | Minimize attacking pairs; zero is a feasible arrangement. |
| `job-shop` | Operation-priority permutation | Minimize decoded makespan with precedence and machine constraints. |
| `vrp` | Customer ordering | Minimize decoded vehicle-route objective with capacity and vehicle constraints. |
| `bin-packing` | Item-to-bin assignment | Minimize bin use and penalize overflow. |
| `max-cut` | Boolean graph partition | Minimize negative weight of cut edges. |
| `set-cover` | Chosen sets | Minimize cost with uncovered-element penalty. |
| `max-sat` | Boolean truth assignment | Minimize negative count of satisfied clauses. |
| `feature-selection` | Feature mask | Minimize the problem's leave-one-out 1-NN error/size objective. Not a held-out generalization guarantee. |
| `symbolic-regression` | Expression tree | Minimize fit error and complexity penalty. Not a general-purpose symbolic algebra system. |
| `neural-network` | Bounded real weights | Minimize mean squared error for the included dense network; not a guarantee of predictive performance. |

Run a reproducible multi-seed experiment with `--runs 10 --seed 12345 --population 120 --generations 500 --tournament 3 --crossover 0.9 --mutation 0.04`. The seed sequence is consecutive. Options are CLI controls, not every supported library setting; use Java for custom policies and hard budgets. The CLI's family summary prints numerical minimum/mean/maximum under the labels best/mean/worst; these catalog examples use minimization. Do not reuse that summary convention for arbitrary MAX problems.

## Exercise 1 — OneMax, without writing a problem class

[FirstOptimization.java](../examples/FirstOptimization.java) uses the public API and asserts the expected seeded score. Change the length and population, rerun, and report objective evaluations as well as generations. Do not keep the fixture assertion unchanged when changing its intended problem. The supplied example is an executable regression-style teaching example rather than a performance test.

## Exercise 2 — Write a problem in Java

[CustomIntegerProblem.java](../examples/CustomIntegerProblem.java) maximizes `100-(x-7)^2` for integer x in [0,15]. It returns `ObjectiveDirection.MAXIMIZE` rather than negating the score. Random generation and mutation stay in the feasible domain; crossover chooses a parent; boxed Integer values are immutable. The known optimum x=7 has score 100. The fixed seed happens to solve at initialization (12 evaluations), so this fixture demonstrates the initial solved check, not the effectiveness of its variation operators. To explore later generations, use other seeds and retain the complete results, or implement a harder problem.

## Exercise 3 — Control work and observe results

[BudgetAndObserver.java](../examples/BudgetAndObserver.java) uses `solveWithReplacement` with one-elite generational replacement, explicit tournament and synchronous observer. It produces observations at 10,19,28 evaluations and terminates with `EVALUATION_BUDGET`; an extra batch of nine cannot fit. Notice that the observer's current population best and the returned historical best are different concepts. Try a `SteadyStateReplacement` in a separate experiment and compare at the same budget instead of the same generation count. Its generation count means completed replacement cycles, not full population turnovers.

## Exercises 4–5 — Typed representations and legacy adapters

- [RealVectorFamilyExample.java](../examples/RealVectorFamilyExample.java): original public-JAR consumer; compare bounded real-vector and legacy-list paths, finite input contracts, copies, replacement and objective accounting. The outputs are fixture checks, not timing or neural-network training claims.
- [IntegerAssignmentFamilyExample.java](../examples/IntegerAssignmentFamilyExample.java): original public-JAR consumer for graph coloring and bin packing, with representation conversion, ownership and direct-budget checks. Do not use permutations for arbitrary bounded assignments: duplicates may be meaningful.

## Exercises 6–7 — Packed experiments without Java source changes

[packed-onemax.properties](../examples/packed-onemax.properties) is a generational packed MaxOnes run, with all optional external output paths disabled. In the observed run the all-ones 16-bit solution first appeared at generation 7, trial 141. The run's configured generation cap is 20. [persistent-islands.properties](../examples/persistent-islands.properties) starts from five explicit genomes split over two sequential persistent islands and uses interval-two migration. Its deliberately extreme mutation and crossover settings make behavior easy to observe; they are not recommended general tuning defaults. It ends after epoch 4 with 25 evaluations and best score -4, already available at epoch zero. This is a lifecycle demonstration, not an island quality comparison.

For additional permutation, DPE, schema, checkpoint, operator and custom-problem examples already present in the repository, consult the [original reference index](../reference/INDEX.md). Prefer extending those canonical examples rather than duplicating them. Additional scenarios and expected outputs are in [advanced examples](07-advanced-examples.md).

## Compile and reproduce

Run [run_examples.py](../tools/run_examples.py) with the absolute path to an existing JAR and a new output directory. It compiles the eight standalone Java sources against the JAR alone, invokes each, runs the catalog, and runs the four packed configurations in isolated output locations. See [the exact results](../evidence/INDEX.md). Use `python3 tools/run_examples.py /path/to/jsga.jar /path/to/new-output` (Windows: `py -3` if installed). No dependencies beyond Python 3 and JDK tools are needed for this example runner. Official release acceptance still requires the Maven-built artifact and full gates.
