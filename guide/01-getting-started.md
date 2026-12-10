# Getting started — run and understand JSGA

[Overview](../README.md) | [Genetic algorithms explained](02-genetic-algorithms.md) | [Architecture & API](03-architecture-and-api.md) | [Research & results](04-research-and-results.md) | [Verification & reference](05-verification-and-reference.md)


**New to this subject?** Start with [the concept guide](02-genetic-algorithms.md), which defines individuals, populations, scores, representations, selection, mutation, convergence and evaluation budgets before using them in code. This page is optional for non-programmers.

## 1. Build the library

Install JDK 21 and use the repository's Maven Wrapper. The Java build targets release 17; the verified build/runtime here is JDK 21. From a writable checkout:

```sh
./mvnw clean verify
JAR="$PWD/target/jsga-1.0-SNAPSHOT.jar"
mkdir -p /tmp/jsga-learning-classes
```

On Windows PowerShell use `.\mvnw.cmd clean verify`, set `$JAR = (Resolve-Path target/jsga-1.0-SNAPSHOT.jar).Path`, and create a local classes directory. Use `;` rather than `:` in the Java runtime classpath. The commands below are macOS/Linux. Use a scratch directory for packed simulations that generate files.

## 2. Your first Java optimization: OneMax

**Question:** can the algorithm discover a 24-bit string consisting entirely of ones? The built-in problem minimizes the negative count of ones, so −24 is the known optimum. Population size is 80; the seed is 12345. The six configuration arguments are population, generation limit, tournament size, crossover probability, mutation rate and seed.

Complete example:

```java
import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.problems.OneMaxProblem;

/** A minimal, repeatable optimization using only the library's public API. */
public final class FirstOptimization {
    public static void main(String[] args) {
        var problem = new OneMaxProblem(24);
        var config = new OptimizationConfig(80, 150, 3, 0.9, 0.04, 12345L);
        var result = new GeneticAlgorithm().solve(problem, config);
        System.out.printf(java.util.Locale.ROOT,
                "ones=%d generations=%d evaluations=%d termination=%s%n",
                (int) -result.getBestFitness(), result.getGenerations(),
                result.getEvaluations(), result.getTerminationReason());
        if (result.getBestFitness() != -24) throw new AssertionError("Seeded fixture changed");
    }
}
```

[Download or inspect the complete example source](../documentation/examples/FirstOptimization.java). Run from the repository root:

```sh
javac --release 17 -cp "$JAR" -d /tmp/jsga-learning-classes documentation/examples/FirstOptimization.java
java -cp "$JAR:/tmp/jsga-learning-classes" FirstOptimization
```

Recorded output:

```text
ones=24 generations=9 evaluations=791 termination=SOLVED
```

The output reports the best number of ones, completed generations, direct objective evaluations and the termination reason. Change the bit length or seed to investigate a different problem; adjust the example assertion to its new intended result. The recorded outcome is not a guarantee for other runs.

## 3. Traveling Salesman Problem (TSP)

**Question:** what is the shortest closed route visiting each city exactly once? On a unit square the known optimum is 4; a route crossing two diagonals costs 2 + 2√2 ≈ 4.828. A permutation is the natural representation; PMX crossover and swap mutation preserve city identifiers when used with compatible parents.

![Recorded square tour](../site/assets/tsp-tour.svg)

**How to read this figure.** Each dot is a city, and the connected route visits all four cities before returning to its start. The four edges each cost one unit, so the total is four. This small example has a known optimum.

```java
import com.rafaelgpq.jsga.optimization.*;
import com.rafaelgpq.jsga.optimization.problems.*;
import com.rafaelgpq.jsga.optimization.operator.permutation.*;
import com.rafaelgpq.jsga.representation.Permutation;
import java.util.List;
import java.util.Locale;

/** Uses a square with a known closed-tour optimum of four distance units. */
public final class PermutationTour {
    public static void main(String[] args) {
        var cities = List.of(new TspProblem.City(0,0), new TspProblem.City(1,0),
                new TspProblem.City(1,1), new TspProblem.City(0,1));
        var problem = new PermutationTspProblem(cities, TspProblem.LocalSearch.NONE,
                new PartiallyMappedCrossover(), new SwapMutation());
        var result = new GeneticAlgorithm().solve(problem, new OptimizationConfig(32, 30, 3, .9, .15, 29));
        Permutation tour = result.getBestSolution();
        if (!tour.hasSameElementsAs(Permutation.of(0,1,2,3))) throw new AssertionError("Invalid city universe");
        if (Math.abs(problem.evaluate(tour)-4.0) > 1e-12) throw new AssertionError("Square optimum not reproduced");
        System.out.printf(Locale.ROOT, "tour=%s distance=%.2f calls=%d%n", tour, result.getBestFitness(), result.getEvaluations());
    }
}
```

