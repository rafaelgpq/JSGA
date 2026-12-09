# Population diversity and elitism

[Research center](09-verification-research-center.md) · [All studies](10-scientific-study-register.md)

## Research question and method

OneMax sizes 32, 128; populations 20, 80; seeds 1–5; elite counts 0, 1, 4. Configured 100 generations, 2,000 evaluations, tournament 3, crossover 0.9 and mutation 1/n. Observer records distinct genomes and extrema at each boundary.

## Observed results

60 unique configurations; 2,096 archived CSV rows. The last row per configuration is used for the final-state summary. The original file retains every observation. Counts are not independent replicates across study families or repeated replays. A dash in the last column means no optimum-hit criterion was applied to that summary.

![Population diversity and elitism: final distributions by configuration group](../research-evidence/studies/diversity/group-distributions.svg)

| size | population | elites | Runs | Minimum | Median | Maximum | Hits / rejections |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 128 | 20 | 0 | 5 | 16 | 18 | 20 | — |
| 128 | 20 | 1 | 5 | 14 | 16 | 17 | — |
| 128 | 20 | 4 | 5 | 11 | 13 | 14 | — |
| 128 | 80 | 0 | 5 | 79 | 80 | 80 | — |
| 128 | 80 | 1 | 5 | 78 | 80 | 80 | — |
| 128 | 80 | 4 | 5 | 73 | 79 | 80 | — |
| 32 | 20 | 0 | 5 | 18 | 19 | 20 | — |
| 32 | 20 | 1 | 5 | 16 | 16 | 20 | — |
| 32 | 20 | 4 | 5 | 12 | 15 | 17 | — |
| 32 | 80 | 0 | 5 | 72 | 78 | 80 | — |
| 32 | 80 | 1 | 5 | 73 | 76 | 79 | — |
| 32 | 80 | 4 | 5 | 69 | 76 | 78 | — |


## Interpretation and limits

Final distinct-genome counts across the two sizes and populations have descriptive medians of 46, 46.5 and 43 for elite counts 0, 1 and 4 respectively. Because population sizes differ, these pooled medians are not a controlled effect estimate. Use the stratified tables to compare like sizes and populations.

Distinct genomes indicate one form of diversity, not fitness or proof of multimodality. Endpoints may occur at different generation counts. Negative OneMax values mean lower is better.

## Every configuration and observation

- [Final outcome for each individual seed/configuration](../research-evidence/studies/diversity/final-per-configuration.csv)
- [Complete original CSV — all observations](../research-evidence/studies/diversity/observations.csv)
- [Grouped descriptive statistics CSV](../research-evidence/studies/diversity/group-summary.csv)
- [Exact original Java experimental harness](../research-evidence/studies/diversity/Phase11Diversity.java)

Source: `s1/evidence/fresh-java/base-Diversity.csv` in the supplied Phase 11 archives. CSV SHA-256 `9fde17c92506b29e3bec14f3e98f3f23ceef16b41e340a75c12fd1255d2fc2c3`. This documentation edition analyzes archived results; it does not run a new study. See the [study register](10-scientific-study-register.md) for execution context and reproduction.

## Per-configuration results (complete final rows)

