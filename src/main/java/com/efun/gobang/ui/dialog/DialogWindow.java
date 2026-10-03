package com.efun.gobang.ui.dialog;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.*;

/** 两类弹窗共用的窗口生命周期和屏幕定位。 */
class DialogWindow extends JDialog {
    private final Component previousFocus;

    DialogWindow(Component parent, String title) {
        super(parent instanceof Window window ? window : parent == null ? null : SwingUtilities.getWindowAncestor(parent),
                Dialog.ModalityType.APPLICATION_MODAL);
        previousFocus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        setTitle(title);
        setUndecorated(true);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setResizable(false);
        if (getGraphicsConfiguration().getDevice().isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT)) {
            setBackground(new Color(0, 0, 0, 0));
        }
    }

    Rectangle usableBounds() {
        Rectangle usable = new Rectangle(getGraphicsConfiguration().getBounds());
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        usable.x += insets.left;
        usable.y += insets.top;
        usable.width -= insets.left + insets.right;
        usable.height -= insets.top + insets.bottom;
        return usable;
    }

    void fitAndCenter(int width, int height) {
        Rectangle usable = usableBounds();
        setSize(Math.min(width, usable.width), Math.min(height, usable.height));
        setLocationRelativeTo(getOwner());
        setLocation(Math.max(usable.x, Math.min(getX(), usable.x + usable.width - getWidth())),
                Math.max(usable.y, Math.min(getY(), usable.y + usable.height - getHeight())));
    }

    void showModal(Component initialFocus) {
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { dispose(); }
            @Override public void windowOpened(WindowEvent e) { initialFocus.requestFocusInWindow(); }
        });
        try { setVisible(true); }
        finally {
            dispose();
            if (previousFocus != null && previousFocus.isShowing()) previousFocus.requestFocusInWindow();
        }
    }
}
