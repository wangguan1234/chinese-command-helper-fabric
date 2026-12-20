package cn.wangguan.commandhelper.ui;

import cn.wangguan.commandhelper.ClientActions;
import cn.wangguan.commandhelper.CommandHelperClient;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;

public final class PreviewScreen extends HelperScreen {
    private final FormScreen form;
    private final String plainCommand;
    private String prepared;
    private boolean acknowledged,consumed;
    private Button execute;
    public PreviewScreen(FormScreen form,String command){super("确认："+form.spec.title(),form);this.form=form;plainCommand=command;}
    @Override protected int statusY(){return layout.footerY()-39;}
    @Override protected void init(){
        super.init();
        paragraph("先看下面的指令，确认后才会发送。",layout.x(),38,layout.width(),1,MUTED);
        prepared=ClientActions.prepare(minecraft,plainCommand);
        paragraph("/"+(prepared==null?plainCommand:prepared),layout.x(),60,layout.width(),6,INK);
        boolean dangerous=!form.spec.warning().isEmpty();
        if(dangerous){
            paragraph(form.spec.warning()+(unfixedAreaCoordinates()?"\n坐标含 ~ 或 ^；请返回用现场取点固定位置。":""),layout.x(),127,layout.width(),4,RED);
            addRenderableWidget(CycleButton.booleanBuilder(Component.literal("我已了解影响"),Component.literal("先读上面的影响说明"),acknowledged)
                .displayOnlyValue().create(layout.x(),layout.footerY()-24,layout.width(),20,Component.literal("确认影响"),(b,value)->{acknowledged=value;updateExecute();}));
        }else paragraph("只执行一次。服务器提示才是执行结果。",layout.x(),132,layout.width(),2,MUTED);
        button("返回修改",layout.x(),layout.footerY(),86,this::onClose);
        button("复制指令",layout.x()+90,layout.footerY(),86,()->{
            minecraft.keyboardHandler.setClipboard("/"+(prepared==null?plainCommand:prepared));status="已复制，可粘贴到聊天输入框";
        });
        execute=button("执行一次",layout.x()+180,layout.footerY(),layout.width()-180,this::send);
        updateExecute();
    }
    private boolean sameContext(){return ClientActions.sameContext(minecraft,form.connection,form.world,form.dimension);}
    private boolean unfixedAreaCoordinates(){
        if(!form.spec.id().equals("fill") && !form.spec.id().equals("setblock"))return false;
        int count=form.spec.id().equals("fill")?6:3;
        String[] parts=plainCommand.strip().split(" +");
        if(parts.length<=count)return true;
        for(int i=1;i<=count;i++)if(parts[i].startsWith("~") || parts[i].startsWith("^"))return true;
        return false;
    }
    private void updateExecute(){
        String error=!sameContext()?"世界或连接变了，请返回重新选择":prepared==null?"当前服务器未开放这条指令，可复制后向服主询问"
            :unfixedAreaCoordinates()?"请返回，用“现场取点”固定所有方块坐标"
            :!java.util.Objects.equals(prepared,ClientActions.prepare(minecraft,plainCommand))?"服务器指令列表变了，请返回重新预览":ClientActions.parserError(minecraft,prepared);
        if(!error.isEmpty())status=error;
        if(execute!=null)execute.active=!consumed&&error.isEmpty()&&(form.spec.warning().isEmpty()||acknowledged);
    }
    private void send(){
        if(consumed)return;
        // Send exactly what this screen displayed; never silently replace it at the final click.
        updateExecute();
        if(!execute.active)return;
        consumed=true;execute.active=false;
        try{
            minecraft.getConnection().sendCommand(prepared);
            minecraft.gui.setScreen(null);
            minecraft.player.sendSystemMessage(Component.literal("[中文指令助手] 已发送："+form.spec.title()+"。结果请看服务器提示。"));
            try{CommandHelperClient.library.used(form.spec.id());}catch(Exception ignored){
                minecraft.player.sendSystemMessage(Component.literal("[中文指令助手] 指令已发送，但最近使用记录未保存。"));
            }
        }catch(RuntimeException failure){status="发送未完成，请查看聊天栏。本页不会重复发送。";}
    }
}
