# Phase 8 — consumer-backed real-vector consolidation

## Decision and current packet

Phase 7 is accepted and closed at `1d1e383aa24ddf0467cabce40e41c51be95021b8`; Phase 6 remains closed. The authoritative continuation specification, section15, lists real vectors first for continuous functions and neural-network weights. P8-A accepts that family for bounded investigation and adds an exact consumer-behavior baseline before any new runtime type or migration. Other representation families remain decision-gated; this is not permission to add a catalog.

Current authentic consumers are ContinuousFunctionProblem and NeuralNetworkWeightProblem. Both already expose OptimizationProblem<List<Double>> and run through the accepted typed runner, four prepared selectors and replacement policies. A finite immutable vector could make ownership/coordinate validity explicit and avoid treating arbitrary lists as genomes. That is a potential API benefit, not a measured allocation/performance claim. P8-A introduces no RealVector, domain abstraction, operator or adapter and changes no existing production behavior.

## Existing consumer contracts, characterized through public APIs

| Concern | ContinuousFunctionProblem | NeuralNetworkWeightProblem |
| --- | --- | --- |
| Shape | Positive configured dimensions | I*H+H+H*O+O; checked long count before int conversion |
| Initialization | One double per coordinate, minimum+u*(maximum-minimum) | One double per weight, u*2-1 |
| Accepted objective input | Exact shape, nonnull finite values within inclusive configured bounds | Exact shape, nonnull finite weights; no [-5,5] evaluator restriction |
| Crossover | Independent arithmetic alpha per coordinate; configured clamp | Independent arithmetic alpha per coordinate; no mutation clamp |
| Mutation | Gate per coordinate, Gaussian only if gate<rate; range*0.1 scale and configured clamp | Gate per weight, Gaussian only if gate<rate; 0.25 scale and [-5,5] clamp |
| Zero mutation rate | Still draws every gate; no Gaussian | Still draws every gate and clamps even already finite out-of-range input weights |
| Ownership | Fresh unmodifiable output lists; parents unchanged | Fresh unmodifiable output lists; parents and copied training data unchanged |
| Raw objective / direction | Sphere, Rastrigin, Rosenbrock; MINIMIZE | Dense tanh-hidden/logistic-output training MSE; MINIMIZE |
| Solved | Sphere only, fitness<=1e-8 | Inherited false, even at zero |

These are deliberately different ranges: neural initialization, evaluator validity and mutation projection must not be conflated into a single allele-bound assertion. A future typed adapter must preserve the chosen compatibility contract or explicitly document an opt-in difference. The flat neural order is input-major I*H weights, H hidden biases, hidden-major H*O weights and O output biases; MSE divides by sampleCount*outputCount.

## New baseline evidence and independent oracles

RealVectorConsumerContractTest contains18 retained methods. Scripted Random overrides double/Gaussian draws and rejects inherited RNG methods, so exact vectors, per-coordinate gates, conditional Gaussian ordering, strict gate equality, rate0/rate1 behavior, scaling and clamps are asserted without probabilistic claims. It also checks invalid parents/mutants fail before any draw, returned-list immutability and parent/training-data ownership. Existing catalog and runner tests remain unchanged.

Handwritten raw-score fixtures include Sphere([1,-2])=5, Rastrigin([1,0])=1, Rosenbrock([0,0])=1, the zero-term single-coordinate Rosenbrock case, and zero-network MSE=.0625 for targets .25/.75. A separate nonzero I=H=O=2 fixture uses weights [1,2,3,4,.5,-.5,.25,-.75,1.5,-2,.1,.2], inputs [[.5,-1],[-.25,.75]] and targets [[.2,.8],[.6,.1]]. Expanding the four predictions independently gives MSE .0225477855814967 (absolute tolerance1e-15), exercising actual offsets and averaging rather than recomputing the production loop as the oracle.

The two runner methods cover128 observed/unobserved replay pairs: three continuous functions plus one neural fixture, four selectors, generational E=0/1/2 or one-child steady-state, and seeds42/773. They compare complete direct evaluation vectors/scores, result/termination, fresh stream identity and nextLong, G+1 observations and actual call counts. N=6 and cap13 demonstrate policy-dependent complete-batch remainders. This is correctness/reproducibility evidence, not an optimizer quality or speed comparison.

## Next design boundaries — proposed, not implemented here

1. Define the smallest immutable finite-vector value with defensive array/list conversion, no objective/RNG/domain state and explicit length/signed-zero/equality behavior. A coordinate serialization round-trip is not generic runner checkpoint support. Do not add convenience methods without a real caller.
2. Keep structural finite-vector validity separate from consumer dimensions, permitted bounds, initialization intervals and mutation projection. In particular, do not silently impose [-5,5] on the neural evaluator or change its [-1,1] initializer.
3. Define a bounded real domain/operator only for an actual consumer. Validate incompatible parents before any draw, preserve supplied RNG ownership, specify numeric overflow/finite-range constraints and do not substitute FMA/reordered arithmetic or a rate-zero short circuit into a compatibility path without explicit evidence.
4. Add one opt-in typed continuous adapter with the smallest initializer/arithmetic-crossover/Gaussian-mutation slice, verify against this baseline, then reuse justified pieces in a second real neural consumer. Existing List<Double> APIs, catalog defaults and seeded examples stay available.
5. Verify invariants, ownership, exact scripts, seeded parity where claimed, conversion/codec boundaries and integration before family completion. Any benchmark must predeclare seeds and report direct objective work plus hidden work/time fairly. No blanket speedup, JVM runtime certification, engine/C/GAlib equivalence or generic persistence claim follows from a value type.

P8-A intentionally does not certify the entire floating-point input domain. Existing continuous endpoints may be finite while their span or objective arithmetic overflows. Mutation methods are not a new public rate-validation contract for arbitrary invalid rates, and null-RNG errors are not normalized here. These are explicit future numeric/API decisions; do not enshrine unsupported extremes as valid new-domain behavior or fix unrelated production code inside this test/document packet. A genuine defect blocking the declared ordinary fixtures requires diagnosis and a separately scoped decision, not weakened assertions.

## Packet sequence and remaining work

| Step | Status / outcome |
| --- | --- |
| P8-A | Current consumer characterization and design decision; production untouched; submit for review |
| P8-B | Next after A review: smallest real-vector/domain and first opt-in continuous-consumer slice; exact scope may be split before implementation |
| Real-vector follow-up | Second real consumer reuse, conversion/codec decision, examples, fair benchmark evidence and per-family review |
| Other Phase8 families | Decision-gated individually; binary/Boolean, integer, subset and tree candidates are not automatically approved |
| Phases9–11 | Diversity/islands, release readiness/runtime certification, measured optimization remain |

Phase8 stays open. Do not start B, migrate either existing consumer, change the runner or binary engine, add server/PSGA code, redesign persistence, benchmark for marketing claims or self-close the real-vector family in this packet.
