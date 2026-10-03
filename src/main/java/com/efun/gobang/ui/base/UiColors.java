package com.efun.gobang.ui.base;

import java.awt.Color;

/**
 * 标题栏按钮和文字按钮共用的状态颜色。
 */
public class UiColors {

    /** 常态：图标与文字 */
    public static final Color NORMAL = new Color(0x4A, 0x4A, 0x4A);
    /** 悬停/选中：高亮蓝 */
    public static final Color HOVER = new Color(0x1E, 0x6F, 0xD9);
    /** 按下：深蓝 */
    public static final Color PRESSED = new Color(0x14, 0x4F, 0x9E);
    /** 悬停底色 */
    public static final Color BG_HOVER = new Color(0, 0, 0, 26);
    /** 按下底色 */
    public static final Color BG_PRESSED = new Color(0, 0, 0, 46);
    /** 弹窗展开时持续高亮底色 */
    public static final Color BG_ACTIVE = new Color(0x1E, 0x6F, 0xD9, 40);
    /** 弹窗展开且悬停 */
    public static final Color BG_ACTIVE_HOVER = new Color(0x1E, 0x6F, 0xD9, 58);
    /** 弹窗展开且按下 */
    public static final Color BG_ACTIVE_PRESSED = new Color(0x1E, 0x6F, 0xD9, 80);

    private UiColors() {
    }
}
