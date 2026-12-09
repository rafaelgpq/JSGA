# Persistent-island restart and robustness

[Research center](09-verification-research-center.md) · [All studies](10-scientific-study-register.md)

## Research question and method

MaxOnes populations 33/129/257, lengths 31/129/513, island counts 3/8, migration 0/2 every 5 epochs, seeds 2026–2061. 100 epochs; compare uninterrupted and resumed checkpoint bytes at 0,17,34,51,68,85,100. Validate partitions, independently calculated score, aggregate counters; truncate final checkpoint and require rejection.

## Observed results

36 unique configurations; 36 archived CSV rows. The last row per configuration is used for the final-state summary. The original file retains every observation. Counts are not independent replicates across study families or repeated replays. Hits/rejections counts rejected truncated checkpoints.

![Persistent-island restart and robustness: final distributions by configuration group](../research-evidence/studies/restart/group-distributions.svg)

| population | length | islands | migration | Runs | Minimum | Median | Maximum | Hits / rejections |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 129 | 129 | 3 | 0 | 1 | 10251 | 10251 | 10251 | 1 |
| 129 | 129 | 3 | 2 | 1 | 10097 | 10097 | 10097 | 1 |
| 129 | 129 | 8 | 0 | 1 | 11218 | 11218 | 11218 | 1 |
| 129 | 129 | 8 | 2 | 1 | 11240 | 11240 | 11240 | 1 |
| 129 | 31 | 3 | 0 | 1 | 4035 | 4035 | 4035 | 1 |
| 129 | 31 | 3 | 2 | 1 | 3978 | 3978 | 3978 | 1 |
| 129 | 31 | 8 | 0 | 1 | 4311 | 4311 | 4311 | 1 |
| 129 | 31 | 8 | 2 | 1 | 4172 | 4172 | 4172 | 1 |
| 129 | 513 | 3 | 0 | 1 | 13001 | 13001 | 13001 | 1 |
| 129 | 513 | 3 | 2 | 1 | 13000 | 13000 | 13000 | 1 |
| 129 | 513 | 8 | 0 | 1 | 13000 | 13000 | 13000 | 1 |
| 129 | 513 | 8 | 2 | 1 | 13006 | 13006 | 13006 | 1 |
| 257 | 129 | 3 | 0 | 1 | 20183 | 20183 | 20183 | 1 |
| 257 | 129 | 3 | 2 | 1 | 19872 | 19872 | 19872 | 1 |
| 257 | 129 | 8 | 0 | 1 | 21031 | 21031 | 21031 | 1 |
| 257 | 129 | 8 | 2 | 1 | 20655 | 20655 | 20655 | 1 |
| 257 | 31 | 3 | 0 | 1 | 7753 | 7753 | 7753 | 1 |
| 257 | 31 | 3 | 2 | 1 | 7694 | 7694 | 7694 | 1 |
| 257 | 31 | 8 | 0 | 1 | 8046 | 8046 | 8046 | 1 |
| 257 | 31 | 8 | 2 | 1 | 7795 | 7795 | 7795 | 1 |
| 257 | 513 | 3 | 0 | 1 | 25903 | 25903 | 25903 | 1 |
| 257 | 513 | 3 | 2 | 1 | 25896 | 25896 | 25896 | 1 |
| 257 | 513 | 8 | 0 | 1 | 25904 | 25904 | 25904 | 1 |
| 257 | 513 | 8 | 2 | 1 | 25903 | 25903 | 25903 | 1 |
| 33 | 129 | 3 | 0 | 1 | 2781 | 2781 | 2781 | 1 |
| 33 | 129 | 3 | 2 | 1 | 2879 | 2879 | 2879 | 1 |
| 33 | 129 | 8 | 0 | 1 | 2890 | 2890 | 2890 | 1 |
| 33 | 129 | 8 | 2 | 1 | 2852 | 2852 | 2852 | 1 |
| 33 | 31 | 3 | 0 | 1 | 1141 | 1141 | 1141 | 1 |
| 33 | 31 | 3 | 2 | 1 | 1030 | 1030 | 1030 | 1 |
| 33 | 31 | 8 | 0 | 1 | 1622 | 1622 | 1622 | 1 |
| 33 | 31 | 8 | 2 | 1 | 1734 | 1734 | 1734 | 1 |
| 33 | 513 | 3 | 0 | 1 | 3324 | 3324 | 3324 | 1 |
| 33 | 513 | 3 | 2 | 1 | 3327 | 3327 | 3327 | 1 |
| 33 | 513 | 8 | 0 | 1 | 3323 | 3323 | 3323 | 1 |
| 33 | 513 | 8 | 2 | 1 | 3325 | 3325 | 3325 | 1 |


