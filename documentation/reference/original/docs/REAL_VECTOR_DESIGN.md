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
| P8-B | Accepted at e37d9a3b1cbeec2f36b201caa179f348d0b097a1; finite RealVector and opt-in continuous adapter |
| P8-C | Accepted: second opt-in neural-weight consumer using the same immutable value |
| P8-D-R2 | Accepted (c8e5050): final real-vector evidence gate; family closed |
| P8-D family gate | Next after C review: examples/public-JAR checks, conversion/codec decision, fair benchmark evidence and per-family review |
| Other Phase8 families | Decision-gated individually; binary/Boolean, integer, subset and tree candidates are not automatically approved |
| Phases9–11 | Diversity/islands, release readiness/runtime certification, measured optimization remain |

P8-A ended at its review stop; the existing list consumers and runner remain frozen. P8-B below is the first separately scoped opt-in slice. Phase8 and the real-vector family remain open; no server/PSGA, persistence redesign or marketing benchmark claim is added.

## Accepted P8-B — first typed finite-vector consumer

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

P8-B is accepted at e37d9a3b1cbeec2f36b201caa179f348d0b097a1 and P8-C is accepted at cc57e9d39aa8a278bc6daf2288f5d4516db35f5c. P8-C below adds the second opt-in neural-vector adapter while preserving its distinct initialization/evaluation/mutation rules. P8-D-R2 is accepted at c8e505038c8161d926b10371194fedd6ec407a0a, closing the real-vector family with public-JAR examples, conversion/codec decision and fair benchmark evidence. Other representations remain separately decision-gated (P8-E). No generic persistence, binary behavior change, full GAlib/C equivalence, Java17 runtime certification or measured performance claim is added. Phase8 remains open.

## P8-C — second typed consumer: neural-network weights

`optimization.problems.RealVectorNeuralNetworkProblem` implements OptimizationProblem<RealVector> and takes the same (inputs, targets, hiddenCount) constructor inputs as NeuralNetworkWeightProblem. It reuses the accepted RealVector unchanged. A private legacy delegate owns the validated/copied training data and topology, flat layout, objective, initializer and variation algorithms. No new network mathematics, second optimizer, generic domain/operator hierarchy or default catalog migration is introduced.

The adapter preserves the neural consumer's separate rules: initialization uses u*2-1 for each weight; evaluator and crossover require only finite correctly sized weights, including values outside[-5,5]; arithmetic crossover has an independent alpha per weight and no mutation projection. Mutation consumes one gate per weight, calls Gaussian only for gate<rate, perturbs at scale0.25 and projects every coordinate to[-5,5], even at rate0. The inherited solved predicate remains false, including at zero MSE. This is distinct from continuous configured bounds and Sphere-only stopping.

The new typed boundary requires nonnull vectors/RNGs and finite mutation rate in[0,1], accepting signed zero, consistently with the typed continuous bridge. Null/shape/rate failures occur before draws. Those explicit typed checks do not change legacy List<Double> validation. Empty vectors remain valid values but invalid neural genomes. Finite weights alone do not prove finite arithmetic for arbitrary extreme inputs/weights; the existing runner still rejects nonfinite objective scores. No additional universal numeric or convergence guarantee is made.

### Minimal second-consumer use

```java
import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.problems.RealVectorNeuralNetworkProblem;
import com.rafaelgpq.jsga.optimization.replacement.SteadyStateReplacement;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.representation.RealVector;

// Inside an application method; the original list-based consumer remains available.
var problem = new RealVectorNeuralNetworkProblem(
        new double[][] {{0}, {1}}, new double[][] {{.25}, {.75}}, 1);
var config = new OptimizationConfig(6, 20, 3, 1.0, 0.25, 42L, 13L);
var result = new GeneticAlgorithm().solveWithReplacement(problem, config,
        problem::crossover, problem::mutate, new TournamentParentSelection(3),
        new SteadyStateReplacement<RealVector>());
RealVector bestWeights = result.getBestSolution();
double[] independentCoordinates = bestWeights.toArray();
```

With the unchanged always-false neural solved predicate, N=6/cap13 admits seven one-child cycles: G=7, direct evaluations=13, EVALUATION_BUDGET. This is an accounting/reuse example, not a claim of exact training success or performance advantage. Both typed consumers now use the same immutable representation and accepted runner/selection/replacement/observation contracts, while keeping their domain-specific algorithms in their existing delegates.

### Evidence and next gate

