package cn.wangguan.commandhelper.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShortcutRulesTest {
    @Test void dangerousCommandsStillRequireConfirmation() {
        for (String id : new String[]{"clear_inventory", "kill_self", "fill", "setblock"}) {
            assertTrue(ShortcutRules.requiresConfirmation(CommandCatalog.find(id)), id);
        }
        for (String id : new String[]{"day", "give", "tp_position", "spawnpoint"}) {
            assertFalse(ShortcutRules.requiresConfirmation(CommandCatalog.find(id)), id);
        }
    }

    @Test void coordinateCommandsAreDimensionScopedButOthersOnlyServerScoped() {
        assertTrue(ShortcutRules.positionScoped(CommandCatalog.find("tp_position")));
        assertTrue(ShortcutRules.positionScoped(CommandCatalog.find("fill")));
        assertTrue(ShortcutRules.positionScoped(CommandCatalog.find("summon")));
        assertFalse(ShortcutRules.positionScoped(CommandCatalog.find("day")));
        assertFalse(ShortcutRules.positionScoped(CommandCatalog.find("give")));

        var daySpec = CommandCatalog.find("day");
        var dayShortcut = new LibraryStore.Shortcut(1, "day", daySpec.defaults(), "player|server", "minecraft:overworld");
        assertTrue(ShortcutRules.matchesScope(daySpec, dayShortcut, "player|server", "minecraft:overworld"));
        assertTrue(ShortcutRules.matchesScope(daySpec, dayShortcut, "player|server", "minecraft:the_nether"));
        assertFalse(ShortcutRules.matchesScope(daySpec, dayShortcut, "player|other", "minecraft:overworld"));
        assertFalse(ShortcutRules.matchesScope(daySpec, dayShortcut, "player|server", null));
        assertFalse(ShortcutRules.matchesScope(daySpec, dayShortcut, null, "minecraft:overworld"));

        var tpSpec = CommandCatalog.find("tp_position");
        var tpShortcut = new LibraryStore.Shortcut(2, "tp_position", tpSpec.defaults(), "player|server", "minecraft:overworld");
        assertTrue(ShortcutRules.matchesScope(tpSpec, tpShortcut, "player|server", "minecraft:overworld"));
        assertFalse(ShortcutRules.matchesScope(tpSpec, tpShortcut, "player|server", "minecraft:the_nether"));
        assertFalse(ShortcutRules.matchesScope(tpSpec, tpShortcut, "player|other", "minecraft:overworld"));
    }
}
