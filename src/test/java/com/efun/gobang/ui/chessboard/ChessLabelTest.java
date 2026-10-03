package com.efun.gobang.ui.chessboard;

import static org.junit.Assert.assertTrue;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.ui.constant.ViewConst;

import javax.swing.SwingUtilities;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import org.junit.Test;

/**
 * 回归测试：棋子贴图美术偏心，绘制后的实心范围应居中于棋格（偏差不超过半像素），
 * 且实心直径放大到棋格 90%；Retina（2x）下按设备分辨率绘制，边缘保持锐利。
 */
public class ChessLabelTest {

    private static final float FILL_DIAMETER = GameConst.CHESS_SIZE * 0.90f;

    @Test
    public void spriteIsCenteredInCell() throws Exception {
        assertCentered(ViewConst.IMG_BLACK);
        assertCentered(ViewConst.IMG_WHITE);
    }

    @Test
    public void spriteIsCrispAt2x() throws Exception {
        assertCrispAt2x(ViewConst.IMG_BLACK);
        assertCrispAt2x(ViewConst.IMG_WHITE);
    }

    private void assertCentered(String imgPath) throws Exception {
        ChessBoard board = new ChessBoard(null);
        ChessLabel label = new ChessLabel(0, 0, board) {
            @Override
            double deviceScale(Graphics g) {
                return 1d;
            }
        };
        SwingUtilities.invokeAndWait(() -> label.setImage(imgPath));

        int size = GameConst.CHESS_SIZE;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        SwingUtilities.invokeAndWait(() -> {
            Graphics2D g = img.createGraphics();
            label.setSize(size, size);
            label.paint(g);
            g.dispose();
        });

        int[] bounds = opaqueBounds(img);
        assertTrue("未绘制棋子: " + imgPath, bounds != null);
        float cx = bounds[0] + bounds[2] + 1 >> 1;
        float cy = bounds[1] + bounds[3] + 1 >> 1;
        float center = size / 2f;
        assertTrue(imgPath + " 棋子未居中: 实心中心 (" + cx + ", " + cy + ")",
                Math.abs(cx - center) <= 0.5f && Math.abs(cy - center) <= 0.5f);

        int visibleW = bounds[2] - bounds[0] + 1;
        int visibleH = bounds[3] - bounds[1] + 1;
        assertTrue(imgPath + " 棋子实心直径未放大到棋格 90%: " + visibleW + "x" + visibleH,
                Math.abs(visibleW - FILL_DIAMETER) <= 1.5f && Math.abs(visibleH - FILL_DIAMETER) <= 1.5f);
    }

    private void assertCrispAt2x(String imgPath) throws Exception {
        ChessBoard board = new ChessBoard(null);
        ChessLabel label = new ChessLabel(0, 0, board) {
            @Override
            double deviceScale(Graphics g) {
                return 2d;
            }
        };
        SwingUtilities.invokeAndWait(() -> label.setImage(imgPath));

        int size = GameConst.CHESS_SIZE;
        BufferedImage img = new BufferedImage(size * 2, size * 2, BufferedImage.TYPE_INT_ARGB);
        SwingUtilities.invokeAndWait(() -> {
            Graphics2D g = img.createGraphics();
            g.scale(2, 2);
            label.setSize(size, size);
            label.paint(g);
            g.dispose();
        });

        int[] bounds = opaqueBounds(img);
        assertTrue("2x 下未绘制棋子: " + imgPath, bounds != null);
        int visibleW = bounds[2] - bounds[0] + 1;
        int visibleH = bounds[3] - bounds[1] + 1;
        assertTrue(imgPath + " 2x 下实心直径异常: " + visibleW + "x" + visibleH,
                Math.abs(visibleW - FILL_DIAMETER * 2) <= 3f && Math.abs(visibleH - FILL_DIAMETER * 2) <= 3f);

        float cx = bounds[0] + bounds[2] + 1 >> 1;
        float cy = bounds[1] + bounds[3] + 1 >> 1;
        assertTrue(imgPath + " 2x 下未居中: (" + cx + ", " + cy + ")",
                Math.abs(cx - size) <= 1f && Math.abs(cy - size) <= 1f);

        int transition = edgeTransition(img, (int) cy);
        assertTrue(imgPath + " 2x 下边缘过渡过宽（不清晰）: " + transition + "px", transition <= 3);
    }

    /** 非透明像素包围盒 [x0, y0, x1, y1]，全透明返回 null */
    private int[] opaqueBounds(BufferedImage img) {
        int x0 = img.getWidth(), y0 = img.getHeight(), x1 = -1, y1 = -1;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) == 0) {
                    continue;
                }
                if (x < x0) x0 = x;
                if (x > x1) x1 = x;
                if (y < y0) y0 = y;
                if (y > y1) y1 = y;
            }
        }
        return x1 < 0 ? null : new int[]{x0, y0, x1, y1};
    }

    /** 沿指定行从透明到实心的 alpha 过渡像素数（越小越锐利） */
    private int edgeTransition(BufferedImage img, int y) {
        int start = -1;
        for (int x = 0; x < img.getWidth(); x++) {
            if ((img.getRGB(x, y) >>> 24) >= 25) {
                start = x;
                break;
            }
        }
        if (start < 0) {
            return Integer.MAX_VALUE;
        }
        for (int x = start; x < img.getWidth(); x++) {
            if ((img.getRGB(x, y) >>> 24) >= 230) {
                return x - start + 1;
            }
        }
        return Integer.MAX_VALUE;
    }
}
