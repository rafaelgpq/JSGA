# Representation family comparison

[Research center](09-verification-research-center.md) · [All studies](10-scientific-study-register.md)

## Research question and method

Circular Euclidean permutation TSP, real-valued sphere and integer-assignment cycle graph coloring. Sizes 8, 16, 32; populations 20, 80; seeds 1–5. Tournament 3, crossover 0.9, mutation 1/size, 100 generations and 2,000 evaluation cap. Check finiteness, lower bound, independent score, initial-to-final improvement and exact replay.

## Observed results

90 unique configurations; 90 archived CSV rows. The last row per configuration is used for the final-state summary. The original file retains every observation. Counts are not independent replicates across study families or repeated replays. Hits use the documented tolerance rather than a termination label. A dash in the last column means no optimum-hit criterion was applied to that summary.

![Representation family comparison: final distributions by configuration group](../research-evidence/studies/families/group-distributions.svg)

| family | size | population | Runs | Minimum | Median | Maximum | Hits / rejections |
| --- | --- | --- | --- | --- | --- | --- | --- |
| integer-assignment | 16 | 20 | 5 | 4 | 4 | 4 | 0 |
| integer-assignment | 16 | 80 | 5 | 4 | 4 | 4 | 0 |
| integer-assignment | 32 | 20 | 5 | 4 | 4 | 4 | 0 |
| integer-assignment | 32 | 80 | 5 | 4 | 4 | 4 | 0 |
| integer-assignment | 8 | 20 | 5 | 3 | 3 | 4 | 0 |
| integer-assignment | 8 | 80 | 5 | 3 | 3 | 3 | 0 |
| permutation | 16 | 20 | 5 | 6.99326 | 7.74364 | 11.3087 | 0 |
| permutation | 16 | 80 | 5 | 6.24289 | 6.99326 | 9.15805 | 1 |
| permutation | 32 | 20 | 5 | 17.8461 | 19.6775 | 22.3436 | 0 |
| permutation | 32 | 80 | 5 | 16.59 | 17.7573 | 19.2222 | 0 |
| permutation | 8 | 20 | 5 | 6.12293 | 6.12293 | 6.12293 | 5 |
| permutation | 8 | 80 | 5 | 6.12293 | 6.12293 | 6.12293 | 5 |
| real-vector | 16 | 20 | 5 | 0.0113111 | 0.0177593 | 0.0967073 | 0 |
| real-vector | 16 | 80 | 5 | 0.0875341 | 0.140175 | 0.193911 | 0 |
| real-vector | 32 | 20 | 5 | 0.314771 | 0.406665 | 0.54067 | 0 |
| real-vector | 32 | 80 | 5 | 0.685376 | 1.09528 | 1.50615 | 0 |
| real-vector | 8 | 20 | 5 | 0.000665959 | 0.00177289 | 0.0041522 | 0 |
| real-vector | 8 | 80 | 5 | 0.00837495 | 0.0126833 | 0.0163211 | 0 |


## Interpretation and limits

With an absolute 1e-9 gap criterion, the circular TSP reached its known optimum in 11/30 configurations. All 30 TSP and all 30 sphere configurations improved strictly from initialization. Integer assignment improved strictly in 16/30. No sphere or integer-assignment result met the known optimum within the stated tolerance. The individual scores and gaps are essential: different objective scales cannot be pooled.

Lower raw objective is better within each problem. Known optima: TSP 2n sin(π/n), sphere 0, coloring 2. Never pool raw scores across different families; use absolute gap to known optimum with 1e-9 absolute tolerance for descriptive hit counts.

## Every configuration and observation

- [Final outcome for each individual seed/configuration](../research-evidence/studies/families/final-per-configuration.csv)
- [Complete original CSV — all observations](../research-evidence/studies/families/observations.csv)
- [Grouped descriptive statistics CSV](../research-evidence/studies/families/group-summary.csv)
- [Exact original Java experimental harness](../research-evidence/studies/families/Phase11Families.java)

Source: `s1/evidence/fresh-java/base-Families.csv` in the supplied Phase 11 archives. CSV SHA-256 `6396bc9293c58360a735e026f1b5d113081545c9dae0ef6150ac9165c1331efb`. This documentation edition analyzes archived results; it does not run a new study. See the [study register](10-scientific-study-register.md) for execution context and reproduction.

## Per-configuration results (complete final rows)

