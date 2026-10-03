package com.efun.gobang.ui.dialog;

import java.awt.Dialog;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.WindowEvent;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.*;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeFalse;

/** 有图形环境时覆盖真实窗口生命周期，不依赖坐标或系统输入模拟。 */
public class AppDialogsWindowTest {
    @Test(timeout = 15000) public void backgroundConfirmationReturnsOnlyExplicitAcceptance() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        for (String action : new String[]{"accept", "escape", "close"}) verifyWindow(action, false);
    }

    @Test(timeout = 8000) public void edtMessageClosesAndDisposes() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        verifyWindow("message", true);
    }

    private void awaitFocus(JButton button) throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> {
            long deadline = System.nanoTime() + 3_000_000_000L;
            Timer timer = new Timer(50, event -> {
                if (button.isFocusOwner() || System.nanoTime() >= deadline) {
                    ((Timer) event.getSource()).stop();
                    ready.countDown();
                }
            });
            timer.start();
        });
        assertTrue(ready.await(4, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> assertTrue("应恢复主窗口原按钮焦点", button.isFocusOwner()));
    }

    private void verifyWindow(String action, boolean onEdt) throws Exception {
        AtomicReference<JFrame> ownerRef = new AtomicReference<>();
        AtomicReference<JButton> originalFocus = new AtomicReference<>();
        AtomicReference<JDialog> dialogRef = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicReference<Timer> timerRef = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            JFrame owner = new JFrame("Dialog test owner");
            JButton original = new JButton("原操作按钮");
            owner.add(original);
            originalFocus.set(original);
            owner.setSize(600, 400);
            owner.setLocationRelativeTo(null);
            owner.setVisible(true);
            owner.toFront();
            ownerRef.set(owner);
            long deadline = System.nanoTime() + 4_000_000_000L;
            Timer timer = new Timer(50, event -> {
                JDialog dialog = null;
                for (Window window : owner.getOwnedWindows()) {
                    if (window instanceof JDialog candidate && candidate.isShowing()) dialog = candidate;
                }
                if (dialog == null && System.nanoTime() < deadline) return;
                if (dialog != null && !((DialogContent) dialog.getContentPane()).initialFocus().isFocusOwner()
                        && System.nanoTime() < deadline) return;
                try {
                    assertNotNull("模态窗口未显示", dialog);
                    dialogRef.set(dialog);
                    DialogContent content = (DialogContent) dialog.getContentPane();
                    assertSame(owner, dialog.getOwner());
                    assertEquals(Dialog.ModalityType.APPLICATION_MODAL, dialog.getModalityType());
                    assertTrue(dialog.isUndecorated());
                    assertFalse(dialog.isAlwaysOnTop());
                    assertTrue("初始焦点应在安全按钮", content.initialFocus().isFocusOwner());
                    assertEquals(380, dialog.getWidth());
                    Rectangle bounds = owner.getGraphicsConfiguration().getBounds();
                    assertTrue(bounds.contains(dialog.getBounds()));
                    assertEquals(owner.getX() + owner.getWidth() / 2,
                            dialog.getX() + dialog.getWidth() / 2, 1);
                    if (action.equals("accept")) AppDialogsTest.button(content, "退出游戏").doClick();
                    else if (action.equals("escape")) {
                        Object key = content.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                                .get(KeyStroke.getKeyStroke("ESCAPE"));
                        content.getActionMap().get(key).actionPerformed(new ActionEvent(content, 0, ""));
                    } else if (action.equals("message")) content.initialFocus().doClick();
                    else dialog.dispatchEvent(new WindowEvent(dialog, WindowEvent.WINDOW_CLOSING));
                } catch (Throwable error) {
                    failure.set(error);
                    if (dialog != null) dialog.dispose();
                    owner.dispose();
                } finally {
                    ((Timer) event.getSource()).stop();
                }
            });
            timerRef.set(timer);
            timer.start();
        });
        try {
            awaitFocus(originalFocus.get());
            if (onEdt) SwingUtilities.invokeAndWait(() -> AppDialogs.message(ownerRef.get(),
                    "导入棋局", "棋局导入失败", AppDialogs.Kind.ERROR));
            else assertEquals(action.equals("accept"), AppDialogs.confirm(ownerRef.get(),
                    "退出游戏", "当前对局正在进行，退出将结束对局，确定要退出游戏吗？", AppDialogs.Action.EXIT, "退出游戏", "取消"));
            if (failure.get() != null) throw new AssertionError("窗口验收失败", failure.get());
            SwingUtilities.invokeAndWait(() -> assertFalse(dialogRef.get().isDisplayable()));
            awaitFocus(originalFocus.get());
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                timerRef.get().stop();
                for (Window window : ownerRef.get().getOwnedWindows()) window.dispose();
                ownerRef.get().dispose();
            });
        }
    }
}
