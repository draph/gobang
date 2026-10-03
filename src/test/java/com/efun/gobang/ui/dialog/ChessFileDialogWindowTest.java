package com.efun.gobang.ui.dialog;

import java.awt.*;
import java.io.File;
import java.nio.file.*;
import java.util.concurrent.atomic.*;
import javax.swing.*;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeFalse;

public class ChessFileDialogWindowTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test(timeout = 30000) public void realFileWindowsSelectCancelAndConfirmOverwriteWithFocusRestored() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        Path directory = temporary.getRoot().toPath();
        Files.writeString(directory.resolve("game.save"), "original");
        for (String mode : new String[]{"save", "open", "cancel", "overwrite"}) verify(directory, mode);
        assertEquals("original", Files.readString(directory.resolve("game.save")));
    }

    private void verify(Path directory, String mode) throws Exception {
        AtomicReference<JFrame> owner = new AtomicReference<>();
        AtomicReference<JButton> previous = new AtomicReference<>();
        AtomicReference<Timer> timer = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicReference<JDialog> fileDialog = new AtomicReference<>();
        AtomicInteger stage = new AtomicInteger();
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame("File dialog test");
            JButton button = new JButton("原按钮"); frame.add(button);
            frame.setSize(800, 600); frame.setLocationRelativeTo(null); frame.setVisible(true); frame.toFront();
            owner.set(frame); previous.set(button);
        });
        try {
            ChessFilePanelTest.await(() -> previous.get().isFocusOwner());
            SwingUtilities.invokeAndWait(() -> {
                long deadline = System.nanoTime() + 8_000_000_000L;
                Timer ticks = new Timer(50, event -> {
                    try {
                        if (System.nanoTime() > deadline) throw new AssertionError("文件窗口交互超时");
                        JDialog dialog = find(owner.get(), ChessFilePanel.class);
                        if (dialog == null) return;
                        fileDialog.set(dialog);
                        ChessFilePanel panel = (ChessFilePanel) dialog.getContentPane();
                        if (panel.isLoading()) return;
                        if (stage.get() == 0) {
                            if (!panel.filename.isFocusOwner()) return;
                            assertEquals(600, dialog.getWidth()); assertEquals(420, dialog.getHeight());
                            assertTrue(dialog.isModal()); assertTrue(dialog.isUndecorated());
                            assertSame(owner.get(), dialog.getOwner());
                            if (mode.equals("cancel")) { stage.set(4); panel.close.doClick(); return; }
                            panel.filename.setText(mode.equals("save") ? "new" : "game.save");
                            stage.set(1);
                            SwingUtilities.invokeLater(panel::approveSelection);
                        } else if (mode.equals("overwrite")) {
                            JDialog confirm = find(dialog, DialogContent.class);
                            if (stage.get() == 1 && confirm != null) {
                                stage.set(2);
                                ((DialogContent) confirm.getContentPane()).initialFocus().doClick();
                            } else if (stage.get() == 2 && confirm == null) {
                                assertTrue(dialog.isShowing()); assertEquals("game.save", panel.filename.getText());
                                stage.set(3); SwingUtilities.invokeLater(panel::approveSelection);
                            } else if (stage.get() == 3 && confirm != null) {
                                stage.set(4); AppDialogsTest.button((Container) confirm.getContentPane(), "覆盖保存").doClick();
                            }
                        }
                    } catch (Throwable e) {
                        failure.set(e); ((Timer) event.getSource()).stop(); owner.get().dispose();
                    }
                }); timer.set(ticks); ticks.start();
            });
            File selected = mode.equals("open") ? ChessFileDialog.chooseOpen(owner.get(), directory.toFile())
                    : ChessFileDialog.chooseSave(owner.get(), directory.toFile());
            if (failure.get() != null) throw new AssertionError(failure.get());
            if (mode.equals("cancel")) assertNull(selected);
            else assertEquals(directory.resolve(mode.equals("save") ? "new.save" : "game.save").toFile(), selected);
            SwingUtilities.invokeAndWait(() -> assertFalse(fileDialog.get().isDisplayable()));
            ChessFilePanelTest.await(() -> previous.get().isFocusOwner());
        } finally {
            SwingUtilities.invokeAndWait(() -> { if (timer.get() != null) timer.get().stop(); owner.get().dispose(); });
        }
    }

    private static JDialog find(Window owner, Class<?> content) {
        for (Window child : owner.getOwnedWindows()) {
            if (child instanceof JDialog dialog && dialog.isShowing() && content.isInstance(dialog.getContentPane())) return dialog;
        }
        return null;
    }
}
