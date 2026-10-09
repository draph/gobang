package com.efun.gobang.ui.base;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.ResultArt;
import java.awt.Component;
import java.awt.Container;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static org.junit.Assert.*;

public class PlayerSideSelectorTest {
    private JToggleButton find(Container parent, String text) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JToggleButton button && button.getText().equals(text)) return button;
            if (child instanceof Container container) {
                JToggleButton result = find(container, text);
                if (result != null) return result;
            }
        }
        return null;
    }

    @Test public void selectionIsExclusiveAndLockedDuringPlayPauseAndReplay() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PlayerSideSelector selector = new PlayerSideSelector(GameConst.CHESS_BLACK);
            JToggleButton black = find(selector, "黑 · 先手"), white = find(selector, "白 · 后手");
            selector.updateAvailability(true, false, false);
            white.doClick();
            assertEquals(GameConst.CHESS_WHITE, selector.getSide());
            assertFalse(black.isSelected());
            selector.updateAvailability(true, true, false);
            black.doClick();
            assertEquals(GameConst.CHESS_WHITE, selector.getSide());
            assertFalse(black.isEnabled()); assertFalse(white.isEnabled());
            assertTrue(black.getToolTipText().contains("对局中不能修改"));
            selector.updateAvailability(true, false, true);
            black.doClick();
            assertEquals(GameConst.CHESS_WHITE, selector.getSide());
            assertTrue(black.getToolTipText().contains("复盘"));
            selector.updateAvailability(false, false, false);
            assertFalse(selector.isVisible());
            selector.updateAvailability(true, false, false);
            assertTrue(selector.isVisible()); assertTrue(black.isEnabled());
            assertEquals(GameConst.CHESS_WHITE, selector.getSide());
        });
    }

    @Test public void finishedSelectionDoesNotChangeRecordOutcomeOrSaveSnapshot() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ChessRecord record = ChessRecord.getInstance();
            ChessRecord original = record.snapshotForSave();
            try {
                record.resetGame(); record.setMode(GameConst.MODE_AI);
                record.setPlayerSide(GameConst.CHESS_BLACK);
                record.setStatus(GameConst.STATE_END); record.setWinner(GameConst.CHESS_BLACK);
                PlayerSideSelector selector = new PlayerSideSelector(record.getPlayerSide());
                selector.updateAvailability(true, false, false);
                find(selector, "白 · 后手").doClick();
                assertEquals(GameConst.CHESS_WHITE, selector.getSide());
                assertEquals(GameConst.CHESS_BLACK, record.getPlayerSide());
                assertEquals("你赢了", ResultArt.outcomeText());
                assertEquals(GameConst.CHESS_BLACK, record.snapshotForSave().getPlayerSide());
                selector.updateAvailability(true, false, false);
                assertEquals(GameConst.CHESS_WHITE, selector.getSide());
                selector.setSide(GameConst.CHESS_BLACK);
                assertEquals(GameConst.CHESS_BLACK, selector.getSide());
            } finally { ChessRecord.setChessRecord(original); }
        });
    }
    private int[] render(JToggleButton button) {
        button.setSize(54, 46);
        BufferedImage image = new BufferedImage(54, 46, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(new Color(0xEEE7CD));
        graphics.fillRect(0, 0, 54, 46);
        button.paint(graphics);
        graphics.dispose();
        return image.getRGB(0, 0, 54, 46, null, 0, 54);
    }

    @Test public void modifierKeysDoNotShowFocusButTraversalDoes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            PlayerSideSelector selector = new PlayerSideSelector(GameConst.CHESS_BLACK);
            JToggleButton black = find(selector, "黑 · 先手");
            int[] normal = render(black);
            for (int key : new int[]{KeyEvent.VK_CONTROL, KeyEvent.VK_SHIFT, KeyEvent.VK_ALT, KeyEvent.VK_META}) {
                KeyEvent event = new KeyEvent(black, KeyEvent.KEY_PRESSED, 0, 0, key, KeyEvent.CHAR_UNDEFINED);
                for (var listener : black.getKeyListeners()) listener.keyPressed(event);
                assertArrayEquals("修饰键不得触发焦点框", normal, render(black));
            }
            FocusEvent traversal = new FocusEvent(black, FocusEvent.FOCUS_GAINED, false, null,
                    FocusEvent.Cause.TRAVERSAL_FORWARD);
            for (var listener : black.getFocusListeners()) listener.focusGained(traversal);
            assertFalse(java.util.Arrays.equals(normal, render(black)));
            FocusEvent lost = new FocusEvent(black, FocusEvent.FOCUS_LOST);
            for (var listener : black.getFocusListeners()) listener.focusLost(lost);
            assertArrayEquals(normal, render(black));
            for (var listener : black.getFocusListeners()) listener.focusGained(traversal);
            MouseEvent click = new MouseEvent(black, MouseEvent.MOUSE_PRESSED, 0, 0, 10, 10, 1, false);
            for (var listener : black.getMouseListeners()) listener.mousePressed(click);
            assertArrayEquals(normal, render(black));
        });
    }

    @Test public void selectedAppearanceRemainsVisibleWhenDisabledForEitherSide() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (int side : new int[]{GameConst.CHESS_BLACK, GameConst.CHESS_WHITE}) {
                PlayerSideSelector selector = new PlayerSideSelector(side);
                selector.updateAvailability(true, false, false);
                JToggleButton selected = find(selector, side == GameConst.CHESS_BLACK ? "黑 · 先手" : "白 · 后手");
                JToggleButton other = find(selector, side == GameConst.CHESS_BLACK ? "白 · 后手" : "黑 · 先手");
                int[] selectedBefore = render(selected), otherBefore = render(other);
                selector.updateAvailability(true, true, false);
                assertArrayEquals("禁用时保留选中项颜色", selectedBefore, render(selected));
                assertFalse(java.util.Arrays.equals(otherBefore, render(other)));
                assertFalse(selected.isEnabled());
                assertEquals(side, selector.getSide());
            }
        });
    }

}