| problem | size | population | seed | elites | generation | unique | best_min | worst_max |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| OneMax | 32 | 20 | 1 | 0 | 14 | 20 | -32.000000000000000 | -26.000000000000000 |
| OneMax | 32 | 20 | 1 | 1 | 11 | 18 | -32.000000000000000 | -25.000000000000000 |
| OneMax | 32 | 20 | 1 | 4 | 15 | 17 | -32.000000000000000 | -27.000000000000000 |
| OneMax | 32 | 20 | 2 | 0 | 15 | 19 | -32.000000000000000 | -25.000000000000000 |
| OneMax | 32 | 20 | 2 | 1 | 15 | 16 | -32.000000000000000 | -28.000000000000000 |
| OneMax | 32 | 20 | 2 | 4 | 15 | 15 | -32.000000000000000 | -27.000000000000000 |
| OneMax | 32 | 20 | 3 | 0 | 17 | 18 | -32.000000000000000 | -27.000000000000000 |
| OneMax | 32 | 20 | 3 | 1 | 12 | 20 | -32.000000000000000 | -25.000000000000000 |
| OneMax | 32 | 20 | 3 | 4 | 13 | 15 | -32.000000000000000 | -26.000000000000000 |
| OneMax | 32 | 20 | 4 | 0 | 28 | 19 | -32.000000000000000 | -23.000000000000000 |
| OneMax | 32 | 20 | 4 | 1 | 16 | 16 | -32.000000000000000 | -27.000000000000000 |
| OneMax | 32 | 20 | 4 | 4 | 18 | 15 | -32.000000000000000 | -27.000000000000000 |
| OneMax | 32 | 20 | 5 | 0 | 22 | 20 | -32.000000000000000 | -26.000000000000000 |
| OneMax | 32 | 20 | 5 | 1 | 18 | 16 | -32.000000000000000 | -27.000000000000000 |
| OneMax | 32 | 20 | 5 | 4 | 16 | 12 | -32.000000000000000 | -27.000000000000000 |
| OneMax | 32 | 80 | 1 | 0 | 10 | 79 | -32.000000000000000 | -25.000000000000000 |
| OneMax | 32 | 80 | 1 | 1 | 10 | 77 | -32.000000000000000 | -25.000000000000000 |
| OneMax | 32 | 80 | 1 | 4 | 8 | 76 | -32.000000000000000 | -23.000000000000000 |
| OneMax | 32 | 80 | 2 | 0 | 9 | 80 | -32.000000000000000 | -22.000000000000000 |
| OneMax | 32 | 80 | 2 | 1 | 9 | 73 | -32.000000000000000 | -23.000000000000000 |
| OneMax | 32 | 80 | 2 | 4 | 10 | 74 | -32.000000000000000 | -25.000000000000000 |
| OneMax | 32 | 80 | 3 | 0 | 13 | 72 | -32.000000000000000 | -25.000000000000000 |
| OneMax | 32 | 80 | 3 | 1 | 9 | 75 | -32.000000000000000 | -24.000000000000000 |
| OneMax | 32 | 80 | 3 | 4 | 10 | 69 | -32.000000000000000 | -26.000000000000000 |
| OneMax | 32 | 80 | 4 | 0 | 11 | 78 | -32.000000000000000 | -23.000000000000000 |
| OneMax | 32 | 80 | 4 | 1 | 10 | 79 | -32.000000000000000 | -24.000000000000000 |
| OneMax | 32 | 80 | 4 | 4 | 8 | 78 | -32.000000000000000 | -24.000000000000000 |
| OneMax | 32 | 80 | 5 | 0 | 12 | 78 | -32.000000000000000 | -24.000000000000000 |
| OneMax | 32 | 80 | 5 | 1 | 12 | 76 | -32.000000000000000 | -25.000000000000000 |
| OneMax | 32 | 80 | 5 | 4 | 8 | 77 | -32.000000000000000 | -24.000000000000000 |
| OneMax | 128 | 20 | 1 | 0 | 99 | 18 | -127.00000000000000 | -120.00000000000000 |
| OneMax | 128 | 20 | 1 | 1 | 93 | 17 | -128.00000000000000 | -122.00000000000000 |
| OneMax | 128 | 20 | 1 | 4 | 89 | 14 | -128.00000000000000 | -123.00000000000000 |
| OneMax | 128 | 20 | 2 | 0 | 62 | 18 | -128.00000000000000 | -123.00000000000000 |
| OneMax | 128 | 20 | 2 | 1 | 100 | 15 | -126.00000000000000 | -121.00000000000000 |
| OneMax | 128 | 20 | 2 | 4 | 93 | 13 | -128.00000000000000 | -124.00000000000000 |
| OneMax | 128 | 20 | 3 | 0 | 99 | 18 | -127.00000000000000 | -123.00000000000000 |
| OneMax | 128 | 20 | 3 | 1 | 74 | 17 | -128.00000000000000 | -124.00000000000000 |
| OneMax | 128 | 20 | 3 | 4 | 98 | 14 | -128.00000000000000 | -123.00000000000000 |
| OneMax | 128 | 20 | 4 | 0 | 60 | 16 | -128.00000000000000 | -124.00000000000000 |
| OneMax | 128 | 20 | 4 | 1 | 100 | 14 | -127.00000000000000 | -122.00000000000000 |
| OneMax | 128 | 20 | 4 | 4 | 78 | 12 | -128.00000000000000 | -124.00000000000000 |
| OneMax | 128 | 20 | 5 | 0 | 73 | 20 | -128.00000000000000 | -122.00000000000000 |
| OneMax | 128 | 20 | 5 | 1 | 71 | 16 | -128.00000000000000 | -125.00000000000000 |
| OneMax | 128 | 20 | 5 | 4 | 88 | 11 | -128.00000000000000 | -122.00000000000000 |
| OneMax | 128 | 80 | 1 | 0 | 24 | 80 | -124.00000000000000 | -114.00000000000000 |
| OneMax | 128 | 80 | 1 | 1 | 24 | 80 | -126.00000000000000 | -114.00000000000000 |
| OneMax | 128 | 80 | 1 | 4 | 25 | 78 | -125.00000000000000 | -116.00000000000000 |
| OneMax | 128 | 80 | 2 | 0 | 24 | 80 | -126.00000000000000 | -118.00000000000000 |
| OneMax | 128 | 80 | 2 | 1 | 24 | 79 | -125.00000000000000 | -116.00000000000000 |
| OneMax | 128 | 80 | 2 | 4 | 25 | 79 | -125.00000000000000 | -117.00000000000000 |
| OneMax | 128 | 80 | 3 | 0 | 24 | 80 | -126.00000000000000 | -115.00000000000000 |
| OneMax | 128 | 80 | 3 | 1 | 24 | 80 | -125.00000000000000 | -116.00000000000000 |
| OneMax | 128 | 80 | 3 | 4 | 25 | 80 | -126.00000000000000 | -116.00000000000000 |
| OneMax | 128 | 80 | 4 | 0 | 24 | 80 | -124.00000000000000 | -115.00000000000000 |
| OneMax | 128 | 80 | 4 | 1 | 24 | 80 | -127.00000000000000 | -117.00000000000000 |
| OneMax | 128 | 80 | 4 | 4 | 25 | 79 | -127.00000000000000 | -118.00000000000000 |
| OneMax | 128 | 80 | 5 | 0 | 24 | 79 | -128.00000000000000 | -117.00000000000000 |
| OneMax | 128 | 80 | 5 | 1 | 24 | 78 | -126.00000000000000 | -115.00000000000000 |
| OneMax | 128 | 80 | 5 | 4 | 25 | 73 | -127.00000000000000 | -121.00000000000000 |
