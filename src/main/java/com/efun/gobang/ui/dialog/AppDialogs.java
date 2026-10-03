package com.efun.gobang.ui.dialog;

import com.efun.gobang.ui.base.VectorIcon;
import java.awt.*;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import javax.swing.*;

/** 游戏统一模态提示；确认只在显式点击主要操作时返回 true。 */
public final class AppDialogs {
    public enum Kind { INFO, WARNING, ERROR }
    /** 确认操作显式决定图标和危险强调，不依赖标题或按钮文案。 */
    public enum Action {
        EXIT(VectorIcon.Glyph.EXIT, true), RESTART(VectorIcon.Glyph.RESTART, false),
        END(VectorIcon.Glyph.STOP, true), RESIGN(VectorIcon.Glyph.FLAG, true),
        IMPORT(VectorIcon.Glyph.FOLDER, false), SWITCH_MODE(VectorIcon.Glyph.SWITCH, false),
        EXIT_REPLAY(VectorIcon.Glyph.REPLAY, false), OVERWRITE(VectorIcon.Glyph.SAVE, true);

        final VectorIcon.Glyph glyph;
        final boolean danger;
        Action(VectorIcon.Glyph glyph, boolean danger) { this.glyph = glyph; this.danger = danger; }
    }
    private AppDialogs() { }

    public static boolean confirm(Component parent, String title, String message, Action action,
                                  String confirmText, String cancelText) {
        return onEdt(() -> show(parent, title, message, Kind.WARNING, java.util.Objects.requireNonNull(action), confirmText, cancelText, null));
    }

    public static void message(Component parent, String title, String message, Kind kind) {
        message(parent, title, message, kind, null);
    }

    public static void message(Component parent, String title, String message, Kind kind, JComponent extra) {
        onEdt(() -> show(parent, title, message, kind, null, "知道了", null, extra));
    }

    static <T> T onEdt(Callable<T> action) {
        if (SwingUtilities.isEventDispatchThread()) {
            try { return action.call(); }
            catch (RuntimeException e) { throw e; }
            catch (Exception e) { throw new IllegalStateException(e); }
        }
        FutureTask<T> task = new FutureTask<>(action);
        try {
            SwingUtilities.invokeAndWait(task);
            return task.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("等待弹窗被中断", e);
        } catch (InvocationTargetException | java.util.concurrent.ExecutionException e) {
            if (e.getCause() instanceof RuntimeException cause) throw cause;
            throw new IllegalStateException(e.getCause());
        }
    }

    private static boolean show(Component parent, String title, String message, Kind kind, Action action,
                                String acceptText, String cancelText, JComponent extra) {
        DialogWindow dialog = new DialogWindow(parent, title);
        boolean[] accepted = {false};
        Runnable cancel = dialog::dispose;
        DialogContent content = new DialogContent(title, message, kind, action, acceptText, cancelText, extra,
                () -> { accepted[0] = true; dialog.dispose(); }, cancel);
        dialog.setContentPane(content);
        Rectangle usable = dialog.usableBounds();
        int width = Math.min(380, usable.width);
        content.limitBody(width - 48, Math.max(60, usable.height - 200));
        dialog.pack();
        dialog.fitAndCenter(width, dialog.getHeight());
        dialog.showModal(content.initialFocus());
        return accepted[0];
    }
}
