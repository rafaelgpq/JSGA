# Real-vector family examples

Standalone examples for the typed `RealVector` family (P8-D). They use only public JSGA APIs, have no dependencies, and are not JUnit tests. They are not a training-success claim or a speed certification.

## Public-JAR consumer

Build the library, then copy only the JAR and the example sources to an isolated directory:

```bash
bash ./mvnw clean verify
mkdir -p /path/to/isolated/classes /path/to/isolated/empty-sourcepath
cp target/jsga-1.0-SNAPSHOT.jar examples/real-vector/*.java /path/to/isolated/
cd /path/to/isolated
javac --release 17 -cp jsga-1.0-SNAPSHOT.jar -sourcepath empty-sourcepath -d classes RealVectorFamilyExample.java RealVectorFamilyBenchmark.java
java -cp classes:jsga-1.0-SNAPSHOT.jar RealVectorFamilyExample
```

`RealVectorFamilyExample` runs the continuous Rastrigin fixture (3 dimensions, bounds -2..2) and the neural 1/1/1 fixture through `GeneticAlgorithm.solveWithReplacement` with tournament(3) and steady-state replacement. Each run uses `OptimizationConfig(6, 20, 3, 1.0, .25, 42L, 13L)` and expects 7 cycles, 13 direct evaluations and `EVALUATION_BUDGET`. Matching legacy `List<Double>` consumers must produce the same coordinate bits, fitness bits, generations, evaluations and termination. The recomputed fitness check is outside the runner budget. The conversion gate checks round trips for signed zeros, subnormal and extreme finite values, aliasing and `List` immutability. Failures throw `AssertionError`.

## Fair benchmark (bounded experiment)

```bash
javac --release 17 -cp jsga-1.0-SNAPSHOT.jar -sourcepath empty-sourcepath -d classes RealVectorFamilyBenchmark.java
java -cp classes:jsga-1.0-SNAPSHOT.jar RealVectorFamilyBenchmark correctness correctness.csv
java -cp classes:jsga-1.0-SNAPSHOT.jar RealVectorFamilyBenchmark timing 0 timing-fork0.csv
java -cp classes:jsga-1.0-SNAPSHOT.jar RealVectorFamilyBenchmark timing 1 timing-fork1.csv
```

- Matrix: continuous Sphere, Rastrigin and Rosenbrock at dimensions 3 and 32 (bounds -2..2); neural 1/1/1 and 2/2/2; seeds 42, 773 and 2026; generational (elite 2) and steady-state policies. That is 48 paired configurations.
- Shared settings: population 32, up to 1000 cycles, tournament 3, crossover 1.0, mutation .25, evaluation cap 512.
- `correctness` checks exact result parity and accounting for every configuration. It writes one CSV row per variant.
- `timing <fork>` runs 3 warm-up and 5 measured pairs per configuration. Only `solveWithReplacement` plus result extraction is timed. Problems are built outside the timer. Order alternates deterministically. Two fresh JVMs produce 480 measured pairs and 960 measured solves.

## Measured results (P8-D, configured run)

- Correctness: 48 of 48 configurations matched on raw coordinate, fitness, generations, evaluations and termination. Accounting checks passed.
- Timing (960 measured solves, 480 pairs, 2 forks): legacy median 1.415 ms (min 0.255, max 5.109); typed median 1.739 ms (min 0.325, max 7.682). Median of paired typed/legacy ratios 1.212 (min 0.486, max 5.896). All measured solves ended with `EVALUATION_BUDGET`.

These numbers come from one local machine and JVM setup. They are bounded, not statistically certified. Adapter overhead is real in this sample and is not an algorithmic improvement.

## Limitations

- Timing noise, GC and JIT behaviour are uncontrolled. No allocation or throughput claim is made.
- The per-callback trace and RNG-state instrumentation described in the packet is not implemented in this benchmark. Exact parity is checked through the public result (raw coordinate and fitness bits, generations, evaluations and termination).
- The old-example output comparison and the baseline class-entry comparison were not run in this packet; they remain open gate items.
- Java 17 runtime execution is not certified. The examples compile with `--release 17` on a later JDK.
