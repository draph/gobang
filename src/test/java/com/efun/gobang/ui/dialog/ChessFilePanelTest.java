package com.efun.gobang.ui.dialog;

import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import javax.swing.*;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class ChessFilePanelTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test public void overwriteCancellationKeepsSelectionAndNeverWritesFile() throws Exception {
        Path directory = temporary.getRoot().toPath();
        Path file = Files.writeString(directory.resolve("game.save"), "original");
        AtomicBoolean overwrite = new AtomicBoolean();
        AtomicInteger confirmations = new AtomicInteger();
        AtomicReference<Path> selected = new AtomicReference<>();
        ChessFilePanel panel = panel(true, directory, selected, path -> { confirmations.incrementAndGet(); return overwrite.get(); }, FileBrowserModel::readDirectory);
        try {
            await(() -> !panel.isLoading());
            SwingUtilities.invokeAndWait(() -> {
                assertTrue(panel.filename.getText().matches("棋局_\\d{8}_\\d{6}\\.save"));
                panel.filename.setText("game");
                panel.approveSelection();
                assertNull(selected.get());
                assertTrue(panel.approve.isEnabled());
                assertEquals("game", panel.filename.getText());
                overwrite.set(true);
                panel.approveSelection();
            });
            assertEquals(file, selected.get());
            assertEquals(2, confirmations.get());
            assertEquals("original", Files.readString(file));
        } finally { SwingUtilities.invokeAndWait(panel::disposeBrowser); }
    }

    @Test public void importKeyboardActivationAndInvalidFilename() throws Exception {
        Path directory = temporary.getRoot().toPath();
        Path file = Files.writeString(directory.resolve("game.save"), "test");
        AtomicReference<Path> selected = new AtomicReference<>();
        ChessFilePanel panel = panel(false, directory, selected, path -> { fail("导入不得确认覆盖"); return false; }, FileBrowserModel::readDirectory);
        try {
            await(() -> !panel.isLoading());
            SwingUtilities.invokeAndWait(() -> {
                assertFalse(panel.approve.isEnabled());
                panel.filename.setText("missing.save"); panel.approveSelection();
                assertNull(selected.get());
                assertTrue(panel.status.getText().contains("存在"));
                panel.table.setRowSelectionInterval(0, 0);
                assertEquals("game.save", panel.filename.getText());
                Object enter = panel.table.getInputMap().get(KeyStroke.getKeyStroke("ENTER"));
                panel.table.getActionMap().get(enter).actionPerformed(new java.awt.event.ActionEvent(panel.table, 0, ""));
            });
            assertEquals(file, selected.get());
        } finally { SwingUtilities.invokeAndWait(panel::disposeBrowser); }
    }

    @Test public void failedNavigationRetainsLastSuccessfulDirectory() throws Exception {
        Path directory = temporary.getRoot().toPath();
        AtomicReference<Path> selected = new AtomicReference<>();
        ChessFilePanel panel = panel(true, directory, selected, path -> true, FileBrowserModel::readDirectory);
        try {
            await(() -> !panel.isLoading());
            SwingUtilities.invokeAndWait(() -> panel.navigate(directory.resolve("missing")));
            await(() -> !panel.isLoading());
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(directory, panel.currentDirectory());
                assertEquals(directory.toString(), panel.directoryField.getText());
                assertTrue(panel.status.getText().contains("无法读取"));
                assertTrue(panel.approve.isEnabled());
            });
        } finally { SwingUtilities.invokeAndWait(panel::disposeBrowser); }
    }

    @Test public void editedDirectoryDisablesApprovalUntilNavigationCompletes() throws Exception {
        Path directory = temporary.getRoot().toPath();
        Path other = temporary.newFolder("other").toPath();
        AtomicReference<Path> selected = new AtomicReference<>();
        ChessFilePanel panel = panel(true, directory, selected, path -> true, FileBrowserModel::readDirectory);
        try {
            await(() -> !panel.isLoading());
            SwingUtilities.invokeAndWait(() -> {
                panel.directoryField.setText(other.toString());
                assertFalse(panel.approve.isEnabled());
                panel.approveSelection();
                assertNull(selected.get());
                assertTrue(panel.status.getText().contains("先点击前往"));
                panel.navigateInput();
            });
            await(() -> !panel.isLoading());
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(other, panel.currentDirectory());
                assertTrue(panel.approve.isEnabled());
                assertNull(panel.status.getToolTipText());
                panel.approveSelection();
            });
            assertEquals(other, selected.get().getParent());
        } finally { SwingUtilities.invokeAndWait(panel::disposeBrowser); }
    }

    @Test public void lateDirectoryResultAndClosedWindowCannotUpdateList() throws Exception {
        Path old = temporary.newFolder("old").toPath();
        Path latest = temporary.newFolder("latest").toPath();
        Files.writeString(latest.resolve("latest.save"), "");
        CountDownLatch started = new CountDownLatch(1), release = new CountDownLatch(1), finished = new CountDownLatch(1);
        FileBrowserModel.Reader reader = path -> {
            if (path.equals(old)) {
                started.countDown();
                while (release.getCount() != 0) {
                    try { release.await(); } catch (InterruptedException ignored) { }
                }
                finished.countDown();
            }
            return FileBrowserModel.readDirectory(path);
        };
        ChessFilePanel panel = panel(false, old, new AtomicReference<>(), path -> true, reader);
        try {
            assertTrue(started.await(3, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> { panel.navigate(latest); assertFalse(panel.approve.isEnabled()); });
            await(() -> !panel.isLoading());
            release.countDown(); assertTrue(finished.await(3, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(latest, panel.currentDirectory());
                assertEquals("latest.save", panel.table.getValueAt(0, 0));
                panel.disposeBrowser();
                panel.navigate(old);
                assertEquals(latest, panel.currentDirectory());
            });
        } finally { release.countDown(); SwingUtilities.invokeAndWait(panel::disposeBrowser); }
    }

    private ChessFilePanel panel(boolean save, Path directory, AtomicReference<Path> selected,
                                 java.util.function.Predicate<Path> overwrite, FileBrowserModel.Reader reader) throws Exception {
        AtomicReference<ChessFilePanel> result = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            ChessFilePanel panel = new ChessFilePanel(save, directory, selected::set, overwrite, () -> {}, reader, null);
            result.set(panel); panel.start();
        });
        return result.get();
    }

    static void await(BooleanSupplier ready) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicBoolean success = new AtomicBoolean();
        SwingUtilities.invokeAndWait(() -> {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
            Timer timer = new Timer(10, event -> {
                if (ready.getAsBoolean() || System.nanoTime() > deadline) {
                    success.set(ready.getAsBoolean()); ((Timer) event.getSource()).stop(); done.countDown();
                }
            }); timer.start();
        });
        assertTrue(done.await(5, TimeUnit.SECONDS)); assertTrue("等待目录状态超时", success.get());
    }
}
