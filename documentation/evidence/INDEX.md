# Documentation Step 1 evidence

[Home](../README.md) · [Maintainer evidence index](../maintainer/EVIDENCE-INDEX.md)

- [Verification summary](step1-verification.json) — actual standalone compilation, examples, source hashes and baseline doclint preflight.
- [Catalog data](catalog-results.tsv) and [complete catalog output](catalog-all.txt) — 15 bundled problems, seed 12345, 80 individuals, 150-generation cap, 3-way tournament, crossover 0.9, mutation 0.04. Runs stop earlier if solved.
- [OneMax API](FirstOptimization.txt), [custom MAX objective](CustomIntegerProblem.txt), [budget/observer](BudgetAndObserver.txt), [real-vector family](RealVectorFamilyExample.txt), [integer-assignment family](IntegerAssignmentFamilyExample.txt), [packed OneMax](packed-onemax.txt), [persistent islands](persistent-islands.txt).
- [Example runner log](example-runner.log) — independently executed all eight output-producing commands after compiling five examples. Seven repeated output files were byte-identical. The packed output differed only in presentation glyphs (`?` vs actual emoji for headings); all other bytes match after replacing exactly those glyphs. The initial and rerun logs are preserved separately. Platform encoding is an explicit documentation concern, not a GA behavior discrepancy.
- [Baseline private JavaDoc warnings](javadoc-baseline.log) — JDK 21, `-private -Xdoclint:all -Xmaxwarns 10000`, exit 0, 1,156 warnings, zero errors. This is a starting inventory of emitted warnings, not a count of unique missing declarations or completed documentation.
- [Frozen core manifest](frozen-core-manifest.json), [input hashes](input-archive-hashes.json), [Phase 11 consolidation receipt](phase11-consolidation-receipt.json), [Step 2 audit](JSGA-P11-STEP2-INDEPENDENT-AUDIT.json), [final acceptance](JSGA-P11-FINAL-INDEPENDENT-ACCEPTANCE.json).

The JAR for these documentation checks was compiled from the archived frozen source with `javac --release 17 -encoding UTF-8`, then assembled with `jar --create`; it was not a fresh Maven-produced release artifact. All official Maven, coverage, site, anchor and full declaration-documentation gates remain for later steps. No production files, Git references or native settings were changed.

Final independent documentation example rerun under `LC_ALL=C.UTF-8`: [log](final-example-check.log). All eight commands passed; six outputs were byte-identical to the initial capture, packed OneMax matched the UTF-8 replay, and the integer assignment example differed only in its printed locale label (`en_US` vs `en`), with all substantive lines identical. [Locale replay](IntegerAssignmentFamilyExample-locale-replay.txt).
