# Packed binary crowding and island diagnostics

[Research center](09-verification-research-center.md) · [All studies](10-scientific-study-register.md)

## Research question and method

Six modes: deterministic, deceptive, consensus, migration, persistent-migration, persistent-control. 20 slots, lengths 32/128, seeds 1–5, 50 observations (epochs 0–49), ceiling 1,000 evaluations. Deterministic and deceptive use production crowding; deceptive uses a separate four-bit trap. Consensus and migration are standalone transformations. Persistent islands run MaxOnes.

## Observed results

60 unique configurations; 3,000 archived CSV rows. The last row per configuration is used for the final-state summary. The original file retains every observation. Counts are not independent replicates across study families or repeated replays. A dash in the last column means no optimum-hit criterion was applied to that summary.

![Packed binary crowding and island diagnostics: final distributions by configuration group](../research-evidence/studies/packed/group-distributions.svg)

| mode | bits | Runs | Minimum | Median | Maximum | Hits / rejections |
| --- | --- | --- | --- | --- | --- | --- |
| consensus | 128 | 5 | 0.494202 | 0.500329 | 0.50366 | — |
| consensus | 32 | 5 | 0.488322 | 0.495724 | 0.504934 | — |
| deceptive | 128 | 5 | 0.168873 | 0.297122 | 0.31949 | — |
| deceptive | 32 | 5 | 0.206908 | 0.299342 | 0.433717 | — |
| deterministic | 128 | 5 | 0.179153 | 0.206785 | 0.210691 | — |
| deterministic | 32 | 5 | 0.0827303 | 0.0990132 | 0.109539 | — |
| migration | 128 | 5 | 0 | 0 | 0 | — |
| migration | 32 | 5 | 0 | 0 | 0 | — |
| persistent-control | 128 | 5 | 0.262541 | 0.273808 | 0.304482 | — |
| persistent-control | 32 | 5 | 0.113816 | 0.18602 | 0.216612 | — |
| persistent-migration | 128 | 5 | 0.100576 | 0.107072 | 0.133964 | — |
| persistent-migration | 32 | 5 | 0.100822 | 0.110033 | 0.160691 | — |


## Interpretation and limits

The persistent-control arm consumed 695–756 evaluations, persistent migration 698–772, deterministic and deceptive arms exactly 1,000, consensus only 20–22 and standalone migration 20. Standalone migration ends at median Hamming distance zero in these configurations. These facts illustrate why differing work and different operators cannot be ranked as if they were equivalent optimization algorithms.

Lower score is better within the same objective. Different modes consume different work; transformations are not full GA runs. No formal effectiveness ranking or trap-island claim.

## Every configuration and observation

- [Final outcome for each individual seed/configuration](../research-evidence/studies/packed/final-per-configuration.csv)
- [Complete original CSV — all observations](../research-evidence/studies/packed/observations.csv)
- [Grouped descriptive statistics CSV](../research-evidence/studies/packed/group-summary.csv)
- [Exact original Java experimental harness](../research-evidence/studies/packed/Phase11Packed.java)

Source: `s1/evidence/fresh-java/base-Packed.csv` in the supplied Phase 11 archives. CSV SHA-256 `b8d35a0fbde8effd48f1755409340bdef515365896fd91e658b7482048424d2f`. This documentation edition analyzes archived results; it does not run a new study. See the [study register](10-scientific-study-register.md) for execution context and reproduction.

## Per-configuration results (complete final rows)

