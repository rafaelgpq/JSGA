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
import com.rafaelgpq.jsga.representation.RealVector;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class RealVectorNeuralNetworkProblemTest {
    @Test
    void constructorPreservesDataAndTopologyValidation() {
        assertThatThrownBy(() -> new RealVectorNeuralNetworkProblem(null, new double[][] {{.5}}, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorNeuralNetworkProblem(new double[][] {{0}}, null, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorNeuralNetworkProblem(new double[0][], new double[0][], 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorNeuralNetworkProblem(new double[][] {{0}}, new double[][] {{.5}}, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorNeuralNetworkProblem(new double[][] {{0}, {0, 1}}, new double[][] {{.5}, {.5}}, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorNeuralNetworkProblem(new double[][] {{0}, {1}}, new double[][] {{.5}, {.5, .25}}, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorNeuralNetworkProblem(new double[][] {{Double.NaN}}, new double[][] {{.5}}, 1)).isInstanceOf(IllegalArgumentException.class);
        for (double target : new double[] {Double.NaN, Double.POSITIVE_INFINITY, -.1, 1.1}) {
            assertThatThrownBy(() -> new RealVectorNeuralNetworkProblem(new double[][] {{0}}, new double[][] {{target}}, 1)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void metadataFlatLayoutAndRawMseHaveFixedIndependentOracles() {
        var p = network();
        assertThat(p.name()).isEqualTo("Neural Network Weight Optimization");
        assertThat(p.objectiveDirection()).isEqualTo(ObjectiveDirection.MINIMIZE);
        assertThat(p.isSolved(0)).isFalse(); assertThat(p.isSolved(.0625)).isFalse();
        assertThat(p.evaluate(RealVector.of(0, 0, 0, 0))).isEqualTo(.0625);
        var two = new RealVectorNeuralNetworkProblem(new double[][] {{.5, -1}, {-.25, .75}}, new double[][] {{.2, .8}, {.6, .1}}, 2);
        RealVector weights = RealVector.of(1, 2, 3, 4, .5, -.5, .25, -.75, 1.5, -2, .1, .2);
        assertThat(two.evaluate(weights)).isCloseTo(.0225477855814967, within(1e-15));
    }

    @Test
    void trainingArraysAndRowsRemainDefensivelyOwnedByTheConsumer() {
        double[][] inputs = {{0}, {1}}, targets = {{.25}, {.75}};
        var p = new RealVectorNeuralNetworkProblem(inputs, targets, 1);
        RealVector weights = RealVector.of(1, .5, -1, .25); double original = p.evaluate(weights);
        inputs[0][0] = 100; inputs[1] = new double[] {-100};
        targets[0][0] = 1; targets[1] = new double[] {0};
        assertThat(p.evaluate(weights)).isEqualTo(original);
    }

    @Test
    void initializationHasLiteralTopologyCoordinatesAndExactlyFourDoubleDraws() {
        Script r = new Script(new double[] {0, .25, .5, .75});
        RealVector weights = network().randomSolution(r);
        assertThat(weights.toArray()).containsExactly(-1, -.5, 0, .5);
        assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
        double[] copy = weights.toArray(); copy[0] = 99; assertThat(weights.get(0)).isEqualTo(-1);
    }

    @Test
    void crossoverRetainsIndependentAlphaOrderWithoutApplyingMutationBounds() {
        RealVector a = RealVector.of(-2, 4, 0, 8), b = RealVector.of(2, -4, 4, 8);
        Script r = new Script(new double[] {.25, .5, .75, 0});
        assertThat(network().crossover(a, b, r).toArray()).containsExactly(1, 0, 1, 8);
        assertThat(a.toArray()).containsExactly(-2, 4, 0, 8); assertThat(b.toArray()).containsExactly(2, -4, 4, 8);
        assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
        assertThat(network().evaluate(a)).isFinite();
    }

    @Test
    void mutationUsesStrictGatesConditionalQuarterScaleGaussiansAndProjection() {
        RealVector parent = RealVector.of(4.9, -4.9, 0, .25);
        Script r = new Script(new double[] {0, .5, .25, .99}, new double[] {4, -2});
        assertThat(network().mutate(parent, .5, r).toArray()).containsExactly(5, -4.9, -.5, .25);
        assertThat(parent.toArray()).containsExactly(4.9, -4.9, 0, .25);
        assertThat(r.events).containsExactly("D", "G", "D", "D", "G", "D"); r.exhausted();
    }

    @Test
    void zeroAndNegativeZeroStillDrawEveryGateAndProjectFiniteWeights() {
        for (double rate : new double[] {0, -0.0}) {
            Script r = new Script(new double[] {0, .25, .5, .75});
            assertThat(network().mutate(RealVector.of(10, -10, 4, -4), rate, r).toArray()).containsExactly(5, -5, 4, -4);
            assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
        }
        assertThat(network().evaluate(RealVector.of(10, -10, 4, -4))).isFinite();
    }

    @Test
    void rateOneStillUsesOneGateAndGaussianPerWeight() {
        Script r = new Script(new double[] {0, .25, .5, .99}, new double[] {1, -1, 2, -2});
        assertThat(network().mutate(RealVector.of(0, 0, 0, 0), 1, r).toArray()).containsExactly(.25, -.25, .5, -.5);
        assertThat(r.events).containsExactly("D", "G", "D", "G", "D", "G", "D", "G"); r.exhausted();
    }

    @Test
    void bothParentsAndMutationShapeAreValidatedBeforeDrawsWithoutABoundRestriction() {
        var p = network(); RealVector valid = RealVector.of(10, -10, 4, -4);
        for (RealVector invalid : new RealVector[] {null, RealVector.of(), RealVector.of(0), RealVector.of(0, 0, 0, 0, 0)}) {
            Script r = new Script(new double[0]); Class<? extends Throwable> type = invalid == null ? NullPointerException.class : IllegalArgumentException.class;
            assertThatThrownBy(() -> p.evaluate(invalid)).isInstanceOf(type);
            assertThatThrownBy(() -> p.crossover(invalid, valid, r)).isInstanceOf(type);
            assertThatThrownBy(() -> p.crossover(valid, invalid, r)).isInstanceOf(type);
            assertThatThrownBy(() -> p.mutate(invalid, .5, r)).isInstanceOf(type);
            assertThat(r.events).isEmpty(); r.exhausted();
        }
    }

    @Test
    void typedRateAndNullRngChecksDoNotChangeLegacyApisOrConsumeDraws() {
        var p = network(); RealVector valid = RealVector.of(0, 0, 0, 0);
        for (double rate : new double[] {-Double.MIN_VALUE, Math.nextUp(1.0), Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            Script r = new Script(new double[0]);
            assertThatThrownBy(() -> p.mutate(valid, rate, r)).isInstanceOf(IllegalArgumentException.class);
            assertThat(r.events).isEmpty(); r.exhausted();
        }
        assertThatThrownBy(() -> p.randomSolution(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> p.crossover(valid, valid, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> p.mutate(valid, .5, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void seededTopologyGridKeepsShapeFiniteValuesProjectionAndParentOwnership() {
        int cases = 0;
        for (int mode = 0; mode < 3; mode++) for (long seed = 0; seed < 12; seed++) for (double rate : new double[] {0, .25, 1}) {
            var p = typed(mode); Random r = new Random(seed);
            RealVector a = p.randomSolution(r), b = p.randomSolution(r); List<Double> beforeA = a.toList(), beforeB = b.toList();
            assertThat(a.toList()).allSatisfy(v -> assertThat(v).isBetween(-1.0, 1.0));
            assertThat(a.size()).isEqualTo(new int[] {4, 12, 11}[mode]);
            RealVector child = p.crossover(a, b, r), mutant = p.mutate(child, rate, r);
            assertThat(mutant.size()).isEqualTo(a.size()); assertThat(mutant.toList()).allSatisfy(v -> assertThat(v).isFinite().isBetween(-5.0, 5.0));
            assertThat(p.evaluate(mutant)).isFinite(); assertThat(a.toList()).containsExactlyElementsOf(beforeA); assertThat(b.toList()).containsExactlyElementsOf(beforeB);
            cases++;
        }
        assertThat(cases).isEqualTo(108);
    }

    @Test
    void legacyObservedTypedObservedAndTypedPlainRunsHaveExactTraceSnapshotAndRngParity() {
        int cases = 0;
        for (int topology = 0; topology < 2; topology++) for (int mating = 0; mating < 4; mating++) {
            for (int replacement = 0; replacement < 4; replacement++) for (long seed : new long[] {42, 773}) {
                var a = new Tracked<>(legacy(topology), (List<Double> v) -> List.copyOf(v));
                var b = new Tracked<>(typed(topology), RealVector::toList); var c = new Tracked<>(typed(topology), RealVector::toList);
                var config = new OptimizationConfig(6, 20, 3, 1, .25, seed, 13);
                List<ObjectiveStatistics> oldHistory = new ArrayList<>(), typedHistory = new ArrayList<>(); GeneticAlgorithm ga = new GeneticAlgorithm();
                var old = ga.solveWithReplacement(a, config, a::crossover, a::mutate, selection(mating), replacement(replacement), oldHistory::add);
                var observed = ga.solveWithReplacement(b, config, b::crossover, b::mutate, selection(mating), replacement(replacement), typedHistory::add);
                var plain = ga.solveWithReplacement(c, config, c::crossover, c::mutate, selection(mating), replacement(replacement));
                same(old, observed); same(old, plain);
                assertThat(a.values).containsExactlyElementsOf(b.values).containsExactlyElementsOf(c.values);
                assertThat(a.scores).containsExactlyElementsOf(b.scores).containsExactlyElementsOf(c.scores);
                assertThat(a.calls).isEqualTo(old.getEvaluations()); assertThat(b.calls).isEqualTo(observed.getEvaluations()); assertThat(c.calls).isEqualTo(plain.getEvaluations());
                assertThat(a.rng).isNotSameAs(b.rng); assertThat(b.rng).isNotSameAs(c.rng);
                long next = a.rng.nextLong(); assertThat(b.rng.nextLong()).isEqualTo(next); assertThat(c.rng.nextLong()).isEqualTo(next);
                int m = replacement == 3 ? 1 : 6 - replacement;
                assertThat(old.getGenerations()).isEqualTo(new int[] {1, 1, 1, 7}[replacement]);
                assertThat(old.getEvaluations()).isEqualTo(6L + (long) old.getGenerations() * m).isLessThanOrEqualTo(13L);
                assertThat(old.getTerminationReason()).isEqualTo(TerminationReason.EVALUATION_BUDGET);
                assertThat(oldHistory).hasSize(old.getGenerations() + 1); assertThat(typedHistory).hasSize(oldHistory.size());
                for (int g = 0; g < oldHistory.size(); g++) sameSnapshot(oldHistory.get(g), typedHistory.get(g));
                cases++;
            }
        }
        assertThat(cases).isEqualTo(64);
    }

    private static RealVectorNeuralNetworkProblem network() { return typed(0); }
    private static double[][] inputs(int mode) {
        return switch (mode) { case 0 -> new double[][] {{0}, {1}}; case 1 -> new double[][] {{.5, -1}, {-.25, .75}};
            case 2 -> new double[][] {{0, .5, 1}, {1, -.5, 0}}; default -> throw new AssertionError(); };
    }
    private static double[][] targets(int mode) { return mode == 1 ? new double[][] {{.2, .8}, {.6, .1}} : new double[][] {{.25}, {.75}}; }
    private static RealVectorNeuralNetworkProblem typed(int mode) { return new RealVectorNeuralNetworkProblem(inputs(mode), targets(mode), mode == 0 ? 1 : 2); }
    private static NeuralNetworkWeightProblem legacy(int mode) { return new NeuralNetworkWeightProblem(inputs(mode), targets(mode), mode == 0 ? 1 : 2); }
    private static ParentSelection selection(int mode) {
        return switch (mode) { case 0 -> new TournamentParentSelection(3); case 1 -> new RouletteParentSelection();
            case 2 -> new StochasticUniversalParentSelection(); case 3 -> new LinearRankParentSelection(); default -> throw new AssertionError(); };
    }
    private static <S> ReplacementPolicy<S> replacement(int mode) { return mode == 3 ? new SteadyStateReplacement<>() : new GenerationalReplacement<>(mode); }
    private static void same(OptimizationResult<List<Double>> a, OptimizationResult<RealVector> b) {
        assertThat(a.getBestSolution()).containsExactlyElementsOf(b.getBestSolution().toList());
        assertThat(Double.doubleToRawLongBits(a.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(b.getBestFitness()));
        assertThat(a.getGenerations()).isEqualTo(b.getGenerations()); assertThat(a.getEvaluations()).isEqualTo(b.getEvaluations());
        assertThat(a.getTerminationReason()).isEqualTo(b.getTerminationReason());
    }
    private static void sameSnapshot(ObjectiveStatistics a, ObjectiveStatistics b) {
        assertThat(a.getCompletedGenerations()).isEqualTo(b.getCompletedGenerations()); assertThat(a.getEvaluations()).isEqualTo(b.getEvaluations());
        assertThat(a.getPopulationSize()).isEqualTo(b.getPopulationSize()); assertThat(a.getObjectiveDirection()).isEqualTo(b.getObjectiveDirection());
        assertThat(Double.doubleToRawLongBits(a.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(b.getBestFitness()));
        assertThat(Double.doubleToRawLongBits(a.getWorstFitness())).isEqualTo(Double.doubleToRawLongBits(b.getWorstFitness()));
        assertThat(Double.doubleToRawLongBits(a.getMeanFitness())).isEqualTo(Double.doubleToRawLongBits(b.getMeanFitness()));
        assertThat(Double.doubleToRawLongBits(a.getSampleStandardDeviation())).isEqualTo(Double.doubleToRawLongBits(b.getSampleStandardDeviation()));
    }
    private static final class Tracked<S> implements OptimizationProblem<S> {
        final OptimizationProblem<S> delegate; final Function<S,List<Double>> coordinates;
        final List<List<Double>> values = new ArrayList<>(); final List<Double> scores = new ArrayList<>(); Random rng; long calls;
        Tracked(OptimizationProblem<S> delegate, Function<S,List<Double>> coordinates) { this.delegate=delegate; this.coordinates=coordinates; }
        void random(Random r) { if (rng==null) rng=r; assertThat(r).isSameAs(rng); }
        public String name() { return delegate.name(); }
        public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        public boolean isSolved(double score) { return delegate.isSolved(score); }
        public S randomSolution(Random r) { random(r); return delegate.randomSolution(r); }
        public double evaluate(S v) { calls++; double score=delegate.evaluate(v); values.add(List.copyOf(coordinates.apply(v))); scores.add(score); return score; }
        public S crossover(S a,S b,Random r) { random(r); return delegate.crossover(a,b,r); }
        public S mutate(S v,double rate,Random r) { random(r); return delegate.mutate(v,rate,r); }
    }
    private static final class Script extends Random {
        final double[] doubles,gaussians; final List<String> events=new ArrayList<>(); int di,gi;
        Script(double[] doubles,double... gaussians) { this.doubles=doubles.clone(); this.gaussians=gaussians.clone(); }
        @Override public double nextDouble() { if (di==doubles.length) throw new AssertionError("unexpected double"); events.add("D"); return doubles[di++]; }
        @Override public double nextGaussian() { if (gi==gaussians.length) throw new AssertionError("unexpected Gaussian"); events.add("G"); return gaussians[gi++]; }
        @Override protected int next(int bits) { throw new AssertionError("unexpected inherited RNG"); }
        void exhausted() { assertThat(di).isEqualTo(doubles.length); assertThat(gi).isEqualTo(gaussians.length); }
    }
}
