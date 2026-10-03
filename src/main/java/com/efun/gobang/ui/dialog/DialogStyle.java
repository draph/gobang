package com.efun.gobang.ui.dialog;

import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.base.UiColors;
import com.efun.gobang.ui.base.VectorIcon;
import com.efun.gobang.ui.constant.ViewConst;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** 普通提示框与棋局文件窗口共用的背景和可键盘操作的控件。 */
class DialogStyle extends JPanel {
    private static final int READING_ALPHA = 191;
    static final Color PAPER = new Color(0xF8F9F6);
    static final Color DANGER = new Color(0xE81123);
    static final Color DANGER_PRESSED = new Color(0xB30D1B);
    private final Image background;

    DialogStyle(LayoutManager layout, String backgroundPath) {
        super(layout);
        setOpaque(false);
        background = loadBackground(backgroundPath);
    }

    static JButton closeButton(Runnable action) {
        JButton close = button("", false, false, action);
        close.setIcon(new VectorIcon(VectorIcon.Glyph.DIALOG_CLOSE, UiColors.NORMAL, 14));
        close.setBorder(null);
        close.setToolTipText("关闭");
        close.getAccessibleContext().setAccessibleName("关闭");
        return close;
    }

    static String currentBackground() {
        // ViewConst 包含屏幕尺寸初始化；无显示环境的内容测试使用素色底。
        if (GraphicsEnvironment.isHeadless()) return null;
        int id = GlobalParams.bgId;
        return id >= 0 && id < ViewConst.IMGS_BG.length ? ViewConst.IMGS_BG[id] : null;
    }

    private static Image loadBackground(String path) {
        if (path == null) return null;
        URL resource = DialogContent.class.getClassLoader().getResource(path);
        if (resource == null) return null;
        ImageIcon image = new ImageIcon(resource);
        return image.getIconWidth() > 0 && image.getIconHeight() > 0 ? image.getImage() : null;
    }

    static JButton button(String text, boolean primary, boolean danger, Runnable action) {
        JButton button = new JButton(text) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean pressed = isEnabled() && getModel().isPressed() && getModel().isArmed();
                boolean hover = isEnabled() && getModel().isRollover();
                boolean active = pressed || hover;
                Color accent = danger ? DANGER : UiColors.HOVER;
                Color fill = primary && active ? (pressed ? (danger ? DANGER_PRESSED : UiColors.PRESSED) : accent)
                        : new Color(0, 0, 0, pressed ? 38 : hover ? 26 : text.isEmpty() ? 0 : 14);
                g.setColor(fill);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                setForeground(!isEnabled() ? new Color(0x999F98) : primary && active ? Color.WHITE : danger ? DANGER : UiColors.NORMAL);
                if (isFocusOwner()) {
                    g.setColor(primary && active ? Color.WHITE : new Color(0x84927F));
                    g.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 6, 6);
                }
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(new Font(Font.DIALOG, Font.BOLD, 14));
        button.setForeground(danger ? DANGER : UiColors.NORMAL);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setBorder(new EmptyBorder(9, 16, 9, 16));
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> action.run());
        button.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "pressEnter");
        button.getActionMap().put("pressEnter", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { button.doClick(); }
        });
        return button;
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Shape card = new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
        Shape clip = g.getClip();
        g.clip(card);
        g.setColor(PAPER);
        g.fillRect(0, 0, getWidth(), getHeight());
        if (background != null) {
            double scale = Math.max(getWidth() / (double) background.getWidth(null),
                    getHeight() / (double) background.getHeight(null));
            int width = (int) Math.ceil(background.getWidth(null) * scale);
            int height = (int) Math.ceil(background.getHeight(null) * scale);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(background, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
            g.setColor(new Color(PAPER.getRed(), PAPER.getGreen(), PAPER.getBlue(), READING_ALPHA));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        g.setClip(clip);
        g.setColor(new Color(0xD9DDD5));
        g.draw(card);
        g.dispose();
    }
}
