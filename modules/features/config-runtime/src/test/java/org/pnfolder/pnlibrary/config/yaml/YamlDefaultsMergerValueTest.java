package org.pnfolder.pnlibrary.config.yaml;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class YamlDefaultsMergerValueTest {
    @Test
    void linesOfAValueAreNotKeys() {
        String user = "view:\n  full: one line\n  saved: ok\n";
        String defaults = "view:\n  full: |-\n    <color:red>first\n    <color:red>second\n  saved: 'wrapped <a:b>\n    <color:red>tail'\n";

        assertEquals(user, YamlDefaultsMerger.merge(user, defaults).getContent());
    }
}
