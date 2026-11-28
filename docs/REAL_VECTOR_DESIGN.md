# Phase 8 — consumer-backed real-vector consolidation

## Accepted P8-A decision and characterization

Phase 7 is accepted and closed at `1d1e383aa24ddf0467cabce40e41c51be95021b8`; Phase 6 remains closed. The authoritative continuation specification, section15, lists real vectors first for continuous functions and neural-network weights. P8-A accepts that family for bounded investigation and adds an exact consumer-behavior baseline before any new runtime type or migration. Other representation families remain decision-gated; this is not permission to add a catalog.

Current authentic consumers are ContinuousFunctionProblem and NeuralNetworkWeightProblem. Both already expose OptimizationProblem<List<Double>> and run through the accepted typed runner, four prepared selectors and replacement policies. A finite immutable vector could make ownership/coordinate validity explicit and avoid treating arbitrary lists as genomes. That is a potential API benefit, not a measured allocation/performance claim. P8-A introduced no RealVector, domain abstraction, operator or adapter and changed no existing production behavior. P8-B below adds the first opt-in value/continuous bridge, with all legacy consumers preserved.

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

## Accepted P8-A baseline evidence and independent oracles

RealVectorConsumerContractTest contains18 retained methods. Scripted Random overrides double/Gaussian draws and rejects inherited RNG methods, so exact vectors, per-coordinate gates, conditional Gaussian ordering, strict gate equality, rate0/rate1 behavior, scaling and clamps are asserted without probabilistic claims. It also checks invalid parents/mutants fail before any draw, returned-list immutability and parent/training-data ownership. Existing catalog and runner tests remain unchanged.

Handwritten raw-score fixtures include Sphere([1,-2])=5, Rastrigin([1,0])=1, Rosenbrock([0,0])=1, the zero-term single-coordinate Rosenbrock case, and zero-network MSE=.0625 for targets .25/.75. A separate nonzero I=H=O=2 fixture uses weights [1,2,3,4,.5,-.5,.25,-.75,1.5,-2,.1,.2], inputs [[.5,-1],[-.25,.75]] and targets [[.2,.8],[.6,.1]]. Expanding the four predictions independently gives MSE .0225477855814967 (absolute tolerance1e-15), exercising actual offsets and averaging rather than recomputing the production loop as the oracle.

The two runner methods cover128 observed/unobserved replay pairs: three continuous functions plus one neural fixture, four selectors, generational E=0/1/2 or one-child steady-state, and seeds42/773. They compare complete direct evaluation vectors/scores, result/termination, fresh stream identity and nextLong, G+1 observations and actual call counts. N=6 and cap13 demonstrate policy-dependent complete-batch remainders. This is correctness/reproducibility evidence, not an optimizer quality or speed comparison.

## P8-A design constraints for staged implementation

1. Define the smallest immutable finite-vector value with defensive array/list conversion, no objective/RNG/domain state and explicit length/signed-zero/equality behavior. A coordinate serialization round-trip is not generic runner checkpoint support. Do not add convenience methods without a real caller.
2. Keep structural finite-vector validity separate from consumer dimensions, permitted bounds, initialization intervals and mutation projection. In particular, do not silently impose [-5,5] on the neural evaluator or change its [-1,1] initializer.
3. Define a bounded real domain/operator only for an actual consumer. Validate incompatible parents before any draw, preserve supplied RNG ownership, specify numeric overflow/finite-range constraints and do not substitute FMA/reordered arithmetic or a rate-zero short circuit into a compatibility path without explicit evidence.
4. Add one opt-in typed continuous adapter with the smallest initializer/arithmetic-crossover/Gaussian-mutation slice, verify against this baseline, then reuse justified pieces in a second real neural consumer. Existing List<Double> APIs, catalog defaults and seeded examples stay available.
5. Verify invariants, ownership, exact scripts, seeded parity where claimed, conversion/codec boundaries and integration before family completion. Any benchmark must predeclare seeds and report direct objective work plus hidden work/time fairly. No blanket speedup, JVM runtime certification, engine/C/GAlib equivalence or generic persistence claim follows from a value type.

P8-A intentionally does not certify the entire floating-point input domain. Existing continuous endpoints may be finite while their span or objective arithmetic overflows. Mutation methods are not a new public rate-validation contract for arbitrary invalid rates, and null-RNG errors are not normalized here. These are explicit future numeric/API decisions; do not enshrine unsupported extremes as valid new-domain behavior or fix unrelated production code inside this test/document packet. A genuine defect blocking the declared ordinary fixtures requires diagnosis and a separately scoped decision, not weakened assertions.

## Packet sequence and remaining work

| Step | Status / outcome |
| --- | --- |
| P8-A | Accepted at c39f3fc21b5e7ea6df41bfb78e12b929338031eb; consumer characterization and design baseline |
| P8-B | Current: finite immutable RealVector plus a first opt-in continuous adapter; no legacy migration or general domain/operator catalog |
| Real-vector follow-up | Second real consumer reuse, conversion/codec decision, examples, fair benchmark evidence and per-family review |
| Other Phase8 families | Decision-gated individually; binary/Boolean, integer, subset and tree candidates are not automatically approved |
| Phases9–11 | Diversity/islands, release readiness/runtime certification, measured optimization remain |

