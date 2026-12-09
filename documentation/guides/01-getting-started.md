# Getting started

[Home](../README.md) · [Next: concepts and usage](02-user-guide.md)

## 1. What JSGA solves

An optimization problem asks for a candidate solution with the best objective score subject to a representation and constraints. A genetic algorithm maintains a population of candidates; it chooses parents, creates variations, evaluates candidates and decides which survive. Unlike exhaustive enumeration, it samples only part of a search space. JSGA is useful when that search space is large or structured, and a good approximate solution is useful. It cannot promise an optimum for arbitrary instances.

Choose one of two independently usable engines:

| Need | Use |
|---|---|
| Properties-driven binary experiments, bit packing, DPE, schema analysis, binary checkpoints | `com.rafaelgpq.jsga.MainSimulator` |
| Java application integration, custom immutable solutions, explicit MIN/MAX, typed operators, direct-evaluation cap | `com.rafaelgpq.jsga.optimization.GeneticAlgorithm` |

Do not assume a setting or counter from one engine has the same semantics in the other.

## 2. Prerequisites and build

Use JDK 21 and the pinned Maven Wrapper from the verified source checkout. `java -version`, `javac -version`, and `./mvnw -v` should identify the expected tools. The project uses UTF-8, Java release 17, Maven 3.9.6 and test-scoped dependencies (JUnit Jupiter, Mockito, AssertJ and Make It Easy). Java 17 class format is not a blanket certification of every Java 17 runtime. Previous packaged consumers were tested on 17 and 21; 21 remains the official build/runtime. Build in a disposable copy when testing documentation, particularly because generated reports may write relative to the working directory.

macOS/Linux (from JSGA checkout):

```sh
./mvnw clean verify
java -cp target/jsga-1.0-SNAPSHOT.jar com.rafaelgpq.jsga.optimization.ProblemDemoMain onemax
```

Windows PowerShell (from JSGA checkout):

```powershell
.\mvnw.cmd clean verify
java -cp target\jsga-1.0-SNAPSHOT.jar com.rafaelgpq.jsga.optimization.ProblemDemoMain onemax
```

A fresh Wrapper download needs network access unless a verified distribution is already cached. Do not remove the Wrapper checksum or reduce the configured coverage thresholds to obtain a green build. If compilation or tests fail, preserve the output and diagnose the actual cause.

## 3. First example: count the one bits

OneMax asks for a bit string with as many ones as possible. For 24 bits the optimum is 24 ones. Both provided OneMax objectives encode the score as the negative count and minimize it: `-24` is better than `-20`.

The catalog run in this documentation edition used population 80, at most 150 completed generations, tournament size 3, crossover probability 0.9, mutation rate 0.04 and seed 12345. It reached `bestFitness=-24`, 9 completed generations and 791 direct evaluations. This is one deterministic fixture, not a universal success guarantee.

To run the supplied standalone example, from the extracted documentation package set `JAR` to the absolute path of the built library:

```sh
JAR=/absolute/path/to/JSGA/target/jsga-1.0-SNAPSHOT.jar
mkdir -p /tmp/jsga-learning-classes
javac --release 17 -cp "$JAR" -d /tmp/jsga-learning-classes examples/FirstOptimization.java
java -cp "$JAR:/tmp/jsga-learning-classes" FirstOptimization
```

Windows uses `;` instead of `:` in the runtime classpath, and a Windows path for the example output directory. See the complete source: [FirstOptimization.java](../examples/FirstOptimization.java). Expected output: [actual run](../evidence/FirstOptimization.txt).

## 4. Configuration-only packed run

Create a writable scratch directory, use an absolute path to the JAR, and copy the [packed example configuration](../examples/packed-onemax.properties) to the scratch directory. Run from that directory:

```sh
java -cp "$JAR" com.rafaelgpq.jsga.MainSimulator packed-onemax.properties
```

The example specifies its seed, initialization, objective, operators and generation limit. It does not start a native ETW trace or require administrator permissions. The binary output has different generation/trial conventions than the typed runner; consult [concepts and usage](02-user-guide.md) before comparing them.

## 5. Read a result correctly

A score is only meaningful with its objective direction and units. A `SOLVED` result means the problem's own predicate accepted the score; this may express a tolerance or feasibility target rather than proven global optimality. A generation or evaluation limit is a normal stopping outcome, not necessarily a failed program. Check constraints in the resulting solution independently, use multiple seeds for performance or quality claims, and archive settings and raw results.

## 6. Troubleshooting

| Symptom | Inspect |
|---|---|
| `ClassNotFoundException` | JAR path, full class name, classpath delimiter and whether build succeeded |
| Invalid configuration | Positive sizes, finite rates in [0,1], valid operator names, mode-specific constraints |
| Unexpected result | Objective sign, seed, stopping reason, representation and mutation units |
| Different trial/evaluation counts | Engine, caching, local search, replacement and admitted batch size |
| Restart rejected | Exact saved mode, RNG and checkpoint contract; DPE and schema restart limitations |

Continue with [concepts and usage](02-user-guide.md), then [examples](03-problems-and-examples.md).
