package org.pnfolder.pnlibrary.api.config;

/** What to do when an existing field has no code-defined comment. */
public enum CommentPolicy {
    /** Leave the file's existing comments unchanged. */
    PRESERVE,

    /** Add missing {@link ConfigComment} text while retaining existing comments. */
    ADD_MISSING,

    /**
     * Like {@link #ADD_MISSING}, and also rewrite a comment that differs from the code's one, so a plugin update
     * brings its new descriptions. An administrator's own comment on a documented key is replaced; comments on keys
     * without a {@link ConfigComment}, and lines starting with {@code ##}, stay.
     */
    UPDATE
}
