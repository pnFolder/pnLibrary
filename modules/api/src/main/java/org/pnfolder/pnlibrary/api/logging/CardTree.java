package org.pnfolder.pnlibrary.api.logging;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jetbrains.annotations.NotNull;

/** Immutable node of a console card tree; nest nodes to any depth. */
public final class CardTree {
    private final String text;
    private final List<CardTree> children;

    private CardTree(String text, List<CardTree> children) {
        this.text = text;
        this.children = children;
    }

    /** A node without children. */
    public static @NotNull CardTree of(@NotNull String text) {
        if (text.trim().isEmpty()) {
            throw new IllegalArgumentException("Tree text must not be blank");
        }
        return new CardTree(text.trim(), Collections.<CardTree>emptyList());
    }

    /** A node with the given children, in order. */
    public static @NotNull CardTree of(@NotNull String text, @NotNull CardTree... children) {
        CardTree node = of(text);
        for (CardTree child : children) {
            node = node.child(child);
        }
        return node;
    }

    /** A copy of this node with one more leaf. */
    public @NotNull CardTree child(@NotNull String leaf) {
        return child(of(leaf));
    }

    /** A copy of this node with one more subtree. */
    public @NotNull CardTree child(@NotNull CardTree subtree) {
        Objects.requireNonNull(subtree, "subtree");
        List<CardTree> next = new ArrayList<>(children);
        next.add(subtree);
        return new CardTree(text, Collections.unmodifiableList(next));
    }

    /** A copy of this node with one more leaf per text. */
    public @NotNull CardTree leaves(@NotNull String... leaves) {
        CardTree node = this;
        for (String leaf : leaves) {
            node = node.child(leaf);
        }
        return node;
    }

    /** Text of this node. */
    public @NotNull String getText() {
        return text;
    }

    /** Children in order. */
    public @NotNull List<CardTree> getChildren() {
        return children;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CardTree && text.equals(((CardTree) other).text)
            && children.equals(((CardTree) other).children);
    }

    @Override
    public int hashCode() {
        return Objects.hash(text, children);
    }

    @Override
    public String toString() {
        return children.isEmpty() ? text : text + children;
    }
}
