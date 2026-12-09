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

/**
 * Regression suite for the typed real-vector neural-network adapter, with independent MSE oracles, scripted operator traces and exact legacy/typed run parity. These tests characterize deterministic behavior, not predictive accuracy on unseen data.
 */
class RealVectorNeuralNetworkProblemTest {
    /**
     * Requires IllegalArgumentException for null or empty data, zero hidden width, ragged input or target matrices, NaN inputs and nonfinite or out-of-range targets.
     */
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

    /**
     * Pins name, minimization and false solved predicate; all-zero weights score .0625. A two-input, two-hidden, two-output fixture scores .0225477855814967 within 1e-15 for the given flattened vector.
     */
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

    /**
     * Changes original training rows and top-level entries after construction; identical score for fixed weights checks defensive data ownership.
     */
    @Test
    void trainingArraysAndRowsRemainDefensivelyOwnedByTheConsumer() {
        double[][] inputs = {{0}, {1}}, targets = {{.25}, {.75}};
        var p = new RealVectorNeuralNetworkProblem(inputs, targets, 1);
        RealVector weights = RealVector.of(1, .5, -1, .25); double original = p.evaluate(weights);
        inputs[0][0] = 100; inputs[1] = new double[] {-100};
        targets[0][0] = 1; targets[1] = new double[] {0};
        assertThat(p.evaluate(weights)).isEqualTo(original);
    }

    /**
     * Four draws 0,.25,.5,.75 produce [-1,-.5,0,.5] for a one-by-one-by-one topology. Requires exact draw count and detached toArray output.
     */
    @Test
    void initializationHasLiteralTopologyCoordinatesAndExactlyFourDoubleDraws() {
        Script r = new Script(new double[] {0, .25, .5, .75});
        RealVector weights = network().randomSolution(r);
        assertThat(weights.toArray()).containsExactly(-1, -.5, 0, .5);
        assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
        double[] copy = weights.toArray(); copy[0] = 99; assertThat(weights.get(0)).isEqualTo(-1);
    }

    /**
     * With alphas .25,.5,.75,0 requires [1,0,1,8], unchanged parents, four uniform draws and finite evaluation of an out-of-clamp parent. Crossover does not apply mutation projection.
     */
    @Test
    void crossoverRetainsIndependentAlphaOrderWithoutApplyingMutationBounds() {
        RealVector a = RealVector.of(-2, 4, 0, 8), b = RealVector.of(2, -4, 4, 8);
        Script r = new Script(new double[] {.25, .5, .75, 0});
        assertThat(network().crossover(a, b, r).toArray()).containsExactly(1, 0, 1, 8);
        assertThat(a.toArray()).containsExactly(-2, 4, 0, 8); assertThat(b.toArray()).containsExactly(2, -4, 4, 8);
        assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
        assertThat(network().evaluate(a)).isFinite();
    }

    /**
     * At rate .5, gates 0,.5,.25,.99 and Gaussian draws 4,-2 produce [5,-4.9,-.5,.25]; checks strict threshold, projection, unchanged parent and D,G,D,D,G,D ordering.
     */
    @Test
    void mutationUsesStrictGatesConditionalQuarterScaleGaussiansAndProjection() {
        RealVector parent = RealVector.of(4.9, -4.9, 0, .25);
        Script r = new Script(new double[] {0, .5, .25, .99}, new double[] {4, -2});
        assertThat(network().mutate(parent, .5, r).toArray()).containsExactly(5, -4.9, -.5, .25);
        assertThat(parent.toArray()).containsExactly(4.9, -4.9, 0, .25);
        assertThat(r.events).containsExactly("D", "G", "D", "D", "G", "D"); r.exhausted();
    }

    /**
     * For both signs of zero rate, consumes four gates without Gaussian noise but projects [10,-10,4,-4] to [5,-5,4,-4]. The input remains evaluable outside that interval.
     */
    @Test
    void zeroAndNegativeZeroStillDrawEveryGateAndProjectFiniteWeights() {
        for (double rate : new double[] {0, -0.0}) {
            Script r = new Script(new double[] {0, .25, .5, .75});
            assertThat(network().mutate(RealVector.of(10, -10, 4, -4), rate, r).toArray()).containsExactly(5, -5, 4, -4);
            assertThat(r.events).containsExactly("D", "D", "D", "D"); r.exhausted();
        }
        assertThat(network().evaluate(RealVector.of(10, -10, 4, -4))).isFinite();
    }

    /**
     * At rate one, requires [.25,-.25,.5,-.5] and alternating uniform/Gaussian calls for four coordinates.
     */
    @Test
    void rateOneStillUsesOneGateAndGaussianPerWeight() {
        Script r = new Script(new double[] {0, .25, .5, .99}, new double[] {1, -1, 2, -2});
        assertThat(network().mutate(RealVector.of(0, 0, 0, 0), 1, r).toArray()).containsExactly(.25, -.25, .5, -.5);
        assertThat(r.events).containsExactly("D", "G", "D", "G", "D", "G", "D", "G"); r.exhausted();
    }

