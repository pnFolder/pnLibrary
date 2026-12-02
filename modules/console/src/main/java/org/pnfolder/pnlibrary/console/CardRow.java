package org.pnfolder.pnlibrary.console;

import java.util.List;

/** A detail or item row whose connector depends on its neighbours, so a group can never be drawn out of order. */
final class CardRow {
    private final boolean detail;
    private final String label;
    private final String value;

    private CardRow(boolean detail, String label, String value) {
        this.detail = detail;
        this.label = label;
        this.value = value;
    }

    static CardRow detail(String label, String value) {
        return new CardRow(true, label, value);
    }

    static CardRow item(String text) {
        return new CardRow(false, text, "");
    }

    void render(ConsoleTheme theme, List<Object> lines, int index, List<String> result) {
        String connector = connector(lines, index);
        if (detail) {
            result.add(theme.muted + "            " + connector + " " + theme.text + pad(label, labelWidth(lines, index))
                    + theme.accent + value + theme.reset);
            return;
        }
        String color = theme.content.equals(theme.muted) ? "" : theme.content;
        String branch = connector;
        for (String part : TextWrap.wrap(label)) {
            result.add(theme.muted + "              " + branch + " " + color + part + theme.reset);
            branch = "└".equals(connector) ? " " : "│";
        }
    }

    /** Top, middle or bottom of the run of rows of the same kind around {@code index}. */
    private String connector(List<Object> lines, int index) {
        if (!sameKind(lines, index + 1)) return "└";
        if (!detail) return "├"; // the section heading above is the top of an item group
        return sameKind(lines, index - 1) ? "├" : "┌";
    }

    /** The label column of the detail group around {@code index}, so its values line up. */
    private int labelWidth(List<Object> lines, int index) {
        int first = index;
        while (sameKind(lines, first - 1)) first--;
        int width = 22;
        for (int row = first; sameKind(lines, row); row++) {
            width = Math.max(width, ((CardRow) lines.get(row)).label.length());
        }
        return width;
    }

    private boolean sameKind(List<Object> lines, int index) {
        return index >= 0 && index < lines.size() && lines.get(index) instanceof CardRow
                && ((CardRow) lines.get(index)).detail == detail;
    }

    private static String pad(String value, int width) {
        StringBuilder result = new StringBuilder(value);
        while (result.length() < width) result.append(' ');
        return result.append("  ").toString();
    }
}
