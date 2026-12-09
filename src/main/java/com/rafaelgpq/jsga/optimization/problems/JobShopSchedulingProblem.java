package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.List;
import java.util.Random;

/**
 * Job-shop makespan minimization using a permutation of operation priorities. The decoder repeatedly chooses the first eligible operation, respects job precedence and serializes each machine by its next available time. This is a constructive schedule, not exhaustive enumeration or an exact optimality certificate.
 */
public final class JobShopSchedulingProblem implements OptimizationProblem<List<Integer>> {

    /**
     * Private copied processing durations, indexed by job and operation.
     */
    private final int[][] processingTimes;
    /**
     * Private copied machine identifiers for each job operation.
     */
    private final int[][] machineOrder;
    /**
     * Number of available machines.
     */
    private final int machineCount;
    /**
     * Total number of operations in the rectangular instance.
     */
    private final int operationCount;

    /**
     * Validates equal positive operation counts per job, positive durations, legal machine indices and total operation count representable as int; copies all rows.
     * @param processingTimes durations by job and operation
     * @param machineOrder machine indices by job and operation
     * @param machineCount positive number of machines
     * @throws IllegalArgumentException for invalid instance
     */
    public JobShopSchedulingProblem(int[][] processingTimes, int[][] machineOrder, int machineCount) {
        if (processingTimes == null || machineOrder == null || processingTimes.length == 0
                || processingTimes.length != machineOrder.length || machineCount <= 0
                || machineOrder[0] == null || processingTimes[0] == null) {
            throw new IllegalArgumentException("Job-shop instance dimensions are invalid.");
        }
        this.machineCount = machineCount;
        long operationCount = (long) processingTimes.length * machineOrder[0].length;
        if (operationCount > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Job-shop instance has too many operations.");
        }
        this.operationCount = (int) operationCount;
        if (machineOrder[0].length == 0) throw new IllegalArgumentException("Each job must contain operations.");
        this.processingTimes = new int[processingTimes.length][];
        this.machineOrder = new int[machineOrder.length][];
        for (int job = 0; job < processingTimes.length; job++) {
            if (processingTimes[job] == null || machineOrder[job] == null
                    || processingTimes[job].length != machineOrder[job].length
                    || processingTimes[job].length != machineOrder[0].length) {
                throw new IllegalArgumentException("Every job must have matching processing and machine sequences.");
            }
            this.processingTimes[job] = processingTimes[job].clone();
            this.machineOrder[job] = machineOrder[job].clone();
            for (int operation = 0; operation < processingTimes[job].length; operation++) {
                if (processingTimes[job][operation] <= 0 || machineOrder[job][operation] < 0
                        || machineOrder[job][operation] >= machineCount) {
                    throw new IllegalArgumentException("Processing times and machine indices must be valid.");
                }
            }
        }
    }

    /**
     * Returns the catalog display name, Job-Shop Scheduling.
     * @return stable display label
     */
    @Override public String name() { return "Job-Shop Scheduling"; }
    /**
     * Shuffles every operation identifier exactly once.
     * @param random caller-owned random source
     * @return immutable priority permutation
     */
    @Override public List<Integer> randomSolution(Random random) {
        return OptimizationUtils.randomPermutation(operationCount, random);
    }

    /**
     * For each scheduling step, scans priorities for the first operation whose predecessors have been scheduled. Its completion time is max(job ready, machine ready) plus duration. Updates both readiness arrays using long times and returns the largest job completion time.
     * @param priorities complete permutation of operation IDs
     * @return makespan converted to double
     * @throws IllegalArgumentException for invalid priorities
     */
    @Override
    public double evaluate(List<Integer> priorities) {
        validate(priorities);
        int jobs = processingTimes.length;
        int operationsPerJob = machineOrder[0].length;
        int[] nextOperation = new int[jobs];
        long[] jobReady = new long[jobs];
        long[] machineReady = new long[machineCount];

        for (int scheduled = 0; scheduled < operationCount; scheduled++) {
            int operationId = -1;
            for (int priority : priorities) {
                int job = priority / operationsPerJob;
                int operation = priority % operationsPerJob;
                if (operation == nextOperation[job]) {
                    operationId = priority;
                    break;
                }
            }
            if (operationId < 0) throw new IllegalStateException("No eligible job-shop operation remains.");
            int job = operationId / operationsPerJob;
            int operation = operationId % operationsPerJob;
            int machine = machineOrder[job][operation];
            long finish = Math.max(jobReady[job], machineReady[machine])
                    + processingTimes[job][operation];
            jobReady[job] = finish;
            machineReady[machine] = finish;
            nextOperation[job]++;
        }

        long makespan = 0;
        for (long ready : jobReady) makespan = Math.max(makespan, ready);
        return makespan;
    }

    /**
     * Validates both priority permutations and uses list-based ordered crossover.
     * @param first first priority order
     * @param second second priority order
     * @param random caller-owned random source
     * @return immutable child
     */
    @Override public List<Integer> crossover(List<Integer> first, List<Integer> second, Random random) {
        validate(first);
        validate(second);
        return OptimizationUtils.orderedCrossover(first, second, random);
    }

    /**
     * Validates the order and applies list-based per-position swap mutation.
     * @param solution priority permutation
     * @param rate per-position probability
     * @param random caller-owned random source
     * @return immutable priority order
     */
    @Override public List<Integer> mutate(List<Integer> solution, double rate, Random random) {
        validate(solution);
        return OptimizationUtils.swapMutation(solution, rate, random);
    }

    /**
     * Requires a nonnull list with every operation identifier exactly once, ranging from zero through operation count minus one.
     * @param priorities proposed order
     * @throws IllegalArgumentException for invalid order
     */
    private void validate(List<Integer> priorities) {
        if (priorities == null || priorities.size() != operationCount
                || priorities.stream().anyMatch(id -> id == null || id < 0 || id >= operationCount)
                || priorities.stream().distinct().count() != operationCount) {
            throw new IllegalArgumentException("Job-shop solution must permute all operation priorities.");
        }
    }
}