[Complete example source](../documentation/examples/PermutationTour.java).

```sh
javac --release 17 -cp "$JAR" -d /tmp/jsga-learning-classes documentation/examples/PermutationTour.java
java -cp "$JAR:/tmp/jsga-learning-classes" PermutationTour
```

Recorded: `tour=[3, 0, 1, 2] distance=4.00 calls=962`. The code independently checks the route's city set and the square's known optimum. A larger TSP is not guaranteed to reach its optimum.

## 4. Knapsack: constraints are part of the problem

Four items have weights 2, 3, 4, 5 and values 3, 4, 5, 8. The capacity is 7. The selected first and fourth items weigh 7 and have value 11; selecting every item is infeasible. The example compares the reported answer to exhaustive enumeration of all 16 combinations.

```java
var problem = new KnapsackProblem(new int[]{2,3,4,5}, new double[]{3,4,5,8}, 7);
var result = new GeneticAlgorithm().solve(problem, new OptimizationConfig(32,50,3,.9,.1,31));
```

The complete [KnapsackConstraints.java source](../documentation/examples/KnapsackConstraints.java) performs the independent feasibility and value checks. Recorded output: `selected=[true, false, false, true] weight=7 capacity=7 value=11 oracle=11`.

## 5. Other runnable exercises

Compile each file as in the first example, replacing `FirstOptimization` with its class name. The full code is deliberately provided as a source link; this is not a documentation navigation link.

| Example | What it teaches | Recorded result |
|---|---|---|
| [CustomIntegerProblem.java](../documentation/examples/CustomIntegerProblem.java) | Implement an explicit maximization objective, 100 − (x−7)² | x=7, score 100, 12 evaluations (initial population solved it) |
| [BudgetAndObserver.java](../documentation/examples/BudgetAndObserver.java) | Observe scores and stop before exceeding an evaluation cap | 10, 19, 28 evaluations, cap 30 |
| [PolicyComparison.java](../documentation/examples/PolicyComparison.java) | Compare survivor strategies at the same direct evaluation cap | 254 calls each, 10 vs 230 cycles |
| [RealVectorFamilyExample.java](../documentation/examples/RealVectorFamilyExample.java) | Bounded real coordinates, continuous functions and network weights | Typed/legacy fixture traces agree; consumer checks passed |
| [IntegerAssignmentFamilyExample.java](../documentation/examples/IntegerAssignmentFamilyExample.java) | Graph coloring and bin packing with bounded repeated integers | Typed/legacy fixture traces agree; consumer checks passed |

## 6. Run the packed-binary simulator without writing Java

Use the [packed OneMax configuration](../documentation/examples/packed-onemax.properties). It defines a 20-member, 16-bit population, fixed seed, one-point crossover, bit-flip mutation and 20 generations. Run in a separate writable directory with the absolute JAR path:

```sh
mkdir -p /tmp/jsga-packed-learning
cp documentation/examples/packed-onemax.properties /tmp/jsga-packed-learning/
(cd /tmp/jsga-packed-learning && java -cp "$JAR" com.rafaelgpq.jsga.MainSimulator packed-onemax.properties)
```

Further packed exercises: [DPE Sphere configuration](../documentation/examples/dpe-sphere.properties), [schema tracking configuration](../documentation/examples/schema-onemax.properties) and [persistent islands configuration](../documentation/examples/persistent-islands.properties). These belong to the packed engine, not the typed API. See [the architecture guide](03-architecture-and-api.md) for the distinction.

## 7. Choose a built-in problem

Run `java -cp "$JAR" com.rafaelgpq.jsga.optimization.ProblemDemoMain ID`, substituting one of the identifiers below. `all` runs the catalog. These are small illustrative instances, not arbitrary input-data loaders.

| ID | Candidate | Objective |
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

For a multi-seed experiment use `--runs 10 --seed 12345 --population 120 --generations 500 --tournament 3 --crossover 0.9 --mutation 0.04`. See [Research & results](04-research-and-results.md) to interpret runs.