## Interpretation and limits

All 36 truncation checks passed and the uninterrupted runs used 358,172 objective evaluations. Seventeen of 36 final runs reached the known MaxOnes optimum. Optimality was not an acceptance requirement for the restart test: the target was identical checkpoints, exact accounting and correct rejection of invalid input.

252 exact checkpoint comparisons, 36 truncations rejected, 358,172 objective calls in uninterrupted runs. Functional robustness across sizes, not runtime/memory scaling or fixed-budget effectiveness.

## Every configuration and observation

- [Final outcome for each individual seed/configuration](../research-evidence/studies/restart/final-per-configuration.csv)
- [Complete original CSV — all observations](../research-evidence/studies/restart/observations.csv)
- [Grouped descriptive statistics CSV](../research-evidence/studies/restart/group-summary.csv)
- [Exact original Java experimental harness](../research-evidence/studies/restart/IslandRestartAudit.java)

Source: `s2/evidence/restart.csv` in the supplied Phase 11 archives. CSV SHA-256 `4fb87ff1b137284ea37f0d960853108c683e86d0f531b161a3a007084e94fdd4`. This documentation edition analyzes archived results; it does not run a new study. See the [study register](10-scientific-study-register.md) for execution context and reproduction.

## Per-configuration results (complete final rows)

