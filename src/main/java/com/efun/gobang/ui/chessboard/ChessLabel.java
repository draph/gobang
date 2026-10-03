package com.efun.gobang.ui.chessboard;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.control.ChessCtrl;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.record.ChessProperties;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.util.GlobalAction;
import com.efun.gobang.util.Resource;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.image.ImageObserver;
import java.awt.image.PixelGrabber;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.swing.JLabel;

/**
 * 棋格
 */
public class ChessLabel extends JLabel {
    /** 棋子实心直径占棋格的比例 */
    private static final float SPRITE_FILL = 0.90f;
    /** 棋子贴图缓存（键为贴图路径 + 设备像素比）：设备分辨率预缩放图 + 逻辑尺寸与位置 */
    private static final Map<String, Sprite> SPRITE_CACHE = new ConcurrentHashMap<>();

    private int locationX, locationY; // 该棋格所在的坐标
    private Image image;
    private String imgPath = null;
    private boolean isClick; // 是否已经落子
    private int num; // 计数
    private Color numColor; // 计数颜色
    private Image pieceImage = null; // 棋子本体图片，特效隐藏后用于还原
    private ChessCtrl chessCtrl;

    /**
     * 构造函数，通过 ChessBoard 获取控制器
     */
    public ChessLabel(int x, int y, ChessBoard board) {
        setProperties();
        locationX = x;
        locationY = y;
        this.chessCtrl = board.getChessCtrl();
        this.addMouseListener(new MyMouseListener());
    }

    public int getLocationX() {
        return locationX;
    }

    public int getLocationY() {
        return locationY;
    }

    private void setProperties() {
        Dimension size = new Dimension(GameConst.CHESS_SIZE, GameConst.CHESS_SIZE);
        setSize(size);
        setPreferredSize(size);
        setMaximumSize(size);
        setMinimumSize(size);
    }

    public void paint(Graphics g) {
        if (image != null) {
            Sprite sprite = sprite(imgPath, image, deviceScale(g));
            if (sprite != null) {
                g.drawImage(sprite.image, sprite.x, sprite.y, sprite.drawW, sprite.drawH, this);
            }
            if (isClick && GlobalParams.numMark)
                paintNum(g);
        }
    }

    /** 当前绘制环境的设备像素比（Retina 为 2，无法获取时按 1x） */
    double deviceScale(Graphics g) {
        if (g instanceof Graphics2D) {
            GraphicsConfiguration gc = ((Graphics2D) g).getDeviceConfiguration();
            if (gc != null) {
                return Math.max(1d, gc.getDefaultTransform().getScaleX());
            }
        }
        return 1d;
    }

    /** 预缩放并居中的棋子贴图（image 为设备分辨率，x/y/drawW/drawH 为逻辑坐标与尺寸） */
    private static final class Sprite {
        final BufferedImage image;
        final int x;
        final int y;
        final int drawW;
        final int drawH;

        Sprite(BufferedImage image, int x, int y, int drawW, int drawH) {
            this.image = image;
            this.x = x;
            this.y = y;
            this.drawW = drawW;
            this.drawH = drawH;
        }
    }

    /**
     * 棋子贴图处理：按实心范围等比放大到棋格 90%，并补偿美术偏心使其居中对准棋格中心；
     * 按设备像素比输出对应分辨率的贴图，绘制时 1:1 映射，避免 Retina 下位图二次放大发虚。
     */
    private static Sprite sprite(String path, Image img, double deviceScale) {
        String key = (path != null ? path : String.valueOf(System.identityHashCode(img))) + "@" + deviceScale;
        return SPRITE_CACHE.computeIfAbsent(key, k -> buildSprite(img, deviceScale));
    }

