# MaxOnes crowding and islands under a cap

[Research center](09-verification-research-center.md) · [All studies](10-scientific-study-register.md)

## Research question and method

32 individuals, lengths 32/128, seeds 42, 773, 1234, 2026, 9876. Single population, deterministic crowding, islands without migration, migration 1 every 5 epochs, migration 2 every 2 epochs. Shared initial strings; maximum 1,024 actual evaluations; stop before a full next batch could exceed cap. Fitness cache checked by independent string oracle.

## Observed results

50 unique configurations; 2,596 archived CSV rows. The last row per configuration is used for the final-state summary. The original file retains every observation. Counts are not independent replicates across study families or repeated replays. A dash in the last column means no optimum-hit criterion was applied to that summary.

![MaxOnes crowding and islands under a cap: final distributions by configuration group](../research-evidence/studies/equal-cap/group-distributions.svg)

| length | mode | Runs | Minimum | Median | Maximum | Hits / rejections |
| --- | --- | --- | --- | --- | --- | --- |
| 128 | crowding | 5 | -102 | -100 | -98 | — |
| 128 | island-1-5 | 5 | -104 | -103 | -101 | — |
| 128 | island-2-2 | 5 | -113 | -111 | -110 | — |
| 128 | island-none | 5 | -99 | -96 | -95 | — |
| 128 | single | 5 | -125 | -120 | -119 | — |
| 32 | crowding | 5 | -31 | -31 | -30 | — |
| 32 | island-1-5 | 5 | -32 | -32 | -32 | — |
| 32 | island-2-2 | 5 | -32 | -32 | -32 | — |
| 32 | island-none | 5 | -32 | -32 | -31 | — |
| 32 | single | 5 | -32 | -32 | -32 | — |


## Interpretation and limits

The crowding arm used 1,024 calls in all ten configurations; the other arms used between 993 and 1,021. Final normalized Hamming medians pooled over lengths are 0.2320 (crowding), 0.2054 (islands without migration), 0.1011 (migration 1 every 5), 0.04435 (migration 2 every 2) and 0.02776 (single). Use the length-stratified results for interpretation; differing actual work prevents a strict equal-budget ranking.

Negative OneMax score; lower is better. Actual consumption varies, so this is a capped-work exploratory comparison, not an equal-actual-budget effect estimate.

## Every configuration and observation

- [Final outcome for each individual seed/configuration](../research-evidence/studies/equal-cap/final-per-configuration.csv)
- [Complete original CSV — all observations](../research-evidence/studies/equal-cap/observations.csv)
- [Grouped descriptive statistics CSV](../research-evidence/studies/equal-cap/group-summary.csv)
- [Exact original Java experimental harness](../research-evidence/studies/equal-cap/EqualAudit.java)

Source: `s1/private-research/r12-bridges/java-audit/base-islands.csv` in the supplied Phase 11 archives. CSV SHA-256 `f097b84c034fba716face73cfdd2d1eb6df0acc53a219d711daf8f853474fc60`. This documentation edition analyzes archived results; it does not run a new study. See the [study register](10-scientific-study-register.md) for execution context and reproduction.

## Per-configuration results (complete final rows)

