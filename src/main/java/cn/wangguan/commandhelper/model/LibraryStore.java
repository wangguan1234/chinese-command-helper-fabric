package cn.wangguan.commandhelper.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

public final class LibraryStore {
    public static final int MAX_SHORTCUTS = 8;
    private static final int DATA_VERSION = 2;

    public record Preset(String id, String name, String commandId, Map<String,String> values, String scope) {
        public Preset { values = Map.copyOf(values); }
    }
    public record Shortcut(int slot, String commandId, Map<String,String> values, String serverScope, String dimension) {
        public Shortcut { values = Map.copyOf(values); }
    }
    private record Data(int version, Set<String> favorites, List<Preset> presets, List<String> recent, List<Shortcut> shortcuts) {}
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path file;
    private Data data = new Data(DATA_VERSION, Set.of(), List.of(), List.of(), List.of());
    private boolean readable = true;

    public LibraryStore(Path file) {
        this.file = file.toAbsolutePath().normalize();
        if (Files.notExists(file)) return;
        try {
            if (Files.size(file) > 1_048_576) throw new IOException("oversized");
            Data read = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Data.class);
            List<Shortcut> rawShortcuts = read == null || read.shortcuts == null ? List.of() : read.shortcuts;
            if (read == null || (read.version != 1 && read.version != DATA_VERSION) || read.favorites == null || read.presets == null || read.recent == null
                || read.favorites.size() > 128 || read.presets.size() > 64 || read.recent.size() > 12
                || rawShortcuts.size() > MAX_SHORTCUTS) {
                throw new IOException("invalid");
            }
            Set<String> favorites = new LinkedHashSet<>();
            for (String id : read.favorites) if (CommandCatalog.find(id) != null) favorites.add(id);
            List<Preset> presets = new ArrayList<>();
            for (Preset preset : read.presets) {
                CommandSpec spec = CommandCatalog.find(preset.commandId);
                if (spec == null) continue;
                checkName(preset.name);
                if (preset.id == null || preset.scope == null || preset.scope.length() > 1024) throw new IOException("invalid");
                spec.build(preset.values);
                presets.add(preset);
            }
            List<Shortcut> shortcuts = new ArrayList<>();
            Set<Integer> slots = new HashSet<>();
            for (Shortcut shortcut : rawShortcuts) {
                if (shortcut == null) throw new IOException("invalid");
                CommandSpec spec = CommandCatalog.find(shortcut.commandId());
                if (spec == null) continue;
                if (shortcut.slot() < 1 || shortcut.slot() > MAX_SHORTCUTS || !slots.add(shortcut.slot())
                    || shortcut.serverScope() == null || shortcut.serverScope().isBlank() || shortcut.serverScope().length() > 1024
                    || shortcut.dimension() == null || shortcut.dimension().length() > 256) {
                    throw new IOException("invalid");
                }
                spec.build(shortcut.values());
                shortcuts.add(shortcut);
            }
            shortcuts.sort(Comparator.comparingInt(Shortcut::slot));
            List<String> recent = read.recent.stream().filter(id -> CommandCatalog.find(id) != null).distinct().toList();
            data = new Data(DATA_VERSION, Set.copyOf(favorites), List.copyOf(presets), recent, List.copyOf(shortcuts));
        } catch (Exception failure) {
            readable = false;
        }
    }

    public boolean isFavorite(String id) { return data.favorites.contains(id); }
    public List<String> recent() { return data.recent; }
    public List<Preset> presets(String scope) { return data.presets.stream().filter(p -> p.scope.equals(scope)).toList(); }
    public List<Shortcut> shortcuts() { return data.shortcuts; }
    public Shortcut shortcut(int slot) { return data.shortcuts.stream().filter(shortcut -> shortcut.slot() == slot).findFirst().orElse(null); }
    public boolean readable() { return readable; }

    public void toggle(String id) throws IOException {
        if (CommandCatalog.find(id) == null) throw new IllegalArgumentException("未知功能");
        // Preserve the action the user clicked in this window, even if another window just saved.
        boolean desired = !data.favorites.contains(id);
        update(current -> {
            Set<String> favorites = new LinkedHashSet<>(current.favorites);
            if (desired) favorites.add(id); else favorites.remove(id);
            return new Data(DATA_VERSION, Set.copyOf(favorites), current.presets, current.recent, current.shortcuts);
        });
    }

    public void addPreset(String name, CommandSpec spec, Map<String,String> values, String scope) throws IOException {
        checkName(name);
        spec.build(values);
        Preset next = new Preset(UUID.randomUUID().toString(), name.strip(), spec.id(), values, scope);
        update(current -> {
            if (current.presets.size() >= 64) throw new IllegalArgumentException("设置收藏已满，请先删除一些不再使用的收藏");
            if (current.presets.stream().anyMatch(p -> p.scope.equals(scope) && p.name.equalsIgnoreCase(next.name))) {
                throw new IllegalArgumentException("这里已有同名收藏，请换个名字");
            }
            List<Preset> presets = new ArrayList<>(current.presets);
            presets.add(next);
            return new Data(DATA_VERSION, current.favorites, List.copyOf(presets), current.recent, current.shortcuts);
        });
    }

    public void removePreset(String id) throws IOException {
        update(current -> new Data(DATA_VERSION, current.favorites, current.presets.stream().filter(p -> !p.id.equals(id)).toList(), current.recent, current.shortcuts));
    }

    public void setShortcut(int slot, CommandSpec spec, Map<String,String> values, String serverScope, String dimension) throws IOException {
        if (slot < 1 || slot > MAX_SHORTCUTS) throw new IllegalArgumentException("快捷指令只有 1 到 " + MAX_SHORTCUTS + " 格");
        if (values == null) throw new IllegalArgumentException("参数还没有填写完整");
        spec.build(values);
        if (serverScope == null || serverScope.isBlank() || serverScope.length() > 1024 || dimension == null || dimension.length() > 256) {
            throw new IllegalArgumentException("快捷指令的存档范围无效，请回到游戏里重新设置");
        }
        Map<String,String> snapshot = new LinkedHashMap<>();
        for (FieldSpec field : spec.fields()) snapshot.put(field.key(), values.get(field.key()));
        Shortcut next = new Shortcut(slot, spec.id(), snapshot, serverScope, dimension);
        update(current -> {
            List<Shortcut> shortcuts = new ArrayList<>(current.shortcuts);
            shortcuts.removeIf(existing -> existing.slot() == slot);
            shortcuts.add(next);
            shortcuts.sort(Comparator.comparingInt(Shortcut::slot));
            return new Data(DATA_VERSION, current.favorites, current.presets, current.recent, List.copyOf(shortcuts));
        });
    }

    public void clearShortcut(int slot) throws IOException {
        update(current -> new Data(DATA_VERSION, current.favorites, current.presets, current.recent,
            current.shortcuts.stream().filter(existing -> existing.slot() != slot).toList()));
    }

    public void used(String id) throws IOException {
        if (CommandCatalog.find(id) == null) return;
        update(current -> {
            List<String> recent = new ArrayList<>();
            recent.add(id);
            current.recent.stream().filter(value -> !value.equals(id)).limit(11).forEach(recent::add);
            return new Data(DATA_VERSION, current.favorites, current.presets, List.copyOf(recent), current.shortcuts);
        });
    }

    private void update(UnaryOperator<Data> change) throws IOException {
        if (!readable) throw new IOException("收藏文件读不出来，已保留原文件，请先备份并检查配置");
        Files.createDirectories(file.getParent());
        Path lockPath = file.resolveSibling(file.getFileName() + ".lock");
        try (FileChannel channel = FileChannel.open(lockPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            FileLock acquired;
            try { acquired = channel.tryLock(); }
            catch (OverlappingFileLockException busy) { throw new IOException("另一个窗口正在保存，请稍后再试"); }
            if (acquired == null) throw new IOException("另一个窗口正在保存，请稍后再试");
            try (FileLock ignored = acquired) {
                LibraryStore latest = new LibraryStore(file);
                if (!latest.readable) throw new IOException("收藏文件已被修改且无法读取，已保留原文件");
                save(change.apply(latest.data));
            }
        }
    }

    private void save(Data next) throws IOException {
        if (!readable) throw new IOException("收藏文件读不出来，已保留原文件；请先备份 config/chinese-command-helper.json");
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "command-helper-", ".tmp");
        try {
            Files.writeString(temp, GSON.toJson(next), StandardCharsets.UTF_8);
            try { Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ignored) { Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING); }
            data = next;
        } finally { Files.deleteIfExists(temp); }
    }

    private static void checkName(String name) {
        if (name == null || name.isBlank() || name.length() > 24 || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("收藏名字请写 1 到 24 个字，不要换行");
        }
    }
}
