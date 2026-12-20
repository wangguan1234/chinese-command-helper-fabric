package cn.wangguan.commandhelper.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class LibraryStoreTest {
    @TempDir Path dir;
    private Path file(){return dir.resolve("config/library.json");}
    @Test void favoritesSurviveRestartAndCanBeRemoved()throws Exception{
        var store=new LibraryStore(file());store.toggle("day");store.toggle("give");
        var restart=new LibraryStore(file());assertTrue(restart.isFavorite("day"));assertTrue(restart.isFavorite("give"));
        restart.toggle("day");assertFalse(new LibraryStore(file()).isFavorite("day"));
    }
    @Test void configuredShortcutsAreIsolatedByServerAndKeepTheirCoordinates()throws Exception{
        var store=new LibraryStore(file());var spec=CommandCatalog.find("tp_position");var values=spec.defaults();values.put("pos","100 65 200");
        store.addPreset("回我的仓库",spec,values,"player-A|server-A");
        values.put("pos","0 0 0");
        var restart=new LibraryStore(file());
        assertEquals(0,restart.presets("player-A|server-B").size());
        assertEquals(0,restart.presets("player-B|server-A").size());
        var saved=restart.presets("player-A|server-A").getFirst();
        assertEquals("100 65 200",saved.values().get("pos"));assertEquals("回我的仓库",saved.name());
        restart.removePreset(saved.id());assertTrue(new LibraryStore(file()).presets("player-A|server-A").isEmpty());
    }
    @Test void malformedLibraryIsPreservedRatherThanSilentlyOverwritten()throws Exception{
        Files.createDirectories(file().getParent());Files.writeString(file(),"broken old content");
        var store=new LibraryStore(file());assertFalse(store.readable());assertThrows(Exception.class,()->store.toggle("day"));
        assertEquals("broken old content",Files.readString(file()));
    }
    @Test void invalidSavedParametersCannotBeRestored()throws Exception{
        var store=new LibraryStore(file());var spec=CommandCatalog.find("give");var values=spec.defaults();values.put("target","@e");
        assertThrows(IllegalArgumentException.class,()->store.addPreset("异常",spec,values,"server"));assertFalse(Files.exists(file()));
    }
    @Test void configuredCoordinatesFromOverworldNeverAppearInNetherFavorites()throws Exception{
        var store=new LibraryStore(file());var spec=CommandCatalog.find("tp_position");
        store.addPreset("回仓库",spec,spec.defaults(),"player|server|dimension:minecraft:overworld");
        assertTrue(new LibraryStore(file()).presets("player|server|dimension:minecraft:the_nether").isEmpty());
        assertEquals(1,new LibraryStore(file()).presets("player|server|dimension:minecraft:overworld").size());
    }
    @Test void recentListIsBoundedUniqueAndKeepsMostRecentlyUsedFirst()throws Exception{
        var store=new LibraryStore(file());
        for(var spec:CommandCatalog.ALL)store.used(spec.id());
        store.used("day");store.used("give");store.used("day");
        var restart=new LibraryStore(file());assertEquals(12,restart.recent().size());assertEquals("day",restart.recent().getFirst());
        assertEquals(1,restart.recent().stream().filter("day"::equals).count());
    }
    @Test void failedSaveDoesNotPretendFavoriteWasStored()throws Exception{
        Path blocked=dir.resolve("blocked");Files.writeString(blocked,"not a folder");
        var store=new LibraryStore(blocked.resolve("library.json"));
        assertThrows(Exception.class,()->store.toggle("day"));assertFalse(store.isFavorite("day"));
    }
    @Test void snapshotLimitRejectsInsteadOfDroppingOldFavorites()throws Exception{
        var store=new LibraryStore(file());var spec=CommandCatalog.find("tp_position");
        for(int i=0;i<64;i++)store.addPreset("收藏"+i,spec,spec.defaults(),"server");
        assertThrows(Exception.class,()->store.addPreset("第65个",spec,spec.defaults(),"server"));
        assertEquals(64,new LibraryStore(file()).presets("server").size());
    }
    @Test void staleGameWindowRecordingRecentDoesNotEraseAnotherWindowsFavorite()throws Exception{
        var first=new LibraryStore(file());var second=new LibraryStore(file());
        first.toggle("day");second.used("give");
        assertTrue(new LibraryStore(file()).isFavorite("day"));
    }
    @Test void twoOpenWindowsAddingPresetsPreserveBoth()throws Exception{
        var first=new LibraryStore(file());var second=new LibraryStore(file());var spec=CommandCatalog.find("tp_position");
        first.addPreset("第一个窗口",spec,spec.defaults(),"server");second.addPreset("第二个窗口",spec,spec.defaults(),"server");
        assertEquals(2,new LibraryStore(file()).presets("server").size());
    }
    @Test void duplicateNameInSameScopeIsRejectedWithoutOverwritingEitherWindow()throws Exception{
        var first=new LibraryStore(file());var second=new LibraryStore(file());var spec=CommandCatalog.find("tp_position");
        first.addPreset("仓库",spec,spec.defaults(),"server-a");
        assertThrows(IllegalArgumentException.class,()->second.addPreset(" 仓库 ",spec,spec.defaults(),"server-a"));
        second.addPreset("仓库",spec,spec.defaults(),"server-b");
        var saved=new LibraryStore(file());assertEquals(1,saved.presets("server-a").size());assertEquals(1,saved.presets("server-b").size());
    }
    @Test void changedOrCorruptedFileIsNotOverwrittenByAnOlderOpenWindow()throws Exception{
        var store=new LibraryStore(file());store.toggle("day");Files.writeString(file(),"external damaged data");
        assertThrows(Exception.class,()->store.used("give"));assertEquals("external damaged data",Files.readString(file()));
    }
    @Test void twoWindowsClickingCollectBothKeepTheFavorite()throws Exception{
        var first=new LibraryStore(file());var second=new LibraryStore(file());
        first.toggle("day");second.toggle("day");assertTrue(new LibraryStore(file()).isFavorite("day"));
    }
    @Test void busyFileLockFailsWithoutChangingSavedData()throws Exception{
        var store=new LibraryStore(file());store.toggle("day");String before=Files.readString(file());
        try(var channel=java.nio.channels.FileChannel.open(file().resolveSibling("library.json.lock"),java.nio.file.StandardOpenOption.CREATE,java.nio.file.StandardOpenOption.WRITE);
            var lock=channel.lock()){
            assertThrows(java.io.IOException.class,()->store.toggle("give"));
        }
        assertEquals(before,Files.readString(file()));assertFalse(store.isFavorite("give"));
        store.toggle("give");assertTrue(new LibraryStore(file()).isFavorite("give"));
    }
}