| mode | bits | seed | epoch | evaluations | unique | hamming | entropy | best | historical | stagnant |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| deterministic | 32 | 1 | 49 | 1000 | 16 | 0.098355263 | 0.220860786 | -32.0 | -32.0 | 7 |
| deterministic | 32 | 2 | 49 | 1000 | 17 | 0.082730263 | 0.208072651 | -32.0 | -32.0 | 14 |
| deterministic | 32 | 3 | 49 | 1000 | 20 | 0.109539474 | 0.254268336 | -32.0 | -32.0 | 4 |
| deterministic | 32 | 4 | 49 | 1000 | 18 | 0.108881579 | 0.236489723 | -31.0 | -31.0 | 10 |
| deterministic | 32 | 5 | 49 | 1000 | 18 | 0.099013158 | 0.222363729 | -32.0 | -32.0 | 16 |
| deterministic | 128 | 1 | 49 | 1000 | 20 | 0.206784539 | 0.438066514 | -105.0 | -105.0 | 1 |
| deterministic | 128 | 2 | 49 | 1000 | 20 | 0.179152961 | 0.379168000 | -110.0 | -110.0 | 0 |
| deterministic | 128 | 3 | 49 | 1000 | 20 | 0.210690789 | 0.436079384 | -110.0 | -110.0 | 1 |
| deterministic | 128 | 4 | 49 | 1000 | 20 | 0.209046053 | 0.449119354 | -107.0 | -107.0 | 0 |
| deterministic | 128 | 5 | 49 | 1000 | 20 | 0.204605263 | 0.430622966 | -104.0 | -104.0 | 2 |
| deceptive | 32 | 1 | 49 | 1000 | 20 | 0.299342105 | 0.637824588 | -30.0 | -30.0 | 17 |
| deceptive | 32 | 2 | 49 | 1000 | 20 | 0.339967105 | 0.671566741 | -29.0 | -29.0 | 0 |
| deceptive | 32 | 3 | 49 | 1000 | 19 | 0.433717105 | 0.856483820 | -29.0 | -29.0 | 5 |
| deceptive | 32 | 4 | 49 | 1000 | 18 | 0.206907895 | 0.443913834 | -28.0 | -28.0 | 8 |
| deceptive | 32 | 5 | 49 | 1000 | 19 | 0.209375000 | 0.417997324 | -27.0 | -27.0 | 3 |
| deceptive | 128 | 1 | 49 | 1000 | 20 | 0.319490132 | 0.641851043 | -91.0 | -91.0 | 1 |
| deceptive | 128 | 2 | 49 | 1000 | 20 | 0.297121711 | 0.602382150 | -87.0 | -87.0 | 6 |
| deceptive | 128 | 3 | 49 | 1000 | 20 | 0.287088816 | 0.594210961 | -89.0 | -89.0 | 3 |
| deceptive | 128 | 4 | 49 | 1000 | 20 | 0.299300987 | 0.606598574 | -88.0 | -88.0 | 2 |
| deceptive | 128 | 5 | 49 | 1000 | 20 | 0.168873355 | 0.359956778 | -88.0 | -88.0 | 5 |
| consensus | 32 | 1 | 49 | 21 | 20 | 0.491611842 | 0.950496027 | -23.0 | -23.0 | 49 |
| consensus | 32 | 2 | 49 | 20 | 20 | 0.504934211 | 0.970177813 | -22.0 | -22.0 | 49 |
| consensus | 32 | 3 | 49 | 20 | 20 | 0.495723684 | 0.957049428 | -23.0 | -23.0 | 49 |
| consensus | 32 | 4 | 49 | 20 | 20 | 0.488322368 | 0.946538348 | -23.0 | -23.0 | 49 |
| consensus | 32 | 5 | 49 | 22 | 20 | 0.499506579 | 0.962129552 | -20.0 | -20.0 | 49 |
| consensus | 128 | 1 | 49 | 20 | 20 | 0.500328947 | 0.963510823 | -73.0 | -73.0 | 49 |
| consensus | 128 | 2 | 49 | 20 | 20 | 0.494202303 | 0.954406460 | -77.0 | -77.0 | 49 |
| consensus | 128 | 3 | 49 | 20 | 20 | 0.495847039 | 0.957123254 | -76.0 | -76.0 | 49 |
| consensus | 128 | 4 | 49 | 20 | 20 | 0.503659539 | 0.968030340 | -74.0 | -74.0 | 49 |
| consensus | 128 | 5 | 49 | 20 | 20 | 0.500370066 | 0.963469355 | -77.0 | -77.0 | 49 |
| migration | 32 | 1 | 49 | 20 | 1 | 0.000000000 | 0.000000000 | -23.0 | -23.0 | 49 |
| migration | 32 | 2 | 49 | 20 | 1 | 0.000000000 | 0.000000000 | -22.0 | -22.0 | 49 |
| migration | 32 | 3 | 49 | 20 | 1 | 0.000000000 | 0.000000000 | -23.0 | -23.0 | 49 |
| migration | 32 | 4 | 49 | 20 | 1 | 0.000000000 | 0.000000000 | -23.0 | -23.0 | 49 |
| migration | 32 | 5 | 49 | 20 | 1 | 0.000000000 | 0.000000000 | -20.0 | -20.0 | 49 |
| migration | 128 | 1 | 49 | 20 | 1 | 0.000000000 | 0.000000000 | -73.0 | -73.0 | 49 |
| migration | 128 | 2 | 49 | 20 | 1 | 0.000000000 | 0.000000000 | -77.0 | -77.0 | 49 |
| migration | 128 | 3 | 49 | 20 | 1 | 0.000000000 | 0.000000000 | -76.0 | -76.0 | 49 |
| migration | 128 | 4 | 49 | 20 | 1 | 0.000000000 | 0.000000000 | -74.0 | -74.0 | 49 |
| migration | 128 | 5 | 49 | 20 | 1 | 0.000000000 | 0.000000000 | -77.0 | -77.0 | 49 |
| persistent-migration | 32 | 1 | 49 | 757 | 17 | 0.110032895 | 0.263188608 | -32.0 | -32.0 | 12 |
| persistent-migration | 32 | 2 | 49 | 709 | 13 | 0.105756579 | 0.263198860 | -32.0 | -32.0 | 23 |
| persistent-migration | 32 | 3 | 49 | 725 | 15 | 0.116776316 | 0.266994676 | -31.0 | -32.0 | 17 |
| persistent-migration | 32 | 4 | 49 | 715 | 20 | 0.160690789 | 0.367172680 | -32.0 | -32.0 | 5 |
| persistent-migration | 32 | 5 | 49 | 698 | 17 | 0.100822368 | 0.239384815 | -32.0 | -32.0 | 35 |
| persistent-migration | 128 | 1 | 49 | 751 | 20 | 0.105016447 | 0.223029155 | -111.0 | -111.0 | 1 |
| persistent-migration | 128 | 2 | 49 | 736 | 18 | 0.133963816 | 0.276512451 | -109.0 | -109.0 | 3 |
| persistent-migration | 128 | 3 | 49 | 772 | 19 | 0.127014803 | 0.275014931 | -108.0 | -108.0 | 7 |
| persistent-migration | 128 | 4 | 49 | 763 | 20 | 0.100575658 | 0.213148566 | -107.0 | -108.0 | 1 |
| persistent-migration | 128 | 5 | 49 | 719 | 18 | 0.107072368 | 0.223629835 | -108.0 | -108.0 | 2 |
| persistent-control | 32 | 1 | 49 | 751 | 18 | 0.216611842 | 0.472817120 | -30.0 | -31.0 | 11 |
| persistent-control | 32 | 2 | 49 | 709 | 14 | 0.176973684 | 0.398530234 | -31.0 | -32.0 | 10 |
| persistent-control | 32 | 3 | 49 | 713 | 16 | 0.186019737 | 0.406130115 | -30.0 | -32.0 | 7 |
| persistent-control | 32 | 4 | 49 | 708 | 20 | 0.203289474 | 0.431806557 | -30.0 | -31.0 | 29 |
| persistent-control | 32 | 5 | 49 | 695 | 17 | 0.113815789 | 0.258035056 | -31.0 | -31.0 | 9 |
| persistent-control | 128 | 1 | 49 | 735 | 20 | 0.291899671 | 0.589117218 | -103.0 | -103.0 | 6 |
| persistent-control | 128 | 2 | 49 | 709 | 18 | 0.265008224 | 0.536845818 | -106.0 | -106.0 | 0 |
| persistent-control | 128 | 3 | 49 | 749 | 19 | 0.273807566 | 0.553719877 | -104.0 | -104.0 | 0 |
| persistent-control | 128 | 4 | 49 | 756 | 20 | 0.304481908 | 0.617695999 | -100.0 | -100.0 | 2 |
| persistent-control | 128 | 5 | 49 | 724 | 19 | 0.262541118 | 0.541593857 | -105.0 | -105.0 | 2 |