| family | size | population | seed | initial | final | optimum | evaluations | generations | termination |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| permutation | 8 | 20 | 1 | 8.5030205134196600 | 6.1229349178414360 | 6.1229349178414365 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 8 | 20 | 2 | 9.0888069510465660 | 6.1229349178414360 | 6.1229349178414365 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 8 | 20 | 3 | 10.171199151338960 | 6.1229349178414360 | 6.1229349178414365 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 8 | 20 | 4 | 8.5030205134196620 | 6.1229349178414365 | 6.1229349178414365 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 8 | 20 | 5 | 9.5854127137120530 | 6.1229349178414350 | 6.1229349178414365 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 8 | 80 | 1 | 8.5030205134196600 | 6.1229349178414350 | 6.1229349178414365 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 8 | 80 | 2 | 7.4206283131272660 | 6.1229349178414360 | 6.1229349178414365 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 8 | 80 | 3 | 8.2877193184262230 | 6.1229349178414350 | 6.1229349178414365 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 8 | 80 | 4 | 8.5030205134196620 | 6.1229349178414350 | 6.1229349178414365 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 8 | 80 | 5 | 9.0888069510465660 | 6.1229349178414350 | 6.1229349178414365 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 8 | 20 | 1 | 34.931165622587514 | 0.0017728895644852844 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 8 | 20 | 2 | 32.265665719352030 | 0.0015379690250033520 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 8 | 20 | 3 | 36.814583648187950 | 0.0021227777283477010 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 8 | 20 | 4 | 26.995884718653492 | 0.0041522026267756400 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 8 | 20 | 5 | 33.390475175519590 | 0.00066595906571730620 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 8 | 80 | 1 | 25.541212225002607 | 0.013211221242244437 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 8 | 80 | 2 | 17.718268224868890 | 0.016321069681924990 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 8 | 80 | 3 | 23.283399692010526 | 0.0097350226625836120 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 8 | 80 | 4 | 23.222176952080340 | 0.0083749462837632600 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 8 | 80 | 5 | 33.390475175519590 | 0.012683281974664565 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| integer-assignment | 8 | 20 | 1 | 12.000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 39 | 1 | SOLVED |
| integer-assignment | 8 | 20 | 2 | 4.0000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 20 | 0 | SOLVED |
| integer-assignment | 8 | 20 | 3 | 3.0000000000000000 | 3.0000000000000000 | 2.0000000000000000 | 20 | 0 | SOLVED |
| integer-assignment | 8 | 20 | 4 | 3.0000000000000000 | 3.0000000000000000 | 2.0000000000000000 | 20 | 0 | SOLVED |
| integer-assignment | 8 | 20 | 5 | 3.0000000000000000 | 3.0000000000000000 | 2.0000000000000000 | 20 | 0 | SOLVED |
| integer-assignment | 8 | 80 | 1 | 3.0000000000000000 | 3.0000000000000000 | 2.0000000000000000 | 80 | 0 | SOLVED |
| integer-assignment | 8 | 80 | 2 | 3.0000000000000000 | 3.0000000000000000 | 2.0000000000000000 | 80 | 0 | SOLVED |
| integer-assignment | 8 | 80 | 3 | 3.0000000000000000 | 3.0000000000000000 | 2.0000000000000000 | 80 | 0 | SOLVED |
| integer-assignment | 8 | 80 | 4 | 3.0000000000000000 | 3.0000000000000000 | 2.0000000000000000 | 80 | 0 | SOLVED |
| integer-assignment | 8 | 80 | 5 | 3.0000000000000000 | 3.0000000000000000 | 2.0000000000000000 | 80 | 0 | SOLVED |
| permutation | 16 | 20 | 1 | 17.949456905523345 | 11.308743506661783 | 6.2428903045161040 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 16 | 20 | 2 | 19.420189912560300 | 7.7436351873077960 | 6.2428903045161040 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 16 | 20 | 3 | 17.237639821713373 | 7.7436351873077960 | 6.2428903045161040 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 16 | 20 | 4 | 17.318206554059590 | 6.9932627459119505 | 6.2428903045161040 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 16 | 20 | 5 | 16.530813447091166 | 8.4351823899258460 | 6.2428903045161040 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 16 | 80 | 1 | 16.116522919752130 | 9.1580471464967360 | 6.2428903045161040 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 16 | 80 | 2 | 16.656428443758593 | 7.6848099485300020 | 6.2428903045161040 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 16 | 80 | 3 | 15.780365394613586 | 6.9932627459119480 | 6.2428903045161040 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 16 | 80 | 4 | 17.177848493923680 | 6.9932627459119490 | 6.2428903045161040 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 16 | 80 | 5 | 16.530813447091166 | 6.2428903045161060 | 6.2428903045161040 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 16 | 20 | 1 | 77.629554492082080 | 0.016228030151485738 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 16 | 20 | 2 | 89.055309828431000 | 0.011311099986998401 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 16 | 20 | 3 | 84.071975935325310 | 0.017759311283560786 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 16 | 20 | 4 | 68.232919458304900 | 0.096707255517616070 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 16 | 20 | 5 | 93.823144929469990 | 0.044302395417518400 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 16 | 80 | 1 | 77.629554492082080 | 0.087534081734261730 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 16 | 80 | 2 | 60.636109450747020 | 0.19391124839432922 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 16 | 80 | 3 | 72.294390013829570 | 0.099693773545968050 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 16 | 80 | 4 | 53.602670279998820 | 0.14017528541667537 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 16 | 80 | 5 | 62.784248469108455 | 0.14877299291175303 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| integer-assignment | 16 | 20 | 1 | 38.000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 39 | 1 | SOLVED |
| integer-assignment | 16 | 20 | 2 | 38.000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 96 | 4 | SOLVED |
| integer-assignment | 16 | 20 | 3 | 21.000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 58 | 2 | SOLVED |
| integer-assignment | 16 | 20 | 4 | 21.000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 58 | 2 | SOLVED |
| integer-assignment | 16 | 20 | 5 | 4.0000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 20 | 0 | SOLVED |
| integer-assignment | 16 | 80 | 1 | 4.0000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 80 | 0 | SOLVED |
| integer-assignment | 16 | 80 | 2 | 21.000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 159 | 1 | SOLVED |
| integer-assignment | 16 | 80 | 3 | 4.0000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 80 | 0 | SOLVED |
| integer-assignment | 16 | 80 | 4 | 4.0000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 80 | 0 | SOLVED |
| integer-assignment | 16 | 80 | 5 | 4.0000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 80 | 0 | SOLVED |
| permutation | 32 | 20 | 1 | 37.448352898077400 | 20.887424756931257 | 6.2730969810918790 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 32 | 20 | 2 | 37.946364700648350 | 18.692003631669827 | 6.2730969810918790 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 32 | 20 | 3 | 36.358395940449740 | 22.343597565504710 | 6.2730969810918790 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 32 | 20 | 4 | 35.984722430613590 | 17.846111277582303 | 6.2730969810918790 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 32 | 20 | 5 | 35.737494759442654 | 19.677548401071764 | 6.2730969810918790 | 1920 | 100 | GENERATION_LIMIT |
| permutation | 32 | 80 | 1 | 31.903948147146540 | 17.757290057944420 | 6.2730969810918790 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 32 | 80 | 2 | 34.992641885572745 | 17.780210099753972 | 6.2730969810918790 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 32 | 80 | 3 | 35.154172023088650 | 19.222153769481228 | 6.2730969810918790 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 32 | 80 | 4 | 35.984722430613590 | 16.630234997878070 | 6.2730969810918790 | 1976 | 24 | EVALUATION_BUDGET |
| permutation | 32 | 80 | 5 | 35.215792271795480 | 16.590014957643582 | 6.2730969810918790 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 32 | 20 | 1 | 210.75055316898693 | 0.40666541530377365 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 32 | 20 | 2 | 181.51619859837590 | 0.41261339666595287 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 32 | 20 | 3 | 187.45451521326302 | 0.54066987670705720 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 32 | 20 | 4 | 202.65702650717373 | 0.31477103670104833 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 32 | 20 | 5 | 225.91075746910852 | 0.39227406896792580 | 0.0000000000000000 | 1920 | 100 | GENERATION_LIMIT |
| real-vector | 32 | 80 | 1 | 183.41233175427740 | 1.3256267583917283 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 32 | 80 | 2 | 164.97323283631857 | 0.77676385043596800 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 32 | 80 | 3 | 185.68547708080484 | 0.68537595267950090 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 32 | 80 | 4 | 178.84823349801812 | 1.0952778329473180 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| real-vector | 32 | 80 | 5 | 155.19710920924660 | 1.5061460267369071 | 0.0000000000000000 | 1976 | 24 | EVALUATION_BUDGET |
| integer-assignment | 32 | 20 | 1 | 169.00000000000000 | 4.0000000000000000 | 2.0000000000000000 | 210 | 10 | SOLVED |
| integer-assignment | 32 | 20 | 2 | 136.00000000000000 | 4.0000000000000000 | 2.0000000000000000 | 229 | 11 | SOLVED |
| integer-assignment | 32 | 20 | 3 | 136.00000000000000 | 4.0000000000000000 | 2.0000000000000000 | 77 | 3 | SOLVED |
| integer-assignment | 32 | 20 | 4 | 136.00000000000000 | 4.0000000000000000 | 2.0000000000000000 | 248 | 12 | SOLVED |
| integer-assignment | 32 | 20 | 5 | 37.000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 115 | 5 | SOLVED |
| integer-assignment | 32 | 80 | 1 | 136.00000000000000 | 4.0000000000000000 | 2.0000000000000000 | 633 | 7 | SOLVED |
| integer-assignment | 32 | 80 | 2 | 103.00000000000000 | 4.0000000000000000 | 2.0000000000000000 | 712 | 8 | SOLVED |
| integer-assignment | 32 | 80 | 3 | 103.00000000000000 | 4.0000000000000000 | 2.0000000000000000 | 791 | 9 | SOLVED |
| integer-assignment | 32 | 80 | 4 | 70.000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 633 | 7 | SOLVED |
| integer-assignment | 32 | 80 | 5 | 37.000000000000000 | 4.0000000000000000 | 2.0000000000000000 | 949 | 11 | SOLVED |
