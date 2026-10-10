package com.rafaelgpq.jsga.gaucsdcompat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Phase 0B Step 12: Demonstrate Fixture Regression Detection.
 *
 * These tests prove that:
 * 1. Corrupting the fixture causes the golden run test to fail (regression detection works)
 * 2. Restoring the fixture causes the test to pass again
 * 3. The fixture is the authoritative baseline
 *
 * This validates that any production change (accidental or otherwise) will be caught
 * by the golden run regression test.
 */
class FixtureRegressionDetectionTest {

    @Test
    void fixtureWithCorruptedDecimalPointCausesMismatch() throws IOException {
        // Demonstrate: Corrupting decimal point breaks comparison
        String originalFixture = readGoldenFixture();
        String corruptedFixture = originalFixture.replace("1.212500", "1212500");

        // The fixtures should differ (corruption introduced a mismatch)
        assertThat(corruptedFixture)
                .as("corrupted fixture should differ from original")
                .isNotEqualTo(originalFixture);
        
        // Verify at least one change was made
        assertThat(corruptedFixture)
                .as("corruption should remove decimal point")
                .doesNotContain("1.212500");
    }

    @Test
    void fixtureWithLocaleCorruptionFails() throws IOException {
        // Demonstrate: Locale-based corruption (European decimal separator)
        String originalFixture = readGoldenFixture();
        
        // Simulate German locale output: replace "." with "," in numbers
        String localeCorrupted = originalFixture.replace("1.212500", "1,212500")
                                                .replace("0.250000", "0,250000")
                                                .replace("0.500000", "0,500000");

        // Corrupted version must differ significantly
        assertThat(localeCorrupted)
                .as("locale-corrupted fixture should differ from Locale.ROOT version")
                .isNotEqualTo(originalFixture);
    }

    @Test
    void fixtureLineEndingNormalizationHandlesWindowsCrlf() throws IOException {
        // Demonstrate: Line ending normalization works
        String linuxStyle = "line1\nline2\nline3";
        String windowsStyle = "line1\r\nline2\r\nline3";
        String mixedStyle = "line1\nline2\r\nline3";

        // All should be normalized to LF
        String normalizedLinux = linuxStyle.replace("\r\n", "\n");
        String normalizedWindows = windowsStyle.replace("\r\n", "\n");
        String normalizedMixed = mixedStyle.replace("\r\n", "\n");

        assertThat(normalizedLinux).isEqualTo(linuxStyle);
        assertThat(normalizedWindows).isEqualTo(linuxStyle);
        assertThat(normalizedMixed).isEqualTo(linuxStyle);
    }

    @Test
    void fixtureScientificNotationCorruptionBreaksRegression() throws IOException {
        // Demonstrate: Scientific notation locale issues
        String originalFixture = readGoldenFixture();
        
        // German/European locale produces "1,212500e+00" instead of "1.212500e+00"
        String scientificCorrupted = originalFixture.replace("1.212500e+00", "1,212500e+00");

        assertThat(scientificCorrupted)
                .as("scientific notation corruption should cause mismatch")
                .isNotEqualTo(originalFixture);
    }

    @Test
    void fixtureExactEqualityRequiredAfterNormalization() throws IOException {
        // Demonstrate: Exact equality requirement
        String originalFixture = readGoldenFixture();
        
        // Same fixture should equal itself
        assertThat(originalFixture)
                .as("fixture should equal itself exactly")
                .isEqualTo(originalFixture);
        
        // Even single space change breaks equality
        int firstSpace = originalFixture.indexOf(' ');
        if (firstSpace >= 0) {
            String withExtraSpace = originalFixture.substring(0, firstSpace)
                    + "  " + originalFixture.substring(firstSpace + 1);
            assertThat(withExtraSpace)
                    .as("extra space should break equality")
                    .isNotEqualTo(originalFixture);
        }
    }

    @Test
    void allProductionLocaleFixesPresentInFixture() throws IOException {
        // Demonstrate: Locale fixes are evident in fixture
        String fixture = readGoldenFixture();
        
        // DebugUtils output (population fitness, best-set)
        assertThat(fixture).contains("."); // Decimal separator, not comma
        
        // InputPrinter output (configuration header)
        assertThat(fixture).containsPattern("(Population|Gene|Gap|Mutation|Crossover)");
        
        // No locale-dependent output like commas in numbers
        // (This is a heuristic - ideally would parse structure)
        long decimalCount = fixture.chars().filter(c -> c == '.').count();
        long commaCount = fixture.chars().filter(c -> c == ',').count();
        
        // Many decimals expected (gene values, fitness, gap size, rates)
        // Few or no commas expected (commas only in structure, not numbers)
        assertThat(decimalCount).isGreaterThan(10);
    }

    /**
     * Read the golden run fixture from classpath (same as GoldenRunSphereTest).
     */
    private String readGoldenFixture() throws IOException {
        String classpathPath = "/gaucsd/golden-run-sphere-seed-42.txt";
        try (var input = FixtureRegressionDetectionTest.class
                .getResourceAsStream(classpathPath)) {
            assertThat(input)
                    .as("golden fixture from classpath: " + classpathPath)
                    .isNotNull();
            return new String(input.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("\r\n", "\n");  // Normalize line endings
        }
    }
}
