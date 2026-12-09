# Scientific experiment register

[Research center](09-verification-research-center.md)

Each entry includes original harness, raw CSV, every final configuration, group statistics, a source-backed vector chart, methodology and limitations. These are recovered exploratory studies, not nine independent confirmatory trials. Replays and shared seeds are not extra independent observations.

| Study | Configurations | CSV rows | Detail |
| --- | --- | --- | --- |
| OneMax baseline exploration | 30 | 30 | [Study](research-onemax.md) |
| Representation family comparison | 90 | 90 | [Study](research-families.md) |
| Population diversity and elitism | 60 | 2096 | [Study](research-diversity.md) |
| Genetic distances and convergence | 80 | 19609 | [Study](research-distances.md) |
| Packed binary crowding and island diagnostics | 60 | 3000 | [Study](research-packed.md) |
| MaxOnes crowding and islands under a cap | 50 | 2596 | [Study](research-equal-cap.md) |
| Deceptive trap: crowding versus tournament | 180 | 17280 | [Study](research-trap.md) |
| Selection and elitism experiment | 240 | 19200 | [Study](research-selection.md) |
| Persistent-island restart and robustness | 36 | 36 | [Study](research-restart.md) |

Total catalogued configurations: **826**; original CSV rows: **63,937**. Row counts include summary rows and repeated population observations.

## How to reproduce

Use JDK 21, `--release 17`, a scratch directory, and the correct archived baseline or optimized candidate JAR (do not substitute one without noting it). For each exact harness, inspect its `package` declaration. The first four `Phase11*` harnesses have no package; `Phase11Packed` and the four R11/R12 audit classes use `com.rafaelgpq.jsga`. Example with shell variable `JAR` pointing to the chosen verified JAR:

```bash
mkdir -p classes
javac --release 17 -cp "$JAR" -d classes Phase11Exploratory.java
java -cp "$JAR:classes" Phase11Exploratory > onemax.csv
```

On Windows use `;` as the Java classpath separator. `IslandRestartAudit` also requires a fresh nonexistent output directory argument; the harness creates it and deletes its temporary files at completion. Compare generated CSV to the archived SHA-256 under a consistent locale and line endings. Source authority and original archive paths are recorded in [provenance](../research-evidence/study-provenance.json). The [Step 1 consolidation receipt](../research-evidence/archives/phase11-consolidation.json) records baseline/candidate replay equivalence for the five R16 studies; the [Step 2 summary](../research-evidence/archives/phase11-step2-summary.json) records trap, selection and restart reproduction. The 50 equal-cap runs are recovered from R11/R12 evidence and not a fresh Step 2 study.

## Scope of completeness

These nine data sets cover all identified primary evolutionary CSV study families in the recovered R11/R12/R16 and Step 1/2 packages. Earlier R13–R15 replay copies are not counted as additional independent studies. Earlier historical results and omitted artifact families require original source recovery; see [development history](13-verification-history.md). Native tests are tracked separately. No benchmark reruns or production changes were made.
