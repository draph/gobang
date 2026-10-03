package com.efun.gobang.ui.constant;

import com.efun.gobang.app.AppInfo;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.Dimension;

/**
 * UI 层常量。包括窗口尺寸、字体、图片路径等与展示相关的配置。
 */
public final class ViewConst {

    private ViewConst() {}

    private static final Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
    public static final int WIDTH = screenSize.width;
    public static final int HEIGHT = screenSize.height;

    public static final int GOBANG_WIDTH = 800;
    public static final int GOBANG_HEIGHT = 600;

    /** 背景音乐目录 */
    public static final String MUSICPATH = "music/";
    /** 音效目录 */
    public static final String SOUNDPATH = "sound/";
    /** 落子音效文件 */
    public static final String SOUND_CHESS = SOUNDPATH + "chess.wav";
    /** 图片目录 */
    public static final String ICONSPATH = "image/";

    // --- 图片常量 ---
    public static final String IMG_LOADING = ICONSPATH + "loading.png";
    public static final String IMG_LOGO = ICONSPATH + "logo.png";
    /** 棋子贴图（4x 高清版，绘制时按设备像素比缩放，Retina 下保持清晰） */
    public static final String IMG_BLACK = ICONSPATH + "chessblack.png";
    public static final String IMG_WHITE = ICONSPATH + "chesswhite.png";
    public static final String IMG_USER_BLACK = ICONSPATH + "black.png";
    public static final String IMG_USER_WHITE = ICONSPATH + "white.png";
    // 样式图片
    public final static String IMG_BG1 = ICONSPATH + "bg/1.jpg";
    public final static String IMG_BG2 = ICONSPATH + "bg/2.jpg";
    public final static String IMG_BG3 = ICONSPATH + "bg/3.jpg";
    public static String[] IMGS_BG = new String[]{IMG_BG1,IMG_BG2,IMG_BG3};
    public static String[] IMGS_BG_TIP = new String[]{"蝶恋花","江南烟雨","粉面桃花"};

    // 标题栏图标由 ui.base.VectorIcon 绘制

    // --- 字体常量 ---
    public static final Font FONT_LOADING = new Font("华文行楷", Font.BOLD, 12);
    public final static Font FONT_MARK = new Font("Courier New", Font.BOLD, 13);


    // --- 文本常量 ---
    public static final String TEXT_TITLE = AppInfo.NAME;

    public static final String CONFIG_NAME = "application.properties";
}
