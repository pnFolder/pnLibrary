package org.pnfolder.pnlibrary.console;

import java.util.ArrayList;
import java.util.List;

/** Splits long card text at spaces; a longer word, such as a path or a link, stays whole so it can be copied. */
final class TextWrap {
    private static final int WIDTH = 80;

    private TextWrap() {
    }

    static List<String> wrap(String text) {
        List<String> result = new ArrayList<>();
        for (String paragraph : text.split("\r?\n")) {
            String rest = paragraph;
            while (rest.length() > WIDTH) {
                int cut = rest.lastIndexOf(' ', WIDTH);
                if (cut <= 0) cut = rest.indexOf(' ', WIDTH);
                if (cut <= 0) break;
                result.add(rest.substring(0, cut));
                rest = rest.substring(cut + 1);
            }
            result.add(rest);
        }
        return result;
    }
}
