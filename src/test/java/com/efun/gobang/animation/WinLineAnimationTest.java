package com.efun.gobang.animation;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.record.ChessRecord;

import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/**
 * 回归测试：连线光圈必须落在棋盘实际棋格中心（内部坐标 x 为行、y 为列，
 * 像素坐标需转置），防止再次出现整条线画错位的问题。
 */
public class WinLineAnimationTest {

    @Test
    public void ringsLandOnWinningCells() throws Exception {
        ChessRecord record = ChessRecord.getInstance();
        record.setMode(GameConst.MODE_AI);
        record.setWinner(GameConst.CHESS_WHITE);

        List<Point> line = Arrays.asList(
                new Point(8, 5), new Point(8, 6), new Point(8, 7), new Point(8, 8), new Point(8, 9));
        SwingUtilities.invokeAndWait(() -> WinLineAnimation.showStatic(line));

        int size = GameConst.CHESSBOARD_FULL_SIZE;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        WinLineAnimation.paintOverlay(g, size, size);
        g.dispose();

        for (Point p : line) {
            float cx = GameConst.CHESSBOARD_MARK_SIZE + p.y * GameConst.CHESS_SIZE + GameConst.CHESS_SIZE / 2f;
            float cy = GameConst.CHESSBOARD_MARK_SIZE + p.x * GameConst.CHESS_SIZE + GameConst.CHESS_SIZE / 2f;
            assertTrue("棋格 " + p + " 上缺少光晕", hasGlow(img, cx, cy));
        }
        SwingUtilities.invokeAndWait(WinLineAnimation::cancel);
    }

    @Test
    public void armedIsInvisibleAndBeginRevealsProgressively() throws Exception {
        List<Point> line = Arrays.asList(new Point(8, 5), new Point(8, 6), new Point(8, 7),
                new Point(8, 8), new Point(8, 9));
        int[] pixels = new int[2];
        try {
            SwingUtilities.invokeAndWait(() -> {
                WinLineAnimation.prepare(line);
                assertEquals(0, visiblePixels());
                WinLineAnimation.begin();
            });
            Thread.sleep(160);
            SwingUtilities.invokeAndWait(() -> {
                pixels[0] = visiblePixels();
                WinLineAnimation.showStatic(line);
                pixels[1] = visiblePixels();
                WinLineAnimation.cancel();
                assertEquals(0, visiblePixels());
            });
            assertTrue(pixels[0] > 0);
            assertTrue(pixels[0] < pixels[1]);
        } finally {
            SwingUtilities.invokeAndWait(WinLineAnimation::cancel);
        }
    }

    private int visiblePixels() {
        int size = GameConst.CHESSBOARD_FULL_SIZE;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        WinLineAnimation.paintOverlay(graphics, size, size);
        graphics.dispose();
        int count = 0;
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            if ((image.getRGB(x, y) >>> 24) != 0) count++;
        }
        return count;
    }

    /** 在棋子外沿（约 17px）的圆周上采样，判断光晕是否存在 */
    private boolean hasGlow(BufferedImage img, float cx, float cy) {
        int hits = 0;
        for (int i = 0; i < 36; i++) {
            double a = i * Math.PI / 18;
            int x = Math.round(cx + (float) (17.0 * Math.cos(a)));
            int y = Math.round(cy + (float) (17.0 * Math.sin(a)));
            if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()
                    && (img.getRGB(x, y) >>> 24) > 0) {
                hits++;
            }
        }
        return hits >= 30;
    }
}
