# OneMax baseline exploration

[Research center](09-verification-research-center.md) · [All studies](10-scientific-study-register.md)

## Research question and method

Maximize the count of one bits (the API represents fitness as negative count). Lengths 32, 128, 512; populations 20, 80; seeds 1–5. Three-way tournament, crossover 0.9, mutation 1/length, at most 100 generations and 2,000 evaluations. A separate initialization-only run supplies the initial score; a repeated seeded run checks determinism.

## Observed results

30 unique configurations; 30 archived CSV rows. The last row per configuration is used for the final-state summary. The original file retains every observation. Counts are not independent replicates across study families or repeated replays. A dash in the last column means no optimum-hit criterion was applied to that summary.

![OneMax baseline exploration: final distributions by configuration group](../research-evidence/studies/onemax/group-distributions.svg)

| length | population | Runs | Minimum | Median | Maximum | Hits / rejections |
| --- | --- | --- | --- | --- | --- | --- |
| 128 | 20 | 5 | 126 | 128 | 128 | 3 |
| 128 | 80 | 5 | 125 | 126 | 127 | 0 |
| 32 | 20 | 5 | 32 | 32 | 32 | 5 |
| 32 | 80 | 5 | 32 | 32 | 32 | 5 |
| 512 | 20 | 5 | 421 | 428 | 439 | 0 |
| 512 | 80 | 5 | 410 | 413 | 415 | 0 |


## Interpretation and limits

All 10 runs at length 32 reached the known optimum. At length 128, 3/10 reached it (final scores 125–128). At length 512, 0/10 reached it (410–439 one bits). The observed finite-budget difficulty increases with size in these settings; this is not a complexity bound.

Higher final_ones is better; the known optimum is length. Compare initial and final counts and termination reasons, not wall time.

## Every configuration and observation

- [Final outcome for each individual seed/configuration](../research-evidence/studies/onemax/final-per-configuration.csv)
- [Complete original CSV — all observations](../research-evidence/studies/onemax/observations.csv)
- [Grouped descriptive statistics CSV](../research-evidence/studies/onemax/group-summary.csv)
- [Exact original Java experimental harness](../research-evidence/studies/onemax/Phase11Exploratory.java)

Source: `s1/evidence/fresh-java/base-Exploratory.csv` in the supplied Phase 11 archives. CSV SHA-256 `f91637bebd1da4a38b9240e8ad806d6ca1626d2250ca4ea2df1afa1e4ad245ee`. This documentation edition analyzes archived results; it does not run a new study. See the [study register](10-scientific-study-register.md) for execution context and reproduction.

## Per-configuration results (complete final rows)

| length | population | seed | initial_ones | final_ones | evaluations | generations | termination |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 32 | 20 | 1 | 20 | 32 | 229 | 11 | SOLVED |
| 32 | 20 | 2 | 21 | 32 | 305 | 15 | SOLVED |
| 32 | 20 | 3 | 23 | 32 | 248 | 12 | SOLVED |
| 32 | 20 | 4 | 20 | 32 | 324 | 16 | SOLVED |
| 32 | 20 | 5 | 22 | 32 | 362 | 18 | SOLVED |
| 32 | 80 | 1 | 23 | 32 | 870 | 10 | SOLVED |
| 32 | 80 | 2 | 21 | 32 | 791 | 9 | SOLVED |
| 32 | 80 | 3 | 23 | 32 | 791 | 9 | SOLVED |
| 32 | 80 | 4 | 23 | 32 | 870 | 10 | SOLVED |
| 32 | 80 | 5 | 24 | 32 | 1028 | 12 | SOLVED |
| 128 | 20 | 1 | 78 | 128 | 1787 | 93 | SOLVED |
| 128 | 20 | 2 | 76 | 126 | 1920 | 100 | GENERATION_LIMIT |
| 128 | 20 | 3 | 73 | 128 | 1426 | 74 | SOLVED |
| 128 | 20 | 4 | 73 | 127 | 1920 | 100 | GENERATION_LIMIT |
| 128 | 20 | 5 | 77 | 128 | 1369 | 71 | SOLVED |
| 128 | 80 | 1 | 78 | 126 | 1976 | 24 | EVALUATION_BUDGET |
| 128 | 80 | 2 | 78 | 125 | 1976 | 24 | EVALUATION_BUDGET |
| 128 | 80 | 3 | 76 | 125 | 1976 | 24 | EVALUATION_BUDGET |
| 128 | 80 | 4 | 79 | 127 | 1976 | 24 | EVALUATION_BUDGET |
| 128 | 80 | 5 | 77 | 126 | 1976 | 24 | EVALUATION_BUDGET |
| 512 | 20 | 1 | 281 | 428 | 1920 | 100 | GENERATION_LIMIT |
| 512 | 20 | 2 | 283 | 433 | 1920 | 100 | GENERATION_LIMIT |
| 512 | 20 | 3 | 286 | 421 | 1920 | 100 | GENERATION_LIMIT |
| 512 | 20 | 4 | 278 | 421 | 1920 | 100 | GENERATION_LIMIT |
| 512 | 20 | 5 | 288 | 439 | 1920 | 100 | GENERATION_LIMIT |
| 512 | 80 | 1 | 282 | 415 | 1976 | 24 | EVALUATION_BUDGET |
| 512 | 80 | 2 | 283 | 413 | 1976 | 24 | EVALUATION_BUDGET |
| 512 | 80 | 3 | 287 | 410 | 1976 | 24 | EVALUATION_BUDGET |
| 512 | 80 | 4 | 278 | 413 | 1976 | 24 | EVALUATION_BUDGET |
| 512 | 80 | 5 | 288 | 412 | 1976 | 24 | EVALUATION_BUDGET |
