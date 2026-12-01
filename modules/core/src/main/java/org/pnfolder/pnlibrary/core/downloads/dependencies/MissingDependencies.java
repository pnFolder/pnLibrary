package org.pnfolder.pnlibrary.core.downloads.dependencies;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.pnfolder.pnlibrary.api.downloads.DownloadRegistration;

/** Missing dependencies waiting for the administrator, found by the code printed with them. */
public final class MissingDependencies {
    private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789";
    private static final int CODE_PARTS = 4;
    private static final int PART_LENGTH = 4;

    private final List<MissingGroup> groups = new ArrayList<>();
    private final SecureRandom random = new SecureRandom();

    /**
     * Remembers the missing {@code items} of {@code owner}. When the same plugin asked for the same plugins before, for
     * example after a reload, the group keeps its code, so a code printed earlier still works.
     */
    public synchronized @NotNull MissingGroup add(@NotNull String owner, @NotNull List<MissingDependency> items,
                                                  @NotNull Map<String, DownloadRegistration> registrations,
                                                  @NotNull Set<String> automatic) {
        for (int index = 0; index < groups.size(); index++) {
            MissingGroup known = groups.get(index);
            if (known.getOwner().equals(owner) && names(known.getItems()).equals(names(items))) {
                MissingGroup renewed = known.renewed(items, registrations, automatic);
                groups.set(index, renewed);
                return renewed;
            }
        }
        MissingGroup group = new MissingGroup(owner, newCode(), items, registrations, automatic);
        groups.add(group);
        return group;
    }

    /** The groups with something left to do, each showing only the plugins still missing on this server. */
    public synchronized @NotNull List<MissingGroup> pending(@NotNull Map<String, String> installed) {
        List<MissingGroup> pending = new ArrayList<>();
        for (MissingGroup group : groups) {
            List<MissingDependency> left = group.remaining(installed);
            if (!left.isEmpty()) {
                pending.add(group.limitedTo(left));
            }
        }
        return pending;
    }

    /** The pending group with this {@code code}, ignoring the case, or null. */
    public synchronized @Nullable MissingGroup find(@NotNull String code, @NotNull Map<String, String> installed) {
        String wanted = code.trim();
        for (MissingGroup group : pending(installed)) {
            if (group.getCode().equalsIgnoreCase(wanted)) {
                return group;
            }
        }
        return null;
    }

    private static Set<String> names(List<MissingDependency> items) {
        Set<String> names = new HashSet<>();
        for (MissingDependency item : items) {
            names.add(MissingGroup.key(item.getPlugin()));
        }
        return names;
    }

    private String newCode() {
        String code;
        do {
            code = randomCode();
        } while (taken(code));
        return code;
    }

    private boolean taken(String code) {
        for (MissingGroup group : groups) {
            if (group.getCode().equalsIgnoreCase(code)) {
                return true;
            }
        }
        return false;
    }

    private String randomCode() {
        StringBuilder code = new StringBuilder();
        for (int part = 0; part < CODE_PARTS; part++) {
            if (part > 0) {
                code.append('-');
            }
            for (int index = 0; index < PART_LENGTH; index++) {
                code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
        }
        return code.toString();
    }
}
