import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.TerminationReason;
import com.rafaelgpq.jsga.optimization.problems.OneMaxProblem;
import com.rafaelgpq.jsga.optimization.replacement.GenerationalReplacement;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;

/** Observe cached scores and demonstrate complete-cycle admission under a hard direct-work budget. */
public final class BudgetAndObserver {
    public static void main(String[] args) {
        var problem = new OneMaxProblem(128);
        var config = new OptimizationConfig(10, 100, 2, .9, .01, 12345L, 30);
        var result = new GeneticAlgorithm().solveWithReplacement(problem, config,
                problem::crossover, problem::mutate, new TournamentParentSelection(2),
                new GenerationalReplacement<>(1), stats -> System.out.printf(java.util.Locale.ROOT,
                    "generation=%d evaluations=%d populationBest=%.0f%n",
                    stats.getCompletedGenerations(), stats.getEvaluations(), stats.getBestFitness()));
        System.out.printf(java.util.Locale.ROOT, "final evaluations=%d reason=%s%n",
                result.getEvaluations(), result.getTerminationReason());
        if (result.getEvaluations() != 28 || result.getTerminationReason() != TerminationReason.EVALUATION_BUDGET)
            throw new AssertionError("Budget fixture changed");
    }
}
