package com.efun.gobang.animation;

import com.efun.gobang.ui.chessboard.ChessLabel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** 最后一手棋的闪烁特效，显示状态始终由 EDT 维护。 */
public final class ChessEffect {
    private static final int[] DELAYS = {500, 200, 500, 200, 500, 200, 1000};
    private final ChessLabel label;
    private final Timer timer;
    private int frame;
    private boolean closed;

    public ChessEffect(ChessLabel label) {
        this.label = label;
        timer = new Timer(DELAYS[0], e -> advance());
        timer.setRepeats(false);
    }

    public void start() {
        requireEdt();
        if (closed || timer.isRunning()) return;
        frame = 0;
        showFrame();
    }

    private void advance() {
        if (closed) return;
        frame = (frame + 1) % DELAYS.length;
        showFrame();
    }

    private void showFrame() {
        label.setImage4Effect(frame % 2 == 0);
        label.repaint();
        timer.setInitialDelay(DELAYS[frame]);
        timer.restart();
    }

    public boolean isRunning() { return timer.isRunning(); }

    public void close() {
        requireEdt();
        closed = true;
        timer.stop();
        label.setImage4Effect(true);
        label.repaint();
    }

    private static void requireEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("棋子特效必须在 EDT 上操作");
        }
    }
}
