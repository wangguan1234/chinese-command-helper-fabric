package cn.wangguan.commandhelper.ui;

import cn.wangguan.commandhelper.CommandHelperClient;
import net.minecraft.client.gui.screens.Screen;

public final class HelpScreen extends HelperScreen {
    public HelpScreen(Screen parent){super("使用教程 · 制作者 wangguan123",parent);}
    @Override protected void init(){
        super.init();
        paragraph("1. 搜你想做的事，例如“白天”“钻石”“传送”。\n2. 点一个功能，填选项；点“选择”能挑物品或玩家。\n3. 点“下一步”，看清指令和影响，再点“执行一次”。\n4. 点“收藏”保存功能；表单里也能保存填好的设置。\n5. 坐标不会填？点“现场取点”，走到位置，再按菜单快捷键确认。\n6. 表单里点“设为快捷指令”可放到 1～8 号快捷格；再到 选项→控制→按键绑定→中文指令助手 给“快捷指令 1～8”设键。安全指令按一下直接发送；带危险说明的指令只打开确认页。\n\n返回只退一层，填写内容会保留。\n没有权限时仍可看教程、复制指令。单人世界需要允许作弊；服务器权限需要服主授予。",layout.x(),40,layout.width(),Math.max(4,(height-80)/10),INK);
        button("明白了，返回",layout.x(),layout.footerY(),layout.width(),this::onClose);
    }
}
