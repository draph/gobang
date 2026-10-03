package com.efun.gobang.ui;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.control.ReplayController;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.record.ChessRecordPersistence;
import java.lang.reflect.Constructor;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import javax.swing.SwingUtilities;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class LoadedRecordGuardTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();
    @Test public void enteringReplayWhileReadingRejectsLateImportWithoutChangingRecord() throws Exception {
        Constructor<ChessRecord> constructor = ChessRecord.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        ChessRecord current = constructor.newInstance();
        current.setStatus(GameConst.STATE_END);
        long revision = current.getRevision(); int status = current.getStatus();
        int mode = current.getMode(), side = current.getPlayerSide();
        class ReplayStub extends ReplayController {
            boolean active;
            ReplayStub() { super(current, null, null, null); }
            @Override public void enterReplay() { active = true; }
            @Override public boolean isActive() { return active; }
        }
        ReplayStub replay = new ReplayStub();
        assertTrue(ControlPanel.canApplyLoadedRecord(current, revision, status, mode, side, replay));
        var file = temporary.newFile().toPath();
        try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(file))) {
            output.writeObject(current);
        }
        ChessRecord loaded = ChessRecordPersistence.getInstance().readValidated(file.toString());
        assertNotSame(current, loaded);
        SwingUtilities.invokeAndWait(() -> {
            replay.enterReplay();
            // 进入复盘没有改变之前用于保护读档的四项条件。
            assertEquals(revision, current.getRevision()); assertEquals(status, current.getStatus());
            assertEquals(mode, current.getMode()); assertEquals(side, current.getPlayerSide());
            assertFalse(ControlPanel.canApplyLoadedRecord(current, revision, status, mode, side, replay));
            assertTrue(replay.isActive());
        });
    }
}
