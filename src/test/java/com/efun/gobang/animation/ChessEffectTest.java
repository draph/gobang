package com.efun.gobang.animation;

import com.efun.gobang.ui.chessboard.ChessBoard;
import com.efun.gobang.ui.chessboard.ChessLabel;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static org.junit.Assert.*;

public class ChessEffectTest {
    @Test public void framesRunOnEdtAndStopWithoutLateChanges() throws Exception {
        List<Boolean> frames = new ArrayList<>();
        CountDownLatch hidden = new CountDownLatch(1);
        ChessEffect[] effect = new ChessEffect[1];
        SwingUtilities.invokeAndWait(() -> {
            ChessLabel label = new ChessLabel(0, 0, new ChessBoard(null)) {
                @Override public void setImage4Effect(boolean visible) {
                    assertTrue(SwingUtilities.isEventDispatchThread());
                    frames.add(visible);
                    if (!visible) hidden.countDown();
                }
            };
            effect[0] = new ChessEffect(label);
            effect[0].start();
            assertEquals(Boolean.TRUE, frames.getFirst());
        });
        assertTrue(hidden.await(3, TimeUnit.SECONDS));
        int[] stoppedCount = new int[1];
        SwingUtilities.invokeAndWait(() -> {
            effect[0].close();
            effect[0].close();
            assertFalse(effect[0].isRunning());
            assertEquals(Boolean.TRUE, frames.getLast());
            stoppedCount[0] = frames.size();
            effect[0].start();
            assertFalse(effect[0].isRunning());
        });
        Thread.sleep(800);
        SwingUtilities.invokeAndWait(() -> assertEquals(stoppedCount[0], frames.size()));
    }

    @Test public void closeBeforeStartIsSafe() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ChessEffect effect = new ChessEffect(new ChessLabel(0, 0, new ChessBoard(null)));
            effect.close();
            effect.start();
            assertFalse(effect.isRunning());
        });
    }

    @Test public void rejectsOffEdtUpdates() {
        ChessEffect effect = new ChessEffect(new ChessLabel(0, 0, new ChessBoard(null)));
        assertThrows(IllegalStateException.class, effect::start);
        assertThrows(IllegalStateException.class, effect::close);
    }
}
