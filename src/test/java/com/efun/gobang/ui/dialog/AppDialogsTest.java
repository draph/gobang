package com.efun.gobang.ui.dialog;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import com.efun.gobang.ui.constant.ViewConst;
import java.awt.event.ActionEvent;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class AppDialogsTest {
    @Test public void confirmationDefaultsToCancelAndEnterActivatesFocusedButton() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger accepted = new AtomicInteger();
            AtomicInteger cancelled = new AtomicInteger();
            DialogContent content = new DialogContent("退出游戏", "当前对局正在进行", AppDialogs.Kind.WARNING, AppDialogs.Action.EXIT,
                    "退出游戏", "取消", null, accepted::incrementAndGet, cancelled::incrementAndGet);
            JButton initial = content.initialFocus();
            assertEquals("取消", initial.getText());
            Object enter = initial.getInputMap().get(KeyStroke.getKeyStroke("ENTER"));
            initial.getActionMap().get(enter).actionPerformed(new ActionEvent(initial, 0, ""));
            assertEquals(0, accepted.get());
            assertEquals(1, cancelled.get());
            button(content, "退出游戏").doClick();
            assertEquals(1, accepted.get());
        });
    }

    @Test public void escapeAndCloseCancelWithoutAccepting() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger accepted = new AtomicInteger();
            AtomicInteger cancelled = new AtomicInteger();
            DialogContent content = new DialogContent("重新开始", "说明", AppDialogs.Kind.WARNING, AppDialogs.Action.RESTART,
                    "重新开始", "取消", null, accepted::incrementAndGet, cancelled::incrementAndGet);
            Object escape = content.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                    .get(KeyStroke.getKeyStroke("ESCAPE"));
            content.getActionMap().get(escape).actionPerformed(new ActionEvent(content, 0, ""));
            content.closeButton().doClick();
            assertEquals(0, accepted.get());
            assertEquals(2, cancelled.get());
        });
    }

    @Test public void messageKeepsCopyableContentAndWrapsLongText() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JTextField address = new JTextField("https://example.com/project");
            address.setEditable(false);
            AtomicInteger closed = new AtomicInteger();
            DialogContent content = new DialogContent("GitHub 项目", "无法打开浏览器，请复制链接访问。".repeat(40),
                    AppDialogs.Kind.INFO, null, "知道了", null, address, closed::incrementAndGet, closed::incrementAndGet);
            content.limitBody(332, 160);
            assertTrue(SwingUtilities.isDescendingFrom(address, content));
            assertTrue(address.isFocusable());
            assertFalse(address.isEditable());
            assertEquals("知道了", content.initialFocus().getText());
            assertTrue(content.getPreferredSize().height < 400);
            content.initialFocus().doClick();
            assertEquals(1, closed.get());
        });
    }

    @Test public void actionAndMessageIconsHaveDistinctShapes() {
        Set<String> actionShapes = new HashSet<>();
        for (AppDialogs.Action action : AppDialogs.Action.values()) {
            assertTrue("动作图标应有区分: " + action,
                    actionShapes.add(iconShape(DialogContent.titleIcon(AppDialogs.Kind.WARNING, action))));
        }
        Set<String> messageShapes = new HashSet<>();
        for (AppDialogs.Kind kind : AppDialogs.Kind.values()) {
            assertTrue("消息图标应通过图形区分: " + kind,
                    messageShapes.add(iconShape(DialogContent.titleIcon(kind, null))));
        }
    }

    @Test public void closeButtonStaysAtCornerAndBackgroundHasReadableFallback() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (String path : new String[]{ViewConst.IMG_BG1, ViewConst.IMG_BG2, ViewConst.IMG_BG3, "missing-background"}) {
                DialogContent content = new DialogContent("确认终止", "确定要终止当前对局吗？", AppDialogs.Kind.WARNING,
                        AppDialogs.Action.END, "终止对局", "取消", null, () -> {}, () -> {}, path);
                content.limitBody(332, 160);
                content.setSize(380, content.getPreferredSize().height);
                content.doLayout();
                JButton close = content.closeButton();
                assertEquals(10, content.getWidth() - close.getX() - close.getWidth());
                assertEquals(10, close.getY());
                assertEquals(28, close.getWidth());
                assertEquals(28, close.getHeight());
                assertEquals(14, close.getIcon().getIconWidth());
                BufferedImage image = new BufferedImage(380, content.getHeight(), BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = image.createGraphics();
                content.paintComponent(graphics);
                graphics.dispose();
                java.awt.Color paper = new java.awt.Color(image.getRGB(190, 70), true);
                assertEquals(255, paper.getAlpha());
                assertTrue("阅读层需保持浅色", paper.getRed() > 180 && paper.getGreen() > 180 && paper.getBlue() > 180);
                if (path.equals("missing-background")) assertEquals(0xFFF8F9F6, image.getRGB(190, 70));
                else {
                    int min = 255, max = 0;
                    for (int y = 24; y < image.getHeight() - 24; y += 4) {
                        for (int x = 24; x < image.getWidth() - 24; x += 4) {
                            java.awt.Color pixel = new java.awt.Color(image.getRGB(x, y));
                            min = Math.min(min, pixel.getGreen());
                            max = Math.max(max, pixel.getGreen());
                            assertTrue("背景不能影响正文可读性", pixel.getRed() > 180
                                    && pixel.getGreen() > 180 && pixel.getBlue() > 180);
                        }
                    }
                    assertTrue("纹理应明显可见: " + path, max - min > 20);
                }
            }
        });
    }

    private static String iconShape(Icon icon) {
        BufferedImage image = new BufferedImage(icon.getIconWidth(), icon.getIconHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        icon.paintIcon(null, graphics, 0, 0);
        graphics.dispose();
        StringBuilder shape = new StringBuilder();
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
            int pixel = image.getRGB(x, y);
            // 忽略语义颜色，检查轮廓和白色内部标记，防止只换颜色仍全是感叹号。
            shape.append((pixel >>> 24) == 0 ? '0' : (pixel & 0xFFFFFF) == 0xFFFFFF ? '1' : '2');
        }
        return shape.toString();
    }

    static JButton button(Container parent, String text) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JButton button && text.equals(button.getText())) return button;
            if (child instanceof Container container) {
                JButton result = button(container, text);
                if (result != null) return result;
            }
        }
        return null;
    }
}