RealVectorNeuralNetworkProblemTest contains12 methods: constructor validation; fixed metadata/solved/layout/MSE oracles; training-array ownership; literal topology initialization and alpha order; unclamped finite crossover; strict mutation gate/quarter-scale/projection; rate0/signedzero/rate1 budgets; input/rate/null-RNG failures before draws; a108-case three-topology grid; and64 three-run parity configurations. The parity matrix is2 topologies x4 parent selectors x4 replacement settings x2 seeds, with legacy observed, typed observed and typed unobserved paths. Coordinate/score traces, best result, G/E/reason, current snapshot metric bits and nextLong match exactly. All previous A/B tests and production classes remain unchanged.

A separate public BoundedRealDomain or shared Gaussian operator is still not justified by this bridge alone: continuous bounds/scaling and neural finite validation/projection differ. The common value and existing typed callbacks already express the actual shared contracts. No allocation/speed improvement is claimed; immutable list conversion remains a deliberate conservative boundary.

Next P8-D, after C review, records runnable examples against the public JAR, unchanged old example output, finite/signed-zero conversion round-trips and the explicit decision on codec scope, plus a bounded fair benchmark experiment with declared seeds, equal direct-work settings, warm-up/timing/environment and exact output parity. Long performance experiments stay outside ordinary CI. A conversion round-trip is not a generic checkpoint codec, and measured adapter overhead must not be advertised as an algorithmic improvement. The family remains open pending that review; other representation families stay individually decision-gated and Phases9–11 remain. No engine unification, original-C/GAlib parity, generic persistence or Java17 runtime certification follows from these adapters.

## P8-D-R2 — final evidence gate (accepted at c8e505038c8161d926b10371194fedd6ec407a0a; family closed)

Accepted closure: 94 suites, 787 tests, zero failures/errors/skips; LINE 4046 covered / 65 missed; BRANCH 2490 covered / 211 missed; 138 identical production class entries across baseline, current and final JARs; 40 successful public-example executions; 48 correctness configurations, 192 solves, 192 trace files; 960 measured solves, 576 warm-up solves, 480 measured pairs over two JVM forks. Median paired typed/legacy ratio about 1.2663 with no speedup claim. Review basis: archived XML, class equality, evidence manifest, Git history and evidence validators; independent review did not rerun Maven or Java benchmarks. Historical R1 and initial P8-D numbers are non-comparable. Deferred: codec and performance work. No general behavioral equivalence beyond tested configurations and no Java 17 runtime certification from a later JDK build is claimed.

R2 keeps the production architecture and adds only evidence. The benchmark exports final coordinate raw bits and observed statistics snapshots, and checks writer errors. Current-JAR correctness (48 configurations, 192 solves) and timing (960 measured solves, 480 pairs) were validated by independent scripts. Corrected timing median typed/legacy ratio is 1.266 (R1 ratios 1.2375 and 1.212 are historical). The `CountSelected` documentation example was fixed so that a null list is rejected with `IllegalArgumentException`. The codec decision is still deferred. The real-vector family and Phase 8 remain open.

## P8-D-R1 — targeted recovery (submitted for review)

R1 repairs the P8-D benchmark: final equality uses raw bits, a counting wrapper records trace digests and callback counts, an RNG probe is compared across the four variants, and timing covers only `solveWithReplacement`. Results: 48 configurations and 192 correctness solves pass; the P8-C class-entry comparison is identical (138 classes); the runnable public examples match across both JARs. Corrected timing median typed/legacy ratio 1.2375 with no speedup claim. The family and Phase 8 remain open pending review.

## P8-D — real-vector family gate (submitted)

- Public-JAR consumer `examples/real-vector/RealVectorFamilyExample.java` compiles against only the copied JAR and runs the continuous and neural fixtures with exact typed/legacy parity (7 cycles, 13 evaluations, `EVALUATION_BUDGET`). Recomputed fitness is an outside-budget check.
- Conversion gate covers `RealVector.of`, `copyOf`, `toArray` and `toList` round trips with empty, singleton and mixed vectors including signed zeros, subnormal and extreme finite values, plus aliasing and list immutability.
- Codec decision: deferred. No persistence or interchange consumer needs a public codec. Empty vectors and signed zeros are structural value semantics; domain validity remains consumer-specific. Conversion is not checkpointing or JSON serialization.
- Fair benchmark `examples/real-vector/RealVectorFamilyBenchmark.java`: 48 paired configurations, 480 measured pairs, 960 measured solves over two fresh JVMs. Correctness parity holds for all 48 configurations. Typed median elapsed time was 21% higher than legacy in this sample (median paired ratio 1.212). The benchmark does not show a speedup.
- Not run or not certified in this packet: old-example output comparison, baseline class-entry comparison, and Java 17 runtime execution.
- Phase8 remains open until external review of D. No shared bounded-domain or Gaussian operator is extracted.
