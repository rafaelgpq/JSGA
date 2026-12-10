# Architecture, configuration and Java API

[Overview](../README.md) | [Getting started & examples](01-getting-started.md) | [Genetic algorithms explained](02-genetic-algorithms.md) | [Research & results](04-research-and-results.md) | [Verification & reference](05-verification-and-reference.md)


**New to this subject?** Start with [the concept guide](02-genetic-algorithms.md), which defines individuals, populations, scores, representations, selection, mutation, convergence and evaluation budgets before using them in code. This page is optional for non-programmers.

## 1. Two engines, one library

![JSGA architecture](../site/assets/architecture.svg)

**How to read this figure.** Read left and right as two separate ways to run JSGA. Choose the packed simulator for binary/configuration-driven experiments; choose the typed runner for Java objects and custom optimization problems.

| | Packed-binary simulator | Typed optimization runner |
|---|---|---|
| Entry | `MainSimulator` | `GeneticAlgorithm` |
| Input | Properties and binary objectives | `OptimizationProblem<S>` and `OptimizationConfig` |
| Representation | Packed bits, encoded continuous parameters | Generic candidate type, including immutable typed representations |
| Parent choice | Packed selectors and gap | Prepared `ParentSelection` / `ParentSampler` |
| Variation | Packed crossover and mutation | `CrossoverOperator` and `MutationOperator`, or problem methods |
| Replacement | Gap, elitism, applicable diversity modes | Generational and steady-state policies |
| Accounting | Actual packed evaluator calls and dirty flags | Direct runner evaluation cap |
| Persistence | Supported packed checkpoints and persistent islands | No generic checkpoint support |

Neither engine wraps the other. Do not transfer configuration semantics or counters indiscriminately. GAucsd inspired the packed line and GAlib influenced the typed extensibility design; original-C equivalence is not established.

## 2. Implement your own problem

The typed interface describes candidate creation, scoring, variation, objective direction and the optional solved predicate. This complete custom example uses integers in [0,15] and maximizes 100 − (x−7)²:

```java
import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import java.util.Random;

/** Teaching example: maximize 100 - (x-7)^2 for integer x in [0, 15]. */
public final class CustomIntegerProblem implements OptimizationProblem<Integer> {
    public String name() { return "Integer hill"; }
    public ObjectiveDirection objectiveDirection() { return ObjectiveDirection.MAXIMIZE; }
    public Integer randomSolution(Random rng) { return rng.nextInt(16); }
    public double evaluate(Integer x) { return 100.0 - (x - 7) * (x - 7); }
    public Integer crossover(Integer a, Integer b, Random rng) {
        return rng.nextBoolean() ? a : b;
    }
    public Integer mutate(Integer x, double rate, Random rng) {
        return rng.nextDouble() < rate ? rng.nextInt(16) : x;
    }
    public boolean isSolved(double score) { return score == 100.0; }
    public static void main(String[] args) {
        var config = new OptimizationConfig(12, 40, 2, 0.8, 0.2, 42L, 100);
        var result = new GeneticAlgorithm().solve(new CustomIntegerProblem(), config);
        System.out.printf(java.util.Locale.ROOT, "x=%d score=%.0f evaluations=%d termination=%s%n",
                result.getBestSolution(), result.getBestFitness(), result.getEvaluations(),
                result.getTerminationReason());
        if (result.getBestSolution() != 7 || result.getBestFitness() != 100.0 || result.getEvaluations() > 100)
            throw new AssertionError("Fixture or budget changed");
    }
}
```

The recorded initial population already contains the optimum x=7 (score 100), so the run stops after 12 evaluations. It demonstrates interface integration, not a claim that evolution discovered the optimum in this seed. Keep candidates immutable or defensively copied; scores must be finite. Independently verify the objective and feasibility, especially if `isSolved` is used to stop early.

## 3. Configure the packed engine

