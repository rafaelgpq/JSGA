package com.rafaelgpq.jsga.checkpoint;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.util.DecodeUtils;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Objects;

/**
 * Writes ordinary packed-population text checkpoints with logical bit strings, stored and raw fitness, evaluation flags and optional metadata. The format is distinct from persistent islands; the ordinary reader restores only a subset of the optional sections.
 */
public class CheckpointWriter {

    /**
     * Writes a checkpoint without an evaluation count, using the unavailable sentinel.
     * @param path destination filename
     * @param population nonempty population with finite scores
     * @param generation nonnegative generation index
     * @param fitnessWindow optional finite window values
     * @param randomState optional RNG values
     * @param rngPosition nonnegative legacy RNG position; zero with four values denotes snapshot
     * @param dpeState optional finite four-value rows
     * @param saveBest whether to append the current best member
     * @throws IOException for write or replacement failure
     */
    public void writeCheckpoint(String path,
                                Population population,
                                int generation,
                                double[] fitnessWindow,
                                long[] randomState,
                                int rngPosition,
                                double[][] dpeState,
                                boolean saveBest) throws IOException {
        writeCheckpoint(path, population, generation, fitnessWindow, randomState,
                rngPosition, dpeState, saveBest, -1L);
    }

    /**
     * Validates the supplied state, writes a sibling temporary file and replaces the destination. Attempts an atomic move first and falls back to non-atomic replacement if unsupported. Removes the temporary file on exit; this is not a cryptographic or crash-durability guarantee.
     * @param path destination filename
     * @param population nonempty population with finite scores
     * @param generation nonnegative generation index
     * @param fitnessWindow optional finite window values
     * @param randomState optional RNG values
     * @param rngPosition nonnegative legacy RNG position; zero with four values denotes snapshot
     * @param dpeState optional finite four-value rows
     * @param saveBest whether to append the current best member
     * @param evaluationCount nonnegative count or -1 when unavailable
     * @throws IOException for file or replacement failure
     * @throws IllegalArgumentException for invalid state or path
     */
    public void writeCheckpoint(String path,
                                Population population,
                                int generation,
                                double[] fitnessWindow,
                                long[] randomState,
                                int rngPosition,
                                double[][] dpeState,
                                boolean saveBest,
                                long evaluationCount) throws IOException {
        if (path == null || path.trim().isEmpty()) {
            throw new IllegalArgumentException("Checkpoint path must not be empty.");
        }
        validate(population, generation, fitnessWindow, randomState, rngPosition, dpeState, evaluationCount);

        Path target = Path.of(path).toAbsolutePath().normalize();
        Path fileName = target.getFileName();
        if (fileName == null) {
            throw new IllegalArgumentException("Checkpoint path must identify a file.");
        }
        String prefix = fileName.toString();
        if (prefix.length() < 3) prefix = (prefix + "___").substring(0, 3);
        Path temporary = Files.createTempFile(target.getParent(), prefix, ".tmp");
        try {
            writeCheckpointFile(temporary, population, generation, fitnessWindow,
                    randomState, rngPosition, dpeState, saveBest, evaluationCount);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /**
     * Serializes the validated state in UTF-8 with platform line separators for section records, including optional metadata and an optional current best row. Four RNG values and a zero position produce the Random Snapshot section; other supplied RNG values use Random State.
     * @param path temporary output file
     * @param population validated members
     * @param generation generation index
     * @param fitnessWindow optional window
     * @param randomState optional RNG values
     * @param rngPosition RNG position
     * @param dpeState optional DPE rows
     * @param saveBest append current best
     * @param evaluationCount count or unavailable sentinel
     * @throws IOException for write failure
     */
    private static void writeCheckpointFile(Path path,
                                            Population population,
                                            int generation,
                                            double[] fitnessWindow,
                                            long[] randomState,
                                            int rngPosition,
                                            double[][] dpeState,
                                            boolean saveBest,
                                            long evaluationCount) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write("Generation: " + generation);
            writer.newLine();
            if (evaluationCount >= 0) {
                writer.write("Evaluations: " + evaluationCount);
                writer.newLine();
            }

            if (fitnessWindow != null) {
                writer.newLine();
                writer.write("Window:");
                writer.newLine();
                for (double value : fitnessWindow) {
                    writeNumber(writer, value);
                    writer.write('\t');
                }
                writer.newLine();
            }

            if (randomState != null) {
                writer.newLine();
                boolean isSnapshot = randomState.length == 4 && rngPosition == 0;
                writer.write(isSnapshot ? "Random Snapshot:" : "Random State:");
                writer.newLine();
                for (long value : randomState) {
                    writer.write(Long.toString(value));
                    writer.write('\t');
                }
                if (!isSnapshot) writer.write(Integer.toString(rngPosition));
                writer.newLine();
            }

            if (dpeState != null) {
                writer.newLine();
                writer.write("DPE State:");
                writer.newLine();
                for (double[] row : dpeState) {
                    for (int i = 0; i < row.length; i++) {
                        if (i > 0) writer.write('\t');
                        writeNumber(writer, row[i]);
                    }
                    writer.newLine();
                }
            }

            writer.newLine();
            writer.write("Population:");
            writer.newLine();
            for (int i = 0; i < population.size(); i++) {
                writeIndividual(writer, population.get(i));
            }

            if (saveBest) {
                writer.newLine();
                writer.write("Best:");
                writer.newLine();
                Individual best = population.getBestIndividual();
                writeIndividual(writer, best);
            }
        }
    }

