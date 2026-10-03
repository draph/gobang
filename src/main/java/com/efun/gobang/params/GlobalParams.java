package com.efun.gobang.params;

import com.efun.gobang.config.ChessConfig;

/**
 * 保存当前全局设置。
 * paramsMapping 从配置读取设置，syncToConfig 将设置写回内存中的配置对象。
 */
public class GlobalParams {
	public static boolean music = true;
	public static boolean sound = true;
	public static boolean numMark = true;
	public static boolean mark = true;
	public static boolean record = false;
	public static boolean ban = false;
	public static int bgId = 0;
	public static int cbId = 0;
	public static String[] musicList = {};
	public static int musicId = 0;
	public static int difficulty = 1;
	public static boolean startFinished = false;

	/**
	 * 从配置文件映射属性
	 */
	public static void paramsMapping(ChessConfig cc){
		String s = cc.read("music");
		if(s != null && s.trim().length()>0)
			music = !"0".equals(s);

		s = cc.read("sound");
		if(s != null&& s.trim().length()>0)
			sound = !"0".equals(s);

		s = cc.read("numMark");
		if(s != null && s.trim().length()>0)
			numMark = !"0".equals(s);

		s = cc.read("mark");
		if(s != null && s.trim().length()>0)
			mark = !"0".equals(s);

		s = cc.read("record");
		if(s != null && s.trim().length()>0)
			record = !"0".equals(s);

		s = cc.read("ban");
		if(s != null && s.trim().length()>0)
			ban = !"0".equals(s);

        bgId = boundedInt(cc.read("bgId"), 0, com.efun.gobang.ui.constant.ViewConst.IMGS_BG.length - 1, 0);
        cbId = boundedInt(cc.read("cbId"), 0, 0, 0); // 当前仅有一种棋盘样式。
        musicId = boundedInt(cc.read("musicId"), 0, musicList.length - 1, 0);
        difficulty = boundedInt(cc.read("difficulty"), 0, com.efun.gobang.ai.Difficulty.values().length - 1, 1);
	}

    private static int boundedInt(String value, int min, int max, int fallback) {
        try {
            int parsed = Integer.parseInt(value == null ? "" : value.trim());
            return parsed >= min && parsed <= max ? parsed : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

	/**
	 * 将当前设置写入内存中的配置对象；调用 saveConfig 后才保存到文件
	 */
	public static void syncToConfig(){
		ChessConfig config = ChessConfig.getInstance();
		config.write("music", music?"1":"0");
		config.write("sound", sound?"1":"0");
		config.write("numMark", numMark?"1":"0");
		config.write("mark", mark?"1":"0");
		config.write("record", record?"1":"0");
		config.write("ban", ban?"1":"0");
		config.write("bgId", String.valueOf(bgId));
		config.write("cbId", String.valueOf(cbId));
		config.write("musicId", String.valueOf(musicId));
		config.write("difficulty", String.valueOf(difficulty));
	}
}
