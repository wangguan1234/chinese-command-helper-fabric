package cn.wangguan.commandhelper;

import cn.wangguan.commandhelper.model.CommandCatalog;
import cn.wangguan.commandhelper.model.CommandSpec;
import cn.wangguan.commandhelper.model.LibraryStore;
import cn.wangguan.commandhelper.model.ShortcutRules;
import cn.wangguan.commandhelper.ui.BrowserScreen;
import cn.wangguan.commandhelper.ui.FormScreen;
import cn.wangguan.commandhelper.ui.PreviewScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class CommandHelperClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath("chinese_command_helper", "tools"));
    public static final KeyMapping OPEN = new KeyMapping("key.chinese_command_helper.open", GLFW.GLFW_KEY_K,
        CATEGORY);
    public static final KeyMapping[] SHORTCUTS = createShortcuts();
    public static LibraryStore library;
    private static Object greetedConnection;
    private record WorldPick(FormScreen form, String field, Object connection, Object world, String dimension) {}
    private static WorldPick pending;

    private static KeyMapping[] createShortcuts() {
        KeyMapping[] keys = new KeyMapping[LibraryStore.MAX_SHORTCUTS];
        for (int index = 0; index < keys.length; index++) {
            keys[index] = new KeyMapping("key.chinese_command_helper.shortcut." + (index + 1), GLFW.GLFW_KEY_UNKNOWN, CATEGORY);
        }
        return keys;
    }

    public static KeyMapping shortcutKey(int slot) {
        if (slot < 1 || slot > SHORTCUTS.length) throw new IllegalArgumentException("快捷指令编号无效");
        return SHORTCUTS[slot - 1];
    }

    @Override
    public void onInitializeClient() {
        library = new LibraryStore(FabricLoader.getInstance().getConfigDir().resolve("chinese-command-helper.json"));
    }

    public static void tick(Minecraft client) {
        if (client.player != null && client.level != null && client.getConnection() != null) {
            Object connection = client.getConnection().getConnection();
            if (connection != greetedConnection) {
                greetedConnection = connection;
                client.player.sendSystemMessage(Component.literal("[中文指令助手] 按 ")
                    .append(OPEN.getTranslatedKeyMessage()).append(" 打开指令菜单。"));
            }
        }
        while (OPEN.consumeClick()) {
            if (client.player != null && client.level != null && client.gui.screen() == null && library != null) {
                if (pending != null) {
                    WorldPick pick=pending; pending=null;
                    if (ClientActions.sameContext(client,pick.connection,pick.world,pick.dimension)) {
                        pick.form.setValue(pick.field,ClientActions.position(client));
                        client.gui.setScreen(pick.form);
                        continue;
                    }
                    client.player.sendSystemMessage(Component.literal("[中文指令助手] 世界或连接变了，旧选点已取消。"));
                }
                client.gui.setScreen(new BrowserScreen(null));
            }
        }
        for (int index = 0; index < SHORTCUTS.length; index++) {
            boolean pressed = false;
            // Several queued taps in one tick still send only once, so lag cannot duplicate a command.
            while (SHORTCUTS[index].consumeClick()) pressed = true;
            if (pressed) runShortcut(client, index + 1);
        }
    }

    static void runShortcut(Minecraft client, int slot) {
        if (client.player == null || client.level == null || client.getConnection() == null || client.gui.screen() != null || library == null) return;
        if (pending != null) {
            client.player.sendSystemMessage(Component.literal("[中文指令助手] 正在现场取点，快捷指令 " + slot + " 未执行。"));
            return;
        }
        LibraryStore.Shortcut shortcut = library.shortcut(slot);
        if (shortcut == null) {
            client.player.sendSystemMessage(Component.literal("[中文指令助手] 快捷指令 " + slot + " 还没有设置指令，按 K 后点“快捷”查看。"));
            return;
        }
        CommandSpec spec = CommandCatalog.find(shortcut.commandId());
        if (spec == null) {
            client.player.sendSystemMessage(Component.literal("[中文指令助手] 快捷指令 " + slot + " 对应的功能已不存在，未执行。"));
            return;
        }
        if (!ShortcutRules.matchesScope(spec, shortcut, ClientActions.serverScope(client), ClientActions.dimension(client))) {
            String where = ShortcutRules.positionScoped(spec) ? "只在保存时的服务器和维度生效" : "只在保存时的服务器或存档生效";
            client.player.sendSystemMessage(Component.literal("[中文指令助手] 快捷指令 " + slot + "「" + spec.title() + "」" + where + "，这里没有执行。"));
            return;
        }
        String command;
        try {
            command = spec.build(shortcut.values());
        } catch (IllegalArgumentException invalid) {
            client.player.sendSystemMessage(Component.literal("[中文指令助手] 快捷指令 " + slot + " 参数无效，未执行：" + invalid.getMessage()));
            return;
        }
        if (ShortcutRules.requiresConfirmation(spec)) {
            // Destructive commands never send straight from a hotkey; they still need the explicit preview confirmation.
            FormScreen form = new FormScreen(null, spec, shortcut.values());
            client.gui.setScreen(new PreviewScreen(form, command));
            return;
        }
        String prepared = ClientActions.prepare(client, command);
        if (prepared == null) {
            client.player.sendSystemMessage(Component.literal("[中文指令助手] 当前服务器没有开放 /" + spec.root() + "，快捷指令未执行。"));
            return;
        }
        String problem = ClientActions.parserError(client, prepared);
        if (!problem.isEmpty()) {
            client.player.sendSystemMessage(Component.literal("[中文指令助手] 快捷指令 " + slot + " 未执行：" + problem));
            return;
        }
        try {
            client.getConnection().sendCommand(prepared);
        } catch (RuntimeException failure) {
            client.player.sendSystemMessage(Component.literal("[中文指令助手] 快捷指令发送未完成，请查看聊天栏。"));
            return;
        }
        client.player.sendSystemMessage(Component.literal("[中文指令助手] 快捷指令 " + slot + " 已发送：" + spec.title() + "。结果请看服务器提示。"));
        try {
            library.used(spec.id());
        } catch (Exception ignored) {
            client.player.sendSystemMessage(Component.literal("[中文指令助手] 指令已发送，但最近使用记录未保存。"));
        }
    }

    public static void pickInWorld(FormScreen form,String field) {
        Minecraft client=Minecraft.getInstance();
        pending=new WorldPick(form,field,ClientActions.connection(client),client.level,ClientActions.dimension(client));
        client.gui.setScreen(null);
        client.player.sendSystemMessage(Component.literal("[中文指令助手] 走到目标位置，再按 ")
            .append(OPEN.getTranslatedKeyMessage()).append(" 确认坐标并返回。"));
    }
}
