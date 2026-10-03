package com.efun.gobang.ui;

import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.base.FullRepaintManager;
import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.ui.factory.ComponentFactory;
import com.efun.gobang.ui.popwin.ChessRecordWindow;
import com.efun.gobang.ui.popwin.style.SettingWindow;
import com.efun.gobang.util.Resource;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JLayeredPane;
import javax.swing.RepaintManager;
import javax.swing.SwingUtilities;

/** 游戏窗口及两侧可折叠面板。中央游戏区域保持 800 × 600。 */
public class GobangFrame extends JFrame {
    private ChessRecordWindow recordPanel;
    private SettingWindow settingPanel;
    private JLayeredPane shell;
    private int gameOffset;

    public GobangFrame() {
        ComponentFactory.setGobang(this);
    }

    public boolean showGobang() {
        createFrame();
        setProperties();
        return true;
    }

    private void createFrame() {
        recordPanel = ComponentFactory.getChessRecordWindow();
        settingPanel = ComponentFactory.getSettingWindow();
        recordPanel.setVisible(GlobalParams.record);
        settingPanel.setVisible(false);

        shell = new JLayeredPane() {
            @Override
            public boolean isOptimizedDrawingEnabled() {
                return false;
            }
        };
        shell.setLayout(null);
        shell.setOpaque(true);
        shell.add(ComponentFactory.getGobangPanel(), JLayeredPane.DEFAULT_LAYER);
        shell.add(recordPanel, JLayeredPane.PALETTE_LAYER);
        shell.add(settingPanel, JLayeredPane.MODAL_LAYER);
        setContentPane(shell);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowIconified(WindowEvent e) {
                closeTransientPanels();
            }

            @Override
            public void windowDeactivated(WindowEvent e) {
                closeTransientPanels();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                TitlePanel titlePanel = ComponentFactory.getTitlePanel();
                if (titlePanel != null) titlePanel.confirmExit();
            }
        });
    }

    private void closeTransientPanels() {
        ComponentFactory.getStyleChangeWindow().close();
        ComponentFactory.getMusicSelectWindow().close();
        ComponentFactory.getDifficultySelectWindow().close();
        ComponentFactory.getModeSelectWindow().close();
    }

    private void setProperties() {
        RepaintManager.setCurrentManager(new FullRepaintManager());
        setIconImage(Resource.getImage(ViewConst.IMG_LOGO).getImage());
        setTitle(ViewConst.TEXT_TITLE);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setResizable(false);
        setUndecorated(true);

        int gameX = (ViewConst.WIDTH - ViewConst.GOBANG_WIDTH) / 2;
        int y = (ViewConst.HEIGHT - ViewConst.GOBANG_HEIGHT) / 2;
        setBounds(gameX, y, ViewConst.GOBANG_WIDTH, ViewConst.GOBANG_HEIGHT);
        refreshSidebars();
        setVisible(true);
    }

    /** 在同一次布局更新中改变外壳尺寸，保持中央游戏画面原尺寸。 */
    public void refreshSidebars() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refreshSidebars);
            return;
        }
        Rectangle screen = getGraphicsConfiguration().getBounds();
        java.awt.Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        int usableWidth = screen.width - insets.left - insets.right;
        if (settingPanel.isVisible() && GlobalParams.record
                && ViewConst.GOBANG_WIDTH + ChessRecordWindow.WIDTH + SettingWindow.WIDTH > usableWidth) {
            recordPanel.setVisible(false);
        } else {
            recordPanel.setVisible(GlobalParams.record);
        }

        int gameX = getX() + gameOffset;
        int left = recordPanel.isVisible() ? ChessRecordWindow.WIDTH : 0;
        int right = settingPanel.isVisible() ? SettingWindow.WIDTH : 0;
        int wantedWidth = ViewConst.GOBANG_WIDTH + left + right;
        boolean overlay = wantedWidth > usableWidth;
        int width = overlay ? ViewConst.GOBANG_WIDTH : wantedWidth;
        int newGameOffset = overlay ? 0 : left;
        int minX = screen.x + insets.left;
        int maxX = screen.x + screen.width - insets.right - width;
        int x = Math.max(minX, Math.min(gameX - newGameOffset, maxX));
        setBounds(x, getY(), width, ViewConst.GOBANG_HEIGHT);
        gameOffset = newGameOffset;

        ComponentFactory.getGobangPanel().setBounds(newGameOffset, 0,
                ViewConst.GOBANG_WIDTH, ViewConst.GOBANG_HEIGHT);
        int top = overlay ? 20 : 0;
        int height = ViewConst.GOBANG_HEIGHT - top;
        recordPanel.setBounds(0, top, ChessRecordWindow.WIDTH, height);
        settingPanel.setBounds(overlay ? width - SettingWindow.WIDTH : newGameOffset + ViewConst.GOBANG_WIDTH,
                top, SettingWindow.WIDTH, height);
        shell.repaint();
    }

    public boolean canShowBothSidebars() {
        Rectangle screen = getGraphicsConfiguration().getBounds();
        java.awt.Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        return screen.width - insets.left - insets.right
                >= ViewConst.GOBANG_WIDTH + ChessRecordWindow.WIDTH + SettingWindow.WIDTH;
    }
}
