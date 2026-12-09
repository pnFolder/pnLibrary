package org.pnfolder.pnlibrary.config.yaml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.pnfolder.pnlibrary.api.config.CommentPolicy;
import org.pnfolder.pnlibrary.api.config.MissingValuePolicy;

class YamlDefaultsMergerCommentTest {
    private static final String CODE = "# Header\n\nservers:\n  # One per line:\n  # A\n  balancer: A\n";

    private static YamlDefaultsMerger.Result update(String file) {
        return YamlDefaultsMerger.merge(file, CODE, MissingValuePolicy.ADD, CommentPolicy.UPDATE);
    }

    @Test
    void rewritesOutdatedCommentAndKeepsValuesAndOwnNotes() {
        String file = "# Old header\n\nservers:\n  # old: A, B\n  ## mine\n  balancer: B\n  # my note\n  own: 1\n";

        assertEquals("# Header\n\nservers:\n  # One per line:\n  # A\n  ## mine\n  balancer: B\n  # my note\n  own: 1\n",
                update(file).getContent());
    }

    @Test
    void currentFileIsNotRewritten() {
        assertFalse(update(CODE).isChanged());
        assertFalse(update(CODE.replace("  balancer", "  ## mine\n  balancer")).isChanged());
    }
}
