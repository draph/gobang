package com.efun.gobang.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.record.ChessProperties;
import com.efun.gobang.record.ChessRecord;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import org.junit.Test;

public class ResultArtTest {
    @Test
    public void drawAppearsOnlyForFinishedFullBoardAndWinTakesPriority() {
        ChessRecord record = ChessRecord.getInstance();
        ArrayList<ChessProperties> originalMoves = new ArrayList<>(record.getChessList());
        int originalStatus = record.getStatus();
        int originalWinner = record.getWinner();
        int originalMode = record.getMode();
        try {
            record.getChessList().clear();
            record.setStatus(GameConst.STATE_END);
            record.setWinner(GameConst.CHESS_NULL);
            record.setMode(GameConst.MODE_AI);
            LeftPanel left = new LeftPanel();
            assertEquals("", ResultArt.outcomeText());
            assertFalse(resultBadge(left).isVisible());

            for (int i = 0; i < 15 * 15; i++) {
                record.addChess(new ChessProperties());
            }
            record.setStatus(GameConst.STATE_START);
            left.updateResult();
            assertEquals("", ResultArt.outcomeText());
            assertFalse(resultBadge(left).isVisible());

            record.setStatus(GameConst.STATE_END);
            left.updateResult();
            assertEquals("平局", ResultArt.outcomeText());
            assertEquals(ResultArt.INK_DRAW, ResultArt.sealInk());
            assertTrue(ResultArt.outcomeSound().endsWith("result-lose.wav"));
            assertTrue(resultBadge(left).isVisible());
            BufferedImage image = new BufferedImage(100, 200, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = image.createGraphics();
            ResultArt.paintResult(graphics, 50, 100, 1f);
            graphics.dispose();

            record.setWinner(GameConst.CHESS_BLACK);
            left.updateResult();
            assertEquals("你赢了", ResultArt.outcomeText());
            assertEquals(ResultArt.CINNABAR, ResultArt.sealInk());
            assertTrue(resultBadge(left).isVisible());

            record.getChessList().clear();
            record.setWinner(GameConst.CHESS_NULL);
            left.updateResult();
            assertFalse(resultBadge(left).isVisible());
        } finally {
            record.getChessList().clear();
            record.getChessList().addAll(originalMoves);
            record.setStatus(originalStatus);
            record.setWinner(originalWinner);
            record.setMode(originalMode);
        }
    }

    private static Component resultBadge(Container parent) {
        for (Component child : parent.getComponents()) {
            if (child.getClass().getSimpleName().equals("ResultBadge")) {
                return child;
            }
            if (child instanceof Container container) {
                Component found = resultBadge(container);
                if (found != null) return found;
            }
        }
        return null;
    }
}
