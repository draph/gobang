package com.efun.gobang.animation;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.ui.ResultArt;
import com.efun.gobang.ui.factory.ComponentFactory;

import javax.swing.Timer;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 终局连线标记：获胜的整段棋子逐子泛起朱砂光晕（不区分胜负，统一用胜利红），
 * 点亮后柔和脉冲一次，再定格为静态光晕保留到下一局。
 * 由 ResultStampAnimation 在中央大印开始淡出时触发 begin()，避免高亮被大印遮挡；
 * 导入终局棋谱、退出复盘时用 showStatic() 直接定格。
 */
public final class WinLineAnimation {

    /** 相邻棋子的点亮间隔 */
    private static final long STEP_MS = 110;
    /** 单个光晕的绽放时长 */
    private static final long GLOW_MS = 220;
    /** 全部点亮后的收尾脉冲时长 */
    private static final long PULSE_MS = 520;
    /** 脉冲后回落到静态的时长 */
    private static final long SETTLE_MS = 400;

    /** 光晕外半径 / 内透明半径（棋子放大后实心半径约 15.8px，光晕自棋子外沿散开） */
    private static final float HALO_RADIUS = 26f;
    private static final float HALO_INNER = 16f;
    /** 光晕径向渐变：中心透明，棋子外沿最浓，向外散开 */
    private static final float[] HALO_FRACTIONS = {0f, HALO_INNER / HALO_RADIUS, 1f};

    /** 点亮峰值 / 静态保留的不透明度 */
    private static final float HALO_SWEEP_ALPHA = 0.36f;
    private static final float HALO_STATIC_ALPHA = 0.22f;

    private static final Timer TIMER = new Timer(16, e -> tick());

    private enum Mode { IDLE, ARMED, SWEEPING, STATIC }

    private static Mode mode = Mode.IDLE;
    private static List<Point> line = Collections.emptyList();
    private static long startNanos;

    private WinLineAnimation() {
    }

    /**
     * 判胜时登记连线，等待大印淡出后再点亮
     */
    public static void prepare(List<Point> winLine) {
        cancel();
        if (winLine == null || winLine.isEmpty()) {
            return;
        }
        line = new ArrayList<>(winLine);
        mode = Mode.ARMED;
    }

    /**
     * 大印开始淡出时启动逐子点亮
     */
    public static void begin() {
        if (mode != Mode.ARMED) {
            return;
        }
        mode = Mode.SWEEPING;
        startNanos = System.nanoTime();
        TIMER.start();
        repaintBoard();
    }

    /**
     * 直接定格显示（导入终局棋谱、退出复盘时调用）
     */
    public static void showStatic(List<Point> winLine) {
        cancel();
        if (winLine == null || winLine.isEmpty()) {
            return;
        }
        line = new ArrayList<>(winLine);
        mode = Mode.STATIC;
        repaintBoard();
    }

    /**
     * 清除连线标记并停止动画（新局、切模式、进入复盘时调用）
     */
    public static void cancel() {
        boolean had = mode != Mode.IDLE;
        mode = Mode.IDLE;
        line = Collections.emptyList();
        TIMER.stop();
        if (had) {
            repaintBoard();
        }
    }

    /**
     * 由棋盘组件在绘制完棋子后调用，把当前帧叠加在棋盘上
     */
    public static void paintOverlay(Graphics2D g, int width, int height) {
        if (mode == Mode.IDLE || mode == Mode.ARMED || line.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        setup(g2);
        long t = mode == Mode.SWEEPING ? elapsed() : Long.MAX_VALUE;
        long sweepEnd = (long) (line.size() - 1) * STEP_MS + GLOW_MS;
        for (int i = 0; i < line.size(); i++) {
            float appear = mode == Mode.STATIC ? 1f
                    : Math.max(0f, Math.min(1f, (t - i * (float) STEP_MS) / GLOW_MS));
            if (appear <= 0f) {
                continue;
            }
            appear = 1 - (1 - appear) * (1 - appear) * (1 - appear);
            Point p = line.get(i);
            // 内部坐标 x 为网格行（像素 Y）、y 为网格列（像素 X），此处需转置映射
            float cx = GameConst.CHESSBOARD_MARK_SIZE + p.y * GameConst.CHESS_SIZE + GameConst.CHESS_SIZE / 2f;
            float cy = GameConst.CHESSBOARD_MARK_SIZE + p.x * GameConst.CHESS_SIZE + GameConst.CHESS_SIZE / 2f;
            paintGlow(g2, cx, cy, haloAlphaAt(t, sweepEnd, appear), 0.62f + 0.38f * appear);
        }
        g2.dispose();
    }

    /**
     * 当前帧的光晕不透明度：点亮 → 脉冲 → 回落到静态
     */
    private static float haloAlphaAt(long t, long sweepEnd, float appear) {
        float halo = HALO_SWEEP_ALPHA * appear;
        if (t > sweepEnd) {
            float q = (t - sweepEnd) / (float) PULSE_MS;
            if (q < 1f) {
                halo *= 1 + (float) Math.sin(Math.PI * q) * 0.35f;
            } else {
                float s = Math.min(1f, (t - sweepEnd - PULSE_MS) / (float) SETTLE_MS);
                float ease = s * s * (3 - 2 * s);
                halo += (HALO_STATIC_ALPHA - halo) * ease;
            }
        }
        return Math.min(1f, halo);
    }

    /** 单子：以棋子外沿为峰值的柔和朱砂光晕 */
    private static void paintGlow(Graphics2D g, float cx, float cy, float alpha, float scale) {
        if (alpha <= 0.004f) {
            return;
        }
        Color ink = ResultArt.CINNABAR;
        float radius = HALO_RADIUS * scale;
        g.setPaint(new RadialGradientPaint(cx, cy, radius, HALO_FRACTIONS,
                new Color[]{withAlpha(ink, 0), withAlpha(ink, alpha), withAlpha(ink, 0)}));
        g.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));
    }

    private static void tick() {
        if (mode != Mode.SWEEPING) {
            TIMER.stop();
            return;
        }
        long t = elapsed();
        long sweepEnd = (long) (line.size() - 1) * STEP_MS + GLOW_MS;
        if (t >= sweepEnd + PULSE_MS + SETTLE_MS) {
            mode = Mode.STATIC;
            TIMER.stop();
        }
        repaintBoard();
    }

    private static long elapsed() {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    private static Color withAlpha(Color c, float alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(),
                Math.max(0, Math.min(255, Math.round(alpha * 255))));
    }

    private static void repaintBoard() {
        try {
            ComponentFactory.getChessBoardFull().repaint();
        } catch (Exception e) {
        }
    }

    private static void setup(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
}