| population | length | islands | seed | migration | epochs | evaluations | best | checkpoint_sha256 | corruption_rejected |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 33 | 31 | 3 | 2026 | 0 | 100 | 1141 | -31 | 1e0fbac7b88d0be845b2548b00f5816f18600ea92dee29770a8f22fe509bcb4a | true |
| 33 | 31 | 3 | 2027 | 2 | 100 | 1030 | -31 | b58270be8cc042c3d46700e57cdaa3870b3134aa0dad026e97bdc5f107d11ad6 | true |
| 33 | 31 | 8 | 2028 | 0 | 100 | 1622 | -27 | 67019280a4a40e619fd30501065c590bc30bd76cb2568bdfc83be6fed2081040 | true |
| 33 | 31 | 8 | 2029 | 2 | 100 | 1734 | -30 | f4b1e478d9d42e652a1f680e0a1be5ebe97d31ccce205f4f55044fbf7a41f7a0 | true |
| 33 | 129 | 3 | 2030 | 0 | 100 | 2781 | -122 | e57cf4dd1cdc5c54474a82441bfa03b32cbedc9815487a6ea4939c18404c2d6c | true |
| 33 | 129 | 3 | 2031 | 2 | 100 | 2879 | -127 | 5eaabbcaa787bb942ceb5e496a59ec033269bc90770e31f5d88e750ea1f6c5ae | true |
| 33 | 129 | 8 | 2032 | 0 | 100 | 2890 | -103 | b117e87bcb16cc38697cf4169846b7570705b23c0646f9ce3c354236c38d56b3 | true |
| 33 | 129 | 8 | 2033 | 2 | 100 | 2852 | -105 | 7dc3f10f42c46e2595ce9132cce75d356eba92a509c2ee611ad303de749c5d7a | true |
| 33 | 513 | 3 | 2034 | 0 | 100 | 3324 | -376 | 7fa485d6e4e10422d69ab5d0df6d9f376b0274a67cb4333f803bf7ef42182360 | true |
| 33 | 513 | 3 | 2035 | 2 | 100 | 3327 | -402 | e3ecbea8dd8304afc75c29beffc2ada533db2e2d084a704071067760e8caf760 | true |
| 33 | 513 | 8 | 2036 | 0 | 100 | 3323 | -341 | f1251c215f692c0bf2d3b0c1bf51a2de2cbfa912a707447462451536f699e063 | true |
| 33 | 513 | 8 | 2037 | 2 | 100 | 3325 | -344 | b93296fa8ecf9bdc5fab4e21286b065293a67b36603dd9c9c87180c47d6ce077 | true |
| 129 | 31 | 3 | 2038 | 0 | 100 | 4035 | -31 | 460a5dccbe083bf2a28b643461c47f1341b293bc5b3c12f84dd79dd43ddb537b | true |
| 129 | 31 | 3 | 2039 | 2 | 100 | 3978 | -31 | 29495ddba781c240db9e9b685edebb65cb609c239e20b1ff0a3c43c2bb9927f7 | true |
| 129 | 31 | 8 | 2040 | 0 | 100 | 4311 | -31 | 88263aac6a6a643067ca8606ba36ccf86218ce2de8233635829ead0fa5006ef6 | true |
| 129 | 31 | 8 | 2041 | 2 | 100 | 4172 | -31 | af46fcb0c6e7915eb002033586501eb85fe714520d541adcd676953dab575130 | true |
| 129 | 129 | 3 | 2042 | 0 | 100 | 10251 | -129 | 88e949f323af7024bd8a2152d3b14cd2de2ad785884353a8dbaa2f4ce98c3a1d | true |
| 129 | 129 | 3 | 2043 | 2 | 100 | 10097 | -129 | 998050beaeb5a0424182367a8ae4dd394741816809fda2a1a854428fba03df33 | true |
| 129 | 129 | 8 | 2044 | 0 | 100 | 11218 | -128 | 30003de416b0360871b930a87bfb224dc44880dbc092649e3a1859d5591332d3 | true |
| 129 | 129 | 8 | 2045 | 2 | 100 | 11240 | -129 | 6dd769f42d4f76e15b301cb9198eae6bceb3fea983070246acc720f7431f6bd7 | true |
| 129 | 513 | 3 | 2046 | 0 | 100 | 13001 | -451 | af40230be351214aa71c8a78c35f6df0addcc4b66772e0b77e4b3d880c2a0d1f | true |
| 129 | 513 | 3 | 2047 | 2 | 100 | 13000 | -475 | fcc1c50455884036912fabfec7faa028cfd2d9fb90ccaf91573a5eae1043f12a | true |
| 129 | 513 | 8 | 2048 | 0 | 100 | 13000 | -417 | 152e0318c643f391a5888e9170ab947eea002c4305ea899dab72aa0508b98094 | true |
| 129 | 513 | 8 | 2049 | 2 | 100 | 13006 | -431 | a5439128a9d90039dfd93b6b5124e1a2f88bb20bce0f7835f5ea69eb39c2f70e | true |
| 257 | 31 | 3 | 2050 | 0 | 100 | 7753 | -31 | dfbf0a1dd4edaa121a137af37a6af39c2e5b05b079bafd3ca9504a5f17d990ae | true |
| 257 | 31 | 3 | 2051 | 2 | 100 | 7694 | -31 | 6ba9538267ec8cc669d301426d30202257fe021acc99130cd7f65593e9f5c88b | true |
| 257 | 31 | 8 | 2052 | 0 | 100 | 8046 | -31 | 0cc582fc05072aec789963496960e54a483beea7660712deb6f01af456fb2b7b | true |
| 257 | 31 | 8 | 2053 | 2 | 100 | 7795 | -31 | 1c2d3ec63c3f5a5dfa6ceff2ddfb3b56f809d8d9f2d197bec44a4e94bc71348e | true |
| 257 | 129 | 3 | 2054 | 0 | 100 | 20183 | -129 | 1697cafc63b9757961fb42f2731d8452632ff7bd99ab13ef6c1a232925af642d | true |
| 257 | 129 | 3 | 2055 | 2 | 100 | 19872 | -129 | 52d691d87012b66ffd868f08c52b89d072a43b84734ab1547b3d1937b13c4e18 | true |
| 257 | 129 | 8 | 2056 | 0 | 100 | 21031 | -129 | 2f9ac21257426b292fcb372cbf224189a4cae368fb598d7656d30f4b26027628 | true |
| 257 | 129 | 8 | 2057 | 2 | 100 | 20655 | -129 | e7473fc8cae84397501eb182a01e85545c2c1eab733fa753cd25e1bf136ccb6b | true |
| 257 | 513 | 3 | 2058 | 0 | 100 | 25903 | -481 | 7900b975cf32bb404ba4d79b6b6bdda79e358d2042511104f32741292e68c0d6 | true |
| 257 | 513 | 3 | 2059 | 2 | 100 | 25896 | -497 | 1c59e2c38d598284791616b2f62e0637df27800c5053ded737bef3911d07f690 | true |
| 257 | 513 | 8 | 2060 | 0 | 100 | 25904 | -449 | 23443aeaf4beb34624a9459a763949fcba48a566ad549b56af62352bb5a92787 | true |
| 257 | 513 | 8 | 2061 | 2 | 100 | 25903 | -463 | 1dd7a87f9d99d5c45fb207b8610243d4201d72feb7cae0a652ac57aeac5180af | true |
