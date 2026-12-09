# JSGA visual documentation edition

**By Rafael Padron**

Start at [the local documentation portal](../site/index.html), then explore [the visual atlas](../site/visual-atlas.html). Extract the entire ZIP before opening either HTML file. No web server, external service, CDN, API key, installation or network connection is required for reading. The theme, fonts (system fonts), search index, charts and scripts are local. Both API editions retain standard JavaDoc navigation and search and receive a compatible visual overlay. Portal light/dark mode does not change the separate standard JavaDoc edition. On a narrow viewport, use Menu to expand navigation. Code blocks offer Copy; when clipboard APIs are unavailable, the button selects the code for manual copying. Search operates over guide/maintainer pages, with separate JavaDoc member search.

This is the private documentation working edition of the retained implementation. The byline identifies the JSGA documentation/project presentation; it does not replace upstream attribution, establish rights to GAucsd-derived material or remove the outstanding rights gate. All original Java sources, test/helper sources, original reference documents, and experimental evidence from Step 3 remain preserved.

## Figures and provenance

| Figure | Source and interpretation |
|---|---|
| [Evolution cycle](../site/assets/evolution-cycle.svg) | Conceptual diagram of initialization, evaluation, selection, variation and replacement; see the user guide. |
| [Architecture](../site/assets/architecture.svg) | Conceptual two-engine diagram; see the architecture guide. |
| [Binary entropy](../site/assets/binary-entropy.svg) | Analytic entropy function, not an empirical benchmark. |
| [Evaluation ledger](../site/assets/evaluation-ledger.svg) | [BudgetAndObserver output](evidence/step2/examples/BudgetAndObserver.txt); raw objective at each observed evaluation count. |
| [Replacement policies](../site/assets/policy-comparison.svg) | [PolicyComparison output](evidence/step2/examples/PolicyComparison.txt); three illustrative matched-budget seeds. |
| [TSP tour](../site/assets/tsp-tour.svg) | [PermutationTour output](evidence/step2/examples/PermutationTour.txt); four-city unit square, known optimum. |
| [Restart](../site/assets/restart.svg) | [Restart verification](evidence/step2/restart/verification.json); conceptual timeline of the actual supported fixture. |
| [Packed diversity](../site/assets/packed-diversity.svg) | [Archived CSV](design-data/packed-diagnostics.csv), 128 bits, median over five seeds for each mode and epoch. Objective work per epoch may differ. |
| [Deceptive-trap success](../site/assets/trap-success.svg) | [Archived CSV](design-data/deceptive-trap.csv), 20 bits, population 64, budget 4,096, 10 seeds per policy; count best_ever=0. |
| [Deceptive-trap diversity](../site/assets/trap-diversity.svg) | Same archived CSV, 80 bits, population 64, budget 4,096, final normalized Hamming distance per seed and median. |

The decorative hero motif is not an empirical result. No new algorithm experiments were performed to create this edition. Do not interpret the exploratory plots as a universal ranking, speedup, or native Windows qualification. The historical raw CSVs come unchanged from `JSGA-P11-FINAL-STEP1-CONSOLIDATED.zip` member `evidence/fresh-java/base-Packed.csv` and `JSGA-P11-FINAL-STEP2-VERIFICATION.zip` member `evidence/trap.csv`, respectively.

## Rebuild in a private scratch copy

For editing the Markdown-to-HTML output, the original build requires Python 3, mistune 3 and beautifulsoup4. For regenerating vector figures, matplotlib is additionally required. These dependencies are build-time only. Do not modify the live Git repository with this snapshot.

```sh
python3 documentation/tools/design-assets/generate_figures.py
python3 documentation/tools/build_site.py
```

The portal builder now invokes `enhance_site.py` to apply the visual design after generating the base pages. For a freshly generated JavaDoc tree, rerun the portal builder to add the JavaDoc styling and byline. CSS and UI source are in `documentation/tools/design-assets/`. The packaged figures are generated SVGs, and captions link directly to their underlying data or documentation. The packaged SHA-256 manifest covers the delivered edition; rebuilding changes generated assets and requires a new reviewed manifest.

## Acceptance boundaries

This is a design revision, not final Phase 12 technical acceptance. Full editorial review, Maven-backed verification, test-scope JavaDoc, interactive browser smoke testing on the user's system, and a separately authorized documentation checkpoint remain open. No production behavior, Git references or public release permissions were modified. The build environment prevented local file/localhost browser navigation; browser rendering and user-interface behavior must be checked locally. Static link and anchor checks, JavaScript syntax checks, SVG render checks, file-integrity checks and archived data provenance checks are recorded in `evidence/design-verification.json`.
