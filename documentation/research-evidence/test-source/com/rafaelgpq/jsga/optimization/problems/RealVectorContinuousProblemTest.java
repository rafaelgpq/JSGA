package com.rafaelgpq.jsga.optimization.problems;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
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

class RealVectorContinuousProblemTest {
    private static final ContinuousFunctionProblem.Function SPHERE = ContinuousFunctionProblem.Function.SPHERE;

    @Test
    void constructorRetainsLegacySettingsValidationAndExplicitlyRejectsInfiniteSpan() {
        assertThatThrownBy(() -> new RealVectorContinuousProblem(0, -2, 2, SPHERE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorContinuousProblem(2, 2, 2, SPHERE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorContinuousProblem(2, 2, -2, SPHERE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorContinuousProblem(2, Double.NaN, 2, SPHERE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorContinuousProblem(2, -2, Double.POSITIVE_INFINITY, SPHERE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorContinuousProblem(2, -2, 2, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RealVectorContinuousProblem(1, -Double.MAX_VALUE, Double.MAX_VALUE, SPHERE))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("span");
    }

    @Test
    void metadataObjectivesAndSolvedRulesMatchTheExistingConsumer() {
        for (var function : ContinuousFunctionProblem.Function.values()) {
            var typed = new RealVectorContinuousProblem(2, -2, 2, function);
            var list = new ContinuousFunctionProblem(2, -2, 2, function);
            assertThat(typed.name()).isEqualTo(list.name()); assertThat(typed.objectiveDirection()).isEqualTo(ObjectiveDirection.MINIMIZE);
            assertThat(typed.evaluate(RealVector.of(1, -2))).isEqualTo(list.evaluate(List.of(1.0, -2.0)));
            for (double score : new double[] {0, 1e-8, Math.nextUp(1e-8), 1}) assertThat(typed.isSolved(score)).isEqualTo(list.isSolved(score));
        }
        assertThat(problem(2).evaluate(RealVector.of(1, -2))).isEqualTo(5);
        assertThat(new RealVectorContinuousProblem(2, -2, 2, ContinuousFunctionProblem.Function.RASTRIGIN).evaluate(RealVector.of(1, 0))).isEqualTo(1);
        assertThat(new RealVectorContinuousProblem(2, -2, 2, ContinuousFunctionProblem.Function.ROSENBROCK).evaluate(RealVector.of(0, 0))).isEqualTo(1);
    }

    @Test
    void typedInitializationUsesLiteralCoordinatesAndExactlyOneDoublePerCoordinate() {
        Script r = new Script(new double[] {0, .25, .75});
        RealVector value = problem(3).randomSolution(r);
        assertThat(value.toArray()).containsExactly(-2, -1, 1);
        assertThat(r.events).containsExactly("D", "D", "D"); r.exhausted();
        double[] exposed = value.toArray(); exposed[0] = 99; assertThat(value.get(0)).isEqualTo(-2);
    }

    @Test
    void typedCrossoverPreservesLiteralAlphaOrderAndParentValues() {
        RealVector first = RealVector.of(-2, 0, 2), second = RealVector.of(2, 2, -2);
        Script r = new Script(new double[] {.25, .5, .75});
        RealVector child = problem(3).crossover(first, second, r);
        assertThat(child.toArray()).containsExactly(1, 1, 1);
        assertThat(first.toArray()).containsExactly(-2, 0, 2); assertThat(second.toArray()).containsExactly(2, 2, -2);
        assertThat(r.events).containsExactly("D", "D", "D"); r.exhausted();
    }

    @Test
    void typedMutationPreservesStrictGateConditionalGaussianScaleAndClamps() {
        RealVector parent = RealVector.of(1.9, -1.9, .25);
        Script r = new Script(new double[] {0, .5, .25}, new double[] {10, -10});
        assertThat(problem(3).mutate(parent, .5, r).toArray()).containsExactly(2, -1.9, -2);
        assertThat(parent.toArray()).containsExactly(1.9, -1.9, .25);
        assertThat(r.events).containsExactly("D", "G", "D", "D", "G"); r.exhausted();
    }

    @Test
    void zeroSignedZeroAndOneRatesRetainTheLegacyGateBudget() {
        for (double rate : new double[] {0, -0.0}) {
            Script r = new Script(new double[] {0, .5, .99});
            assertThat(problem(3).mutate(RealVector.of(-2, 0, 2), rate, r).toArray()).containsExactly(-2, 0, 2);
            assertThat(r.events).containsExactly("D", "D", "D"); r.exhausted();
        }
        Script r = new Script(new double[] {0, .5, .99}, new double[] {1.25, -1.25, 0});
        assertThat(problem(3).mutate(RealVector.of(0, 0, .25), 1, r).toArray()).containsExactly(.5, -.5, .25);
        assertThat(r.events).containsExactly("D", "G", "D", "G", "D", "G"); r.exhausted();
    }

    @Test
    void nullShapeAndDomainErrorsHappenBeforeRandomDraws() {
        var p = problem(2); RealVector valid = RealVector.of(-2, 2);
        for (RealVector invalid : new RealVector[] {null, RealVector.of(), RealVector.of(0), RealVector.of(0, 0, 0),
                RealVector.of(Math.nextDown(-2.0), 0), RealVector.of(0, Math.nextUp(2.0))}) {
            Script r = new Script(new double[0]);
            Class<? extends Throwable> type = invalid == null ? NullPointerException.class : IllegalArgumentException.class;
            assertThatThrownBy(() -> p.evaluate(invalid)).isInstanceOf(type);
            assertThatThrownBy(() -> p.crossover(invalid, valid, r)).isInstanceOf(type);
            assertThatThrownBy(() -> p.crossover(valid, invalid, r)).isInstanceOf(type);
            assertThatThrownBy(() -> p.mutate(invalid, .5, r)).isInstanceOf(type);
            assertThat(r.events).isEmpty(); r.exhausted();
        }
    }

    @Test
    void suppliedRandomIsRequiredOnEveryRandomizedBoundary() {
        var p = problem(2); RealVector value = RealVector.of(0, 1);
        assertThatThrownBy(() -> p.randomSolution(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> p.crossover(value, value, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> p.mutate(value, .5, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void typedMutationRejectsInvalidRatesWithoutAnyDraw() {
        for (double rate : new double[] {-Double.MIN_VALUE, Math.nextUp(1.0), Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            Script r = new Script(new double[0]);
            assertThatThrownBy(() -> problem(2).mutate(RealVector.of(0, 1), rate, r)).isInstanceOf(IllegalArgumentException.class);
            assertThat(r.events).isEmpty(); r.exhausted();
        }
    }

    @Test
    void seededOrdinaryDomainGridPreservesFiniteBoundsShapeAndParents() {
        int cases = 0;
        for (var function : ContinuousFunctionProblem.Function.values()) for (int n : new int[] {1, 3, 7}) {
            var p = new RealVectorContinuousProblem(n, -2, 2, function);
            for (long seed = 0; seed < 12; seed++) for (double rate : new double[] {0, .25, 1}) {
                Random r = new Random(seed); RealVector first = p.randomSolution(r), second = p.randomSolution(r);
                List<Double> originalFirst = first.toList(), originalSecond = second.toList();
                RealVector child = p.crossover(first, second, r), mutant = p.mutate(child, rate, r);
                assertThat(mutant.size()).isEqualTo(n); assertThat(mutant.toList()).allSatisfy(v -> assertThat(v).isFinite().isBetween(-2.0, 2.0));
                assertThat(first.toList()).containsExactlyElementsOf(originalFirst); assertThat(second.toList()).containsExactlyElementsOf(originalSecond);
                assertThat(p.evaluate(mutant)).isFinite(); cases++;
            }
        }
        assertThat(cases).isEqualTo(324);
    }

    @Test
    void directTypedAndListCallbacksRetainCoordinateBitsAndNextRngValue() {
        for (var function : ContinuousFunctionProblem.Function.values()) for (long seed : new long[] {42, 773}) {
            var typed = new RealVectorContinuousProblem(3, -2, 2, function); var legacy = new ContinuousFunctionProblem(3, -2, 2, function);
            Random a = new Random(seed), b = new Random(seed);
            RealVector first = typed.randomSolution(a), second = typed.randomSolution(a);
            List<Double> left = legacy.randomSolution(b), right = legacy.randomSolution(b);
            assertThat(first.toList()).containsExactlyElementsOf(left); assertThat(second.toList()).containsExactlyElementsOf(right);
            for (double rate : new double[] {0, .25, 1}) {
                RealVector x = typed.mutate(typed.crossover(first, second, a), rate, a);
                List<Double> y = legacy.mutate(legacy.crossover(left, right, b), rate, b);
                assertThat(x.toList()).containsExactlyElementsOf(y);
                assertThat(Double.doubleToRawLongBits(typed.evaluate(x))).isEqualTo(Double.doubleToRawLongBits(legacy.evaluate(y)));
            }
            assertThat(a.nextLong()).isEqualTo(b.nextLong());
        }
    }

    @Test
    void typedObservedAndUnobservedRunsMatchLegacyAcrossFunctionsSelectionAndReplacement() {
        int cases = 0;
        for (var function : ContinuousFunctionProblem.Function.values()) for (int mating = 0; mating < 4; mating++) {
            for (int replacement = 0; replacement < 4; replacement++) for (long seed : new long[] {42, 773}) {
                var legacy = new Tracked<>(new ContinuousFunctionProblem(3, -2, 2, function), (List<Double> v) -> List.copyOf(v));
                var observed = new Tracked<>(new RealVectorContinuousProblem(3, -2, 2, function), RealVector::toList);
                var plain = new Tracked<>(new RealVectorContinuousProblem(3, -2, 2, function), RealVector::toList);
                var config = new OptimizationConfig(6, 20, 3, 1, .25, seed, 13);
                List<ObjectiveStatistics> oldHistory = new ArrayList<>(), typedHistory = new ArrayList<>(); GeneticAlgorithm ga = new GeneticAlgorithm();
                var a = ga.solveWithReplacement(legacy, config, legacy::crossover, legacy::mutate, selection(mating), replacement(replacement), oldHistory::add);
                var b = ga.solveWithReplacement(observed, config, observed::crossover, observed::mutate, selection(mating), replacement(replacement), typedHistory::add);
                var c = ga.solveWithReplacement(plain, config, plain::crossover, plain::mutate, selection(mating), replacement(replacement));
                same(a, b, b.getBestSolution().toList()); same(a, c, c.getBestSolution().toList());
                assertThat(legacy.values).containsExactlyElementsOf(observed.values).containsExactlyElementsOf(plain.values);
                assertThat(legacy.scores).containsExactlyElementsOf(observed.scores).containsExactlyElementsOf(plain.scores);
                assertThat(legacy.calls).isEqualTo(a.getEvaluations()); assertThat(observed.calls).isEqualTo(b.getEvaluations()); assertThat(plain.calls).isEqualTo(c.getEvaluations());
                assertThat(legacy.rng).isNotSameAs(observed.rng); assertThat(observed.rng).isNotSameAs(plain.rng);
                long next = legacy.rng.nextLong(); assertThat(observed.rng.nextLong()).isEqualTo(next); assertThat(plain.rng.nextLong()).isEqualTo(next);
                assertThat(oldHistory).hasSize(a.getGenerations() + 1); assertThat(typedHistory).hasSize(oldHistory.size());
                int m = replacement == 3 ? 1 : 6 - replacement;
                assertThat(a.getEvaluations()).isEqualTo(6L + (long) a.getGenerations() * m).isLessThanOrEqualTo(13L);
                for (int g = 0; g < oldHistory.size(); g++) sameSnapshot(oldHistory.get(g), typedHistory.get(g));
                cases++;
            }
        }
        assertThat(cases).isEqualTo(96);
    }

    private static RealVectorContinuousProblem problem(int n) { return new RealVectorContinuousProblem(n, -2, 2, SPHERE); }
    private static ParentSelection selection(int mode) {
        return switch (mode) { case 0 -> new TournamentParentSelection(3); case 1 -> new RouletteParentSelection();
            case 2 -> new StochasticUniversalParentSelection(); case 3 -> new LinearRankParentSelection(); default -> throw new AssertionError(); };
    }
    private static <S> ReplacementPolicy<S> replacement(int mode) { return mode == 3 ? new SteadyStateReplacement<>() : new GenerationalReplacement<>(mode); }
    private static void same(OptimizationResult<List<Double>> a, OptimizationResult<RealVector> b, List<Double> values) {
        assertThat(a.getBestSolution()).containsExactlyElementsOf(values); assertThat(a.getBestFitness()).isEqualTo(b.getBestFitness());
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
        Tracked(OptimizationProblem<S> delegate, Function<S,List<Double>> coordinates) { this.delegate = delegate; this.coordinates = coordinates; }
        void random(Random r) { if (rng == null) rng = r; assertThat(r).isSameAs(rng); }
        public String name() { return delegate.name(); }
        public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        public boolean isSolved(double value) { return delegate.isSolved(value); }
        public S randomSolution(Random r) { random(r); return delegate.randomSolution(r); }
        public double evaluate(S v) { calls++; double score = delegate.evaluate(v); values.add(List.copyOf(coordinates.apply(v))); scores.add(score); return score; }
        public S crossover(S a, S b, Random r) { random(r); return delegate.crossover(a,b,r); }
        public S mutate(S v, double rate, Random r) { random(r); return delegate.mutate(v,rate,r); }
    }
    private static final class Script extends Random {
        final double[] doubles, gaussians; final List<String> events = new ArrayList<>(); int di, gi;
        Script(double[] doubles, double... gaussians) { this.doubles=doubles.clone(); this.gaussians=gaussians.clone(); }
        @Override public double nextDouble() { if (di==doubles.length) throw new AssertionError("unexpected double"); events.add("D"); return doubles[di++]; }
        @Override public double nextGaussian() { if (gi==gaussians.length) throw new AssertionError("unexpected Gaussian"); events.add("G"); return gaussians[gi++]; }
        @Override protected int next(int bits) { throw new AssertionError("unexpected inherited RNG"); }
        void exhausted() { assertThat(di).isEqualTo(doubles.length); assertThat(gi).isEqualTo(gaussians.length); }
    }
}
