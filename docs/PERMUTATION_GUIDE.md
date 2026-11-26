# Permutation Guide

This guide covers JSGA's typed permutation values, the PMX, OX, and swap operators, and the typed TSP adapter. The legacy list-based TSP remains available and unchanged.

## Permutation values

`com.rafaelgpq.jsga.representation.Permutation` is an immutable sequence of distinct `int` identifiers.

- `Permutation.of(int...)` rejects duplicates and copies its input, so later changes to the array do not affect the value.
- `toArray()` returns a fresh copy; callers cannot mutate the stored order.
- Equality and `hashCode` are ordered: `[1, 0, 2]` and `[0, 1, 2]` are different values.
- `hasSameElementsAs(other)` compares the identifier universe while ignoring order. Operators require this precondition.

Identifiers are arbitrary distinct integers. They are never used as indices or sentinels.

## Crossover operators

Both operators implement `CrossoverOperator<Permutation>` and require parents that share one identifier universe. Cuts are zero-based and half-open: `[fromInclusive, toExclusive)`. Under both operators, an empty interval returns the second parent and the full interval returns the first parent, as the tests assert.

- **OX (`OrderedCrossover`)** copies the first parent's interval. The remaining identifiers come from the second parent in cyclic order, starting at `toExclusive`.
- **PMX (`PartiallyMappedCrossover`)** copies the first parent's interval. Outside positions take the second parent's identifier, then follow the interval mapping `first[i] -> second[i]` until they reach an unmapped identifier.

The randomized overload draws two bounded values for parents of size two or more, samples a nonempty interval, and never retries. Empty and singleton parents return without consuming randomness. The operators are stateless and never retain the supplied `Random`. The caller owns the RNG.

## Swap mutation

`SwapMutation` interprets the rate as the probability of one swap per call.

- A rate of zero, or a permutation of size below two, returns the input without drawing randomness.
- Otherwise it draws one `nextDouble()` gate. A gate at or above the rate returns the input.
- If the gate swaps, it draws two bounded positions and retries nothing; the positions are distinct.

## Typed TSP adapter

`PermutationTspProblem` takes `Permutation` tours over city indices `0..n-1`. Every tour must contain exactly those indices. Out-of-range or missing indices are rejected; the adapter does not silently remap identifiers.

Constructors:

| Constructor | Crossover | Mutation | Local search |
| --- | --- | --- | --- |
| `(cities)` | OX | swap | `NONE` |
| `(cities, policy)` | OX | swap | supplied policy |
| `(cities, policy, crossover, mutation)` | supplied | supplied | supplied policy |

The legacy `TspProblem(cities)` constructor defaults to `TWO_OPT`, and its list-based mutation semantics are unchanged. Use `TspProblem.LocalSearch` explicitly when choosing a policy for the typed adapter.

Local search runs after the adapter's variation callbacks (`crossover` and `mutate`). It never runs during initialization or scoring.

`GeneticAlgorithm.solve(problem, config)` uses the adapter's configured callbacks, so local search applies. The four-argument `solve(problem, config, crossover, mutation)` replaces those callbacks entirely; raw external operators bypass the adapter's local search. To keep the configured callbacks explicitly, pass method references:

```java
new GeneticAlgorithm().solve(problem, config, problem::crossover, problem::mutate);
```

The generic runner minimizes TSP distance, uses tournament selection, keeps one elite, and stops after `maxGenerations`. It has no configurable elitism count, fitness scaling, evaluation-budget termination, or checkpoint support.

## Configuration order

`OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L)` takes these parameters in order:

| Position | Constructor parameter | Getter | Value in the example |
| --- | --- | --- | --- |
| 1 | `populationSize` | `getPopulationSize()` | 8 |
| 2 | `maxGenerations` | `getMaxGenerations()` | 5 |
| 3 | `tournamentSize` | `getTournamentSize()` | 3 |
| 4 | `crossoverRate` | `getCrossoverRate()` | 1.0 |
| 5 | `mutationRate` | `getMutationRate()` | 0.25 |
| 6 | `seed` | `getSeed()` | 73 |

## Complete example

The block below is compiled and run as-is. It is not a tracked source file in this repository.

```java
import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.permutation.OrderedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.PartiallyMappedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.SwapMutation;
import com.rafaelgpq.jsga.optimization.problems.PermutationTspProblem;
import com.rafaelgpq.jsga.optimization.problems.TspProblem;
import com.rafaelgpq.jsga.representation.Permutation;

import java.util.List;
import java.util.Locale;

public final class PermutationTspExample {
    public static void main(String[] args) {
        var cities = List.of(new TspProblem.City(0, 0), new TspProblem.City(4, 0),
                new TspProblem.City(4, 3), new TspProblem.City(0, 3));
        var config = new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L);
        for (var policy : TspProblem.LocalSearch.values()) {
            run("OX", new OrderedCrossover(), cities, config, policy);
            run("PMX", new PartiallyMappedCrossover(), cities, config, policy);
        }
    }

    private static void run(String label, CrossoverOperator<Permutation> crossover,
                            List<TspProblem.City> cities, OptimizationConfig config,
                            TspProblem.LocalSearch policy) {
        var problem = new PermutationTspProblem(cities, policy, crossover, new SwapMutation());
        var result = new GeneticAlgorithm().solve(problem, config);
        System.out.printf(Locale.US,
                "%s/%s tour=%s distance=%.6f generations=%d evaluations=%d%n",
                label, policy, result.getBestSolution(), result.getBestFitness(),
                result.getGenerations(), result.getEvaluations());
    }
}
```

Expected output for this small fixture and seed:

```text
OX/NONE tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
PMX/NONE tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
OX/TWO_OPT tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
PMX/TWO_OPT tour=[1, 0, 3, 2] distance=14.000000 generations=5 evaluations=43
```

Matching outcomes on this easy rectangle do not establish equivalent operators or comparative performance. The evaluation count is 8 initial evaluations plus 5 generations of 7 nonelite evaluations, which is 43. This formula describes this runner and configuration without early termination. Local-search distance calculations are not additional runner objective callbacks.

## Compile and run

The commands below assume the repository root and a local build (`bash ./mvnw clean verify`), which produces `target/jsga-1.0-SNAPSHOT.jar`. Save the example as `PermutationTspExample.java` in a folder outside the repository, then set `JSGA_P4E_EXAMPLE` to that folder.

```bash
JSGA_P4E_JAR="$(pwd)/target/jsga-1.0-SNAPSHOT.jar"
mkdir -p "$JSGA_P4E_EXAMPLE/classes"
javac --release 17 -cp "$JSGA_P4E_JAR" -d "$JSGA_P4E_EXAMPLE/classes" "$JSGA_P4E_EXAMPLE/PermutationTspExample.java"
java -Duser.language=en -Duser.country=US -cp "$JSGA_P4E_EXAMPLE/classes:$JSGA_P4E_JAR" PermutationTspExample
```

The classpath separator is `:` on macOS and Linux. On Windows, use `;`.

The example uses `Locale.US` explicitly in `printf`. A German host locale must not change its output. The library does not set the JVM default locale, and neither should callers.

Compiling with `--release 17` verifies source and API compatibility with Java 17, but it does not certify runtime behavior on a Java 17 JVM.
