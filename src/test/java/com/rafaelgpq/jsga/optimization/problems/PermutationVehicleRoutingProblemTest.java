package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.optimization.operator.permutation.OrderedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.PartiallyMappedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.SwapMutation;
import com.rafaelgpq.jsga.representation.Permutation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression suite for the capacitated vehicle-routing permutation adapter: greedy route splits and fleet penalties, large-demand arithmetic, exact variation and ownership contracts, and seeded end-to-end replay.
 */
class PermutationVehicleRoutingProblemTest {

    /**
     * Zero absolute tolerance for the exact numerical fixtures.
     */
    private static final double EPSILON = 0.0;

    /**
     * Accepts one customer at distance two with round-trip score four. Rejects invalid location lists, demand counts or values, capacity and fleet, and null operators.
     */
    @Test
    void acceptsSingleCustomerAndRejectsInvalidModelsAndNullOperators() {
        assertThat(new PermutationVehicleRoutingProblem(cities(0, 0, 2, 0), new int[]{1}, 1, 1)
                .evaluate(perm(0))).isEqualTo(4.0, withinZero());

        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(cities(0, 0), new int[0], 1, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(null, new int[]{1}, 1, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(cities(0, 0, 1, 0), new int[]{2}, 1, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(cities(0, 0, 1, 0), new int[]{1}, 1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(cities(0, 0, 1, 0), null, 1, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(cities(0, 0, 1, 0), new int[]{1, 1}, 1, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(cities(0, 0, 1, 0), new int[]{1}, 0, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(cities(0, 0, 1, 0), new int[]{0}, 1, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(cities(0, 0, 1, 0), new int[]{-1}, 1, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(
                Arrays.asList(new TspProblem.City(0, 0), null), new int[]{1}, 1, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(cities(0, 0, 1, 0), new int[]{1}, 1, 1,
                null, new SwapMutation())).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PermutationVehicleRoutingProblem(cities(0, 0, 1, 0), new int[]{1}, 1, 1,
                new OrderedCrossover(), null)).isInstanceOf(NullPointerException.class);
    }

    /**
     * Mutates source location list and demand array after construction and requires unchanged score. Checks legacy name, minimization and always-false stopping predicate even for zero and nonfinite scores.
     */
    @Test
    void snapshotsConfigurationAndExposesDirectionAndSolvedPredicate() {
        List<TspProblem.City> locations = new ArrayList<>(fourCustomerLocations());
        int[] demands = {2, 1, 2, 1};
        PermutationVehicleRoutingProblem problem = new PermutationVehicleRoutingProblem(locations, demands, 3, 2);
        double before = problem.evaluate(perm(0, 1, 2, 3));
        locations.set(1, new TspProblem.City(99.0, 99.0));
        demands[0] = 3;

        assertThat(problem.evaluate(perm(0, 1, 2, 3))).isEqualTo(before, withinZero());
        assertThat(problem.name()).isEqualTo(new VehicleRoutingProblem(fourCustomerLocations(),
                new int[]{2, 1, 2, 1}, 3, 2).name());
        assertThat(problem.objectiveDirection()).isEqualTo(ObjectiveDirection.MINIMIZE);
        assertThat(problem.isSolved(0.0)).isFalse();
        assertThat(problem.isSolved(-0.0)).isFalse();
        assertThat(problem.isSolved(-1.0)).isFalse();
        assertThat(problem.isSolved(Double.NaN)).isFalse();
        assertThat(problem.isSolved(Double.POSITIVE_INFINITY)).isFalse();
        assertThat(problem.isSolved(Double.NEGATIVE_INFINITY)).isFalse();
    }

    /**
     * Pins 18 literal greedy split scores for six orders and fleet sizes one to three; compares four orders per fleet against legacy evaluation. Demonstrates fleet penalties and order-dependent split behavior.
     */
    @Test
    void evaluatesLiteralGreedySplitOraclesAndMatchesLegacyScorer() {
        assertScore(1, perm(0, 1, 2, 3), 41.0);
        assertScore(2, perm(0, 1, 2, 3), 12.0);
        assertScore(3, perm(0, 1, 2, 3), 12.0);
        assertScore(1, perm(3, 2, 1, 0), 41.0);
        assertScore(2, perm(3, 2, 1, 0), 12.0);
        assertScore(3, perm(3, 2, 1, 0), 12.0);
        assertScore(1, perm(0, 1, 3, 2), 41.0);
        assertScore(2, perm(0, 1, 3, 2), 12.0);
        assertScore(3, perm(0, 1, 3, 2), 12.0);
        assertScore(1, perm(2, 1, 3, 0), 43.0);
        assertScore(2, perm(2, 1, 3, 0), 14.0);
        assertScore(3, perm(2, 1, 3, 0), 14.0);
        assertScore(1, perm(0, 2, 1, 3), 74.0);
        assertScore(2, perm(0, 2, 1, 3), 49.0);
        assertScore(3, perm(0, 2, 1, 3), 16.0);
        assertScore(1, perm(2, 0, 3, 1), 76.0);
        assertScore(2, perm(2, 0, 3, 1), 51.0);
        assertScore(3, perm(2, 0, 3, 1), 18.0);

        for (int fleet = 1; fleet <= 3; fleet++) {
            VehicleRoutingProblem legacy = new VehicleRoutingProblem(fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, fleet);
            PermutationVehicleRoutingProblem typed = new PermutationVehicleRoutingProblem(
                    fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, fleet);
            for (Permutation order : List.of(perm(0, 1, 2, 3), perm(0, 2, 1, 3), perm(2, 0, 3, 1), perm(2, 1, 3, 0))) {
                assertThat(typed.evaluate(order)).isEqualTo(legacy.evaluate(toList(order)), withinZero());
            }
        }
    }

    /**
     * Pins zero-distance singleton score zero with false solved predicate. With demands Integer.MAX_VALUE and one, requires six for two vehicles and 17 for one, in both customer orders, guarding overflow.
     */
    @Test
    void scoresSingleCustomerAndLargeDemandOverflowCases() {
        PermutationVehicleRoutingProblem zero = new PermutationVehicleRoutingProblem(cities(0, 0, 0, 0), new int[]{1}, 1, 1);
        assertThat(zero.evaluate(perm(0))).isEqualTo(0.0, withinZero());
        assertThat(zero.isSolved(zero.evaluate(perm(0)))).isFalse();

        PermutationVehicleRoutingProblem overflow = new PermutationVehicleRoutingProblem(
                cities(0, 0, 1, 0, 2, 0), new int[]{Integer.MAX_VALUE, 1}, Integer.MAX_VALUE, 2);
        assertThat(overflow.evaluate(perm(0, 1))).isEqualTo(6.0, withinZero());
        assertThat(overflow.evaluate(perm(1, 0))).isEqualTo(6.0, withinZero());
        PermutationVehicleRoutingProblem oneVehicle = new PermutationVehicleRoutingProblem(
                cities(0, 0, 1, 0, 2, 0), new int[]{Integer.MAX_VALUE, 1}, Integer.MAX_VALUE, 1);
        assertThat(oneVehicle.evaluate(perm(0, 1))).isEqualTo(17.0, withinZero());
        assertThat(oneVehicle.evaluate(perm(1, 0))).isEqualTo(17.0, withinZero());
    }

    /**
     * Scripted shuffle yields [1,2,3,0] at bounds 4,3,2 and seed 42 yields [3,1,0,2]; null generator fails.
     */
    @Test
    void rawInitializationUsesExactBoundsAndSeedOrder() {
        PermutationVehicleRoutingProblem problem = fourCustomerProblem(2);
        ScriptedRandom scripted = new ScriptedRandom(new int[]{0, 0, 0}, new double[0]);
        assertThat(problem.randomSolution(scripted)).isEqualTo(perm(1, 2, 3, 0));
        assertThat(scripted.intBounds).containsExactly(4, 3, 2);
        assertExhausted(scripted);

        assertThat(problem.randomSolution(new Random(42L))).isEqualTo(perm(3, 1, 0, 2));
        assertThatThrownBy(() -> problem.randomSolution(null)).isInstanceOf(NullPointerException.class);
    }

    /**
     * Pins OX child [0,1,3,2] score 12, PMX child [2,1,3,0] score 14, and swap [0,2,1,3] score 49. Checks integer bounds and event order; either signed-zero mutation rate is draw-free.
     */
    @Test
    void actualOperatorsProduceFixedResultsAndDrawSequences() {
        PermutationVehicleRoutingProblem problem = fourCustomerProblem(2);
        ScriptedRandom ox = new ScriptedRandom(new int[]{1, 1}, new double[0]);
        Permutation oxChild = problem.crossover(perm(0, 1, 2, 3), perm(2, 0, 3, 1), ox);
        assertThat(oxChild).isEqualTo(perm(0, 1, 3, 2));
        assertThat(problem.evaluate(oxChild)).isEqualTo(12.0, withinZero());
        assertThat(ox.intBounds).containsExactly(5, 4);
        assertThat(ox.events).containsExactly("I(5)", "I(4)");
        assertExhausted(ox);

        PermutationVehicleRoutingProblem pmx = new PermutationVehicleRoutingProblem(fourCustomerLocations(),
                new int[]{2, 1, 2, 1}, 3, 2, new PartiallyMappedCrossover(), new SwapMutation());
        ScriptedRandom pmxRandom = new ScriptedRandom(new int[]{1, 1}, new double[0]);
        Permutation pmxChild = pmx.crossover(perm(0, 1, 2, 3), perm(2, 0, 3, 1), pmxRandom);
        assertThat(pmxChild).isEqualTo(perm(2, 1, 3, 0));
        assertThat(pmx.evaluate(pmxChild)).isEqualTo(14.0, withinZero());
        assertThat(pmxRandom.intBounds).containsExactly(5, 4);
        assertThat(pmxRandom.events).containsExactly("I(5)", "I(4)");
        assertExhausted(pmxRandom);

        ScriptedRandom swap = new ScriptedRandom(new int[]{1, 1}, new double[]{0.1});
        Permutation mutant = problem.mutate(perm(0, 1, 2, 3), 1.0, swap);
        assertThat(mutant).isEqualTo(perm(0, 2, 1, 3));
        assertThat(problem.evaluate(mutant)).isEqualTo(49.0, withinZero());
        assertThat(swap.events).containsExactly("D", "I(4)", "I(3)");
        assertExhausted(swap);

        ScriptedRandom noDraw = new ScriptedRandom(new int[0], new double[0]);
        assertThat(problem.mutate(perm(0, 1, 2, 3), 0.0, noDraw)).isEqualTo(perm(0, 1, 2, 3));
        assertThat(problem.mutate(perm(0, 1, 2, 3), -0.0, noDraw)).isEqualTo(perm(0, 1, 2, 3));
        assertThat(noDraw.events).isEmpty();
    }

    /**
     * For singleton with either crossover, initialization, crossover and unit-rate mutation all return [0] with no draws. Null RNG remains invalid.
     */
    @Test
    void singletonCrossoverAndMutationConsumeNoDraws() {
        for (boolean pmx : new boolean[]{false, true}) {
            CrossoverOperator<Permutation> crossover = pmx
                    ? new PartiallyMappedCrossover() : new OrderedCrossover();
            PermutationVehicleRoutingProblem problem = new PermutationVehicleRoutingProblem(
                    cities(0, 0, 2, 0), new int[]{1}, 1, 1, crossover, new SwapMutation());
            ScriptedRandom strict = new ScriptedRandom(new int[0], new double[0]);
            assertThat(problem.randomSolution(strict)).isEqualTo(perm(0));
            assertThat(problem.crossover(perm(0), perm(0), strict)).isEqualTo(perm(0));
            assertThat(problem.mutate(perm(0), 1.0, strict)).isEqualTo(perm(0));
            assertThat(strict.events).isEmpty();
            assertExhausted(strict);
            assertThatThrownBy(() -> problem.randomSolution(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> problem.crossover(perm(0), perm(0), null))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> problem.mutate(perm(0), 1.0, null))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    /**
     * Checks exact original parent and RNG references and one crossover call; three mutation invocations forward original candidate, RNG and raw rate bits including negative zero.
     */
    @Test
    void forwardsOriginalObjectsRateAndRandomExactlyOnce() {
        RecordingCrossover crossover = new RecordingCrossover();
        RecordingMutation mutation = new RecordingMutation();
        PermutationVehicleRoutingProblem problem = new PermutationVehicleRoutingProblem(
                fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, 2, crossover, mutation);
        Permutation first = perm(0, 1, 2, 3);
        Permutation second = perm(2, 0, 3, 1);
        Random random = new Random(1L);

        problem.crossover(first, second, random);
        assertThat(crossover.calls).isEqualTo(1);
        assertThat(crossover.first).isSameAs(first);
        assertThat(crossover.second).isSameAs(second);
        assertThat(crossover.random).isSameAs(random);

        double[] rates = {0.0, 0.37, -0.0};
        for (int i = 0; i < rates.length; i++) {
            double rate = rates[i];
            problem.mutate(first, rate, random);
            assertThat(mutation.calls).isEqualTo(i + 1);
            assertThat(Double.doubleToRawLongBits(mutation.rate)).isEqualTo(Double.doubleToRawLongBits(rate));
            assertThat(mutation.solution).isSameAs(first);
            assertThat(mutation.random).isSameAs(random);
        }
        assertThat(mutation.calls).isEqualTo(3);
    }

    /**
     * Rejects null, empty or incorrect-domain permutations, null RNG and invalid mutation rates before either configured operator or any draw.
     */
    @Test
    void rejectsInvalidInputBeforeCallbacksOrDraws() {
        CountingCrossover crossover = new CountingCrossover();
        CountingMutation mutation = new CountingMutation();
        PermutationVehicleRoutingProblem problem = new PermutationVehicleRoutingProblem(
                fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, 2, crossover, mutation);
        ScriptedRandom strict = new ScriptedRandom(new int[0], new double[0]);

        assertThatThrownBy(() -> problem.evaluate(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.evaluate(perm(0, 1, 2))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> problem.evaluate(perm(0, 1, 2, 4))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> problem.evaluate(perm(1, 2, 3, 4))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> problem.evaluate(perm(-1, 0, 1, 2))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> problem.crossover(null, perm(0, 1, 2, 3), strict)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.crossover(perm(0, 1, 2, 3), null, strict)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.crossover(perm(0, 1, 2, 3), perm(0, 1, 2, 3), null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.crossover(perm(1, 2, 3, 4), perm(0, 1, 2, 3), strict))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> problem.crossover(perm(0, 1, 2, 3), perm(1, 2, 3, 4), strict))
                .isInstanceOf(IllegalArgumentException.class);
        for (double rate : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -0.1, 1.1}) {
            assertThatThrownBy(() -> problem.mutate(perm(0, 1, 2, 3), rate, strict))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> problem.mutate(null, 0.5, strict)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.mutate(perm(0, 1, 2, 3), 0.5, null)).isInstanceOf(NullPointerException.class);
        for (Permutation invalid : List.of(perm(), perm(0, 1, 2), perm(0, 1, 2, 4),
                perm(-1, 0, 1, 2), perm(1, 2, 3, 4))) {
            assertThatThrownBy(() -> problem.evaluate(invalid)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.crossover(invalid, perm(0, 1, 2, 3), strict))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.crossover(perm(0, 1, 2, 3), invalid, strict))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.mutate(invalid, 0.5, strict))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(crossover.calls).isZero();
        assertThat(mutation.calls).isZero();
        assertThat(strict.events).isEmpty();
    }

    /**
     * Requires null, wrong-sized or out-of-domain crossover and mutation outputs to fail even at mutation rate zero, without RNG consumption.
     */
    @Test
    void rejectsInvalidCallbackResultsIncludingRateZeroMutation() {
        ScriptedRandom strict = new ScriptedRandom(new int[0], new double[0]);
        for (Permutation bad : List.of(perm(), perm(0, 1, 2), perm(0, 1, 2, 4), perm(-1, 0, 1, 2))) {
            CrossoverOperator<Permutation> crossover = (first, second, random) -> bad;
            MutationOperator<Permutation> mutation = (solution, rate, random) -> bad;
            PermutationVehicleRoutingProblem problem = new PermutationVehicleRoutingProblem(
                    fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, 2, crossover, mutation);
            assertThatThrownBy(() -> problem.crossover(perm(0, 1, 2, 3), perm(3, 2, 1, 0), strict))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.mutate(perm(0, 1, 2, 3), 0.0, strict))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        PermutationVehicleRoutingProblem nullResults = new PermutationVehicleRoutingProblem(
                fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, 2,
                (first, second, random) -> null, (solution, rate, random) -> null);
        assertThatThrownBy(() -> nullResults.crossover(perm(0, 1, 2, 3), perm(3, 2, 1, 0), strict))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> nullResults.mutate(perm(0, 1, 2, 3), 0.0, strict))
                .isInstanceOf(NullPointerException.class);
        assertThat(strict.events).isEmpty();
        assertExhausted(strict);
    }

    /**
     * Changes an exported offspring array and requires fixed child [0,1,3,2], unchanged parent arrays and hashes.
     */
    @Test
    void ownershipKeepsParentsAndExportedArraysUnchanged() {
        PermutationVehicleRoutingProblem problem = fourCustomerProblem(2);
        Permutation first = perm(0, 1, 2, 3);
        Permutation second = perm(2, 0, 3, 1);
        int[] firstRows = first.toArray();
        int[] secondRows = second.toArray();
        int firstHash = first.hashCode();
        int secondHash = second.hashCode();
        Permutation child = problem.crossover(first, second, new ScriptedRandom(new int[]{1, 1}, new double[0]));
        int[] exported = child.toArray();
        exported[0] = 3;
        assertThat(child).isEqualTo(perm(0, 1, 3, 2));
        assertThat(first.toArray()).containsExactly(firstRows);
        assertThat(second.toArray()).containsExactly(secondRows);
        assertThat(first.hashCode()).isEqualTo(firstHash);
        assertThat(second.hashCode()).isEqualTo(secondHash);
    }

    /**
     * For OX and PMX, compares repeated instrumented runs, configured operators, raw explicit operators and explicit problem callbacks. Run RNG objects must differ.
     */
    @Test
    void solvePathsAgreeAcrossConfiguredAndRawOperators() {
        OptimizationConfig config = new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L);
        for (boolean pmx : new boolean[]{false, true}) {
            ObservedRun first = runObserved(pmx);
            ObservedRun replay = runObserved(pmx);
            assertSameResult(first.result(), replay.result());
            assertThat(replay.random()).isNotSameAs(first.random());
            CrossoverOperator<Permutation> crossover = pmx
                    ? new PartiallyMappedCrossover() : new OrderedCrossover();
            PermutationVehicleRoutingProblem problem = new PermutationVehicleRoutingProblem(
                    fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, 2, crossover, new SwapMutation());
            GeneticAlgorithm ga = new GeneticAlgorithm();
            OptimizationResult<Permutation> configured = ga.solve(problem, config);
            OptimizationResult<Permutation> raw = ga.solve(problem, config, crossover, new SwapMutation());
            OptimizationResult<Permutation> delegated = ga.solve(problem, config,
                    problem::crossover, problem::mutate);
            assertSameResult(first.result(), configured);
            assertSameResult(configured, raw);
            assertSameResult(configured, delegated);
        }
    }

    /**
     * A zero-distance singleton has score zero but does not signal solved. Requires five generations, 43 evaluations, eight initializations and 35 crossover and mutation calls for both operator choices.
     */
    @Test
    void zeroScoreSingletonStillRunsFullBudgetAndCallsSelectedOperators() {
        for (boolean pmx : new boolean[]{false, true}) {
            CrossoverOperator<Permutation> realCrossover = pmx
                    ? new PartiallyMappedCrossover() : new OrderedCrossover();
            SwapMutation realMutation = new SwapMutation();
            int[] calls = {0, 0};
            CrossoverOperator<Permutation> crossover = (first, second, random) -> {
                calls[0]++;
                return realCrossover.crossover(first, second, random);
            };
            MutationOperator<Permutation> mutation = (solution, rate, random) -> {
                calls[1]++;
                return realMutation.mutate(solution, rate, random);
            };
            ObservedProblem observed = new ObservedProblem(new PermutationVehicleRoutingProblem(
                    cities(0, 0, 0, 0), new int[]{1}, 1, 1, crossover, mutation));
            OptimizationResult<Permutation> result = new GeneticAlgorithm().solve(observed,
                    new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L));
            assertThat(result.getBestSolution()).isEqualTo(perm(0));
            assertThat(result.getBestFitness()).isEqualTo(0.0, withinZero());
            assertThat(result.getGenerations()).isEqualTo(5);
            assertThat(result.getEvaluations()).isEqualTo(43);
            assertThat(observed.initializations).isEqualTo(8);
            assertThat(observed.evaluations).isEqualTo(43);
            assertThat(calls[0]).isEqualTo(35);
            assertThat(calls[1]).isEqualTo(35);
        }
    }

    /**
     * Scripted RNG with separate bounded-integer and uniform sequences and an ordered event log. Any inherited primitive draw is forbidden.
     */
    private static final class ScriptedRandom extends Random {
        /**
         * Supplied bounded-integer sequence.
         */
        private final int[] ints;
        /**
         * Supplied uniform sequence.
         */
        private final double[] doubles;
        /**
         * Index of the next scripted integer.
         */
        private int intIndex;
        /**
         * Index of the next scripted uniform.
         */
        private int doubleIndex;
        /**
         * Ordered requested integer bounds.
         */
        final List<Integer> intBounds = new ArrayList<>();
        /**
         * Ordered D and I(bound) draw events.
         */
        final List<String> events = new ArrayList<>();

        /**
         * Stores supplied arrays for this fixture.
         * @param ints integer script
         * @param doubles uniform script
         */
        ScriptedRandom(int[] ints, double[] doubles) {
            this.ints = ints;
            this.doubles = doubles;
        }

        /**
         * Records integer bound and I event, consumes next scripted integer.
         * @param bound requested exclusive bound
         * @return scripted integer
         */
        @Override
        public int nextInt(int bound) {
            intBounds.add(bound);
            events.add("I(" + bound + ")");
            return ints[intIndex++];
        }

        /**
         * Records D and consumes next scripted uniform.
         * @return scripted double
         */
        @Override
        public double nextDouble() {
            events.add("D");
            return doubles[doubleIndex++];
        }

        /**
         * Fails if an inherited primitive draw is attempted.
         * @param bits requested bits
         * @return never returns
         */
        @Override
        protected int next(int bits) {
            throw new AssertionError("unexpected inherited draw");
        }
    }

    /**
     * Identity crossover fixture recording the exact arguments and call count.
     */
    private static final class RecordingCrossover implements CrossoverOperator<Permutation> {
        /**
         * Crossover invocation count.
         */
        int calls;
        /**
         * Last first-parent reference.
         */
        Permutation first;
        /**
         * Last second-parent reference.
         */
        Permutation second;
        /**
         * Last caller RNG reference.
         */
        Random random;

        /**
         * Counts invocation, saves both parent and RNG references and returns first parent unchanged.
         * @param first first parent
         * @param second second parent
         * @param random caller RNG
         * @return first parent
         */
        @Override
        public Permutation crossover(Permutation first, Permutation second, Random random) {
            calls++;
            this.first = first;
            this.second = second;
            this.random = random;
            return first;
        }
    }

    /**
     * Identity mutation fixture recording arguments, including the exact rate.
     */
    private static final class RecordingMutation implements MutationOperator<Permutation> {
        /**
         * Mutation invocation count.
         */
        int calls;
        /**
         * Last candidate reference.
         */
        Permutation solution;
        /**
         * Last raw rate received.
         */
        double rate;
        /**
         * Last caller RNG reference.
         */
        Random random;

        /**
         * Counts invocation and records candidate, rate and RNG, returning the same candidate.
         * @param solution candidate
         * @param rate mutation probability
         * @param random caller RNG
         * @return unchanged candidate
         */
        @Override
        public Permutation mutate(Permutation solution, double rate, Random random) {
            calls++;
            this.solution = solution;
            this.rate = rate;
            this.random = random;
            return solution;
        }
    }

    /**
     * Identity crossover counting fixture.
     */
    private static final class CountingCrossover implements CrossoverOperator<Permutation> {
        /**
         * Number of calls.
         */
        int calls;

        /**
         * Increments count and returns the first parent without drawing randomness.
         * @param first first parent
         * @param second second parent
         * @param random unused RNG
         * @return first parent
         */
        @Override
        public Permutation crossover(Permutation first, Permutation second, Random random) {
            calls++;
            return first;
        }
    }

    /**
     * Identity mutation counting fixture.
     */
    private static final class CountingMutation implements MutationOperator<Permutation> {
        /**
         * Number of calls.
         */
        int calls;

        /**
         * Increments count and returns input without drawing randomness.
         * @param solution input candidate
         * @param rate unused rate
         * @param random unused RNG
         * @return unchanged candidate
         */
        @Override
        public Permutation mutate(Permutation solution, double rate, Random random) {
            calls++;
            return solution;
        }
    }

    /**
     * Requires both scripted arrays to be consumed exactly.
     * @param random scripted generator
     */
    private static void assertExhausted(ScriptedRandom random) {
        assertThat(random.intIndex).isEqualTo(random.ints.length);
        assertThat(random.doubleIndex).isEqualTo(random.doubles.length);
    }

    /**
     * Executes seed 73 with population eight, five generation limit, full crossover and .25 mutation. Wraps OX or PMX and swap to check unchanged parent values and hashes, exact calls per completed generation, one shared RNG identity and legal best permutation. Requires five generations and 43 evaluations; independently rescores best via the legacy vehicle-routing problem.
     * @param pmx select PMX rather than OX
     * @return captured run
     */
    private static ObservedRun runObserved(boolean pmx) {
        Set<Random> crossoverRandoms = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<Random> mutationRandoms = Collections.newSetFromMap(new IdentityHashMap<>());
        CrossoverOperator<Permutation> realCrossover = pmx
                ? new PartiallyMappedCrossover() : new OrderedCrossover();
        SwapMutation realMutation = new SwapMutation();
        int[] calls = {0, 0};
        CrossoverOperator<Permutation> crossover = (first, second, random) -> {
            calls[0]++;
            crossoverRandoms.add(random);
            int[] firstRows = first.toArray();
            int[] secondRows = second.toArray();
            int firstHash = first.hashCode();
            int secondHash = second.hashCode();
            Permutation child = realCrossover.crossover(first, second, random);
            assertThat(first.toArray()).containsExactly(firstRows);
            assertThat(second.toArray()).containsExactly(secondRows);
            assertThat(first.hashCode()).isEqualTo(firstHash);
            assertThat(second.hashCode()).isEqualTo(secondHash);
            return child;
        };
        MutationOperator<Permutation> mutation = (solution, rate, random) -> {
            calls[1]++;
            mutationRandoms.add(random);
            int[] rows = solution.toArray();
            int hash = solution.hashCode();
            Permutation mutant = realMutation.mutate(solution, rate, random);
            assertThat(solution.toArray()).containsExactly(rows);
            assertThat(solution.hashCode()).isEqualTo(hash);
            return mutant;
        };
        ObservedProblem observed = new ObservedProblem(new PermutationVehicleRoutingProblem(
                fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, 2, crossover, mutation));
        OptimizationResult<Permutation> result = new GeneticAlgorithm().solve(observed,
                new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L));

        assertThat(result.getGenerations()).isEqualTo(5);
        assertThat(result.getEvaluations()).isEqualTo(43);
        assertThat(observed.initializations).isEqualTo(8);
        assertThat(observed.evaluations).isEqualTo(result.getEvaluations());
        assertThat(result.getEvaluations()).isEqualTo(8L + 7L * result.getGenerations());
        assertThat(calls[0]).isEqualTo(7 * result.getGenerations());
        assertThat(calls[1]).isEqualTo(7 * result.getGenerations());
        assertThat(observed.initializationRandoms).hasSize(1);
        Random owned = observed.initializationRandoms.iterator().next();
        assertThat(crossoverRandoms).hasSize(1);
        assertThat(mutationRandoms).hasSize(1);
        assertThat(crossoverRandoms.iterator().next()).isSameAs(owned);
        assertThat(mutationRandoms.iterator().next()).isSameAs(owned);
        assertThat(Arrays.stream(result.getBestSolution().toArray()).sorted().toArray())
                .containsExactly(0, 1, 2, 3);
        assertThat(new VehicleRoutingProblem(fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, 2)
                .evaluate(toList(result.getBestSolution())))
                .isEqualTo(result.getBestFitness(), withinZero());
        return new ObservedRun(result, owned);
    }

    /**
     * Compares best permutation, exact raw fitness, completed generations and evaluation count.
     * @param expected reference run
     * @param actual comparison run
     */
    private static void assertSameResult(OptimizationResult<Permutation> expected,
                                         OptimizationResult<Permutation> actual) {
        assertThat(actual.getBestSolution()).isEqualTo(expected.getBestSolution());
        assertThat(actual.getBestFitness()).isEqualTo(expected.getBestFitness(), withinZero());
        assertThat(actual.getGenerations()).isEqualTo(expected.getGenerations());
        assertThat(actual.getEvaluations()).isEqualTo(expected.getEvaluations());
    }

    /**
     * Captured optimizer result and run-owned RNG reference.
     * @param result optimizer result
     * @param random run generator
     */
    private record ObservedRun(OptimizationResult<Permutation> result, Random random) { }

    /**
     * Counting wrapper preserving the domain operations and recording initialization RNG identities.
     */
    private static final class ObservedProblem implements OptimizationProblem<Permutation> {
        /**
         * Underlying typed problem.
         */
        private final PermutationVehicleRoutingProblem delegate;
        /**
         * Identity set of generators supplied to initialization.
         */
        private final Set<Random> initializationRandoms = Collections.newSetFromMap(new IdentityHashMap<>());
        /**
         * Initialization callback count.
         */
        private int initializations;
        /**
         * Direct evaluation callback count.
         */
        private long evaluations;

        /**
         * Stores the delegated problem.
         * @param delegate problem under test
         */
        private ObservedProblem(PermutationVehicleRoutingProblem delegate) {
            this.delegate = delegate;
        }

        /**
         * Preserves problem name.
         * @return name
         */
        @Override
        public String name() {
            return delegate.name();
        }

        /**
         * Preserves objective direction.
         * @return direction
         */
        @Override
        public ObjectiveDirection objectiveDirection() {
            return delegate.objectiveDirection();
        }

        /**
         * Delegates stopping predicate unchanged.
         * @param fitness raw objective
         * @return solved decision
         */
        @Override
        public boolean isSolved(double fitness) {
            return delegate.isSolved(fitness);
        }

        /**
         * Counts initialization, records RNG identity and delegates.
         * @param random run RNG
         * @return initial candidate
         */
        @Override
        public Permutation randomSolution(Random random) {
            initializations++;
            initializationRandoms.add(random);
            return delegate.randomSolution(random);
        }

        /**
         * Counts direct objective calls before delegation.
         * @param solution candidate
         * @return raw score
         */
        @Override
        public double evaluate(Permutation solution) {
            evaluations++;
            return delegate.evaluate(solution);
        }

        /**
         * Forwards original parents and RNG to domain crossover.
         * @param first first parent
         * @param second second parent
         * @param random run RNG
         * @return child
         */
        @Override
        public Permutation crossover(Permutation first, Permutation second, Random random) {
            return delegate.crossover(first, second, random);
        }

        /**
         * Forwards candidate, rate and RNG to mutation.
         * @param solution candidate
         * @param rate mutation probability
         * @param random run RNG
         * @return mutant
         */
        @Override
        public Permutation mutate(Permutation solution, double rate, Random random) {
            return delegate.mutate(solution, rate, random);
        }
    }

    /**
     * Constructs the collinear four-customer fixture with demands 2,1,2,1 and capacity three.
     * @param fleet allowed vehicles
     * @return fresh routing problem
     */
    private static PermutationVehicleRoutingProblem fourCustomerProblem(int fleet) {
        return new PermutationVehicleRoutingProblem(fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, fleet);
    }

    /**
     * Requires exact score for a fixed order and fleet.
     * @param fleet allowed vehicles
     * @param order customer permutation
     * @param expected literal score
     */
    private static void assertScore(int fleet, Permutation order, double expected) {
        assertThat(new PermutationVehicleRoutingProblem(fourCustomerLocations(), new int[]{2, 1, 2, 1}, 3, fleet)
                .evaluate(order)).isEqualTo(expected, withinZero());
    }

    /**
     * Creates depot at zero and four customers at x=1,2,3,4.
     * @return collinear locations
     */
    private static List<TspProblem.City> fourCustomerLocations() {
        return cities(0, 0, 1, 0, 2, 0, 3, 0, 4, 0);
    }

    /**
     * Converts consecutive coordinate pairs to cities in supplied order.
     * @param coordinates alternating x,y coordinates
     * @return city list
     */
    private static List<TspProblem.City> cities(double... coordinates) {
        List<TspProblem.City> cities = new ArrayList<>();
        for (int i = 0; i < coordinates.length; i += 2) {
            cities.add(new TspProblem.City(coordinates[i], coordinates[i + 1]));
        }
        return cities;
    }

    /**
     * Returns a zero-width AssertJ tolerance for exact score comparisons.
     * @return zero offset
     */
    private static org.assertj.core.data.Offset<Double> withinZero() {
        return org.assertj.core.data.Offset.offset(EPSILON);
    }

    /**
     * Constructs an immutable permutation from the supplied identifiers.
     * @param order ordered identifiers
     * @return permutation fixture
     */
    private static Permutation perm(int... order) {
        return Permutation.of(order);
    }

    /**
     * Boxes a detached permutation array into a list for comparison with the legacy scorer.
     * @param permutation immutable candidate
     * @return ordered identifier list
     */
    private static List<Integer> toList(Permutation permutation) {
        List<Integer> order = new ArrayList<>();
        for (int value : permutation.toArray()) {
            order.add(value);
        }
        return order;
    }
}
