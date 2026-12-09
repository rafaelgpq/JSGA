package com.rafaelgpq.jsga;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class TestPropertyFilesTest {
    @TempDir Path directory;

    @Test
    void roundTripsWindowsPathsWithoutInterpretingEscapeSequences() throws Exception {
        Path windows = Path.of("C:\\Users\\rafae\\AppData\\Local\\Temp\\new file\\report-\u00e9.chk");
        Path output = TestPropertyFiles.write(directory.resolve("windows.properties"), "seed=73\n",
                Map.of("checkpoint.file", windows));
        Properties restored = new Properties();
        try (var input = Files.newInputStream(output)) { restored.load(input); }
        assertThat(restored.getProperty("checkpoint.file")).isEqualTo(windows.toString());
        assertThat(restored.getProperty("seed")).isEqualTo("73");
    }

    @Test
    void retainsLastValueSemanticsAndExplicitPathOverrides() throws Exception {
        Path path = directory.resolve("folder = # \u00e9.chk");
        Path output = TestPropertyFiles.write(directory.resolve("override.properties"),
                "seed=1\nseed=73\ncheckpoint.file=old\n", Map.of("checkpoint.file", path));
        Properties restored = new Properties();
        try (var input = Files.newInputStream(output)) { restored.load(input); }
        assertThat(restored.getProperty("checkpoint.file")).isEqualTo(path.toString());
        assertThat(restored.getProperty("seed")).isEqualTo("73");
    }
}
