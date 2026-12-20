package cn.wangguan.commandhelper.ui;

import cn.wangguan.commandhelper.model.LibraryStore;

final class ConfirmDeletePresetScreen extends HelperScreen {
    private final BrowserScreen browser;
    private final LibraryStore.Preset preset;
    ConfirmDeletePresetScreen(BrowserScreen browser,LibraryStore.Preset preset){
        super("删除收藏的设置？",browser);this.browser=browser;this.preset=preset;
    }
    @Override protected void init(){
        super.init();
        paragraph("要删除“"+preset.name()+"”这组设置吗？删除后需要重新填写。",layout.x(),42,layout.width(),4,MUTED);
        int half=(layout.width()-6)/2;
        button("保留，返回",layout.x(),layout.footerY(),half,this::onClose);
        button("确认删除",layout.x()+half+6,layout.footerY(),half,()->browser.removePreset(preset));
    }
}
