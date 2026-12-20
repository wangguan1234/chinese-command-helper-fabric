package cn.wangguan.commandhelper.ui;

import cn.wangguan.commandhelper.ClientActions;
import cn.wangguan.commandhelper.model.FieldSpec;
import cn.wangguan.commandhelper.model.UiLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PickerScreen extends HelperScreen {
    private final FormScreen form;
    private final FieldSpec field;
    private final List<ClientActions.Pick> all;
    private List<ClientActions.Pick> found=List.of();
    private final List<AbstractWidget> results=new ArrayList<>();
    private String query="";
    private int page,pages;
    public PickerScreen(FormScreen parent,FieldSpec field){
        super("选择："+field.label(),parent);this.form=parent;this.field=field;all=ClientActions.picks(minecraft,field.kind());
    }
    @Override protected void init(){
        super.init();results.clear();
        EditBox search=addRenderableWidget(new EditBox(font,layout.x(),42,layout.width(),20,Component.literal("搜索名称")));
        search.setMaxLength(60);search.setHint(Component.literal("搜索物品名、玩家名或英文 ID"));search.setValue(query);
        search.setSuggestion(query.isEmpty()?"搜索物品名、玩家名或英文 ID":null);
        search.setResponder(value->{query=value;search.setSuggestion(value.isEmpty()?"搜索物品名、玩家名或英文 ID":null);page=0;refresh();});refresh();setInitialFocus(search);
    }
    private void refresh(){
        for(var widget:results)removeWidget(widget);results.clear();
        String key=query.strip().toLowerCase(Locale.ROOT);
        found=all.stream().filter(option->(option.label()+" "+option.value()).toLowerCase(Locale.ROOT).contains(key)).toList();
        page=UiLayout.clampPage(page,found.size(),layout.rows());pages=Math.max(1,(found.size()+layout.rows()-1)/layout.rows());
        for(int i=0;i<layout.rows();i++){
            int index=page*layout.rows()+i;if(index>=found.size())break;
            var option=found.get(index);
            results.add(tip(button(font.plainSubstrByWidth(option.label(),layout.width()-12),layout.x(),79+i*32,layout.width(),()->{
                form.setValue(field.key(),option.value());minecraft.gui.setScreen(form);
            }),option.label()+"\n"+option.value()));
        }
        results.add(button("返回，不选择",layout.x(),layout.footerY(),90,this::onClose));
        var prev=button("上一页",layout.x()+layout.width()-150,layout.footerY(),70,()->{page--;refresh();});prev.active=page>0;results.add(prev);
        var next=button("下一页",layout.x()+layout.width()-74,layout.footerY(),74,()->{page++;refresh();});next.active=page+1<pages;results.add(next);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        super.extractRenderState(g,mx,my,delta);
        for(int i=0;i<layout.rows();i++){
            int index=page*layout.rows()+i;if(index>=found.size())break;
            g.text(font,font.plainSubstrByWidth(found.get(index).value(),layout.width()),layout.x(),101+i*32,MUTED,false);
        }
        if(found.isEmpty())g.text(font,"没找到，试试缩短搜索词。",layout.x(),86,MUTED,false);
        g.text(font,(page+1)+" / "+pages+" 页 · "+found.size()+" 项",layout.x(),layout.footerY()-13,INK,false);
    }
}
