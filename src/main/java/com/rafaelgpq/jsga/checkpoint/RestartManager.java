package com.rafaelgpq.jsga.checkpoint;

import com.rafaelgpq.jsga.model.Population;

import java.io.IOException;

/**
 * Loads a packed-simulator checkpoint from a configured path. This is the single-population restart facade, distinct from the persistent island checkpoint format.
 */
public class RestartManager {

    /**
     * Reader responsible for decoding and validating the checkpoint file.
     */
    private final CheckpointReader checkpointReader;
    /**
     * Path to the saved checkpoint.
     */
    private final String checkpointPath;

    /**
     * Stores the requested checkpoint path and creates a reader; does not read the file yet.
     * @param checkpointPath checkpoint filename
     */
    public RestartManager(String checkpointPath) {
        this.checkpointPath = checkpointPath;
        this.checkpointReader = new CheckpointReader();
    }

    /**
     * Loads the saved population, discarding the generation and evaluation/random metadata from the returned state.
     * @param geneLength expected logical genome length
     * @param populationSize expected number of individuals
     * @return restored mutable population
     */
    public Population restart(int geneLength, int populationSize) {
        return restartState(geneLength, populationSize).getPopulation();
    }

    /**
     * Reads a full checkpoint state and wraps I/O failures in IllegalArgumentException; format and validation failures can propagate directly.
     * @param geneLength expected logical genome length
     * @param populationSize expected population size
     * @return decoded state
     * @throws IllegalArgumentException for read failure or invalid state
     */
    public CheckpointState restartState(int geneLength, int populationSize) {
        try {
            return checkpointReader.readCheckpointState(checkpointPath, geneLength, populationSize);
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to restore checkpoint from: " + checkpointPath, e);
        }
    }
}
