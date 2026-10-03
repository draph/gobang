package com.efun.gobang.params;

import com.efun.gobang.config.ChessConfig;
import org.junit.Test;
import static org.junit.Assert.*;

public class GlobalParamsTest {
    @Test public void malformedAndOutOfRangeIntegersFallBack() {
        ChessConfig config = ChessConfig.getInstance();
        String[] keys = {"bgId", "cbId", "musicId", "difficulty"};
        String[] old = new String[keys.length];
        int bg = GlobalParams.bgId, cb = GlobalParams.cbId, music = GlobalParams.musicId, diff = GlobalParams.difficulty;
        String[] playlist = GlobalParams.musicList;
        try {
            for (int i = 0; i < keys.length; i++) { old[i] = config.read(keys[i]); config.write(keys[i], "broken"); }
            GlobalParams.paramsMapping(config);
            assertEquals(0, GlobalParams.bgId); assertEquals(0, GlobalParams.cbId);
            assertEquals(0, GlobalParams.musicId); assertEquals(1, GlobalParams.difficulty);
            GlobalParams.musicList = new String[]{"a.mp3"};
            for (String key : keys) config.write(key, "999");
            GlobalParams.paramsMapping(config);
            assertEquals(0, GlobalParams.bgId); assertEquals(0, GlobalParams.musicId); assertEquals(1, GlobalParams.difficulty);
            config.write("bgId", " 2 "); config.write("difficulty", "3");
            GlobalParams.paramsMapping(config);
            assertEquals(2, GlobalParams.bgId); assertEquals(3, GlobalParams.difficulty);
        } finally {
            for (int i = 0; i < keys.length; i++) config.write(keys[i], old[i] == null ? "" : old[i]);
            GlobalParams.bgId = bg; GlobalParams.cbId = cb; GlobalParams.musicId = music; GlobalParams.difficulty = diff;
            GlobalParams.musicList = playlist;
        }
    }
}
