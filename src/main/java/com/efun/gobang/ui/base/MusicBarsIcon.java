package com.efun.gobang.ui.base;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;

import javax.swing.Icon;
import javax.swing.Timer;

/**
 * 跳动旋律图标：底部对齐的圆角竖条，随音乐振幅起伏，用于表示当前正在播放。
 */
public class MusicBarsIcon implements Icon, TintableIcon {

    /** 常态颜色，与标题栏图标一致 */
    public static final Color COLOR_NORMAL = UiColors.NORMAL;
    /** 悬停颜色，与标题栏高亮色一致 */
    public static final Color COLOR_HOVER = UiColors.HOVER;

    private static final int BAR_COUNT = 4;
    private static final int BAR_GAP = 2;
    private static final int MIN_BAR_HEIGHT = 3;
    private static final int FRAME_INTERVAL = 110;
    /** 无振幅信号时保留的基础起伏，避免静音段完全静止 */
    private static final double IDLE_AMPLITUDE = 0.18;
    /** 每根竖条独立的速度与相位，形成均衡器效果 */
    private static final double[] SPEEDS = { 1.0, 1.45, 0.85, 1.25 };
    private static final double[] PHASES = { 0.0, 1.7, 3.1, 4.6 };

    private final int width;
    private final int height;
    private final double[] barValues = new double[BAR_COUNT];
    private final Timer timer;

    private Supplier<Float> levelSupplier;
    private Component target;
    private Color color = COLOR_NORMAL;
    private double phase;
    private float level;
    private boolean started;

    public MusicBarsIcon(int width, int height) {
        this.width = width;
        this.height = height;
        for (int i = 0; i < BAR_COUNT; i++) {
            barValues[i] = 0.35;
        }
        timer = new Timer(FRAME_INTERVAL, e -> nextFrame());
        timer.setCoalesce(true);
    }

    /** 注入振幅来源（0~1），为空时仅做模拟起伏 */
    public void setLevelSupplier(Supplier<Float> levelSupplier) {
        this.levelSupplier = levelSupplier;
    }

    @Override
    public void setColor(Color color) {
        if (color == null ? this.color != null : !color.equals(this.color)) {
            this.color = color;
            repaintTarget();
        }
    }

    /** 开始跳动 */
    public void start() {
        if (started) {
            return;
        }
        started = true;
        nextFrame();
        timer.start();
    }

    /** 停止跳动 */
    public void stop() {
        started = false;
        timer.stop();
    }

    @Override
    public int getIconWidth() {
        return width;
    }

    @Override
    public int getIconHeight() {
        return height;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        target = c;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(color);
        double barWidth = (width - (BAR_COUNT - 1) * (double) BAR_GAP) / BAR_COUNT;
        double baseY = y + height;
        for (int i = 0; i < BAR_COUNT; i++) {
            double barHeight = MIN_BAR_HEIGHT + (height - MIN_BAR_HEIGHT) * barValues[i];
            double barX = x + i * (barWidth + BAR_GAP);
            g2.fill(new RoundRectangle2D.Double(barX, baseY - barHeight, barWidth, barHeight, barWidth, barWidth));
        }
        g2.dispose();
    }

    /** 推进一帧：平滑振幅并更新各竖条高度 */
    private void nextFrame() {
        phase += 0.62;
        float raw = levelSupplier == null ? 0f : levelSupplier.get();
        raw = Math.max(0f, Math.min(1f, raw));
        level += (raw - level) * (raw > level ? 0.65f : 0.25f);
        double amplitude = IDLE_AMPLITUDE + (1 - IDLE_AMPLITUDE) * level;
        for (int i = 0; i < BAR_COUNT; i++) {
            double wave = 0.5 + 0.5 * Math.sin(phase * SPEEDS[i] + PHASES[i]);
            double sway = 0.5 + 0.5 * Math.sin(phase * SPEEDS[i] * 0.5 + PHASES[i]);
            barValues[i] = (0.55 * wave + 0.45 * sway) * amplitude;
        }
        repaintTarget();
    }

    private void repaintTarget() {
        Component c = target;
        if (c != null && c.isShowing()) {
            c.repaint();
        }
    }
}
