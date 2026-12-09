# Integer assignment family examples (P8-I)

Public-JAR examples for the bounded `IntegerAssignment` value type and the two opt-in typed consumers. Both programs compile against only the built JAR, with an empty sourcepath and no `target/classes` on the classpath.

## Files

- `IntegerAssignmentFamilyExample.java`: consumer and conversion contract checks. Verifies the bound, size, repeats, order, array and list round trips, domain-aware equality and hash, defensive copies of constructor inputs, immutable lists, invalid bound, empty, null, out-of-range, and consumer length and bound mismatch. Also checks the direct objective call count against the runner's reported evaluations. Failures throw `AssertionError`.
- `IntegerAssignmentFamilyBenchmark.java`: correctness and timing harness.
  - `correctness <outDir>`: runs the 18 sealed P8-F-R2 scenarios through both consumers (36 executions) and writes complete ordered traces (UTF-8 rows joined by `\n`, no trailing newline).
  - `timing <forkId>`: paired typed and legacy solves with 3 warmup and 5 measured pairs per configuration, alternating order. Problem construction and result validation happen outside the timer. Observers are not used in timed runs.

## Build and run

```bash
javac --release 17 -sourcepath "" -cp target/jsga-1.0-SNAPSHOT.jar -d <tmp> examples/integer-assignment/IntegerAssignmentFamilyExample.java
java -cp <tmp>:target/jsga-1.0-SNAPSHOT.jar IntegerAssignmentFamilyExample
```

The example was run in en-US and de-DE locales. Output matched apart from the locale line.

## Persistent codec status

Persistent checkpoint codecs remain deferred. "Codec" here means tested lossless conversion between `IntegerAssignment` and its array and list representations. It is not a checkpoint or serialization format. No Java serialization, checkpoint file format, or new codec API was added.

## Timing results

Measured configurations: 2 problems × 3 seeds (42, 2026, 987654321), cap 100, two forks. This gives 6 paired configurations, 60 measured pairs and 120 measured solves.

- The legacy/typed median ratio across the six configurations was 0.7397–0.9112 (corrected in P8-I-R1, with bin packing seed 2026 highest). Typed was slower in every configuration in this run.
- Ratio ranges are wide, 0.50 to 1.13, so the measurements are noisy.
- No speedup claim is made, and no statistical significance is claimed.

Raw nanoseconds, the summary, and the paired ratios are recorded in the external evidence package. Results are reported unfiltered.
