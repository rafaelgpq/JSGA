package com.rafaelgpq.jsga.optimization.problems;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks vehicle-routing capacity arithmetic near signed int overflow, route splitting, excess-fleet penalties and exact capacity boundaries.
 */
class VehicleRoutingProblemCapacityTest {
    /**
     * Depot at zero and two customers at distances one and two on the same line.
     */
    private static final List<TspProblem.City> TWO_CUSTOMERS = List.of(
            new TspProblem.City(0, 0), new TspProblem.City(1, 0), new TspProblem.City(2, 0));
    /**
     * Both possible visit orders for the two customers.
     */
    private static final List<List<Integer>> TWO_ORDERS = List.of(List.of(0, 1), List.of(1, 0));

    /**
     * Tests three demand pairs whose sum exceeds signed int range; with two vehicles requires split-route distance six for both orders.
     */
    @Test
    void overflowingLoadRequiresSeparateRoutesWhenFleetAvailable() {
        for (List<Integer> order : TWO_ORDERS) {
            assertThat(score(new int[]{Integer.MAX_VALUE, 1}, Integer.MAX_VALUE, 2, order)).isEqualTo(6.0);
            assertThat(score(new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE}, Integer.MAX_VALUE, 2, order))
                    .isEqualTo(6.0);
            assertThat(score(new int[]{1_500_000_000, 1_500_000_000}, 2_000_000_000, 2, order))
                    .isEqualTo(6.0);
        }
    }

    /**
     * Repeats the large-demand cases with one vehicle; requires objective 17 including the excess-route penalty.
     */
    @Test
    void overflowingLoadStillIncursFleetPenalty() {
        for (List<Integer> order : TWO_ORDERS) {
            assertThat(score(new int[]{Integer.MAX_VALUE, 1}, Integer.MAX_VALUE, 1, order)).isEqualTo(17.0);
            assertThat(score(new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE}, Integer.MAX_VALUE, 1, order))
                    .isEqualTo(17.0);
            assertThat(score(new int[]{1_500_000_000, 1_500_000_000}, 2_000_000_000, 1, order))
                    .isEqualTo(17.0);
        }
    }

    /**
     * Requires objective four without splitting when total demand equals capacity, for both large and small integers.
     */
    @Test
    void exactCapacityDoesNotSplit() {
        for (List<Integer> order : TWO_ORDERS) {
            assertThat(score(new int[]{Integer.MAX_VALUE - 1, 1}, Integer.MAX_VALUE, 1, order)).isEqualTo(4.0);
            assertThat(score(new int[]{1, 1}, 2, 1, order)).isEqualTo(4.0);
        }
    }

    /**
     * Compares equivalent large and small three-customer fixtures, two visit orders and both fleet limits; requires objective 27 for fleet one and 8 for fleet two.
     */
    @Test
    void loadResetAllowsNextRouteToFillExactly() {
        List<TspProblem.City> locations = List.of(new TspProblem.City(0, 0),
                new TspProblem.City(1, 0), new TspProblem.City(2, 0), new TspProblem.City(3, 0));
        for (List<Integer> order : List.of(List.of(0, 1, 2), List.of(1, 2, 0))) {
            for (int fleet : new int[]{1, 2}) {
                VehicleRoutingProblem large = new VehicleRoutingProblem(locations,
                        new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE - 1, 1}, Integer.MAX_VALUE, fleet);
                VehicleRoutingProblem small = new VehicleRoutingProblem(locations, new int[]{3, 2, 1}, 3, fleet);
                double expected = fleet == 1 ? 27.0 : 8.0;
                assertThat(large.evaluate(order)).isEqualTo(expected);
                assertThat(small.evaluate(order)).isEqualTo(expected);
            }
        }
    }

    /**
     * Checks ordinary capacity violation and fleet penalty remain six and 17; a single maximum-demand customer at distance two costs four.
     */
    @Test
    void ordinaryAndSingleCustomerScoresStayUnchanged() {
        for (List<Integer> order : TWO_ORDERS) {
            assertThat(score(new int[]{2, 2}, 2, 2, order)).isEqualTo(6.0);
            assertThat(score(new int[]{2, 2}, 2, 1, order)).isEqualTo(17.0);
        }
        VehicleRoutingProblem single = new VehicleRoutingProblem(List.of(
                new TspProblem.City(0, 0), new TspProblem.City(2, 0)),
                new int[]{Integer.MAX_VALUE}, Integer.MAX_VALUE, 1);
        assertThat(single.evaluate(List.of(0))).isEqualTo(4.0);
    }

    /**
     * Evaluates the fixed two-customer routing fixture with the supplied demands and visit order.
     * @param demands customer demands
     * @param capacity vehicle capacity
     * @param fleet available vehicles
     * @param order customer permutation
     * @return penalized route objective
     */
    private static double score(int[] demands, int capacity, int fleet, List<Integer> order) {
        return new VehicleRoutingProblem(TWO_CUSTOMERS, demands, capacity, fleet).evaluate(order);
    }
}
