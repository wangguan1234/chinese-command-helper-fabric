package cn.wangguan.commandhelper.ui;

import cn.wangguan.commandhelper.ClientActions;
import cn.wangguan.commandhelper.CommandHelperClient;
import cn.wangguan.commandhelper.model.CommandCatalog;
import cn.wangguan.commandhelper.model.CommandSpec;
import cn.wangguan.commandhelper.model.LibraryStore;
import cn.wangguan.commandhelper.model.UiLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BrowserScreen extends HelperScreen {
    private record Row(String label, CommandSpec spec, LibraryStore.Preset preset) {}
    private String query = "", category = "全部", mode = "我的收藏";
    private int page;
    private final List<AbstractWidget> results = new ArrayList<>();
    private List<Row> rows = List.of();
    private int pages;

    public BrowserScreen(Screen parent) { super("中文指令助手", parent); }
    @Override protected void init() {
        super.init();
        results.clear();
        EditBox search = addRenderableWidget(new EditBox(font, layout.x(), 39, layout.width(), 20, Component.literal("搜索想做的事")));
        search.setMaxLength(50); search.setHint(Component.literal("搜中文，例如：白天、钻石、传送、夜视")); search.setValue(query);
        search.setSuggestion(query.isEmpty()?"搜索：白天 / 钻石 / 传送":null);
        search.setResponder(value -> { query=value; search.setSuggestion(value.isEmpty()?"搜索：白天 / 钻石 / 传送":null); page=0; refresh(); });
        int third=(layout.width()-12)/4;
        addRenderableWidget(CycleButton.<String>builder(Component::literal, category).withValues(CommandCatalog.categories())
            .create(layout.x(),63,third,20,Component.literal("分类"),(b,value)->{category=value;page=0;refresh();}));
        addRenderableWidget(CycleButton.<String>builder(Component::literal, mode).withValues("我的收藏","全部功能","最近使用").displayOnlyValue()
            .create(layout.x()+third+4,63,third,20,Component.literal("查看"),(b,value)->{mode=value;page=0;refresh();}));
        icon(button("教程",layout.x()+2*(third+4),63,third,()->minecraft.gui.setScreen(new HelpScreen(this))),Items.BOOK);
        icon(button("快捷",layout.x()+3*(third+4),63,third,()->minecraft.gui.setScreen(new ShortcutScreen(this))),Items.CLOCK);
        if (!CommandHelperClient.library.readable()) status="收藏文件无法读取，原文件已保留";
        refresh();
        setInitialFocus(search);
    }
    private void refresh() {
        for(AbstractWidget widget:results) removeWidget(widget);
        results.clear();
        var store=CommandHelperClient.library;
        List<Row> found=new ArrayList<>();
        if(mode.equals("我的收藏")) {
            for(var preset:store.presets(ClientActions.scope(minecraft))) {
                CommandSpec spec=CommandCatalog.find(preset.commandId());
                if(spec!=null && categoryMatches(spec) && (spec.matches(query) || preset.name().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))) found.add(new Row("设置："+preset.name(),spec,preset));
            }
        }
        List<CommandSpec> candidates=mode.equals("最近使用") ? store.recent().stream().map(CommandCatalog::find).filter(java.util.Objects::nonNull).toList() : CommandCatalog.ALL;
        for(CommandSpec spec:candidates) {
            if(categoryMatches(spec) && spec.matches(query) && (!mode.equals("我的收藏") || store.isFavorite(spec.id()))) found.add(new Row(spec.title(),spec,null));
        }
        rows=List.copyOf(found);
        page=UiLayout.clampPage(page,rows.size(),layout.rows());
        pages=Math.max(1,(rows.size()+layout.rows()-1)/layout.rows());
        for(int i=0;i<layout.rows();i++) {
            int index=page*layout.rows()+i;
            if(index>=rows.size())break;
            Row row=rows.get(index); int y=92+i*32;
            String caption=font.plainSubstrByWidth(row.label,layout.width()-62);
            results.add(tip(button(caption,layout.x(),y,layout.width()-42,()->minecraft.gui.setScreen(new FormScreen(this,row.spec,row.preset==null?null:row.preset.values()))),row.spec.description()));
            boolean saved=row.preset!=null || store.isFavorite(row.spec.id());
            results.add(tip(button(row.preset!=null?"删":saved?"已藏":"收藏",layout.x()+layout.width()-38,y,38,()->{
                if(row.preset!=null) {minecraft.gui.setScreen(new ConfirmDeletePresetScreen(this,row.preset));return;}
                try {
                    store.toggle(row.spec.id());
                    status="";refresh();
                } catch(Exception e) {status="收藏未保存，请检查本地配置文件";}
            }),row.preset!=null?"删除这组已收藏的设置":saved?"取消收藏这个功能":"收藏功能，以后从“我的收藏”快速找到"));
        }
        if(rows.isEmpty() && mode.equals("我的收藏")) {
            results.add(button(query.isEmpty()?"浏览全部功能":"在全部功能里搜索",layout.x(),130,Math.min(180,layout.width()),()->{
                mode="全部功能";page=0;rebuildWidgets();
            }));
        }
        results.add(button("关闭",layout.x(),layout.footerY(),54,this::onClose));
        var prev=button("上一页",layout.x()+layout.width()-150,layout.footerY(),70,()->{page--;refresh();});prev.active=page>0;results.add(prev);
        var next=button("下一页",layout.x()+layout.width()-74,layout.footerY(),74,()->{page++;refresh();});next.active=page+1<pages;results.add(next);
    }
    void removePreset(LibraryStore.Preset preset) {
        try {CommandHelperClient.library.removePreset(preset.id());status="已删除这组设置。";minecraft.gui.setScreen(this);}
        catch(Exception e) {status="删除失败，请检查本地收藏文件。";minecraft.gui.setScreen(this);}
    }
    private boolean categoryMatches(CommandSpec spec){return category.equals("全部")||category.equals(spec.category());}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        super.extractRenderState(g,mx,my,delta);
        String credit="制作者：wangguan123";
        g.text(font,credit,layout.x()+layout.width()-font.width(credit),10,MUTED,false);
        for(int i=0;i<layout.rows();i++) {
            int index=page*layout.rows()+i;if(index>=rows.size())break;
            Row row=rows.get(index);
            String available=ClientActions.available(minecraft,row.spec.root())?"可尝试执行":"可查看教程，执行需服务器权限";
            g.text(font,font.plainSubstrByWidth(available+" · "+row.spec.description(),layout.width()),layout.x(),114+i*32,MUTED,false);
        }
        if(rows.isEmpty()) {
            if(mode.equals("我的收藏") && query.isEmpty() && category.equals("全部")) {
                g.text(font,"还没有收藏。",layout.x(),100,MUTED,false);
                g.text(font,font.plainSubstrByWidth("点击下方按钮，选择喜欢的功能并收藏。",layout.width()),layout.x(),114,MUTED,false);
            } else if(mode.equals("我的收藏")) {
                g.text(font,"收藏里没有找到。",layout.x(),100,MUTED,false);
                g.text(font,font.plainSubstrByWidth("可以到全部功能中继续搜索。",layout.width()),layout.x(),114,MUTED,false);
            } else g.text(font,"没有找到内容，请换个关键词或分类。",layout.x(),103,MUTED,false);
        }
        g.text(font,(page+1)+" / "+pages+" 页 · "+rows.size()+" 项",layout.x()+60,layout.footerY()+6,INK,false);
    }
}
