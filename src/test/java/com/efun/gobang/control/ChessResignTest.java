package com.efun.gobang.control;

import static org.junit.Assert.assertEquals;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.record.ChessProperties;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.ResultArt;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ChessResignTest {
    private final ChessRecord record = ChessRecord.getInstance();
    private final ChessCtrl ctrl = new ChessCtrl(record, null, null);
    private int originalStatus;
    private int originalMode;
    private int originalSide;
    private int originalTurn;
    private int originalWinner;
    private ArrayList<ChessProperties> originalMoves;

    @Before
    public void saveState() {
        originalStatus = record.getStatus();
        originalMode = record.getMode();
        originalSide = record.getPlayerSide();
        originalTurn = record.getChessType();
        originalWinner = record.getWinner();
        originalMoves = new ArrayList<>(record.getChessList());
        record.stopTimer();
        record.getChessList().clear();
        record.setWinner(GameConst.CHESS_NULL);
    }

    @After
    public void restoreState() {
        record.stopTimer();
        record.getChessList().clear();
        record.getChessList().addAll(originalMoves);
        record.setStatus(originalStatus);
        record.setMode(originalMode);
        record.setPlayerSide(originalSide);
        record.setChessType(originalTurn);
        record.setWinner(originalWinner);
    }

    @Test
    public void aiGameResignationUsesPlayerSideEvenDuringAiTurn() {
        record.setMode(GameConst.MODE_AI);
        record.setStatus(GameConst.STATE_START);
        record.setPlayerSide(GameConst.CHESS_BLACK);
        record.setChessType(GameConst.CHESS_WHITE);
        ctrl.resign();
        assertEquals(GameConst.STATE_END, record.getStatus());
        assertEquals(GameConst.CHESS_WHITE, record.getWinner());
        assertEquals("你输了", ResultArt.outcomeText());

        record.setStatus(GameConst.STATE_PAUSE);
        record.setWinner(GameConst.CHESS_NULL);
        record.setPlayerSide(GameConst.CHESS_WHITE);
        record.setChessType(GameConst.CHESS_BLACK);
        ctrl.resign();
        assertEquals(GameConst.STATE_END, record.getStatus());
        assertEquals(GameConst.CHESS_BLACK, record.getWinner());
        assertEquals("你输了", ResultArt.outcomeText());
        assertEquals(ResultArt.INK_BLUE, ResultArt.sealInk());
        assertEquals(0, record.getChessSum());
    }

    @Test
    public void localGameResignationUsesSideToMoveAndCannotRepeat() {
        record.setMode(GameConst.MODE_PERSONAL);
        record.setStatus(GameConst.STATE_START);
        record.setChessType(GameConst.CHESS_BLACK);
        ctrl.resign();
        assertEquals(GameConst.CHESS_WHITE, record.getWinner());
        assertEquals("白方胜", ResultArt.outcomeText());

        record.setChessType(GameConst.CHESS_WHITE);
        ctrl.resign();
        assertEquals(GameConst.CHESS_WHITE, record.getWinner());

        record.setStatus(GameConst.STATE_START);
        record.setWinner(GameConst.CHESS_NULL);
        ctrl.resign();
        assertEquals(GameConst.CHESS_BLACK, record.getWinner());
        assertEquals("黑方胜", ResultArt.outcomeText());
    }

    @Test
    public void oldSerializedRecordDefaultsToPlayerBlack() throws Exception {
        Field field = ChessRecord.class.getDeclaredField("playerSide");
        field.setAccessible(true);
        field.setInt(record, 0); // 旧版存档没有该字段，反序列化后为 0。
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(record);
        }
        ChessRecord loaded;
        try (ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            loaded = (ChessRecord) input.readObject();
        }
        assertEquals(GameConst.CHESS_BLACK, loaded.getPlayerSide());
        assertEquals(GameConst.CHESS_WHITE, loaded.getAiSide());
        ChessRecord.setChessRecord(loaded);
        assertEquals(GameConst.CHESS_BLACK, record.getPlayerSide());
    }
}
