package org.pnfolder.pnlibrary.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.pnfolder.pnlibrary.api.config.ConfigDocument;
import org.pnfolder.pnlibrary.api.config.ManagedConfig;
import org.pnfolder.pnlibrary.api.plugin.ModuleId;
import org.pnfolder.pnlibrary.api.plugin.PluginId;

/** Free-form sections: an Object map and a {@code ConfigDocument} field keep what the file holds. */
class ConfigSectionsTest {
    public static class Texts {
        public Map<String, Object> raw = new LinkedHashMap<>();
        public ConfigDocument texts = new ConfigDocument(Collections.singletonMap("screen",
                Collections.singletonMap("title", "default")));
    }

    @TempDir
    Path folder;

    @Test
    void nestedSectionsSurviveLoadAndSave() throws IOException {
        Files.write(folder.resolve("texts.yml"), ("raw:\n  a:\n    b: deep\n"
                + "texts:\n  screen:\n    subtitle:\n      - one\n      - two\n").getBytes(StandardCharsets.UTF_8));
        YamlConfigurations service = new YamlConfigurations(FakeOwnerPlatform.INSTANCE);
        try {
            ManagedConfig<Texts> config = service.scope(new FakeConfigOwner(folder.toFile()), PluginId.of("shop"),
                    PluginId.of("shop"), ModuleId.of("main")).yaml("texts.yml", Texts.class, Texts::new);
            Texts loaded = config.load().getValue();
            assertEquals(Collections.singletonMap("b", "deep"), loaded.raw.get("a"));
            assertEquals(Arrays.asList("one", "two"), loaded.texts.getStrings("screen.subtitle"));

            config.save();
            Texts again = config.reload().getValue();
            assertEquals(Collections.singletonMap("b", "deep"), again.raw.get("a"));
            assertEquals(Arrays.asList("one", "two"), again.texts.flatten().get("screen.subtitle"));
            assertTrue(again.texts.contains("screen.title"), "the missing default is added next to the file's keys");
        } finally {
            service.close();
        }
    }
}
