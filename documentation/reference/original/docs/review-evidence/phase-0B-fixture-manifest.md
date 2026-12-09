# Phase 0B Fixture Manifest (R8B)

## Fixture

- Path: `src/test/resources/gaucsd/golden-run-sphere-seed-42.txt`
- Byte size: 1315
- SHA-256 (bytes as stored): `9db61b692b159f549ef556834a5589e33ecc497928fbea032de98d847470e867`

Byte hashing differs from the test's comparison. `GoldenRunSphereTest` normalizes line endings (CRLF to LF) before comparing. The fixture bytes are not changed by R8B.

## Configuration captured by the fixture

- Selection: Rank
- Seed: 42
- Population: four individuals
- Genes: 13-bit
- Snapshots: 0, 1, 2
- Gap: 0.25
- Mutation rate: 0.01
- Crossover rate: 0
- Elitism and DPE: enabled

## Locale comparison

`GoldenRunSphereTest#goldenRunProducesExactFixtureOutputInUsAndGermanLocales` asserts that the complete output is identical under US and German JVM defaults and matches the fixture after line-ending normalization. This covers only that one configuration; the German locale is a hostile regression environment, not an alternative output format.

## Source manifest reference

The source-input manifest is `docs/review-evidence/phase-0B-source-manifest.txt`, SHA-256 `3559357d07d275ac69095c02f26f7bf59a47f89f9890a1a15f6a20c94c8a7fd4`.
