package com.efun.gobang.ui.popwin.style;

import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.base.SidebarBackgroundPanel;
import com.efun.gobang.ui.factory.ComponentFactory;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.BorderFactory;

/** 主窗口内的设置侧栏。 */
public class SettingWindow extends SidebarBackgroundPanel {
    public static final int WIDTH = 176;

    public SettingWindow() {
        super(false, ViewConst.IMGS_BG[GlobalParams.bgId]);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(0xD9DDD5)));
        setPreferredSize(new Dimension(WIDTH, ViewConst.GOBANG_HEIGHT));
        add(new SettingPanel(), BorderLayout.CENTER);
        setVisible(false);
    }

    public void open() {
        if (isVisible()) return;
        setVisible(true);
        ComponentFactory.getGobang().refreshSidebars();
    }

    public void close() {
        if (!isVisible()) return;
        setVisible(false);
        ComponentFactory.getGobang().refreshSidebars();
    }
}
