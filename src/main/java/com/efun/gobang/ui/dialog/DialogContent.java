package com.efun.gobang.ui.dialog;

import com.efun.gobang.ui.base.UiColors;
import com.efun.gobang.ui.base.VectorIcon;
import java.awt.*;
import java.awt.event.ActionEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** 弹窗内容：背景在打开时确定，正文布局与右上角关闭按钮相互独立。 */
class DialogContent extends DialogStyle {
    private final JPanel main;
    private final JButton accept;
    private final JButton cancel;
    private final JButton close;
    private final JTextArea body;
    private final JScrollPane bodyScroll;

    DialogContent(String title, String message, AppDialogs.Kind kind, AppDialogs.Action action,
                  String acceptText, String cancelText, JComponent extra,
                  Runnable acceptAction, Runnable cancelAction) {
        this(title, message, kind, action, acceptText, cancelText, extra,
                acceptAction, cancelAction, currentBackground());
    }

    DialogContent(String title, String message, AppDialogs.Kind kind, AppDialogs.Action action,
                  String acceptText, String cancelText, JComponent extra,
                  Runnable acceptAction, Runnable cancelAction, String backgroundPath) {
        super(null, backgroundPath);
        Font font = new Font(Font.DIALOG, Font.PLAIN, 14);
        main = new JPanel(new BorderLayout(0, 18));
        main.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setFont(font.deriveFont(Font.BOLD, 16));
        heading.setForeground(UiColors.NORMAL);
        heading.setIcon(titleIcon(kind, action));
        heading.setIconTextGap(10);
        // 标题区预留独立关闭控件的空间。
        heading.setBorder(new EmptyBorder(0, 0, 0, 24));
        main.add(heading, BorderLayout.NORTH);
        body = new JTextArea(message);
        body.setFont(font);
        body.setForeground(UiColors.NORMAL);
        body.setOpaque(false);
        body.setEditable(false);
        body.setFocusable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        bodyScroll = new JScrollPane(body);
        bodyScroll.setBorder(null);
        bodyScroll.setOpaque(false);
        bodyScroll.getViewport().setOpaque(false);
        bodyScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(bodyScroll, BorderLayout.CENTER);
        if (extra != null) {
            extra.setFont(font);
            center.add(extra, BorderLayout.SOUTH);
        }
        main.add(center, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        cancel = cancelText == null ? null : button(cancelText, false, false, cancelAction);
        if (cancel != null) buttons.add(cancel);
        accept = button(acceptText, true, action != null && action.danger, acceptAction);
        buttons.add(accept);
        main.add(buttons, BorderLayout.SOUTH);
        close = DialogStyle.closeButton(cancelAction);
        // 先加入关闭控件，保证其处于绘制及命中测试的最上层。
        add(close);
        add(main);
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ESCAPE"), "cancel");
        getActionMap().put("cancel", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { cancelAction.run(); }
        });
    }

    static VectorIcon titleIcon(AppDialogs.Kind kind, AppDialogs.Action action) {
        if (action != null) return new VectorIcon(action.glyph,
                action.danger ? DANGER : UiColors.NORMAL, 24);
        return new VectorIcon(switch (kind) {
            case INFO -> VectorIcon.Glyph.INFO;
            case WARNING -> VectorIcon.Glyph.WARNING;
            case ERROR -> VectorIcon.Glyph.ERROR;
        }, switch (kind) {
            case INFO -> UiColors.HOVER;
            case WARNING -> new Color(0xBF7B14);
            case ERROR -> new Color(0xC64141);
        }, 24);
    }

    JButton initialFocus() { return cancel == null ? accept : cancel; }
    JButton closeButton() { return close; }

    @Override public Dimension getPreferredSize() {
        Dimension size = main.getPreferredSize();
        return new Dimension(Math.max(380, size.width + 48), size.height + 48);
    }

    @Override public void doLayout() {
        main.setBounds(24, 24, Math.max(0, getWidth() - 48), Math.max(0, getHeight() - 48));
        close.setBounds(getWidth() - 38, 10, 28, 28);
    }

    void limitBody(int width, int maxHeight) {
        body.setSize(width, Short.MAX_VALUE);
        int height = Math.min(maxHeight, body.getPreferredSize().height);
        bodyScroll.setPreferredSize(new Dimension(width, height));
    }

}
