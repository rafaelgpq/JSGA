package com.rafaelgpq.jsga.util;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Comparator;

/**
 * Diagnostic output of the current packed population member with minimum stored fitness, not necessarily the best raw objective ever observed. Formats all genome bytes in hexadecimal including any final padding. Empty populations produce no record.
 */
public class BestIndividualPrinter {

    /**
     * Prints the current minimum stored-fitness individual to standard output using the default formatting locale.
     * @param population population to inspect
     */
    public static void printToConsole(Population population) {
        Individual best = population.getAll().stream()
                .min(Comparator.comparingDouble(Individual::getFitness))
                .orElse(null);

        if (best != null) {
            System.out.printf("Best Individual (Fitness %.6f): ", best.getFitness());
            for (byte b : best.getGene()) {
                System.out.printf("%02X ", b);
            }
            System.out.println();
        }
    }

    /**
     * Appends the current minimum stored-fitness individual to a file using the default charset and formatting locale; does nothing for an empty population. PrintWriter can suppress write errors after the file is opened.
     * @param population population to inspect
     * @param path destination filename
     * @throws IOException if opening the file fails
     */
    public static void saveToFile(Population population, String path) throws IOException {
        Individual best = population.getAll().stream()
                .min(Comparator.comparingDouble(Individual::getFitness))
                .orElse(null);

        if (best == null) return;

        try (PrintWriter writer = new PrintWriter(new FileWriter(path, true))) {
            writer.printf("Best Individual (Fitness %.6f): ", best.getFitness());
            for (byte b : best.getGene()) {
                writer.printf("%02X ", b);
            }
            writer.println();
        }
    }
}
