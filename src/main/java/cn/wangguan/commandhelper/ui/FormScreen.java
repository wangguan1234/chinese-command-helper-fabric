package cn.wangguan.commandhelper.ui;

import cn.wangguan.commandhelper.ClientActions;
import cn.wangguan.commandhelper.CommandHelperClient;
import cn.wangguan.commandhelper.model.CommandSpec;
import cn.wangguan.commandhelper.model.FieldSpec;
import cn.wangguan.commandhelper.model.UiLayout;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.Map;

public final class FormScreen extends HelperScreen {
    final CommandSpec spec;
    final Map<String,String> values;
    final Object connection;
    final Object world;
    final String dimension;
    final String scope;
    final String serverScope;
    private int page;

    public FormScreen(Screen parent,CommandSpec spec,Map<String,String> preset) {
        super(spec.title(),parent); this.spec=spec; values=new LinkedHashMap<>(spec.defaults());
        if(preset!=null) for(var field:spec.fields()) if(preset.containsKey(field.key())) values.put(field.key(),preset.get(field.key()));
        connection=ClientActions.connection(minecraft); world=minecraft.level; dimension=ClientActions.dimension(minecraft);
        scope=ClientActions.scope(minecraft); serverScope=ClientActions.serverScope(minecraft);
    }
    public void setValue(String key,String value){values.put(key,value);}
    @Override protected int statusY(){return layout.footerY()-36;}
    @Override protected void init(){
        super.init();
        paragraph(spec.description(),layout.x(),37,layout.width(),2,MUTED);
        page=UiLayout.clampPage(page,spec.fields().size(),layout.formRows());
        for(int i=0;i<layout.formRows();i++){
            int index=page*layout.formRows()+i; if(index>=spec.fields().size())break;
            FieldSpec field=spec.fields().get(index);int y=69+i*48;
            paragraph(field.label(),layout.x(),y,layout.width(),1,INK);
            boolean coordinates=field.kind()==FieldSpec.Kind.POSITION||field.kind()==FieldSpec.Kind.BLOCK_POSITION;
            int actionWidth=field.hasPicker()?58:coordinates?70:0;
            int inputWidth=layout.width()-(actionWidth==0?0:actionWidth+5);
            if(field.kind()==FieldSpec.Kind.CHOICE){
                var initial=field.options().stream().filter(option->option.value().equals(values.get(field.key()))).findFirst().orElseThrow();
                addRenderableWidget(CycleButton.<FieldSpec.Option>builder(option->Component.literal(option.label()),initial).withValues(field.options()).displayOnlyValue()
                    .create(layout.x(),y+12,inputWidth,20,Component.literal(field.label()),(b,option)->values.put(field.key(),option.value())));
            }else{
                EditBox input=addRenderableWidget(new EditBox(font,layout.x(),y+12,inputWidth,20,Component.literal(field.label())));
                input.setMaxLength(160);input.setValue(values.getOrDefault(field.key(),""));input.setHint(Component.literal(field.hint()));
                input.setResponder(value->values.put(field.key(),value));
            }
            if(field.hasPicker())button("选择",layout.x()+inputWidth+5,y+12,actionWidth,
                ()->minecraft.gui.setScreen(new PickerScreen(this,field)));
            else if(coordinates)tip(button("现场取点",layout.x()+inputWidth+5,y+12,actionWidth,
                ()->CommandHelperClient.pickInWorld(this,field.key())),"暂时回到游戏，走到目标位置后按菜单快捷键确认并返回");
            paragraph(coordinates?"现场取点：走到目标位置，再按菜单快捷键确认。":field.hint(),layout.x(),y+35,layout.width(),1,MUTED);
        }
        if(spec.fields().isEmpty())paragraph("这个功能不用填参数。点右下角“下一步”查看指令，尚未执行。",layout.x(),77,layout.width(),3,INK);
        int pages=Math.max(1,(spec.fields().size()+layout.formRows()-1)/layout.formRows());
        if(pages>1){
            var prev=button("上一组",layout.x(),layout.footerY()-24,44,()->{page--;rebuildWidgets();});prev.active=page>0;
            var next=button("下一组",layout.x()+48,layout.footerY()-24,44,()->{page++;rebuildWidgets();});next.active=page+1<pages;
            tip(next,"第 "+(page+1)+" / "+pages+" 组参数，已填内容会保留");
        }
        tip(button("设为快捷指令",layout.x()+layout.width()-200,layout.footerY()-24,88,()->{
            try{spec.build(values);status="";minecraft.gui.setScreen(new ShortcutScreen(this,this));}
            catch(IllegalArgumentException e){status=e.getMessage();}
        }),"把这组填好的设置放进 1～8 号快捷指令");
        button("收藏这组设置",layout.x()+layout.width()-108,layout.footerY()-24,108,()->{
            try{spec.build(values);status="";minecraft.gui.setScreen(new SavePresetScreen(this));}
            catch(IllegalArgumentException e){status=e.getMessage();}
        });
        button("返回上一页",layout.x(),layout.footerY(),90,this::onClose);
        button("下一步：预览指令",layout.x()+96,layout.footerY(),layout.width()-96,()->{
            try{String command=spec.build(values);status="";minecraft.gui.setScreen(new PreviewScreen(this,command));}
            catch(IllegalArgumentException e){status=e.getMessage();}
        });
    }
}
