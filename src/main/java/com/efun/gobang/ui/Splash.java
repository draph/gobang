package com.efun.gobang.ui;

import com.efun.gobang.ui.constant.ViewConst;
import java.awt.BorderLayout;
import java.awt.Container;
import java.io.File;

import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JWindow;

import com.efun.gobang.app.AppContext;
import com.efun.gobang.config.ChessConfig;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.factory.ComponentFactory;
import com.efun.gobang.util.Resource;

@SuppressWarnings("serial")
public class Splash extends JWindow {
    private final int WIDTH = 360;
    private final int HEIGHT = 270;
    private JLabel iconLab = null;
    private JLabel txtLab = null;

    public Splash() {
        createSplashFrame();
        startSplash();
        startLoading();
    }

    private void createSplashFrame() {
        iconLab = new JLabel();
        txtLab = new JLabel();
        ImageIcon splashImageIcon = Resource.getImage(ViewConst.IMG_LOADING);
        iconLab.setIcon(splashImageIcon);
        txtLab.setFont(ViewConst.FONT_LOADING);
        Container c = getContentPane();
        c.setLayout(new BorderLayout());
        c.add(iconLab, "Center");
        c.add(txtLab, "South");
        // 等待图片加载完成，获取实际尺寸
        while (splashImageIcon.getImage().getWidth(this) == -1) {
            try { Thread.sleep(10); } catch (InterruptedException e) {}
        }
        int imgW = splashImageIcon.getImage().getWidth(this);
        int imgH = splashImageIcon.getImage().getHeight(this);
        setBounds((ViewConst.WIDTH - imgW) / 2, (ViewConst.HEIGHT - imgH) / 2, imgW, imgH);
    }

    private void startSplash() {
        setAlwaysOnTop(true);
        setVisible(true);
    }

    private void startLoading() {
        new Thread() {
            public void run() {
                // 加载资源文件
                setLoadMsg("加载资源文件...");
                GlobalParams.musicList = findMusic(new File(ViewConst.MUSICPATH));

                // 配置文件
                setLoadMsg("读取配置信息...");
                ChessConfig cc = ChessConfig.getInstance();
                if (!cc.loadConfig()) {
                    setLoadMsg("无法加载配置信息,启动失败");
                    try { Thread.sleep(3000); } catch (InterruptedException e) {}
                    System.exit(0);
                    return;
                } else {
                    GlobalParams.paramsMapping(cc);
                }

                // 初始化应用上下文（依赖注入）
                setLoadMsg("正在初始化应用...");
                // 资源读取在后台，所有 Swing 组件都在 EDT 创建。

                // 资源读取后再等待 1.5 秒，让启动画面停留片刻。
                try { Thread.sleep(1500); } catch (InterruptedException e) {}

                // 主界面在 Splash 最小停留时间之后才显示
                setLoadMsg("正在创建程序界面...");
                javax.swing.SwingUtilities.invokeLater(() -> {
                    AppContext.getInstance().init();
                    GobangFrame frame = new GobangFrame();
                    frame.showGobang();
                    GlobalParams.startFinished = true;
                    closeSplash();
                });
            }
        }.start();
    }

    static String[] findMusic(File directory) {
        File[] files = directory.listFiles(file -> file.isFile() && file.canRead()
                && file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".mp3"));
        if (files == null) return new String[0];
        return java.util.Arrays.stream(files).map(File::getName).sorted().toArray(String[]::new);
    }

    private void closeSplash() {
        iconLab.removeAll();
        getContentPane().removeAll();
        iconLab = null;
        setVisible(false);
    }

    private void setLoadMsg(String msg) {
        javax.swing.SwingUtilities.invokeLater(() -> txtLab.setText(msg));
    }
}
