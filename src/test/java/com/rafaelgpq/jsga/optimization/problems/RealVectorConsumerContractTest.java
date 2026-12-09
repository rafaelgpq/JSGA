package com.rafaelgpq.jsga.optimization.problems;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
import com.rafaelgpq.jsga.optimization.TerminationReason;
import com.rafaelgpq.jsga.optimization.replacement.GenerationalReplacement;
import com.rafaelgpq.jsga.optimization.replacement.ReplacementPolicy;
import com.rafaelgpq.jsga.optimization.replacement.SteadyStateReplacement;
import com.rafaelgpq.jsga.optimization.selection.LinearRankParentSelection;
import com.rafaelgpq.jsga.optimization.selection.ParentSelection;
import com.rafaelgpq.jsga.optimization.selection.RouletteParentSelection;
import com.rafaelgpq.jsga.optimization.selection.StochasticUniversalParentSelection;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * Characterizes legacy list-based continuous and neural-network consumers with literal numerical oracles and scripted draws. Separately compares observed and unobserved seeded runs across replacement and selection policies; does not establish optimization superiority.
 */
class RealVectorConsumerContractTest {
    /**
     * With three coordinates bounded by -2 and 2 and draws 0, .25, .75, requires [-2, -1, 1], exactly three uniform calls and an unmodifiable list.
     */
    @Test
    void continuousInitializationHasLiteralValuesOneDoublePerCoordinateAndImmutableOutput() {
        var p = continuous(3, ContinuousFunctionProblem.Function.SPHERE);
        Script r = new Script(new double[] {0, .25, .75});
        List<Double> value = p.randomSolution(r);
        assertThat(value).containsExactly(-2.0, -1.0, 1.0);
        assertThat(r.events).containsExactly("D", "D", "D"); r.exhausted();
        assertThatThrownBy(() -> value.set(0, 0.0)).isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * With independent alphas .25, .5, .75, requires offspring [1, 1, 1]. Checks both parents remain unchanged, later edits do not alias the offspring, the child is unmodifiable and exactly three uniforms are consumed.
     */
    @Test
    void continuousArithmeticCrossoverUsesOneAlphaPerCoordinateWithoutChangingParents() {
        var p = continuous(3, ContinuousFunctionProblem.Function.SPHERE);
        List<Double> first = new ArrayList<>(List.of(-2.0, 0.0, 2.0));
        List<Double> second = new ArrayList<>(List.of(2.0, 2.0, -2.0));
        Script r = new Script(new double[] {.25, .5, .75});
        List<Double> child = p.crossover(first, second, r);
        assertThat(child).containsExactly(1.0, 1.0, 1.0);
        assertThat(first).containsExactly(-2.0, 0.0, 2.0); assertThat(second).containsExactly(2.0, 2.0, -2.0);
        first.set(0, 2.0); second.set(0, -2.0); assertThat(child).containsExactly(1.0, 1.0, 1.0);
        assertThatThrownBy(() -> child.clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThat(r.events).containsExactly("D", "D", "D"); r.exhausted();
    }

    /**
     * For rate .5 and gates 0, .5, .25, only the first and third coordinates receive noise; Gaussian draws 10 and -10 clamp the child to [2, -1.9, -2]. Checks parent ownership, immutability and D,G,D,D,G ordering.
     */
    @Test
    void continuousMutationInterleavesGatesAndSelectedGaussiansAndClampsTheResult() {
        var p = continuous(3, ContinuousFunctionProblem.Function.SPHERE);
        List<Double> parent = new ArrayList<>(List.of(1.9, -1.9, .25));
        Script r = new Script(new double[] {0, .5, .25}, new double[] {10, -10});
        List<Double> result = p.mutate(parent, .5, r);
        assertThat(result).containsExactly(2.0, -1.9, -2.0);
        assertThat(parent).containsExactly(1.9, -1.9, .25);
        assertThat(r.events).containsExactly("D", "G", "D", "D", "G"); r.exhausted();
        assertThatThrownBy(() -> result.clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * At zero mutation rate, requires unchanged [-2, 0, 2] and exactly three uniforms with no Gaussian calls.
     */
    @Test
    void continuousZeroRateStillDrawsEveryGateAndDoesNotDrawAGaussian() {
        var p = continuous(3, ContinuousFunctionProblem.Function.SPHERE);
        Script r = new Script(new double[] {0, .5, .99});
        assertThat(p.mutate(List.of(-2.0, 0.0, 2.0), 0, r)).containsExactly(-2.0, 0.0, 2.0);
        assertThat(r.events).containsExactly("D", "D", "D"); r.exhausted();
    }

    /**
     * With full mutation and coordinate span four, Gaussian scale .4 produces [.5, -.5, .25] from draws 1.25, -1.25 and 0. Requires alternating gate and Gaussian calls at every locus.
     */
    @Test
    void continuousRateOneUsesRangeTimesPointOneScaleForEachSelectedGaussian() {
        var p = continuous(3, ContinuousFunctionProblem.Function.SPHERE);
        Script r = new Script(new double[] {0, .5, .99}, new double[] {1.25, -1.25, 0});
        assertThat(p.mutate(List.of(0.0, 0.0, .25), 1, r)).containsExactly(.5, -.5, .25);
        assertThat(r.events).containsExactly("D", "G", "D", "G", "D", "G"); r.exhausted();
    }

    /**
     * Pins Sphere([1,-2])=5, Rastrigin([1,0])=1, Rosenbrock([0,0])=1 and one-coordinate Rosenbrock=0. Only Sphere reports solved at 1e-8, not its next representable larger value; other functions do not report solved at zero.
     */
    @Test
    void continuousObjectivesHaveFixedRawOraclesAndTheSphereOnlySolvedBoundary() {
        var sphere = continuous(2, ContinuousFunctionProblem.Function.SPHERE);
        assertThat(sphere.evaluate(List.of(1.0, -2.0))).isEqualTo(5.0);
        assertThat(continuous(2, ContinuousFunctionProblem.Function.RASTRIGIN).evaluate(List.of(1.0, 0.0))).isEqualTo(1.0);
        assertThat(continuous(2, ContinuousFunctionProblem.Function.ROSENBROCK).evaluate(List.of(0.0, 0.0))).isEqualTo(1.0);
        assertThat(continuous(1, ContinuousFunctionProblem.Function.ROSENBROCK).evaluate(List.of(2.0))).isZero();
        assertThat(sphere.objectiveDirection()).isEqualTo(ObjectiveDirection.MINIMIZE);
        assertThat(sphere.isSolved(1e-8)).isTrue(); assertThat(sphere.isSolved(Math.nextUp(1e-8))).isFalse();
        assertThat(continuous(2, ContinuousFunctionProblem.Function.RASTRIGIN).isSolved(0)).isFalse();
        assertThat(continuous(2, ContinuousFunctionProblem.Function.ROSENBROCK).isSolved(0)).isFalse();
    }

    /**
     * For each invalid continuous input, both crossover operand positions and mutation must reject before any random draw.
     */
    @Test
    void continuousValidatesBothParentsAndMutationInputBeforeAnyRandomDraw() {
        var p = continuous(2, ContinuousFunctionProblem.Function.SPHERE);
        List<Double> valid = List.of(-2.0, 2.0);
        for (List<Double> invalid : invalidContinuous()) {
            Script r = new Script(new double[0]);
            assertThatThrownBy(() -> p.crossover(invalid, valid, r)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> p.crossover(valid, invalid, r)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> p.mutate(invalid, .5, r)).isInstanceOf(IllegalArgumentException.class);
            assertThat(r.events).isEmpty(); r.exhausted();
        }
    }

    /**
     * Accepts both inclusive endpoints with score eight; rejects coordinates just outside either bound and negative infinity.
     */
    @Test
    void continuousFiniteInclusiveBoundsAreAProblemRuleNotAListRepresentationRule() {
        var p = continuous(2, ContinuousFunctionProblem.Function.SPHERE);
        assertThat(p.evaluate(List.of(-2.0, 2.0))).isEqualTo(8.0);
        assertThatThrownBy(() -> p.evaluate(List.of(Math.nextDown(-2.0), 0.0))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> p.evaluate(List.of(0.0, Math.nextUp(2.0)))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> p.evaluate(List.of(0.0, Double.NEGATIVE_INFINITY))).isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * For the one-input, one-hidden, one-output network, requires four weights [-1,-.5,0,.5] from four uniforms and an unmodifiable result.
     */
    @Test
    void neuralInitializationUsesTopologyCountAndItsOwnNarrowInitializationInterval() {
        var p = network(); Script r = new Script(new double[] {0, .25, .5, .75});
        List<Double> value = p.randomSolution(r);
        // I=H=O=1: one input weight, hidden bias, output weight and output bias.
        assertThat(value).containsExactly(-1.0, -.5, 0.0, .5);
        assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
        assertThatThrownBy(() -> value.clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * With alphas .25,.5,.75,0, requires [1,0,1,8], demonstrating crossover does not clamp to the mutation interval. Checks parents, detached immutable child and four uniform calls.
     */
    @Test
    void neuralArithmeticCrossoverDoesNotApplyMutationClampsAndPreservesParents() {
        var p = network();
        List<Double> first = new ArrayList<>(List.of(-2.0, 4.0, 0.0, 8.0));
        List<Double> second = new ArrayList<>(List.of(2.0, -4.0, 4.0, 8.0));
        Script r = new Script(new double[] {.25, .5, .75, 0});
        List<Double> child = p.crossover(first, second, r);
        assertThat(child).containsExactly(1.0, 0.0, 1.0, 8.0);
        assertThat(first).containsExactly(-2.0, 4.0, 0.0, 8.0); assertThat(second).containsExactly(2.0, -4.0, 4.0, 8.0);
        first.set(0, 4.0); assertThat(child.get(0)).isEqualTo(1.0);
        assertThatThrownBy(() -> child.clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
    }

    /**
     * At rate .5, requires [5,-4.9,-.5,.25] using conditional Gaussian scale .25 and clamp at five. Checks parent unchanged, unmodifiable output and D,G,D,D,G,D draw order.
     */
    @Test
    void neuralMutationHasLiteralQuarterScaleAndStrictGateOrder() {
        var p = network(); List<Double> parent = new ArrayList<>(List.of(4.9, -4.9, 0.0, .25));
        Script r = new Script(new double[] {0, .5, .25, .99}, new double[] {4, -2});
        List<Double> value = p.mutate(parent, .5, r);
        assertThat(value).containsExactly(5.0, -4.9, -.5, .25);
        assertThat(parent).containsExactly(4.9, -4.9, 0.0, .25);
        assertThat(r.events).containsExactly("D", "G", "D", "D", "G", "D"); r.exhausted();
        assertThatThrownBy(() -> value.clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * At zero rate, finite out-of-range weights [10,-10,4,-4] are still projected to [5,-5,4,-4]; four gates and no noise. The original out-of-range vector remains evaluable.
     */
    @Test
    void neuralZeroRateStillClampsFiniteInputWeightsAndConsumesOnlyGates() {
        var p = network(); Script r = new Script(new double[] {0, .25, .5, .75});
        assertThat(p.mutate(List.of(10.0, -10.0, 4.0, -4.0), 0, r)).containsExactly(5.0, -5.0, 4.0, -4.0);
        assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
        assertThat(p.evaluate(List.of(10.0, -10.0, 4.0, -4.0))).isFinite();
    }

    /**
     * At unit rate, four gates and Gaussian draws 1,-1,2,-2 yield [.25,-.25,.5,-.5] from zero weights; requires alternating draw kinds.
     */
    @Test
    void neuralRateOneUsesAGateAndGaussianPerWeight() {
        var p = network(); Script r = new Script(new double[] {0, .25, .5, .99}, new double[] {1, -1, 2, -2});
        assertThat(p.mutate(List.of(0.0, 0.0, 0.0, 0.0), 1, r)).containsExactly(.25, -.25, .5, -.5);
        assertThat(r.events).containsExactly("D", "G", "D", "G", "D", "G", "D", "G"); r.exhausted();
    }

    /**
     * Pins multi-input, multi-output network MSE to .0225477855814967 within 1e-15 using the flattened input-major, bias, hidden-major, bias layout. Zero weights in the small fixture score .0625; minimization and no solved-at-zero predicate are asserted.
     */
    @Test
    void neuralWeightLayoutAndMeanAcrossSamplesAndOutputsMatchAnIndependentOracle() {
        var p = new NeuralNetworkWeightProblem(new double[][] {{.5, -1}, {-.25, .75}}, new double[][] {{.2, .8}, {.6, .1}}, 2);
        // Input-major I*H weights, H biases, hidden-major H*O weights, O biases.
        List<Double> weights = List.of(1.0, 2.0, 3.0, 4.0, .5, -.5, .25, -.75, 1.5, -2.0, .1, .2);
        assertThat(p.evaluate(weights)).isCloseTo(.0225477855814967, within(1e-15));
        assertThat(network().evaluate(List.of(0.0, 0.0, 0.0, 0.0))).isEqualTo(.0625);
        assertThat(p.objectiveDirection()).isEqualTo(ObjectiveDirection.MINIMIZE);
        assertThat(p.isSolved(0.0)).isFalse();
    }

    /**
     * Mutates both original training rows and top-level array entries after construction; requires identical evaluation of the fixed weights, checking defensive data ownership.
     */
    @Test
    void neuralCopiesTrainingRowsAndTopLevelArrays() {
        double[][] inputs = {{0}, {1}}, targets = {{.25}, {.75}};
        var p = new NeuralNetworkWeightProblem(inputs, targets, 1);
        List<Double> weights = List.of(1.0, .5, -1.0, .25);
        double reference = p.evaluate(weights);
        inputs[0][0] = 100; inputs[1] = new double[] {-100};
        targets[0][0] = 1; targets[1] = new double[] {0};
        assertThat(p.evaluate(weights)).isEqualTo(reference);
    }

    /**
     * Rejects null, wrong-sized, null-element, NaN and infinite neural vectors in either parent position and mutation, with no RNG consumption.
     */
    @Test
    void neuralValidatesBothParentsAndMutationInputBeforeAnyDraw() {
        var p = network(); List<Double> valid = List.of(0.0, 0.0, 0.0, 0.0);
        List<List<Double>> bad = new ArrayList<>(); bad.add(null); bad.add(List.of(0.0));
        bad.add(Arrays.asList(0.0, null, 0.0, 0.0)); bad.add(List.of(0.0, Double.NaN, 0.0, 0.0));
        bad.add(List.of(0.0, 0.0, Double.POSITIVE_INFINITY, 0.0));
        for (List<Double> invalid : bad) {
            Script r = new Script(new double[0]);
            assertThatThrownBy(() -> p.crossover(invalid, valid, r)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> p.crossover(valid, invalid, r)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> p.mutate(invalid, .5, r)).isInstanceOf(IllegalArgumentException.class);
            assertThat(r.events).isEmpty(); r.exhausted();
        }
    }

    /**
     * Runs the observed/plain parity matrix for Sphere, Rastrigin and Rosenbrock separately.
     */
    @Test
    void continuousObservedUnobservedRunsRetainSeededTracesCountsAndRngAcrossPolicies() {
        for (ContinuousFunctionProblem.Function f : ContinuousFunctionProblem.Function.values()) {
            replay(() -> continuous(3, f));
        }
    }

    /**
     * Runs the observed/plain parity matrix for the small neural-network fixture.
     */
    @Test
    void neuralObservedUnobservedRunsRetainSeededTracesCountsAndRngAcrossPolicies() {
        replay(RealVectorConsumerContractTest::network);
    }

    /**
     * Constructs the chosen continuous benchmark on [-2,2].
     * @param n vector length
     * @param f objective function
     * @return fresh problem
     */
    private static ContinuousFunctionProblem continuous(int n, ContinuousFunctionProblem.Function f) {
        return new ContinuousFunctionProblem(n, -2, 2, f);
    }
    /**
     * Creates a one-input, one-hidden, one-output training problem with samples 0 and 1 and targets .25 and .75.
     * @return fresh neural problem
     */
    private static NeuralNetworkWeightProblem network() {
        return new NeuralNetworkWeightProblem(new double[][] {{0}, {1}}, new double[][] {{.25}, {.75}}, 1);
    }
    /**
     * Builds malformed candidates covering null list, wrong length, null element, NaN and one coordinate just above the upper bound.
     * @return invalid input fixtures
     */
    private static List<List<Double>> invalidContinuous() {
        List<List<Double>> values = new ArrayList<>(); values.add(null); values.add(List.of(0.0));
        values.add(Arrays.asList(0.0, null)); values.add(List.of(Double.NaN, 0.0));
        values.add(List.of(0.0, Math.nextUp(2.0))); return values;
    }
    /**
     * Maps modes 0 through 3 to size-three tournament, roulette, SUS and linear rank respectively; unexpected modes fail the fixture.
     * @param mode selection index
     * @return fresh selection policy
     */
    private static ParentSelection selection(int mode) {
        return switch (mode) {
            case 0 -> new TournamentParentSelection(3); case 1 -> new RouletteParentSelection();
            case 2 -> new StochasticUniversalParentSelection(); case 3 -> new LinearRankParentSelection();
            default -> throw new AssertionError();
        };
    }
    /**
     * Runs each of four selection and four replacement policies at seeds 42 and 773, population six, budget 13. Compares observed and unobserved results, objective traces, direct calls, random-stream behavior and observation counts; the assertions characterize parity for this matrix.
     * @param factory supplies fresh list-based problem instances
     */
    private static void replay(Supplier<OptimizationProblem<List<Double>>> factory) {
        for (int select = 0; select < 4; select++) for (int replace = 0; replace < 4; replace++) for (long seed : new long[] {42, 773}) {
            Tracked a = new Tracked(factory.get()), b = new Tracked(factory.get());
            OptimizationConfig config = new OptimizationConfig(6, 20, 3, 1, .25, seed, 13);
            ReplacementPolicy<List<Double>> policy = replace == 3 ? new SteadyStateReplacement<>() : new GenerationalReplacement<>(replace);
            List<ObjectiveStatistics> history = new ArrayList<>(); GeneticAlgorithm ga = new GeneticAlgorithm();
            OptimizationResult<List<Double>> x = ga.solveWithReplacement(a, config, a::crossover, a::mutate, selection(select), policy);
            OptimizationResult<List<Double>> y = ga.solveWithReplacement(b, config, b::crossover, b::mutate, selection(select), policy, history::add);
            assertThat(x.getBestSolution()).isEqualTo(y.getBestSolution()); assertThat(x.getBestFitness()).isEqualTo(y.getBestFitness());
            assertThat(x.getGenerations()).isEqualTo(y.getGenerations()); assertThat(x.getEvaluations()).isEqualTo(y.getEvaluations());
            assertThat(x.getTerminationReason()).isEqualTo(y.getTerminationReason());
            assertThat(a.values).containsExactlyElementsOf(b.values); assertThat(a.scores).containsExactlyElementsOf(b.scores);
            assertThat(a.rng).isNotSameAs(b.rng); assertThat(a.rng.nextLong()).isEqualTo(b.rng.nextLong());
            int m = replace == 3 ? 1 : 6 - replace;
            assertThat(x.getEvaluations()).isEqualTo(6L + (long) x.getGenerations() * m).isLessThanOrEqualTo(13L);
            assertThat(a.calls).isEqualTo(x.getEvaluations()); assertThat(b.calls).isEqualTo(y.getEvaluations());
            assertThat(history).hasSize(x.getGenerations() + 1);
            for (int g = 0; g < history.size(); g++) {
                ObjectiveStatistics s = history.get(g); assertThat(s.getCompletedGenerations()).isEqualTo(g);
                assertThat(s.getEvaluations()).isEqualTo(6L + (long) g * m); assertThat(s.getPopulationSize()).isEqualTo(6);
            }
            if (x.getTerminationReason() == TerminationReason.EVALUATION_BUDGET) assertThat(13L - x.getEvaluations()).isLessThan(m);
        }
    }
    /**
     * Problem wrapper recording direct objective calls, coordinate snapshots, scores and identity of the random stream.
     */
    private static final class Tracked implements OptimizationProblem<List<Double>> {
        /**
         * Delegated optimization problem.
         */
        final OptimizationProblem<List<Double>> delegate; /**
  * Ordered immutable snapshots of evaluated coordinates.
  */
    final List<List<Double>> values = new ArrayList<>();
        /**
         * Ordered raw objective values.
         */
        final List<Double> scores = new ArrayList<>(); /**
  * First generator seen during variation or initialization.
  */
    Random rng; /**
  * Direct objective callback count.
  */
    long calls;
        /**
         * Stores the problem to instrument.
         * @param delegate underlying problem
         */
        Tracked(OptimizationProblem<List<Double>> delegate) { this.delegate = delegate; }
        /**
         * Captures the first generator and asserts reference identity on subsequent calls.
         * @param r current generator
         */
        private void random(Random r) { if (rng == null) rng = r; assertThat(r).isSameAs(rng); }
        /**
         * Preserves delegate name.
         * @return display name
         */
        public String name() { return delegate.name(); }
        /**
         * Preserves objective direction.
         * @return direction
         */
        public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        /**
         * Forwards raw stopping decision.
         * @param fitness raw score
         * @return delegate decision
         */
        public boolean isSolved(double fitness) { return delegate.isSolved(fitness); }
        /**
         * Asserts stream identity and delegates initialization.
         * @param r random source
         * @return initialized vector
         */
        public List<Double> randomSolution(Random r) { random(r); return delegate.randomSolution(r); }
        /**
         * Counts a direct call, delegates evaluation and stores a defensive coordinate snapshot and score.
         * @param value candidate
         * @return raw score
         */
        public double evaluate(List<Double> value) { calls++; double score = delegate.evaluate(value); values.add(List.copyOf(value)); scores.add(score); return score; }
        /**
         * Asserts stream identity and forwards crossover.
         * @param a first parent
         * @param b second parent
         * @param r random source
         * @return offspring
         */
        public List<Double> crossover(List<Double> a, List<Double> b, Random r) { random(r); return delegate.crossover(a, b, r); }
        /**
         * Asserts stream identity and forwards mutation.
         * @param value candidate
         * @param rate probability
         * @param r random source
         * @return mutant
         */
        public List<Double> mutate(List<Double> value, double rate, Random r) { random(r); return delegate.mutate(value, rate, r); }
    }
    /**
     * Strict scripted random fixture; separate uniform and Gaussian sequences and an ordered event log expose accidental extra or reordered calls.
     */
    private static final class Script extends Random {
        /**
         * Private copies of the uniform and Gaussian inputs.
         */
        final double[] doubles, gaussians; /**
  * Ordered draw kinds: D for uniform, G for Gaussian.
  */
    final List<String> events = new ArrayList<>(); /**
  * Next unread index for each scripted sequence.
  */
    int di, gi;
        /**
         * Copies both scripts so caller mutation cannot affect the oracle.
         * @param doubles uniform sequence
         * @param gaussians Gaussian sequence
         */
        Script(double[] doubles, double... gaussians) { this.doubles = doubles.clone(); this.gaussians = gaussians.clone(); }
        /**
         * Records a D event and consumes the next uniform value; fails on over-consumption.
         * @return next scripted uniform
         */
        @Override public double nextDouble() { if (di == doubles.length) throw new AssertionError("unexpected double"); events.add("D"); return doubles[di++]; }
        /**
         * Records a G event and consumes the next Gaussian value; fails on over-consumption.
         * @return next scripted Gaussian
         */
        @Override public double nextGaussian() { if (gi == gaussians.length) throw new AssertionError("unexpected Gaussian"); events.add("G"); return gaussians[gi++]; }
        /**
         * Rejects any use of the inherited primitive generator, preventing fallback randomness.
         * @param bits requested bit count
         * @return never returns
         */
        @Override protected int next(int bits) { throw new AssertionError("unexpected inherited RNG method"); }
        /**
         * Requires both scripts to be fully consumed, detecting missing draws.
         */
        void exhausted() { assertThat(di).isEqualTo(doubles.length); assertThat(gi).isEqualTo(gaussians.length); }
    }
}
