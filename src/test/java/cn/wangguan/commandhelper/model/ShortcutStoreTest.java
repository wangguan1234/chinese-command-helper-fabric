package cn.wangguan.commandhelper.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShortcutStoreTest {
    @TempDir Path dir;
    private Path file() { return dir.resolve("config/library.json"); }

    @Test void versionOneLibraryLoadsAndUpgradesWhenShortcutIsSaved() throws Exception {
        Files.createDirectories(file().getParent());
        Files.writeString(file(), "{\"version\":1,\"favorites\":[\"day\"],\"presets\":[],\"recent\":[\"day\"]}");
        var store = new LibraryStore(file());
        assertTrue(store.readable());
        assertTrue(store.isFavorite("day"));
        assertEquals(List.of("day"), store.recent());
        assertTrue(store.shortcuts().isEmpty());

        var spec = CommandCatalog.find("day");
        store.setShortcut(2, spec, spec.defaults(), "player|server", "minecraft:overworld");
        assertTrue(Files.readString(file()).contains("\"version\": 2"));
        var restart = new LibraryStore(file());
        assertEquals("day", restart.shortcut(2).commandId());
        assertTrue(restart.isFavorite("day"));
        assertEquals("day", restart.recent().getFirst());
    }

    @Test void shortcutRoundTripKeepsSnapshotAndIsSortedBySlot() throws Exception {
        var store = new LibraryStore(file());
        var give = CommandCatalog.find("give");
        var values = new HashMap<>(give.defaults());
        values.put("item", "minecraft:diamond");
        values.put("count", "12");
        store.setShortcut(5, give, values, "player-A|server-A", "minecraft:overworld");
        values.put("count", "64");
        var day = CommandCatalog.find("day");
        store.setShortcut(1, day, day.defaults(), "player-A|server-A", "minecraft:overworld");

        var restart = new LibraryStore(file());
        assertEquals(2, restart.shortcuts().size());
        assertEquals(1, restart.shortcuts().get(0).slot());
        assertEquals(5, restart.shortcuts().get(1).slot());
        var saved = restart.shortcut(5);
        assertEquals("give", saved.commandId());
        assertEquals("12", saved.values().get("count"));
        assertEquals("player-A|server-A", saved.serverScope());
        assertEquals("minecraft:overworld", saved.dimension());
        assertNull(restart.shortcut(3));
    }

    @Test void settingShortcutOverwritesOnlyThatSlotAndClearRemovesIt() throws Exception {
        var store = new LibraryStore(file());
        var day = CommandCatalog.find("day");
        var weather = CommandCatalog.find("clear_weather");
        var night = CommandCatalog.find("night");
        store.setShortcut(3, day, day.defaults(), "server", "dim");
        store.setShortcut(4, weather, weather.defaults(), "server", "dim");
        store.setShortcut(3, night, night.defaults(), "server-2", "dim-2");

        var restart = new LibraryStore(file());
        assertEquals(2, restart.shortcuts().size());
        assertEquals("night", restart.shortcut(3).commandId());
        assertEquals("server-2", restart.shortcut(3).serverScope());
        assertEquals("clear_weather", restart.shortcut(4).commandId());

        restart.clearShortcut(3);
        restart.clearShortcut(7);
        var afterClear = new LibraryStore(file());
        assertEquals(1, afterClear.shortcuts().size());
        assertEquals("clear_weather", afterClear.shortcut(4).commandId());
        assertNull(afterClear.shortcut(3));
    }

    @Test void shortcutRejectsInvalidSlotScopeAndValuesWithoutTouchingFile() throws Exception {
        var store = new LibraryStore(file());
        var day = CommandCatalog.find("day");
        assertThrows(IllegalArgumentException.class, () -> store.setShortcut(0, day, day.defaults(), "s", "d"));
        assertThrows(IllegalArgumentException.class, () -> store.setShortcut(LibraryStore.MAX_SHORTCUTS + 1, day, day.defaults(), "s", "d"));
        assertFalse(Files.exists(file()));
        var give = CommandCatalog.find("give");
        var bad = new HashMap<>(give.defaults());
        bad.put("target", "@e");
        assertThrows(IllegalArgumentException.class, () -> store.setShortcut(1, give, bad, "s", "d"));
        assertThrows(IllegalArgumentException.class, () -> store.setShortcut(1, give, null, "s", "d"));
        assertThrows(IllegalArgumentException.class, () -> store.setShortcut(1, day, day.defaults(), " ", "d"));
        assertThrows(IllegalArgumentException.class, () -> store.setShortcut(1, day, day.defaults(), "s", null));
        assertFalse(Files.exists(file()));
    }

    @Test void corruptedShortcutDataIsRejectedAndOriginalFileIsPreserved() throws Exception {
        Files.createDirectories(file().getParent());
        String invalidSlot = "{\"version\":2,\"favorites\":[],\"presets\":[],\"recent\":[],\"shortcuts\":["
            + "{\"slot\":0,\"commandId\":\"day\",\"values\":{},\"serverScope\":\"s\",\"dimension\":\"d\"}]}";
        Files.writeString(file(), invalidSlot);
        assertFalse(new LibraryStore(file()).readable());
        assertThrows(Exception.class, () -> new LibraryStore(file()).setShortcut(1, CommandCatalog.find("day"), CommandCatalog.find("day").defaults(), "s", "d"));
        assertEquals(invalidSlot, Files.readString(file()));

        String duplicateSlot = "{\"version\":2,\"favorites\":[],\"presets\":[],\"recent\":[],\"shortcuts\":["
            + "{\"slot\":1,\"commandId\":\"day\",\"values\":{},\"serverScope\":\"s\",\"dimension\":\"d\"},"
            + "{\"slot\":1,\"commandId\":\"night\",\"values\":{},\"serverScope\":\"s\",\"dimension\":\"d\"}]}";
        Files.writeString(file(), duplicateSlot);
        assertFalse(new LibraryStore(file()).readable());

        String invalidValues = "{\"version\":2,\"favorites\":[],\"presets\":[],\"recent\":[],\"shortcuts\":["
            + "{\"slot\":1,\"commandId\":\"tp_position\",\"values\":{\"pos\":\"bad\"},\"serverScope\":\"s\",\"dimension\":\"d\"}]}";
        Files.writeString(file(), invalidValues);
        assertFalse(new LibraryStore(file()).readable());
        assertEquals(invalidValues, Files.readString(file()));
    }

    @Test void unknownShortcutCommandsAreDroppedButValidShortcutsSurvive() throws Exception {
        Files.createDirectories(file().getParent());
        Files.writeString(file(), "{\"version\":2,\"favorites\":[],\"presets\":[],\"recent\":[],\"shortcuts\":["
            + "{\"slot\":1,\"commandId\":\"day\",\"values\":{},\"serverScope\":\"s\",\"dimension\":\"minecraft:overworld\"},"
            + "{\"slot\":2,\"commandId\":\"removed_feature\",\"values\":{},\"serverScope\":\"s\",\"dimension\":\"minecraft:overworld\"}]}");
        var store = new LibraryStore(file());
        assertTrue(store.readable());
        assertEquals(1, store.shortcuts().size());
        assertEquals("day", store.shortcut(1).commandId());
        assertNull(store.shortcut(2));
    }

    @Test void tooManyShortcutsAreRejected() throws Exception {
        Files.createDirectories(file().getParent());
        StringBuilder shortcuts = new StringBuilder();
        for (int slot = 1; slot <= LibraryStore.MAX_SHORTCUTS + 1; slot++) {
            if (slot > 1) shortcuts.append(',');
            shortcuts.append("{\"slot\":").append(slot).append(",\"commandId\":\"day\",\"values\":{},\"serverScope\":\"s\",\"dimension\":\"d\"}");
        }
        String content = "{\"version\":2,\"favorites\":[],\"presets\":[],\"recent\":[],\"shortcuts\":[" + shortcuts + "]}";
        Files.writeString(file(), content);
        assertFalse(new LibraryStore(file()).readable());
        assertEquals(content, Files.readString(file()));
    }

    @Test void shortcutSaveFromAnotherWindowKeepsExistingFavoriteAndShortcut() throws Exception {
        var first = new LibraryStore(file());
        var second = new LibraryStore(file());
        first.toggle("day");
        var weather = CommandCatalog.find("clear_weather");
        second.setShortcut(1, weather, weather.defaults(), "server", "overworld");
        var restart = new LibraryStore(file());
        assertTrue(restart.isFavorite("day"));
        assertEquals("clear_weather", restart.shortcut(1).commandId());
    }
}
