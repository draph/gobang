package com.efun.gobang.ui.base;

import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.util.Resource;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JPanel;

/** 将游戏背景的边缘镜像到侧栏，并覆盖一层浅色以便阅读。 */
public class SidebarBackgroundPanel extends JPanel {
    private static final Map<String, BufferedImage> SCALED_BACKGROUNDS = new HashMap<>();
    private static final Color READING_LAYER = new Color(248, 249, 246, 102);
    private final boolean left;
    private String imagePath;

    public SidebarBackgroundPanel(boolean left, String imagePath) {
        this.left = left;
        this.imagePath = imagePath;
        setOpaque(true);
    }

    public void refreshBackground(String imagePath) {
        this.imagePath = imagePath;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        BufferedImage image = scaledBackground(imagePath);
        if (image != null) {
            // 按侧栏的纵向位置，取游戏背景中对应的区域。
            paintExtension(g, image, left, getWidth(), getHeight(), getY());
        }
        g.setColor(READING_LAYER);
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    static void paintExtension(Graphics g, BufferedImage image, boolean left,
            int width, int height, int gameY) {
        int edge = Math.min(width, image.getWidth());
        int fromX = left ? edge : image.getWidth();
        int toX = left ? 0 : image.getWidth() - edge;
        g.drawImage(image, 0, 0, width, height,
                fromX, gameY, toX, gameY + height, null);
    }

    static synchronized BufferedImage scaledBackground(String path) {
        if (path == null) return null;
        return SCALED_BACKGROUNDS.computeIfAbsent(path, key -> {
            Image source = Resource.getImage(key).getImage();
            BufferedImage scaled = new BufferedImage(ViewConst.GOBANG_WIDTH,
                    ViewConst.GOBANG_HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = scaled.createGraphics();
            g.drawImage(source, 0, 0, scaled.getWidth(), scaled.getHeight(), null);
            g.dispose();
            return scaled;
        });
    }
}
