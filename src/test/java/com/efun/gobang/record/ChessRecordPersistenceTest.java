package com.efun.gobang.record;

import com.efun.gobang.constant.GameConst;
import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.HashMap;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class ChessRecordPersistenceTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();
    private final ChessRecordPersistence persistence = ChessRecordPersistence.getInstance();
    private ChessRecord original;

    @Before public void setup() {
        ChessRecord.getInstance().stopTimer();
        original = ChessRecord.getInstance().snapshotForSave();
        ChessRecord.getInstance().resetGame();
    }
    @After public void restore() {
        ChessRecord.getInstance().stopTimer();
        ChessRecord.setChessRecord(original);
    }
    private ChessRecord empty() throws Exception {
        Constructor<ChessRecord> constructor = ChessRecord.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }
    private Path write(Object value) throws Exception {
        Path path = temporary.newFile().toPath();
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(path))) {
            output.writeObject(value);
        }
        return path;
    }
    private void rejected(Object value) throws Exception {
        Path path = write(value);
        long revision = ChessRecord.getInstance().getRevision();
        assertFalse(persistence.load(path.toString()));
        assertEquals(revision, ChessRecord.getInstance().getRevision());
        assertEquals(GameConst.STATE_START, ChessRecord.getInstance().getStatus());
    }
    /** 样本由提交 e9aff50 中的类序列化，用于验证旧存档兼容性。 */
    @Test public void loadsPreRefactorSave() throws Exception {
        Path file = temporary.newFile().toPath();
        try (InputStream input = getClass().getResourceAsStream("legacy-e9aff50.save")) {
            assertNotNull(input);
            Files.copy(input, file, StandardCopyOption.REPLACE_EXISTING);
        }
        ChessRecord loaded = persistence.readValidated(file.toString());
        assertEquals(GameConst.STATE_PAUSE, loaded.getStatus());
        assertEquals(GameConst.CHESS_WHITE, loaded.getChessType());
        assertEquals(GameConst.CHESS_BLACK, loaded.getPlayerSide());
        assertEquals(2345, loaded.getBlackTime());
        assertEquals(1, loaded.getChessSum());
        assertEquals(GameConst.CHESS_BLACK, loaded.getChess(7, 7));
    }

    @Test public void validAndOldPlayerSideRoundTrip() throws Exception {
        ChessRecord record = empty();
        ChessProperties move = new ChessProperties();
        move.setX(4); move.setY(7); move.setType(GameConst.CHESS_BLACK);
        record.addChess(move); record.setChess(4, 7, GameConst.CHESS_BLACK);
        record.setStatus(GameConst.STATE_START); record.setChessType(GameConst.CHESS_WHITE);
        Field side = ChessRecord.class.getDeclaredField("playerSide"); side.setAccessible(true); side.setInt(record, 0);
        ChessRecord loaded = persistence.readValidated(write(record).toString());
        assertEquals(GameConst.CHESS_BLACK, loaded.getPlayerSide());
        assertEquals(1, loaded.getChessSum());
        assertEquals(GameConst.CHESS_BLACK, loaded.getChess(4, 7));
    }
    @Test public void fullBoardAndTerminalTurnRemainCompatible() throws Exception {
        ChessRecord record = empty();
        int type = GameConst.CHESS_BLACK;
        for (int x = 0; x < 15; x++) for (int y = 0; y < 15; y++) {
            ChessProperties move = new ChessProperties(); move.setX(x); move.setY(y); move.setType(type);
            record.addChess(move); record.setChess(x, y, type); type = type == 1 ? 2 : 1;
        }
        record.setChessType(GameConst.CHESS_BLACK); // 胜负落子之后未切换的终局行棋方。
        assertEquals(225, persistence.readValidated(write(record).toString()).getChessSum());
        record.setChessType(GameConst.CHESS_WHITE); // 认输或主动结束可保留下一行棋方。
        assertEquals(225, persistence.readValidated(write(record).toString()).getChessSum());
    }
    @Test public void rejectsUnknownTypesAndOversizedArrays() throws Exception {
        rejected(new HashMap<>());
        rejected(new int[226]);
        rejected("not a record");
    }
    @Test public void rejectsMalformedMovesAndBoardWithoutMutatingLiveGame() throws Exception {
        ChessRecord record = empty(); record.addChess(null); rejected(record);
        record = empty(); ChessProperties move = new ChessProperties(); move.setX(15); move.setType(1);
        record.addChess(move); rejected(record);
        record = empty(); record.setChess(0, 0, 1); rejected(record);
        record = empty(); record.getCHESS()[0] = new int[14]; rejected(record);
        record = empty(); record.setMode(99); rejected(record);
    }
    @Test public void rejectsDuplicateMovesWrongTurnAndWinnerInActiveGame() throws Exception {
        ChessRecord record = empty();
        for (int type : new int[]{1, 2}) {
            ChessProperties move = new ChessProperties(); move.setType(type); record.addChess(move);
        }
        rejected(record);
        record = empty(); record.setStatus(GameConst.STATE_START); record.setChessType(2); rejected(record);
        record = empty(); record.setStatus(GameConst.STATE_START); record.setWinner(1); rejected(record);
    }
    @Test public void rejectsOversizedFile() throws Exception {
        Path path = temporary.newFile().toPath();
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "rw")) { file.setLength(1024 * 1024 + 1); }
        assertFalse(persistence.load(path.toString()));
    }
    @Test public void failedWriteLeavesOldSaveAndCleansTemporaryFile() throws Exception {
        Path directory = temporary.newFolder().toPath(); Path path = directory.resolve("game.save");
        byte[] old = {7, 8, 9}; Files.write(path, old);
        Field list = ChessRecord.class.getDeclaredField("chessList"); list.setAccessible(true);
        Object moves = list.get(ChessRecord.getInstance());
        try {
            list.set(ChessRecord.getInstance(), null);
            assertFalse(persistence.save(path.toString()));
        } finally { list.set(ChessRecord.getInstance(), moves); }
        assertArrayEquals(old, Files.readAllBytes(path));
        try (var entries = Files.list(directory)) { assertEquals(1, entries.count()); }
    }
    @Test public void saveSnapshotsRunningTimerAndReadDoesNotCommit() throws Exception {
        ChessRecord live = ChessRecord.getInstance(); live.startTimer();
        live.setCurrentStartTime(System.currentTimeMillis() - 2000);
        Path path = temporary.newFile().toPath(); assertTrue(persistence.save(path.toString()));
        long revision = live.getRevision(); ChessRecord read = persistence.readValidated(path.toString());
        assertTrue(read.getBlackTime() >= 2000); assertFalse(read.isTimerRunning());
        assertEquals(revision, live.getRevision()); assertTrue(live.isTimerRunning());
    }
}