    /**
     * Checks dimensions, nonempty population, finite fitness and optional numeric metadata, nonnegative generation and RNG position, and evaluation count at least -1. It does not validate the random-state array contents or prove the fitness matches the objective.
     * @param population candidate population
     * @param generation generation index
     * @param fitnessWindow optional statistics
     * @param randomState optional RNG values (not inspected here)
     * @param rngPosition RNG position
     * @param dpeState optional four-value rows
     * @param evaluationCount count or sentinel
     * @throws IllegalArgumentException for invalid numeric state or shape
     * @throws NullPointerException for null population or member
     */
    private static void validate(Population population,
                                 int generation,
                                 double[] fitnessWindow,
                                 long[] randomState,
                                 int rngPosition,
                                 double[][] dpeState,
                                 long evaluationCount) {
        Objects.requireNonNull(population, "Population must not be null.");
        if (generation < 0) {
            throw new IllegalArgumentException("Generation must not be negative.");
        }
        if (population.size() == 0) {
            throw new IllegalArgumentException("Cannot checkpoint an empty population.");
        }
        if (rngPosition < 0) {
            throw new IllegalArgumentException("RNG position must not be negative.");
        }
        if (evaluationCount < -1L) {
            throw new IllegalArgumentException("Evaluation count must be non-negative or unavailable.");
        }
        if (fitnessWindow != null) {
            for (double value : fitnessWindow) requireFinite(value, "Fitness window values must be finite.");
        }
        if (dpeState != null) {
            for (double[] row : dpeState) {
                if (row == null || row.length != 4) {
                    throw new IllegalArgumentException("Each DPE state row must contain exactly four values.");
                }
                for (double value : row) requireFinite(value, "DPE state values must be finite.");
            }
        }

        Individual firstIndividual = Objects.requireNonNull(population.get(0),
                "Population individual at index 0 must not be null.");
        int geneLength = firstIndividual.getGeneLength();
        if (geneLength <= 0) {
            throw new IllegalArgumentException("Checkpoint gene length must be greater than zero.");
        }
        for (int i = 0; i < population.size(); i++) {
            Individual individual = Objects.requireNonNull(population.get(i),
                    "Population individual at index " + i + " must not be null.");
            if (individual.getGeneLength() != geneLength
                    || individual.getGene() == null
                    || individual.getGene().length != (geneLength + Byte.SIZE - 1) / Byte.SIZE) {
                throw new IllegalArgumentException("Population individual at index " + i
                        + " has an invalid genome shape.");
            }
            requireFinite(individual.getFitness(), "Population fitness values must be finite.");
            requireFinite(individual.getRawFitness(), "Population raw fitness values must be finite.");
        }
    }

    /**
     * Writes the logical genome without padding, followed by stored fitness, a numeric dirty flag and raw fitness. Uses root-locale 17-significant-digit formatting.
     * @param writer open output stream
     * @param individual validated member
     * @throws IOException for write failure
     */
    private static void writeIndividual(BufferedWriter writer, Individual individual) throws IOException {
        boolean[] bits = DecodeUtils.unpack(individual.getGene(), individual.getGeneLength());
        for (boolean bit : bits) writer.write(bit ? '1' : '0');
        writer.write(String.format(Locale.ROOT, " %.17g %d %.17g%n",
                individual.getFitness(), individual.needsEvaluation() ? 1 : 0, individual.getRawFitness()));
    }

    /**
     * Writes a root-locale floating-point value with 17 significant digits, without a separator.
     * @param writer open output stream
     * @param value numeric value
     * @throws IOException for write failure
     */
    private static void writeNumber(BufferedWriter writer, double value) throws IOException {
        writer.write(String.format(Locale.ROOT, "%.17g", value));
    }

    /**
     * Rejects NaN and either infinity.
     * @param value number to validate
     * @param message diagnostic for rejected values
     * @throws IllegalArgumentException for nonfinite value
     */
    private static void requireFinite(double value, String message) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(message);
        }
    }
}
