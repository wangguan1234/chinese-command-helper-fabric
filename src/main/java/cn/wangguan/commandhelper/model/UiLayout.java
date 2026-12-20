package cn.wangguan.commandhelper.model;

/** All dimensions are Minecraft GUI units, not physical display pixels. */
public record UiLayout(int x, int width, int rows, int formRows, int footerY) {
    public static UiLayout of(int width, int height) {
        int content = Math.max(140, Math.min(620, width - 20));
        return new UiLayout((width - content) / 2, content,
            Math.max(1, Math.min(8, (height - 132) / 32)),
            Math.max(1, Math.min(4, (height - 136) / 48)), height - 26);
    }
    public static int clampPage(int page, int count, int pageSize) {
        return Math.max(0, Math.min(page, Math.max(0, (count - 1) / pageSize)));
    }
}
