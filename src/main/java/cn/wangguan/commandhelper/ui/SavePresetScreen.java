package cn.wangguan.commandhelper.ui;

import cn.wangguan.commandhelper.CommandHelperClient;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public final class SavePresetScreen extends HelperScreen {
    private final FormScreen form;
    private String name;
    public SavePresetScreen(FormScreen form){super("给收藏起个中文名字",form);this.form=form;name=form.spec.title();}
    @Override protected void init(){
        super.init();
        paragraph("例如：回我的仓库。相对坐标会随以后所在位置变化。收藏按账号、服务器地址和维度显示；代理内不同服务器可能共用。",layout.x(),40,layout.width(),4,MUTED);
        EditBox input=addRenderableWidget(new EditBox(font,layout.x(),96,layout.width(),20,Component.literal("收藏名字")));
        input.setMaxLength(24);input.setValue(name);input.setResponder(value->name=value);setInitialFocus(input);
        button("返回修改",layout.x(),layout.footerY(),90,this::onClose);
        button("保存收藏",layout.x()+96,layout.footerY(),layout.width()-96,()->{
            try{
                CommandHelperClient.library.addPreset(name,form.spec,form.values,form.scope);
                form.status="设置已收藏，在首页切到“我的收藏”查看";minecraft.gui.setScreen(form);
            }catch(IllegalArgumentException e){status=e.getMessage();}
            catch(Exception e){status="保存失败：请检查本地收藏文件";}
        });
    }
}