| length | seed | mode | epoch | evaluations | best | unique | hamming |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 32 | 42 | single | 102 | 1002 | -32 | 10 | 0.027091734 |
| 32 | 42 | crowding | 31 | 1024 | -31 | 31 | 0.183908770 |
| 32 | 42 | island-none | 59 | 995 | -31 | 16 | 0.100743448 |
| 32 | 42 | island-1-5 | 65 | 1004 | -32 | 8 | 0.015625000 |
| 32 | 42 | island-2-2 | 78 | 996 | -32 | 4 | 0.007686492 |
| 32 | 773 | single | 100 | 998 | -32 | 7 | 0.015372984 |
| 32 | 773 | crowding | 31 | 1024 | -31 | 32 | 0.166015625 |
| 32 | 773 | island-none | 67 | 1000 | -32 | 16 | 0.075037802 |
| 32 | 773 | island-1-5 | 71 | 993 | -32 | 7 | 0.013545867 |
| 32 | 773 | island-2-2 | 85 | 994 | -32 | 9 | 0.015625000 |
| 32 | 1234 | single | 96 | 996 | -32 | 9 | 0.019531250 |
| 32 | 1234 | crowding | 31 | 1024 | -31 | 29 | 0.146295363 |
| 32 | 1234 | island-none | 62 | 994 | -32 | 13 | 0.060672883 |
| 32 | 1234 | island-1-5 | 67 | 996 | -32 | 7 | 0.011718750 |
| 32 | 1234 | island-2-2 | 77 | 994 | -32 | 5 | 0.007812500 |
| 32 | 2026 | single | 98 | 997 | -32 | 8 | 0.017326109 |
| 32 | 2026 | crowding | 31 | 1024 | -31 | 32 | 0.216733871 |
| 32 | 2026 | island-none | 64 | 997 | -32 | 16 | 0.065776210 |
| 32 | 2026 | island-1-5 | 66 | 995 | -32 | 9 | 0.029611895 |
| 32 | 2026 | island-2-2 | 72 | 998 | -32 | 5 | 0.007812500 |
| 32 | 9876 | single | 95 | 999 | -32 | 10 | 0.021232359 |
| 32 | 9876 | crowding | 31 | 1024 | -30 | 32 | 0.197769657 |
| 32 | 9876 | island-none | 69 | 996 | -32 | 21 | 0.075541835 |
| 32 | 9876 | island-1-5 | 70 | 1006 | -32 | 12 | 0.030367944 |
| 32 | 9876 | island-2-2 | 77 | 994 | -32 | 6 | 0.015120968 |
| 128 | 42 | single | 36 | 1011 | -120 | 28 | 0.039708291 |
| 128 | 42 | crowding | 31 | 1024 | -99 | 32 | 0.325541835 |
| 128 | 42 | island-none | 36 | 1016 | -99 | 31 | 0.310058594 |
| 128 | 42 | island-1-5 | 35 | 1008 | -103 | 28 | 0.192004788 |
| 128 | 42 | island-2-2 | 36 | 1018 | -110 | 23 | 0.117549773 |
| 128 | 773 | single | 35 | 994 | -120 | 28 | 0.045709425 |
| 128 | 773 | crowding | 31 | 1024 | -100 | 32 | 0.319272933 |
| 128 | 773 | island-none | 34 | 997 | -98 | 32 | 0.342111895 |
| 128 | 773 | island-1-5 | 34 | 995 | -104 | 32 | 0.171764743 |
| 128 | 773 | island-2-2 | 34 | 1007 | -112 | 24 | 0.078802293 |
| 128 | 1234 | single | 35 | 1001 | -119 | 30 | 0.043189264 |
| 128 | 1234 | crowding | 31 | 1024 | -101 | 32 | 0.296796245 |
| 128 | 1234 | island-none | 34 | 1003 | -96 | 29 | 0.338048135 |
| 128 | 1234 | island-1-5 | 34 | 1009 | -104 | 30 | 0.202699723 |
| 128 | 1234 | island-2-2 | 34 | 1018 | -113 | 23 | 0.096663936 |
| 128 | 2026 | single | 36 | 1014 | -125 | 29 | 0.028430570 |
| 128 | 2026 | crowding | 31 | 1024 | -98 | 32 | 0.306152344 |
| 128 | 2026 | island-none | 35 | 1009 | -95 | 30 | 0.325352823 |
| 128 | 2026 | island-1-5 | 35 | 1017 | -101 | 28 | 0.201534148 |
| 128 | 2026 | island-2-2 | 35 | 1012 | -111 | 29 | 0.073084677 |
| 128 | 9876 | single | 35 | 1021 | -119 | 30 | 0.040180822 |
| 128 | 9876 | crowding | 31 | 1024 | -102 | 32 | 0.247259325 |
| 128 | 9876 | island-none | 34 | 1002 | -95 | 31 | 0.337544103 |
| 128 | 9876 | island-1-5 | 34 | 1004 | -102 | 32 | 0.232925907 |
| 128 | 9876 | island-2-2 | 35 | 1013 | -110 | 28 | 0.109863281 |
