# Publication and adoption preparation — private working plan

[Home](../README.md) · [Future roadmap 09](future/09-adoption.md) · [Rights gate](future/01-rights-and-release.md)

## Positioning and audience

Working positioning: JSGA is a Java genetic algorithm library and educational research framework, preserving a GAucsd-derived packed-binary simulator and offering a separate native Java typed optimization API inspired by GAlib's extensibility. Its differentiators to demonstrate, not assert as unique: explicit evaluation accounting, scoped seeded reproducibility, supported checkpoint/restart, multiple representation families, interpretable diversity instrumentation and examples with independent oracles. Students need a learning path; researchers need raw evidence and limitations; Java developers need short runnable examples, contracts and dependency metadata; employers need an honest demonstration of engineering discipline.

## Public-facing materials (drafts, not authorized for posting)

README short description: Explore genetic algorithms in Java through binary and typed representations, configurable selection and replacement, reproducible examples and explicit evaluation accounting. Learn how to formulate a problem, choose domain-safe operators and evaluate outcomes.

Portfolio bullet: Developed and validated a Java genetic algorithm framework with configurable evolutionary strategies, typed optimization problems, deterministic fixtures, reproducibility checks, and API/user documentation. Distinguish the retained baseline from research-candidate results in any longer technical description. Do not advertise a certified speedup, production ETW support, or unrestricted original-C equivalence.

Technical article outline: formulation → binary and typed architecture → small exact TSP example → equal-budget policy comparison → diversity and premature convergence → supported checkpoint restart → limitations → reproducibility recipe. Use the actual example outputs and cite archived evidence. Academic outreach: prepare a one-page research abstract, reproducible bundle and a focused question for university evolutionary computation groups; evaluate venue fit and authorship before submitting. No submissions or messages have been sent.

## Distribution readiness and competitive research

Keep the package private while rights are unresolved. Before a release, resolve GAucsd distribution rights and attribution; confirm all third-party notices and licensing; approve exact source and artifact contents; check POM metadata, version, SCM, developer information, sources and JavaDoc artifacts, signatures and publishing namespace using current official Maven Central instructions at that time. Verify a clean external consumer. Do not upload private trace/log/evidence files. No registry account, domain, trademark, or GitHub Pages publication is assumed.

Competitive landscape to research after documentation: identify current Java evolutionary computation libraries (e.g. Jenetics, ECJ, jMetal) and compare version-pinned official docs using a consistent matrix (license, representations, objective direction, single/multiobjective scope, operator extensibility, reproducibility, documented persistence, examples, deployment). Do not claim JSGA is faster or more complete without comparative evidence. This list is a research queue, not a verified current feature comparison.

## Adoption and potential business models

After release approval, prioritize a good README, a 5-minute example, tutorial article, discoverable GitHub topics, issue templates and contribution guidelines, then an accurate LinkedIn update and résumé link. Seek feedback from Java developers and researchers. Measure downloads, meaningful issues, example usability feedback, contributors, citations and qualified inquiries at a monthly cadence; start from observed values rather than invented targets. Optional services: education, consulting, integration and support, subject to IP and demonstrated demand. Company formation, pricing and legal commitments are deferred. The immediate objective is documentation quality and a credible technical portfolio; no business activity is required for private acceptance.
