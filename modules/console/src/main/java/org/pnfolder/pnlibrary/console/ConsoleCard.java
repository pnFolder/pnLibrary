package org.pnfolder.pnlibrary.console;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable, consistently formatted status card for plugin consoles. */
public final class ConsoleCard {
    private final ConsoleTheme theme;
    private final String title;
    private final List<Object> lines;

    private ConsoleCard(Builder builder) {
        this.theme = builder.theme;
        this.title = builder.title;
        this.lines = Collections.unmodifiableList(new ArrayList<>(builder.lines));
    }

    /**
     * Creates a card builder.
     *
     * @param theme platform-specific presentation theme
     * @param title card title
     * @return a new card builder
     */
    public static Builder builder(ConsoleTheme theme, String title) { return new Builder(theme, title); }

    /**
     * The label of whose message a card is, always {@code plugin@module version}. A message about the whole plugin,
     * not about one module, names the default module {@code main}.
     *
     * @param plugin plugin name
     * @param module module id, or {@code null} for the default module {@code main}
     * @param version plugin version, or {@code null} when it is not known
     * @return for example {@code ShopPlugin@main 2.4.1}
     */
    public static String label(String plugin, String module, String version) {
        StringBuilder label = new StringBuilder(plugin).append('@')
                .append(module == null || module.trim().isEmpty() ? "main" : module.trim());
        if (version != null && !version.trim().isEmpty()) label.append(' ').append(version.trim());
        return label.toString();
    }

    /** Renders this card.
     * @return immutable, fully formatted lines ready for a console sink */
    public List<String> render() {
        List<String> result = new ArrayList<>();
        result.add("");
        result.add(theme.border + "          " + rule(11) + " " + theme.emphasis + title + theme.reset
                + theme.border + " " + rule(11) + theme.reset);
        for (int index = 0; index < lines.size(); index++) {
            Object line = lines.get(index);
            if (line instanceof CardRow) ((CardRow) line).render(theme, lines, index, result);
            else result.add((String) line);
        }
        // As wide as the header: two rules of 11, the title and the spaces around it.
        result.add(theme.border + "          " + rule(24 + title.codePointCount(0, title.length())) + theme.reset);
        result.add("");
        return Collections.unmodifiableList(result);
    }

    private static String rule(int width) {
        StringBuilder result = new StringBuilder(width);
        while (result.length() < width) result.append('\u2501');
        return result.toString();
    }

    /** Sends this card.
     * @param sink destination that receives every rendered line */
    public void send(ConsoleSink sink) {
        if (sink == null) throw new IllegalArgumentException("sink is required");
        for (String line : render()) sink.send(line);
    }

    /** Fluent builder for consistently formatted console cards. */
    public static final class Builder {
        private final ConsoleTheme theme;
        private final String title;
        private final List<Object> lines = new ArrayList<>();

        private Builder(ConsoleTheme theme, String title) {
            if (theme == null) throw new IllegalArgumentException("theme is required");
            if (title == null || title.trim().isEmpty()) throw new IllegalArgumentException("title is required");
            this.theme = theme;
            this.title = title.trim();
        }

        /**
         * Adds a mascot with a headline and no subtitle.
         *
         * @param face mascot face
         * @param headline primary mascot text
         * @return this builder
         */
        public Builder mascot(String face, String headline) {
            return mascot(face, headline, null);
        }

        /**
         * Adds a mascot block.
         *
         * @param face mascot face
         * @param headline primary mascot text
         * @param subtitle optional secondary text
         * @return this builder
         */
        public Builder mascot(String face, String headline, String subtitle) {
            String normalizedFace = text(face).trim();
            if (!(normalizedFace.startsWith("(") && normalizedFace.endsWith(")"))) {
                normalizedFace = "( " + normalizedFace + " )";
            }
            lines.add(theme.accent + " /\\_/\\" + theme.reset);
            lines.add(theme.accent + normalizedFace + "     " + theme.text + text(headline) + theme.reset);
            lines.add(theme.accent + " > ^ <" + theme.reset + (subtitle == null ? "" : "      " + theme.muted + subtitle + theme.reset));
            return this;
        }