    private static Sprite buildSprite(Image img, double deviceScale) {
        int w = img.getWidth(null);
        int h = img.getHeight(null);
        if (w <= 0 || h <= 0) {
            return null;
        }
        int[] bounds = opaqueBounds(img, w, h);
        int x0 = bounds[0], y0 = bounds[1], x1 = bounds[2], y1 = bounds[3];
        if (x1 < x0) {
            x0 = 0;
            y0 = 0;
            x1 = w - 1;
            y1 = h - 1;
        }
        float target = GameConst.CHESS_SIZE * SPRITE_FILL;
        float scale = target / Math.max(x1 - x0 + 1, y1 - y0 + 1);
        int drawW = Math.min(GameConst.CHESS_SIZE, Math.round(w * scale));
        int drawH = Math.min(GameConst.CHESS_SIZE, Math.round(h * scale));
        int devW = Math.max(1, (int) Math.round(drawW * deviceScale));
        int devH = Math.max(1, (int) Math.round(drawH * deviceScale));
        BufferedImage scaled = new BufferedImage(devW, devH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(img, 0, 0, devW, devH, null);
        g.dispose();
        float lx = drawW / (float) w;
        float ly = drawH / (float) h;
        int x = Math.round(GameConst.CHESS_SIZE / 2f - (x0 + x1 + 1) / 2f * lx);
        int y = Math.round(GameConst.CHESS_SIZE / 2f - (y0 + y1 + 1) / 2f * ly);
        return new Sprite(scaled, x, y, drawW, drawH);
    }

    /** 贴图非透明范围的包围盒 [x0, y0, x1, y1]，测量失败返回 x1 < x0 */
    private static int[] opaqueBounds(Image img, int w, int h) {
        int[] pixels = new int[w * h];
        PixelGrabber grabber = new PixelGrabber(img, 0, 0, w, h, pixels, 0, w);
        try {
            if (!grabber.grabPixels() || (grabber.getStatus() & ImageObserver.ALLBITS) == 0) {
                return new int[]{0, 0, -1, -1};
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new int[]{0, 0, -1, -1};
        }
        int x0 = w, y0 = h, x1 = -1, y1 = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((pixels[y * w + x] >>> 24) == 0) {
                    continue;
                }
                if (x < x0) x0 = x;
                if (x > x1) x1 = x;
                if (y < y0) y0 = y;
                if (y > y1) y1 = y;
            }
        }
        return new int[]{x0, y0, x1, y1};
    }

    /**
     * 重置棋格状态（新游戏开始时调用）
     */
    public void reset() {
        image = null;
        imgPath = null;
        isClick = false;
        num = 0;
        numColor = null;
        pieceImage = null;
        repaint();
    }

    /**
     * 设置图片
     */
    public void setImage(String imgPath) {
        if (imgPath == null) {
            image = null;
            pieceImage = null;
            this.imgPath = null;
            numColor = null;
        } else {
            pieceImage = Resource.getImage(imgPath).getImage();
            image = pieceImage;
            this.imgPath = imgPath;
            num = ChessRecord.getInstance().getChessList().size() + 1;
            if (imgPath.equals(ViewConst.IMG_BLACK)) {
                numColor = Color.WHITE;
            } else {
                numColor = Color.BLACK;
            }
        }
    }

    public String getImg() {
        return imgPath;
    }

    private void paintNum(Graphics g) {
        if (numColor != null) {
            g.setColor(numColor);
            String markNum = String.valueOf(num);
            int centerX = GameConst.CHESS_SIZE / 2;
            int centerY = GameConst.CHESS_SIZE / 2 + 4;
            int len = markNum.length();
            int x = centerX - len * 3;
            g.drawString(markNum, x, centerY);
        }
    }

    public void setClick(boolean isClick) {
        this.isClick = isClick;
    }

    public void setImage4Effect(boolean hasImage) {
        image = (hasImage && isClick) ? pieceImage : null;
    }

    /**
     * 根据棋谱显示棋子和手数
     */
    public void paintForRecordProperties(int index, ChessProperties chessProperties) {
        String imgPath;
        if (chessProperties.getType() == GameConst.CHESS_WHITE) {
            imgPath = ViewConst.IMG_WHITE;
            numColor = Color.BLACK;
        } else {
            imgPath = ViewConst.IMG_BLACK;
            numColor = Color.WHITE;
        }
        pieceImage = Resource.getImage(imgPath).getImage();
        image = pieceImage;
        this.imgPath = imgPath;
        num = index + 1;
        isClick = true;
        repaint();
    }

    private boolean canPlay() {
        if (ChessRecord.getInstance().getStatus() != GameConst.STATE_START) {
            return false;
        }
        if (ChessRecord.getInstance().isAITurn()) return false;
        return true;
    }

    class MyMouseListener extends MouseAdapter {

        public void mouseExited(MouseEvent e) {
            ChessLabel label = (ChessLabel) e.getSource();
            if (!label.isClick) {
                label.setImage(null);
                label.repaint();
            }
        }

        public void mouseEntered(MouseEvent e) {
            if (!canPlay()) return;
            ChessLabel label = (ChessLabel) e.getSource();
            if (chessCtrl.isExist(label.getLocationX(), label.getLocationY())) return;
            label.setImage(chessCtrl.getChessImg());
            label.repaint();
        }

        public void mousePressed(MouseEvent e) {
            GlobalAction.closeAllWindows();
            if (!canPlay()) return;
            ChessLabel label = (ChessLabel) e.getSource();
            if (chessCtrl.isExist(label.getLocationX(), label.getLocationY())) return;
            chessCtrl.chess(label.getLocationX(), label.getLocationY());
        }
    }
}
