package org.pnfolder.pnlibrary.core.downloads.dependencies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.pnfolder.pnlibrary.api.downloads.DownloadRegistration;
import org.pnfolder.pnlibrary.api.downloads.DownloadSnapshot;
import org.pnfolder.pnlibrary.api.downloads.DownloadState;

class MissingDependenciesTest {
    private final MissingDependencies groups = new MissingDependencies();

    private static MissingDependency plugin(String name, String minimum) {
        return new MissingDependency(name, minimum, null, Arrays.asList(URI.create("https://example.org/" + name + ".jar")));
    }

    private static DownloadRegistration registration(String plugin) {
        DownloadRegistration registration = mock(DownloadRegistration.class);
        List<DownloadSnapshot> state = new ArrayList<>();
        when(registration.snapshots()).thenAnswer(call -> new ArrayList<>(state));
        when(registration.downloadNow()).thenAnswer(call -> {
            state.clear();
            state.add(new DownloadSnapshot("dependency:" + plugin, DownloadState.STAGED));
            return CompletableFuture.completedFuture(new ArrayList<>(state));
        });
        return registration;
    }

    private MissingGroup add(String owner, MissingDependency... items) {
        Map<String, DownloadRegistration> registrations = new HashMap<>();
        for (MissingDependency item : items) {
            registrations.put(MissingGroup.key(item.getPlugin()), registration(item.getPlugin()));
        }
        return groups.add(owner, Arrays.asList(items), registrations, new HashSet<String>());
    }

    @Test
    void everyGroupGetsItsOwnCode() {
        assertNotEquals(add("A", plugin("Vault", "1.0.0")).getCode(), add("B", plugin("Vault", "1.0.0")).getCode());
    }

    @Test
    void theSamePluginAskingAgainKeepsTheCodeItPrintedBefore() {
        String first = add("A", plugin("Vault", "1.0.0"), plugin("LuckPerms", "5.0.0")).getCode();

        MissingGroup again = add("A", plugin("LuckPerms", "5.0.0"), plugin("Vault", "1.0.0"));

        assertEquals(first, again.getCode());
        assertEquals(1, groups.pending(Collections.<String, String>emptyMap()).size());
    }

    @Test
    void aPluginAlreadyOnTheServerLeavesTheListAndAGroupOfOnlyThoseDisappears() {
        MissingGroup group = add("A", plugin("Vault", "1.7.0"), plugin("LuckPerms", "5.4.0"));
        Map<String, String> installed = new HashMap<>();
        installed.put("vault", "1.8.0");

        List<MissingGroup> pending = groups.pending(installed);

        assertEquals(1, pending.get(0).getItems().size());
        assertEquals("LuckPerms", pending.get(0).getItems().get(0).getPlugin());
        installed.put("LuckPerms", "5.4.1");
        assertTrue(groups.pending(installed).isEmpty());
        assertNull(groups.find(group.getCode(), installed));
    }

    @Test
    void anInstalledButTooOldPluginStillCounts() {
        add("A", plugin("Vault", "1.7.0"));

        assertEquals(1, groups.pending(Collections.singletonMap("Vault", "1.5.0")).size());
    }

    @Test
    void installingOnePluginKeepsTheCodeForTheOthers() throws Exception {
        MissingGroup group = add("A", plugin("Vault", "1.7.0"), plugin("LuckPerms", "5.4.0"));
        Map<String, String> none = Collections.emptyMap();

        MissingGroup found = groups.find(group.getCode(), none);
        assertNotNull(found);
        found.install(DependencySelection.pick(found.getItems(), Arrays.asList("Vault"))).toCompletableFuture().get();

        MissingGroup left = groups.find(group.getCode().toUpperCase(), none);
        assertNotNull(left);
        assertEquals(1, left.getItems().size());
        assertEquals("LuckPerms", left.getItems().get(0).getPlugin());
        assertSame(left.getCode(), left.getCode());
    }
}
