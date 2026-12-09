package com.rafaelgpq.jsga.problem;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

/**
 * Reflectively constructs packed-engine objective implementations identified by fully qualified class name. Classes must implement {@link Problem} and provide an accessible no-argument constructor. Configuration should name trusted implementations.
 */
public final class ProblemFactory {

    /**
     * Fully qualified class name of the default negative-one-count objective.
     */
    public static final String DEFAULT_PROBLEM = "com.rafaelgpq.jsga.problem.MaxOnesProblem";

    /**
     * Prevents instantiation of this static factory.
     */
    private ProblemFactory() {
    }

    /**
     * Trims the configured class name, loads the class, checks assignability to {@link Problem}, and invokes its declared no-argument constructor.
     * @param className fully qualified name of a trusted problem implementation
     * @return newly constructed objective instance
     * @throws IllegalArgumentException if the name is blank, type is incompatible, or reflective construction fails
     */
    public static Problem create(String className) {
        if (className == null || className.trim().isEmpty()) {
            throw new IllegalArgumentException("Problem class name must not be empty.");
        }
        try {
            Class<?> type = Class.forName(className.trim());
            if (!Problem.class.isAssignableFrom(type)) {
                throw new IllegalArgumentException("Configured problem must implement " + Problem.class.getName()
                        + ": " + className);
            }
            Constructor<?> constructor = type.getDeclaredConstructor();
            Object instance = constructor.newInstance();
            return (Problem) instance;
        } catch (ClassNotFoundException | NoSuchMethodException | InstantiationException
                 | IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalArgumentException("Unable to create configured problem '" + className + "'.", exception);
        }
    }
}