| Setting | Meaning |
|---|---|
| `population.size`, `gene.length`, `seed` | Population, logical bit length and reproducibility seed |
| `selection.type`, `selection.parameter` | Selection method and its method-specific parameter |
| `crossover.type`, `crossover.rate` | Variation method and probability |
| `mutation.type`, `mutation.rate` | Mutation method and operator-specific rate |
| `gap.size`, `elitism.enabled` | Survivor construction and preservation |
| `max.generations`, `termination.trial_limit` | Generation limit and boundary-checked trial limit |
| `convergence.enabled`, `termination.stagnation.generations` | Optional stopping mechanisms |
| `diversity.enabled`, `dpe.enabled`, `schema.enabled`, `checkpoint.enabled` | Optional features subject to compatibility restrictions |

Start with the verified [packed configuration](../documentation/examples/packed-onemax.properties). Invalid combinations are rejected; not every optional feature can be enabled together. The existing detailed configuration guide remains available as [advanced configuration reference](https://github.com/rafaelgpq/JSGA/blob/592562f8346369e583a857870423b5566c005d73/documentation/guides/configuration.md), which lists the sample configuration, not every accepted option. For exact accepted keys and combinations consult [InputParser](https://github.com/rafaelgpq/JSGA/blob/592562f8346369e583a857870423b5566c005d73/src/main/java/com/rafaelgpq/jsga/config/InputParser.java) and [FlagConfigurator](https://github.com/rafaelgpq/JSGA/blob/592562f8346369e583a857870423b5566c005d73/src/main/java/com/rafaelgpq/jsga/config/FlagConfigurator.java).

## 4. Package responsibilities

| Package | What it contains |
|---|---|
| `optimization` | Generic run orchestration, problem and result contracts, objective direction, observation and statistics |
| `optimization.selection`, `.replacement`, `.operator` | Typed policies, prepared sampling, crossover and mutation interfaces/operators |
| `representation`, `optimization.problems` | Permutation, real vector, integer assignment and illustrative problem implementations |
| `core`, `model`, `init`, `evaluation` | Packed population lifecycle, initialization, evaluator and recombination orchestration |
| `selection`, `recombine`, `elitism`, `diversity` | Packed parent choice, variation, survival and diversity strategies |
| `dpe`, `schema`, `measure`, `track`, `analysis`, `report` | Dynamic parameter encoding, observations, convergence, schema and report support |
| `random`, `checkpoint`, root persistent-island classes | Seeded random state, supported checkpoint formats, independent islands and migration |
| `config`, `problem`, `util` | Input validation, packed problem definitions and helpers |

## 5. Supported capabilities and boundaries

| Capability | Current scope |
|---|---|
| Packed checkpoint/restart | Supported configurations only; not all combinations with DPE, schema or crowding. |
| Persistent islands | Sequential, with separate random state and supported checkpoints; not distributed execution. |
| Typed optimization | Generic candidates, min/max, explicit operators, direct-evaluation cap, synchronous observer. |
| Typed persistence, generalized tree/graph genomes, multiobjective optimization, REST services | Not implemented as general frameworks. |
| Native Windows instrumentation | Historical research only; not production-qualified. |

[Exact archived support matrix](https://github.com/rafaelgpq/JSGA/blob/592562f8346369e583a857870423b5566c005d73/documentation/guides/support-matrix.md) provides the detailed feature restrictions.

## 6. API reference without overwhelming the reader

The JavaDoc editions are reference material, not part of the six-document learning path. Start with these five public types in the source tree or rendered JavaDoc: `GeneticAlgorithm`, `OptimizationProblem`, `OptimizationConfig`, `OptimizationResult`, and `ReplacementPolicy`. Use `ParentSelection`, `CrossoverOperator` and `MutationOperator` when replacing behavior. See [verification & reference](05-verification-and-reference.md) for the reference entry points. Do not browse raw HTML files as the main way to learn the library.
