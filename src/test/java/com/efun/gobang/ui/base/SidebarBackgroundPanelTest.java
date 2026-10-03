package com.efun.gobang.ui.base;

import static org.junit.Assert.assertEquals;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import com.efun.gobang.util.Resource;
import org.junit.Test;

public class SidebarBackgroundPanelTest {
    @Test
    public void mirrorsOnlyTheAdjacentEdgeAtTheSidebarVerticalOffset() {
        BufferedImage game = new BufferedImage(8, 6, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < game.getHeight(); y++) {
            for (int x = 0; x < game.getWidth(); x++) {
                game.setRGB(x, y, (y << 8) | x);
            }
        }

        assertEdge(game, true, 3, 0);
        assertEdge(game, false, 7, 4);
    }

    private void assertEdge(BufferedImage game, boolean left, int outerX, int innerX) {
        BufferedImage sidebar = new BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sidebar.createGraphics();
        SidebarBackgroundPanel.paintExtension(g, game, left, 4, 3, 2);
        g.dispose();

        assertEquals(game.getRGB(outerX, 2), sidebar.getRGB(0, 0));
        assertEquals(game.getRGB(innerX, 2), sidebar.getRGB(3, 0));
        assertEquals(game.getRGB(innerX, 4), sidebar.getRGB(3, 2));
    }

    @Test
    public void thirdThemeUsesTheSameScalingAsTheGamePanel() {
        String path = "image/bg/3.jpg";
        BufferedImage game = new BufferedImage(800, 600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = game.createGraphics();
        g.drawImage(Resource.getImage(path).getImage(), 0, 0, 800, 600, null);
        g.dispose();

        BufferedImage cached = SidebarBackgroundPanel.scaledBackground(path);
        for (int y : new int[] {0, 20, 300, 599}) {
            assertEquals(game.getRGB(0, y), cached.getRGB(0, y));
            assertEquals(game.getRGB(799, y), cached.getRGB(799, y));
        }
    }
}
