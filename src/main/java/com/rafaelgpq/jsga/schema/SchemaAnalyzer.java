package com.rafaelgpq.jsga.schema;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/**
 * Tracks an observed packed-binary schema across increasing generation indices. A schema uses fixed zero/one loci and # wildcards. The report contains observed matches, a ratio to the previous nonzero match count, a proportional-selection expectation and fitness summaries. These observations do not establish a schema theorem guarantee or predict crossover and mutation effects.
 */
public class SchemaAnalyzer {

    /**
     * Fixed schema loci and wildcards loaded from the first input line.
     */
    private final char[] schema;
    /**
     * Finite minimization fitness reference used to compute relative weights as worst minus observed fitness.
     */
    private final double worstFitness;
    /**
     * Normalized absolute path of the report file, initialized when the analyzer is constructed.
     */
    private final Path outputFile;
    /**
     * Most recent strictly positive match count, used as the denominator for the next increment.
     */
    private int lastCount;
    /**
     * Most recently recorded generation index; initially minus one.
     */
    private int lastGeneration = -1;
    /**
     * Whether a nonzero match count has previously been observed.
     */
    private boolean hasPriorMatchCount;

    /**
     * Creates an analyzer writing to the schema filename followed by .analysis.
     * @param schemaFile path to the UTF-8 schema input
     * @param worstFitness finite upper bound for observed selection fitness
     * @throws IOException if reading the schema or initializing the output fails
     * @throws IllegalArgumentException if the schema or fitness bound is invalid
     */
    public SchemaAnalyzer(String schemaFile, double worstFitness) throws IOException {
        this(schemaFile, schemaFile + ".analysis", worstFitness);
    }

    /**
     * Loads the schema and initializes the separate report file, creating parent directories and truncating existing output. Rejects identical normalized input/output paths; callers must also avoid aliases such as symlinks.
     * @param schemaFile input filename
     * @param outputFile report filename, distinct from input
     * @param worstFitness finite upper bound for selection fitness
     * @throws IOException if input or output I/O fails
     * @throws NullPointerException if either filename is null
     * @throws IllegalArgumentException if paths coincide or the schema or fitness bound is invalid
     */
    public SchemaAnalyzer(String schemaFile, String outputFile, double worstFitness) throws IOException {
        Objects.requireNonNull(schemaFile, "Schema file must not be null.");
        Objects.requireNonNull(outputFile, "Schema output file must not be null.");
        if (!Double.isFinite(worstFitness)) {
            throw new IllegalArgumentException("Worst fitness must be finite.");
        }
        Path schemaPath = Path.of(schemaFile).toAbsolutePath().normalize();
        this.outputFile = Path.of(outputFile).toAbsolutePath().normalize();
        if (schemaPath.equals(this.outputFile)) {
            throw new IllegalArgumentException("Schema output must not overwrite the schema input file.");
        }
        this.worstFitness = worstFitness;
        this.schema = loadSchema(schemaPath);
        initializeOutput();
    }

    /**
     * Reads and trims only the first UTF-8 line, validating that it contains at least one character and uses only zero, one and #.
     * @param path schema input path
     * @return parsed locus array
     * @throws IOException if the input cannot be read
     * @throws IllegalArgumentException if the schema is empty or malformed
     */
    private char[] loadSchema(Path path) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line = reader.readLine();
            if (line == null || line.trim().isEmpty()) {
                throw new IllegalArgumentException("Schema file must contain a non-empty schema.");
            }
            char[] parsed = line.trim().toCharArray();
            for (char locus : parsed) {
                if (locus != '0' && locus != '1' && locus != '#') {
                    throw new IllegalArgumentException("Schema may contain only '0', '1', and '#'.");
                }
            }
            return parsed;
        }
    }

    /**
     * Creates output parents if necessary and writes the schema and column headings, truncating previous contents.
     * @throws IOException if directories or report cannot be created or written
     */
    private void initializeOutput() throws IOException {
        Path parent = outputFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            writer.write(new String(schema));
            writer.newLine();
            writer.write("Gen  Count  Incr  Expct  SchemaAve   PopAve");
            writer.newLine();
        }
    }

    /**
     * Appends a row for a nonempty population at a strictly increasing nonnegative generation. Computes count by matching fixed loci, relative weights as worstFitness minus cached selection fitness, expected count as population size times schema relative weight divided by total relative weight (or observed count if total weight is zero), and average matched selection fitness (NaN if no matches). PopAve is the mean relative weight, not the mean raw objective. Incr is the ratio to the most recent positive count, or one for the first positive count and zero before any positive count. State is advanced before the row is written, so I/O failure is not transactional.
     * @param population packed members with matching logical length and finite selection fitness no greater than the bound
     * @param generation nonnegative strictly increasing observation index
     * @throws NullPointerException if population or a member is null
     * @throws IllegalArgumentException if generation, population shape or fitness is invalid
     * @throws IOException if appending the report fails
     */
    public void analyze(Population population, int generation) throws IOException {
        Objects.requireNonNull(population, "Population must not be null.");
        if (generation < 0 || generation <= lastGeneration) {
            throw new IllegalArgumentException("Generation must be non-negative and strictly increasing.");
        }
        int popSize = population.size();
        if (popSize == 0) {
            throw new IllegalArgumentException("Cannot analyze an empty population.");
        }
        int count = 0;
        double schemaFitnessSum = 0.0;
        double schemaRelativeFitness = 0.0;
        double totalRelativeFitness = 0.0;

        for (int i = 0; i < popSize; i++) {
            Individual ind = Objects.requireNonNull(population.get(i),
                    "Population individual at index " + i + " must not be null.");
            if (ind.getGeneLength() != schema.length || ind.getGene() == null
                    || ind.getGene().length != (schema.length + 7) / 8) {
                throw new IllegalArgumentException("Individual at index " + i
                        + " does not match schema length " + schema.length + ".");
            }
            double fitness = ind.getFitness();
            if (!Double.isFinite(fitness) || fitness > worstFitness) {
                throw new IllegalArgumentException("Fitness values must be finite and no greater than worstFitness.");
            }
            boolean matches = true;
            for (int j = 0; j < schema.length; j++) {
                if (schema[j] == '#') continue;
                if (((ind.getGene()[j / 8] & (1 << (j % 8))) != 0) != (schema[j] == '1')) {
                    matches = false;
                    break;
                }
            }
            double relativeFitness = worstFitness - fitness;
            totalRelativeFitness += relativeFitness;
            if (matches) {
                count++;
                schemaFitnessSum += fitness;
                schemaRelativeFitness += relativeFitness;
            }
        }

        double expected = totalRelativeFitness > 0.0
                ? schemaRelativeFitness * popSize / totalRelativeFitness : count;
        double schemaAverage = count == 0 ? Double.NaN : schemaFitnessSum / count;
        double increment = hasPriorMatchCount ? (double) count / lastCount : count > 0 ? 1.0 : 0.0;
        if (count > 0) {
            lastCount = count;
            hasPriorMatchCount = true;
        }
        lastGeneration = generation;

        try (BufferedWriter writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8,
                StandardOpenOption.APPEND)) {
            writer.write(String.format(java.util.Locale.ROOT, "%4d  %5d  %5.3f  %6.3f  %10.3e  %10.3e",
                    generation, count, increment, expected, schemaAverage, totalRelativeFitness / popSize));
            writer.newLine();
        }
    }

    /**
     * Returns the normalized absolute report path.
     * @return output file path
     */
    public Path getOutputFile() {
        return outputFile;
    }
}
