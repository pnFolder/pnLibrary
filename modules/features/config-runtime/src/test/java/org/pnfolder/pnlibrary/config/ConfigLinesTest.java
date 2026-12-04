package org.pnfolder.pnlibrary.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.pnfolder.pnlibrary.api.config.ConfigOptions;
import org.pnfolder.pnlibrary.api.config.ConfigLines;
import org.pnfolder.pnlibrary.config.yaml.AnnotatedYamlCodec;

class ConfigLinesTest {
    public static class Texts {
        public ConfigLines one = ConfigLines.of("one");
        public ConfigLines many = ConfigLines.of("first", "", "last");
    }

    private final AnnotatedYamlCodec<Texts> codec = new AnnotatedYamlCodec<>(Texts.class, Texts::new,
            BuiltInConfigSerializers::create, Collections::emptyList, "test", ConfigOptions.builder().build(),
            warning -> { });

    @Test
    void oneLineIsAStringAndSeveralAreAList() {
        String yaml = codec.encode(new Texts());

        assertTrue(yaml.contains("one: one"), yaml);
        assertTrue(yaml.contains("- first"), yaml);
        assertEquals("first\n\nlast", codec.decode(yaml).many.joined());
    }

    @Test
    void eitherFormIsReadAndKept() {
        Texts read = codec.decode("one:\n  - a\n  - b\nmany: just text\n");

        assertEquals(Arrays.asList("a", "b"), read.one.lines());
        assertEquals("just text", read.many.toYaml());
        assertEquals(Collections.singletonList("x"), ConfigLines.from(Collections.singletonList("x")).toYaml());
    }

    @Test
    void aSectionIsNotAText() {
        assertThrows(IllegalArgumentException.class, () -> codec.decode("one:\n  a: b\n"));
    }
}
