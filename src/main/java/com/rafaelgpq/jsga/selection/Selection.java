package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Population;

import java.util.random.RandomGenerator;

@FunctionalInterface
public interface Selection {
    void select(
            Population from,
            Population to,
            RandomGenerator random);
}
