# Glossary

[Home](../README.md) · [Concepts](02-user-guide.md)

| Term | Meaning in this documentation |
|---|---|
| Allele, locus | Value at a genome position; the position itself. |
| Chromosome/genome | Encoded candidate; a packed bit array or other domain representation. |
| Phenotype | Decoded or interpreted candidate in the problem domain. |
| Population | Collection of candidate slots, potentially repeated. |
| Fitness/objective | Evaluated score; distinguish raw objective from adjusted selection score. |
| Feasibility | Satisfaction of constraints independently of how attractive a score is. |
| Selection pressure | Extent to which better candidates are preferentially chosen. |
| Crossover/recombination | Construct offspring using parental information. |
| Mutation | Stochastic alteration of a candidate. |
| Elitism | Retention of selected high-quality parent slots. |
| Replacement | Choice of next population from evaluated candidates. |
| Generation gap | Packed fraction determining number of replaced slots. |
| Steady state | Here, evaluate one child and replace first worst only if strictly better. |
| Schema | Bit pattern with fixed and unspecified positions. |
| DPE | Dynamic Parameter Encoding, adaptive decoding of encoded parameter segments. |
| Gray code | Ordering where consecutive integer encodings differ by one bit. |
| Hamming distance | Number of differing positions between equal-length strings. |
| Entropy | Here, binary marginal variation averaged over loci, not joint genome entropy. |
| Niching / fitness sharing | Reduce the dominance of crowded regions using similarity. |
| Consensus replacement | Replace genomes too similar to majority genome; legacy crowding alias. |
| Deterministic crowding | Parent/child pairing by distance with strict competitive replacement. |
| Deme/island | Local population; persistent islands retain independent populations and RNGs. |
| Migration | Transfer candidate copies across island boundaries. |
| Premature convergence | Loss of useful variation before satisfactory solution quality. |
| Deceptive trap | Objective deliberately rewarding partial patterns away from a global optimum. |
| RNG / seed | Pseudorandom generator and initial state input; full replay needs more than seed alone. |
| Trial / direct evaluation | Packed and typed accounting terms; not interchangeable. |
| Checkpoint | Serialized supported state at a boundary, not a guarantee of arbitrary resume. |
| Golden fixture | Preserved expected output used to detect unintended behavioral changes. |
| Characterization test | Documents observed behavior without proving original-C equivalence. |
| Doclint | JDK tool validation of documentation syntax and references. |
| ETW / IRP | Event Tracing for Windows / I/O request packet; private measurement research, not supported JSGA features. |
| QGISE | Authoritative definition not supplied in reviewed material; intentionally left undefined. |
