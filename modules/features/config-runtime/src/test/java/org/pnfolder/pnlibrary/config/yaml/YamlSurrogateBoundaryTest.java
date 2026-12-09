package org.pnfolder.pnlibrary.config.yaml;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/** An emoji split by the parser's read buffer used to fail the whole file. */
class YamlSurrogateBoundaryTest {
    @Test
    void emojiAtAnyOffsetIsRead() {
        for (int padding = 1000; padding < 4200; padding++) {
            char[] filler = new char[padding];
            Arrays.fill(filler, 'a');
            new Yaml().load("# " + new String(filler) + "\nkey:\n  - 🌐 text\n");
        }
    }
}
