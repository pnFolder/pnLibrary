package org.pnfolder.pnlibrary.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.pnfolder.pnlibrary.api.config.ConfigOptions;
import org.pnfolder.pnlibrary.api.config.ConfigScope;
import org.pnfolder.pnlibrary.api.plugin.PluginId;

class DurationFormatTest {
    @TempDir
    Path directory;

    public static final class Times {
        public Duration minute = Duration.ofSeconds(60);
        public Duration long_ = Duration.ofMinutes(90);
        public Duration quick = Duration.ofMillis(700);
        public Duration none = Duration.ZERO;
    }

    private ConfigScope scope(YamlConfigurations service) {
        return service.scope(new FakeConfigOwner(directory.toFile()), PluginId.of("times"));
    }

    private String read(String name) throws IOException {
        return new String(Files.readAllBytes(directory.resolve(name)), StandardCharsets.UTF_8);
    }

    @Test
    void durationWritesCompact() throws IOException {
        try (YamlConfigurations service = new YamlConfigurations(FakeOwnerPlatform.INSTANCE)) {
            scope(service).yaml("times.yml", Times.class, Times::new).load();
            String text = read("times.yml");
            assertTrue(text.contains("minute: 1m"), text);
            assertTrue(text.contains("1h30m"), text);
            assertTrue(text.contains("quick: 700ms"), text);
            assertTrue(text.contains("none: 0s"), text);
        }
    }

    @Test
    void durationReadsForms() throws IOException {
        Files.write(directory.resolve("times.yml"),
                "minute: 1h30m\nlong_: 60\nquick: PT1M\nnone: 5m\n".getBytes(StandardCharsets.UTF_8));
        try (YamlConfigurations service = new YamlConfigurations(FakeOwnerPlatform.INSTANCE)) {
            Times times = scope(service).yaml("times.yml", Times.class, Times::new).load().getValue();
            assertEquals(Duration.ofMinutes(90), times.minute);
            assertEquals(Duration.ofSeconds(60), times.long_);
            assertEquals(Duration.ofMinutes(1), times.quick);
            assertEquals(Duration.ofMinutes(5), times.none);
        }
    }

    @Test
    void durationReadsLongUnits() throws IOException {
        Files.write(directory.resolve("times.yml"),
                "minute: 2w\nlong_: 6mo\nquick: 1y\nnone: 1h 30M\n".getBytes(StandardCharsets.UTF_8));
        try (YamlConfigurations service = new YamlConfigurations(FakeOwnerPlatform.INSTANCE)) {
            Times times = scope(service).yaml("times.yml", Times.class, Times::new).load().getValue();
            assertEquals(Duration.ofDays(14), times.minute);
            assertEquals(Duration.ofDays(180), times.long_);
            assertEquals(Duration.ofDays(365), times.quick);
            assertEquals(Duration.ofMinutes(90), times.none);
        }
    }

    @Test
    void noMarkerWithoutSteps() throws IOException {
        try (YamlConfigurations service = new YamlConfigurations(FakeOwnerPlatform.INSTANCE)) {
            ConfigScope scope = scope(service);
            scope.yaml("plain.yml", ServiceSettings.class, ServiceSettings::new).load();
            scope.yaml("steps.yml", StepSettings.class, StepSettings::new,
                    ConfigOptions.builder().migrations(new StepsForTest()).build()).load();
            String plain = read("plain.yml");
            assertFalse(plain.contains("_config-version"), plain);
            assertFalse(plain.contains("!!!"), plain);
            String steps = read("steps.yml");
            assertTrue(steps.contains("_config-version: 4"), steps);
            assertTrue(steps.startsWith("# Служебная строка pnLibrary: номер версии файла. Не меняйте.\n"), steps);
            assertFalse(steps.contains("DO NOT EDIT"), steps);
        }
    }
}