        /**
         * Adds the mascot whose headline says whose message this is: {@code plugin@module version}, for example
         * {@code ShopPlugin@main 2.4.1}.
         *
         * @param face mascot face
         * @param plugin plugin name
         * @param module module id, or {@code null} for a message about the whole plugin (shown as {@code main})
         * @param version plugin version, or {@code null} when it is not known
         * @param subtitle what happened
         * @return this builder
         */
        public Builder owner(String face, String plugin, String module, String version, String subtitle) {
            return mascot(face, label(plugin, module, version), subtitle);
        }

        /**
         * Adds the support block that every card ends with, before the status line.
         *
         * @param url support link
         * @return this builder
         */
        public Builder support(String url) {
            if (!lines.isEmpty() && !"".equals(lines.get(lines.size() - 1))) blank();
            return section("Поддержка").lastItem("Вопросы и ошибки: " + text(url));
        }

        /** Adds a blank separator line.
         * @return this builder after adding a blank separator line */
        public Builder blank() {
            lines.add("");
            return this;
        }

        /**
         * Adds the first row of a connected detail group.
         *
         * @param label row label
         * @param value row value
         * @return this builder
         */
        public Builder firstDetail(String label, Object value) {
            lines.add(CardRow.detail(text(label), String.valueOf(value)));
            return this;
        }

        /**
         * Adds a middle row to a connected detail group.
         *
         * @param label row label
         * @param value row value
         * @return this builder
         */
        public Builder detail(String label, Object value) {
            lines.add(CardRow.detail(text(label), String.valueOf(value)));
            return this;
        }

        /**
         * Adds the final row of a connected detail group.
         *
         * @param label row label
         * @param value row value
         * @return this builder
         */
        public Builder lastDetail(String label, Object value) {
            lines.add(CardRow.detail(text(label), String.valueOf(value)));
            return this;
        }

        /**
         * Adds a branch-style section heading.
         *
         * @param title section title
         * @return this builder
         */
        public Builder section(String title) {
            lines.add(theme.muted + "            ┌ " + theme.text + text(title) + theme.reset);
            return this;
        }

        /**
         * Adds a centered divider.
         *
         * @param title divider title
         * @return this builder
         */
        public Builder divider(String title) {
            lines.add(theme.muted + "            ───────── " + theme.text + text(title)
                    + theme.muted + " ─────────" + theme.reset);
            return this;
        }

        /**
         * Adds a free line of ordinary text.
         *
         * @param value line text, possibly carrying its own style sequences
         * @return this builder
         */
        public Builder line(String value) {
            if (value == null) throw new IllegalArgumentException("line is required");
            lines.add(theme.text + "            " + value + theme.reset);
            return this;
        }

        /**
         * Adds a middle item to the current section.
         *
         * @param value item text
         * @return this builder
         */
        public Builder item(String value) {
            lines.add(CardRow.item(text(value)));
            return this;
        }

        /**
         * Adds the final item to the current section.
         *
         * @param value item text
         * @return this builder
         */
        public Builder lastItem(String value) {
            lines.add(CardRow.item(text(value)));
            return this;
        }

        /**
         * Adds a nested explanation tree with stable branch connectors.
         *
         * @param tree immutable explanation tree
         * @return this builder
         */
        public Builder tree(ConsoleTree tree) {
            if (tree == null) throw new IllegalArgumentException("tree is required");
            appendTree(tree, "", true, true);
            return this;
        }

        /**
         * Adds the emphasized status line at the bottom of the card.
         *
         * @param value status text
         * @return this builder
         */
        public Builder status(String value) {
            lines.add(theme.accent + theme.emphasis + "          ■ " + text(value) + theme.reset);
            return this;
        }

        /** Builds the configured card.
         * @return the immutable console card represented by this builder */
        public ConsoleCard build() { return new ConsoleCard(this); }

        private void appendTree(ConsoleTree node, String prefix, boolean last, boolean root) {
            String connector = root ? (node.children().isEmpty() ? "└ " : "┌ ") : (last ? "└ " : "├ ");
            String below = prefix + (root || last ? "  " : "│ ");
            String branch = prefix + connector;
            for (String part : TextWrap.wrap(node.text())) {
                lines.add(theme.muted + "            " + branch + theme.text + part + theme.reset);
                branch = below;
            }
            List<ConsoleTree> children = node.children();
            for (int index = 0; index < children.size(); index++) {
                appendTree(children.get(index), below,
                        index == children.size() - 1, false);
            }
        }

        private static String text(String value) {
            if (value == null || value.trim().isEmpty()) throw new IllegalArgumentException("text must not be blank");
            return value;
        }

    }
}
