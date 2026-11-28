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

/** Characterizes the two existing List<Double> consumers; does not introduce a new representation. */
class RealVectorConsumerContractTest {
    @Test
    void continuousInitializationHasLiteralValuesOneDoublePerCoordinateAndImmutableOutput() {
        var p = continuous(3, ContinuousFunctionProblem.Function.SPHERE);
        Script r = new Script(new double[] {0, .25, .75});
        List<Double> value = p.randomSolution(r);
        assertThat(value).containsExactly(-2.0, -1.0, 1.0);
        assertThat(r.events).containsExactly("D", "D", "D"); r.exhausted();
        assertThatThrownBy(() -> value.set(0, 0.0)).isInstanceOf(UnsupportedOperationException.class);
    }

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

    @Test
    void continuousZeroRateStillDrawsEveryGateAndDoesNotDrawAGaussian() {
        var p = continuous(3, ContinuousFunctionProblem.Function.SPHERE);
        Script r = new Script(new double[] {0, .5, .99});
        assertThat(p.mutate(List.of(-2.0, 0.0, 2.0), 0, r)).containsExactly(-2.0, 0.0, 2.0);
        assertThat(r.events).containsExactly("D", "D", "D"); r.exhausted();
    }

    @Test
    void continuousRateOneUsesRangeTimesPointOneScaleForEachSelectedGaussian() {
        var p = continuous(3, ContinuousFunctionProblem.Function.SPHERE);
        Script r = new Script(new double[] {0, .5, .99}, new double[] {1.25, -1.25, 0});
        assertThat(p.mutate(List.of(0.0, 0.0, .25), 1, r)).containsExactly(.5, -.5, .25);
        assertThat(r.events).containsExactly("D", "G", "D", "G", "D", "G"); r.exhausted();
    }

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

    @Test
    void continuousFiniteInclusiveBoundsAreAProblemRuleNotAListRepresentationRule() {
        var p = continuous(2, ContinuousFunctionProblem.Function.SPHERE);
        assertThat(p.evaluate(List.of(-2.0, 2.0))).isEqualTo(8.0);
        assertThatThrownBy(() -> p.evaluate(List.of(Math.nextDown(-2.0), 0.0))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> p.evaluate(List.of(0.0, Math.nextUp(2.0)))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> p.evaluate(List.of(0.0, Double.NEGATIVE_INFINITY))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void neuralInitializationUsesTopologyCountAndItsOwnNarrowInitializationInterval() {
        var p = network(); Script r = new Script(new double[] {0, .25, .5, .75});
        List<Double> value = p.randomSolution(r);
        // I=H=O=1: one input weight, hidden bias, output weight and output bias.
        assertThat(value).containsExactly(-1.0, -.5, 0.0, .5);
        assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
        assertThatThrownBy(() -> value.clear()).isInstanceOf(UnsupportedOperationException.class);
    }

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

    @Test
    void neuralZeroRateStillClampsFiniteInputWeightsAndConsumesOnlyGates() {
        var p = network(); Script r = new Script(new double[] {0, .25, .5, .75});
        assertThat(p.mutate(List.of(10.0, -10.0, 4.0, -4.0), 0, r)).containsExactly(5.0, -5.0, 4.0, -4.0);
        assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
        assertThat(p.evaluate(List.of(10.0, -10.0, 4.0, -4.0))).isFinite();
    }

    @Test
    void neuralRateOneUsesAGateAndGaussianPerWeight() {
        var p = network(); Script r = new Script(new double[] {0, .25, .5, .99}, new double[] {1, -1, 2, -2});
        assertThat(p.mutate(List.of(0.0, 0.0, 0.0, 0.0), 1, r)).containsExactly(.25, -.25, .5, -.5);
        assertThat(r.events).containsExactly("D", "G", "D", "G", "D", "G", "D", "G"); r.exhausted();
    }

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

    @Test
    void continuousObservedUnobservedRunsRetainSeededTracesCountsAndRngAcrossPolicies() {
        for (ContinuousFunctionProblem.Function f : ContinuousFunctionProblem.Function.values()) {
            replay(() -> continuous(3, f));
        }
    }

    @Test
    void neuralObservedUnobservedRunsRetainSeededTracesCountsAndRngAcrossPolicies() {
        replay(RealVectorConsumerContractTest::network);
    }

    private static ContinuousFunctionProblem continuous(int n, ContinuousFunctionProblem.Function f) {
        return new ContinuousFunctionProblem(n, -2, 2, f);
    }
    private static NeuralNetworkWeightProblem network() {
        return new NeuralNetworkWeightProblem(new double[][] {{0}, {1}}, new double[][] {{.25}, {.75}}, 1);
    }
    private static List<List<Double>> invalidContinuous() {
        List<List<Double>> values = new ArrayList<>(); values.add(null); values.add(List.of(0.0));
        values.add(Arrays.asList(0.0, null)); values.add(List.of(Double.NaN, 0.0));
        values.add(List.of(0.0, Math.nextUp(2.0))); return values;
    }
    private static ParentSelection selection(int mode) {
        return switch (mode) {
            case 0 -> new TournamentParentSelection(3); case 1 -> new RouletteParentSelection();
            case 2 -> new StochasticUniversalParentSelection(); case 3 -> new LinearRankParentSelection();
            default -> throw new AssertionError();
        };
    }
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
    private static final class Tracked implements OptimizationProblem<List<Double>> {
        final OptimizationProblem<List<Double>> delegate; final List<List<Double>> values = new ArrayList<>();
        final List<Double> scores = new ArrayList<>(); Random rng; long calls;
        Tracked(OptimizationProblem<List<Double>> delegate) { this.delegate = delegate; }
        private void random(Random r) { if (rng == null) rng = r; assertThat(r).isSameAs(rng); }
        public String name() { return delegate.name(); }
        public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        public boolean isSolved(double fitness) { return delegate.isSolved(fitness); }
        public List<Double> randomSolution(Random r) { random(r); return delegate.randomSolution(r); }
        public double evaluate(List<Double> value) { calls++; double score = delegate.evaluate(value); values.add(List.copyOf(value)); scores.add(score); return score; }
        public List<Double> crossover(List<Double> a, List<Double> b, Random r) { random(r); return delegate.crossover(a, b, r); }
        public List<Double> mutate(List<Double> value, double rate, Random r) { random(r); return delegate.mutate(value, rate, r); }
    }
    private static final class Script extends Random {
        final double[] doubles, gaussians; final List<String> events = new ArrayList<>(); int di, gi;
        Script(double[] doubles, double... gaussians) { this.doubles = doubles.clone(); this.gaussians = gaussians.clone(); }
        @Override public double nextDouble() { if (di == doubles.length) throw new AssertionError("unexpected double"); events.add("D"); return doubles[di++]; }
        @Override public double nextGaussian() { if (gi == gaussians.length) throw new AssertionError("unexpected Gaussian"); events.add("G"); return gaussians[gi++]; }
        @Override protected int next(int bits) { throw new AssertionError("unexpected inherited RNG method"); }
        void exhausted() { assertThat(di).isEqualTo(doubles.length); assertThat(gi).isEqualTo(gaussians.length); }
    }
}
