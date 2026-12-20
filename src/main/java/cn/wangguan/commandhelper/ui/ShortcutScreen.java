package cn.wangguan.commandhelper.ui;

import cn.wangguan.commandhelper.CommandHelperClient;
import cn.wangguan.commandhelper.model.CommandCatalog;
import cn.wangguan.commandhelper.model.CommandSpec;
import cn.wangguan.commandhelper.model.LibraryStore;
import cn.wangguan.commandhelper.model.UiLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;

public final class ShortcutScreen extends HelperScreen {
    /** Non-null when choosing a slot for the settings of this form. */
    private final FormScreen assigning;
    private final List<AbstractWidget> results = new ArrayList<>();
    private int page, pages;

    public ShortcutScreen(Screen parent) {
        this(parent, null);
    }

    public ShortcutScreen(Screen parent, FormScreen assigning) {
        super(assigning == null ? "快捷指令" : "设为快捷指令", parent);
        this.assigning = assigning;
    }

    @Override protected void init() {
        super.init();
        results.clear();
        paragraph(assigning == null
                ? "在“选项 → 控制 → 按键绑定 → 中文指令助手”给“快捷指令 1～8”设键。\n安全指令按一下直接发送；危险指令只打开确认页。"
                : "选择放到哪一格快捷指令：\n按键仍到“选项 → 控制 → 按键绑定 → 中文指令助手”给“快捷指令 1～8”设键。",
            layout.x(), 36, layout.width(), 3, MUTED);
        int slots = LibraryStore.MAX_SHORTCUTS;
        pages = Math.max(1, (slots + layout.rows() - 1) / layout.rows());
        page = UiLayout.clampPage(page, slots, layout.rows());
        for (int i = 0; i < layout.rows(); i++) {
            int slot = page * layout.rows() + i + 1;
            if (slot > slots) break;
            int y = 92 + i * 32;
            LibraryStore.Shortcut bound = CommandHelperClient.library.shortcut(slot);
            CommandSpec spec = bound == null ? null : CommandCatalog.find(bound.commandId());
            if (assigning != null) {
                String caption = slot + " 格：" + (spec == null ? "空位" : "覆盖 " + spec.title());
                results.add(tip(button(font.plainSubstrByWidth(caption, layout.width() - 12), layout.x(), y, layout.width(), () -> assign(slot)),
                    spec == null ? "把当前设置放到快捷指令 " + slot : "覆盖快捷指令 " + slot + " 原有的“" + spec.title() + "”"));
            } else {
                String caption = spec == null ? slot + ". 空位" : slot + ". " + spec.title();
                var open = button(font.plainSubstrByWidth(caption, layout.width() - 70), layout.x(), y, layout.width() - 64, () -> {
                    if (spec != null && bound != null) minecraft.gui.setScreen(new FormScreen(this, spec, bound.values()));
                });
                open.active = spec != null && bound != null;
                results.add(tip(open, spec == null ? "还没有设置。到功能表单里点“设为快捷指令”放进来" : "修改参数：打开表单后重新点“设为快捷指令”保存"));
                var clear = button("清除", layout.x() + layout.width() - 60, y, 60, () -> clear(slot));
                clear.active = bound != null;
                results.add(tip(clear, spec == null ? "这一格还没有快捷指令" : "清除快捷指令 " + slot + "，不会改按键绑定"));
            }
        }
        results.add(button(assigning == null ? "关闭" : "返回", layout.x(), layout.footerY(), 90, this::onClose));
        var prev = button("上一页", layout.x() + layout.width() - 150, layout.footerY(), 70, () -> { page--; rebuildWidgets(); });
        prev.active = page > 0; results.add(prev);
        var next = button("下一页", layout.x() + layout.width() - 74, layout.footerY(), 74, () -> { page++; rebuildWidgets(); });
        next.active = page + 1 < pages; results.add(next);
    }

    private void assign(int slot) {
        try {
            CommandHelperClient.library.setShortcut(slot, assigning.spec, assigning.values, assigning.serverScope, assigning.dimension);
            assigning.status = "已设为快捷指令 " + slot + "。到“选项 → 控制 → 按键绑定 → 中文指令助手”给“快捷指令 " + slot + "”设置按键。";
            minecraft.gui.setScreen(assigning);
        } catch (IllegalArgumentException e) {
            status = e.getMessage();
        } catch (Exception e) {
            status = "快捷指令未保存，请检查本地配置文件";
        }
    }

    private void clear(int slot) {
        try {
            CommandHelperClient.library.clearShortcut(slot);
            status = "已清除快捷指令 " + slot + "。";
            minecraft.gui.setScreen(this);
        } catch (Exception e) {
            status = "清除失败，请检查本地配置文件";
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        for (int i = 0; i < layout.rows(); i++) {
            int slot = page * layout.rows() + i + 1;
            if (slot > LibraryStore.MAX_SHORTCUTS) break;
            LibraryStore.Shortcut bound = CommandHelperClient.library.shortcut(slot);
            String detail;
            if (bound == null) {
                detail = assigning == null ? "空位：到功能表单里点“设为快捷指令”即可添加" : "空位";
            } else {
                CommandSpec spec = CommandCatalog.find(bound.commandId());
                String command = "";
                if (spec != null) {
                    try { command = " · /" + spec.build(bound.values()); }
                    catch (IllegalArgumentException ignored) { }
                }
                var key = CommandHelperClient.shortcutKey(slot);
                detail = "按键：" + (key.isUnbound() ? "未绑定" : key.getTranslatedKeyMessage().getString()) + command;
            }
            g.text(font, font.plainSubstrByWidth(detail, layout.width()), layout.x(), 114 + i * 32, MUTED, false);
        }
        g.text(font, (page + 1) + " / " + pages + " 页", layout.x() + 96, layout.footerY() + 6, INK, false);
    }
}