P8-A ended at its review stop; the existing list consumers and runner remain frozen. P8-B below is the first separately scoped opt-in slice. Phase8 and the real-vector family remain open; no server/PSGA, persistence redesign or marketing benchmark claim is added.

## P8-B — first typed finite-vector consumer

`representation.RealVector` is a final immutable ordered finite-coordinate value. `of(double...)` and `copyOf(List<Double>)` copy their inputs; null arrays/lists/coordinates are rejected and nonfinite coordinates are rejected. `size()`, `get(index)`, defensive `toArray()` and independent unmodifiable `toList()` expose coordinates. Empty values are permitted; consumer dimensions are a separate rule. Equality and hash are ordered double-value semantics, distinguishing +0.0 from -0.0; all coordinate bits, including finite extremes and subnormals, survive conversion. This is deliberately different from objective ordering, where signed zeros tie. No RNG, objective, bounds, mutation state, registry or generic checkpoint codec is stored in the value.

`optimization.problems.RealVectorContinuousProblem` implements `OptimizationProblem<RealVector>` as an opt-in adapter around the unchanged ContinuousFunctionProblem. It delegates initialization, objective, arithmetic crossover, Gaussian mutation, metadata/direction and solved rules through immutable conversions. This is a conservative bridge, not a second objective implementation or duplicated optimizer. It changes no old constructor, type, default, catalog entry or list consumer. Boxing/conversion cost is accepted here; no speed or allocation improvement is claimed.

Its constructor takes (dimensions, minimum, maximum, ContinuousFunctionProblem.Function). Dimensions and finite ordered bounds follow the existing consumer, with an additional finite-span requirement. New typed methods require nonnull vectors/RNGs as applicable; mutation rate must be finite and in [0,1], including signed zero. Those are explicit opt-in boundary rules; legacy List<Double> APIs keep their existing validation behavior. Empty/wrong-length/out-of-bound finite vectors are rejected before RNG draws. Nonfinite vectors cannot be constructed.

For ordinary admitted inputs the bridge preserves the exact legacy arithmetic, draw order and projection: one initialization/alpha double per coordinate; mutation gate at every coordinate even for rate0; Gaussian only for gate<rate; range*0.1 perturbation; configured inclusive clamp; Sphere-only solved threshold. There is no new global bound rule for neural weights, no FMA substitution and no rate-zero short circuit. Finite vector coordinates and finite span do not guarantee finite objective arithmetic at arbitrary extremes; the existing runner nonfinite-score guard still applies. No broad extreme-range convergence/correctness claim is made.

### Minimal opt-in use

```java
import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.problems.ContinuousFunctionProblem;
import com.rafaelgpq.jsga.optimization.problems.RealVectorContinuousProblem;
import com.rafaelgpq.jsga.optimization.replacement.SteadyStateReplacement;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.representation.RealVector;

// Inside an application method; old List<Double> consumers remain available.
var problem = new RealVectorContinuousProblem(3, -2, 2,
        ContinuousFunctionProblem.Function.RASTRIGIN);
var config = new OptimizationConfig(6, 20, 3, 1.0, 0.25, 42L, 13L);
var result = new GeneticAlgorithm().solveWithReplacement(problem, config,
        problem::crossover, problem::mutate, new TournamentParentSelection(3),
        new SteadyStateReplacement<RealVector>());
RealVector best = result.getBestSolution();
double[] independentCoordinates = best.toArray();
```

This fixture's unsolved Rastrigin run fits seven one-child cycles: N=6, G=7, direct evaluations=13, EVALUATION_BUDGET. It is an accounting example, not an optimality/performance assertion. The generic runner and all accepted replacement, selection, observer and stopping contracts are reused unchanged.

### Evidence and remaining family work

RealVectorTest has9 methods for alias protection, order, shape-independent empty/singleton values, null/nonfinite rejection, exact finite/signed-zero conversion, equality/hash, index bounds and plain string form. RealVectorContinuousProblemTest has12 methods for explicit boundary validation, literal objective/vector/RNG oracles, strict mutation gate/scaling/clamps, rate0/rate1 behavior, a324-case ordinary-domain grid, direct legacy callback parity and96 three-run integrations. The latter span3 functions x4 selectors x4 replacement settings x2 seeds; legacy observed, typed observed and typed unobserved runs must match coordinate/score traces, results, metadata, snapshot metric bits and next RNG state. Existing P8-A tests remain unchanged.

No separate public BoundedRealDomain, initializer/operator family or framework registry is added: the real consumer already supplies bounded-domain enforcement and operators through its existing callbacks. Extract a shared abstraction only after the second actual consumer establishes the needed distinction between initialization, validation and mutation projection. New adapter input checks do not impose its bounds or projection on the existing neural consumer.

Next, after B review, scope an opt-in neural-vector adapter using this same value while preserving its independent initialization/evaluation/mutation rules. Then complete per-family examples, public-JAR checks, conversion/codec decisions and fair benchmark evidence before family closure. Other representations remain separately decision-gated. No generic persistence, binary behavior change, full GAlib/C equivalence, Java17 runtime certification or measured performance claim is added. Phase8 remains open.