    /**
     * Null or incorrect vector size fails evaluation, both crossover operand positions and mutation before RNG use. Null raises NullPointerException; wrong size raises IllegalArgumentException. Finite values beyond the clamp are legal inputs.
     */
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

    /**
     * Checks negative, above-one and nonfinite rates fail before drawing; null RNG is rejected for initialization, crossover and mutation. This is the typed boundary contract.
     */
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

    /**
     * Across 108 cases (three topologies, 12 seeds and three rates), checks initialization bounds and genome lengths 4,12,11, finite scores and mutation projection to [-5,5], with unchanged parents.
     */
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

    /**
     * Across 64 configurations (two topologies, four mating and four replacement policies, two seeds), compares legacy observed, typed observed and typed plain runs exactly. Checks candidates, score bits, counts, RNG identity and next value, observer snapshots, evaluation-budget termination and expected generation counts 1,1,1,7.
     */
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

    /**
     * Creates the smallest typed network fixture.
     * @return fresh one-input, one-hidden, one-output problem
     */
    private static RealVectorNeuralNetworkProblem network() { return typed(0); }
    /**
     * Provides new input matrices for the three tested topologies.
     * @param mode topology index
     * @return sample matrix
     */
    private static double[][] inputs(int mode) {
        return switch (mode) { case 0 -> new double[][] {{0}, {1}}; case 1 -> new double[][] {{.5, -1}, {-.25, .75}};
            case 2 -> new double[][] {{0, .5, 1}, {1, -.5, 0}}; default -> throw new AssertionError(); };
    }
    /**
     * Provides two output columns for topology one and a single output otherwise.
     * @param mode topology index
     * @return target matrix
     */
    private static double[][] targets(int mode) { return mode == 1 ? new double[][] {{.2, .8}, {.6, .1}} : new double[][] {{.25}, {.75}}; }
    /**
     * Constructs a typed fixture with one hidden unit for mode zero, two otherwise.
     * @param mode topology index
     * @return new typed problem
     */
    private static RealVectorNeuralNetworkProblem typed(int mode) { return new RealVectorNeuralNetworkProblem(inputs(mode), targets(mode), mode == 0 ? 1 : 2); }
    /**
     * Constructs the equivalent list-based fixture.
     * @param mode topology index
     * @return new legacy problem
     */
    private static NeuralNetworkWeightProblem legacy(int mode) { return new NeuralNetworkWeightProblem(inputs(mode), targets(mode), mode == 0 ? 1 : 2); }
    /**
     * Maps modes 0 through 3 to size-three tournament, roulette, SUS and linear rank respectively; unexpected modes fail the fixture.
     * @param mode selection index
     * @return fresh selection policy
     */
    private static ParentSelection selection(int mode) {
        return switch (mode) { case 0 -> new TournamentParentSelection(3); case 1 -> new RouletteParentSelection();
            case 2 -> new StochasticUniversalParentSelection(); case 3 -> new LinearRankParentSelection(); default -> throw new AssertionError(); };
    }
    /**
     * Mode three selects steady state; modes zero through two select generational replacement with that elite count.
     * @param <S> candidate representation
     * @param mode replacement index
     * @return fresh policy
     */
    private static <S> ReplacementPolicy<S> replacement(int mode) { return mode == 3 ? new SteadyStateReplacement<>() : new GenerationalReplacement<>(mode); }
    /**
     * Compares best vector coordinates, raw objective bits, completed generations, evaluation count and termination reason across the legacy and typed results.
     * @param a legacy result
     * @param b typed result
     */
    private static void same(OptimizationResult<List<Double>> a, OptimizationResult<RealVector> b) {
        assertThat(a.getBestSolution()).containsExactlyElementsOf(b.getBestSolution().toList());
        assertThat(Double.doubleToRawLongBits(a.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(b.getBestFitness()));
        assertThat(a.getGenerations()).isEqualTo(b.getGenerations()); assertThat(a.getEvaluations()).isEqualTo(b.getEvaluations());
        assertThat(a.getTerminationReason()).isEqualTo(b.getTerminationReason());
    }
    /**
     * Compares generation, evaluations, population size, direction and raw bits of best, worst, mean and sample deviation.
     * @param a reference observation
     * @param b typed observation
     */
    private static void sameSnapshot(ObjectiveStatistics a, ObjectiveStatistics b) {
        assertThat(a.getCompletedGenerations()).isEqualTo(b.getCompletedGenerations()); assertThat(a.getEvaluations()).isEqualTo(b.getEvaluations());
        assertThat(a.getPopulationSize()).isEqualTo(b.getPopulationSize()); assertThat(a.getObjectiveDirection()).isEqualTo(b.getObjectiveDirection());
        assertThat(Double.doubleToRawLongBits(a.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(b.getBestFitness()));
        assertThat(Double.doubleToRawLongBits(a.getWorstFitness())).isEqualTo(Double.doubleToRawLongBits(b.getWorstFitness()));
        assertThat(Double.doubleToRawLongBits(a.getMeanFitness())).isEqualTo(Double.doubleToRawLongBits(b.getMeanFitness()));
        assertThat(Double.doubleToRawLongBits(a.getSampleStandardDeviation())).isEqualTo(Double.doubleToRawLongBits(b.getSampleStandardDeviation()));
    }
    /**
     * Instrumentation wrapper that records evaluated coordinate snapshots and scores and asserts one RNG reference per run.
     * @param <S> candidate representation
     */
    private static final class Tracked<S> implements OptimizationProblem<S> {
        /**
         * Underlying optimization problem.
         */
        final OptimizationProblem<S> delegate; /**
  * Function converting candidates into coordinate lists for representation-neutral comparison.
  */
    final Function<S,List<Double>> coordinates;
        /**
         * Ordered snapshots of evaluated candidates.
         */
        final List<List<Double>> values = new ArrayList<>(); /**
  * Ordered raw objective scores.
  */
    final List<Double> scores = new ArrayList<>(); /**
  * First random-generator reference captured in this run.
  */
    Random rng; /**
  * Direct objective callback count.
  */
    long calls;
        /**
         * Stores the delegate and coordinate extractor.
         * @param delegate instrumented problem
         * @param coordinates representation-neutral extractor
         */
        Tracked(OptimizationProblem<S> delegate, Function<S,List<Double>> coordinates) { this.delegate=delegate; this.coordinates=coordinates; }
        /**
         * Captures first RNG and requires subsequent callbacks to use the same object.
         * @param r random source
         */
        void random(Random r) { if (rng==null) rng=r; assertThat(r).isSameAs(rng); }
        /**
         * Returns delegate name.
         * @return problem label
         */
        public String name() { return delegate.name(); }
        /**
         * Returns delegate direction.
         * @return objective direction
         */
        public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        /**
         * Preserves stopping predicate.
         * @param score raw objective
         * @return delegate decision
         */
        public boolean isSolved(double score) { return delegate.isSolved(score); }
        /**
         * Checks stream identity before initialization.
         * @param r random source
         * @return initialized candidate
         */
        public S randomSolution(Random r) { random(r); return delegate.randomSolution(r); }
        /**
         * Counts evaluation and records a copied coordinate list and score.
         * @param v evaluated candidate
         * @return raw objective
         */
        public double evaluate(S v) { calls++; double score=delegate.evaluate(v); values.add(List.copyOf(coordinates.apply(v))); scores.add(score); return score; }
        /**
         * Checks stream identity and delegates recombination.
         * @param a first parent
         * @param b second parent
         * @param r random source
         * @return child
         */
        public S crossover(S a,S b,Random r) { random(r); return delegate.crossover(a,b,r); }
        /**
         * Checks stream identity and delegates mutation.
         * @param v candidate
         * @param rate mutation probability
         * @param r random source
         * @return mutant
         */
        public S mutate(S v,double rate,Random r) { random(r); return delegate.mutate(v,rate,r); }
    }
    /**
     * Strict scripted random fixture; separate uniform and Gaussian sequences and an ordered event log expose accidental extra or reordered calls.
     */
    private static final class Script extends Random {
        /**
         * Private copies of the uniform and Gaussian inputs.
         */
        final double[] doubles,gaussians; /**
  * Ordered draw kinds: D for uniform, G for Gaussian.
  */
    final List<String> events=new ArrayList<>(); /**
  * Next unread index for each scripted sequence.
  */
    int di,gi;
        /**
         * Copies both scripts so caller mutation cannot affect the oracle.
         * @param doubles uniform sequence
         * @param gaussians Gaussian sequence
         */
        Script(double[] doubles,double... gaussians) { this.doubles=doubles.clone(); this.gaussians=gaussians.clone(); }
        /**
         * Records a D event and consumes the next uniform value; fails on over-consumption.
         * @return next scripted uniform
         */
        @Override public double nextDouble() { if (di==doubles.length) throw new AssertionError("unexpected double"); events.add("D"); return doubles[di++]; }
        /**
         * Records a G event and consumes the next Gaussian value; fails on over-consumption.
         * @return next scripted Gaussian
         */
        @Override public double nextGaussian() { if (gi==gaussians.length) throw new AssertionError("unexpected Gaussian"); events.add("G"); return gaussians[gi++]; }
        /**
         * Rejects any use of the inherited primitive generator, preventing fallback randomness.
         * @param bits requested bit count
         * @return never returns
         */
        @Override protected int next(int bits) { throw new AssertionError("unexpected inherited RNG"); }
        /**
         * Requires both scripts to be fully consumed, detecting missing draws.
         */
        void exhausted() { assertThat(di).isEqualTo(doubles.length); assertThat(gi).isEqualTo(gaussians.length); }
    }
}
