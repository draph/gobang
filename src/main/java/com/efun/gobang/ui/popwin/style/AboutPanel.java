package com.efun.gobang.ui.popwin.style;

import com.efun.gobang.ui.dialog.AppDialogs;
import com.efun.gobang.app.AppInfo;
import com.efun.gobang.ui.base.TextButton;
import com.efun.gobang.ui.base.UiColors;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Font;
import java.net.URI;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

/** 设置侧栏底部的应用信息。 */
final class AboutPanel extends JPanel {
    private boolean openingLink;

    AboutPanel() {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(0, 12, 16, 12),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(1, 0, 0, 0, UiColors.BG_HOVER),
                        BorderFactory.createEmptyBorder(12, 0, 0, 0))));
        add(label("关于游戏", Font.BOLD, 12f));
        add(Box.createVerticalStrut(10));
        add(label(AppInfo.NAME + " · " + AppInfo.ENGLISH_NAME, Font.PLAIN, 13f));
        add(Box.createVerticalStrut(6));
        add(label("版本：" + AppInfo.VERSION, Font.PLAIN, 12f));
        add(Box.createVerticalStrut(6));
        add(label("作者：" + AppInfo.AUTHOR, Font.PLAIN, 12f));
        add(Box.createVerticalStrut(6));
        add(label("许可证：" + AppInfo.LICENSE, Font.PLAIN, 12f));
        add(Box.createVerticalStrut(6));
        TextButton github = new TextButton("GitHub 项目 ↗");
        github.setFont(github.getFont().deriveFont(Font.PLAIN, 12f));
        github.setNormalColor(UiColors.HOVER);
        github.setAlignmentX(Component.LEFT_ALIGNMENT);
        github.setToolTipText(AppInfo.GITHUB_URL);
        github.setOnClick(this::openGithub);
        add(github);
    }

    private JLabel label(String text, int style, float size) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(style, size));
        label.setForeground(UiColors.NORMAL);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void openGithub() {
        if (openingLink) return;
        openingLink = true;
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                if (!Desktop.isDesktopSupported()) return false;
                Desktop desktop = Desktop.getDesktop();
                if (!desktop.isSupported(Desktop.Action.BROWSE)) return false;
                desktop.browse(URI.create(AppInfo.GITHUB_URL));
                return true;
            }

            @Override
            protected void done() {
                openingLink = false;
                try {
                    if (get()) return;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    // 浏览器调用失败时提供可复制的地址。
                }
                JTextField address = new JTextField(AppInfo.GITHUB_URL);
                address.setEditable(false);
                address.selectAll();
                AppDialogs.message(AboutPanel.this, "GitHub 项目",
                        "无法打开浏览器，请复制链接访问", AppDialogs.Kind.INFO, address);
            }
        }.execute();
    }
}
