package com.efun.gobang.animation;

import com.efun.gobang.media.Audio;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.LeftPanel;
import com.efun.gobang.ui.ResultArt;
import com.efun.gobang.ui.factory.ComponentFactory;

import javax.swing.Timer;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.util.HashMap;
import java.util.Map;

/**
 * 对局结束动效：大印在棋盘中央用 100ms 落下，落印时播放音效并显示溅墨。
 * 落印后停留 2.4 秒，再用 220ms 淡出；开始淡出时显示左栏小印。
 * 动画叠加在棋盘组件上绘制。
 */
public final class ResultStampAnimation {

    private static final Map<String, Audio> SOUND_CACHE = new HashMap<>();

    /** 落印时长（首帧即全不透明，位移使用三次缓动） */
    private static final long PRESS_MS = 100;
    /** 落点起始高度、倾角与放大比例 */
    private static final float PRESS_OFFSET_Y = 20f;
    private static final float PRESS_ROT = -9f;
    private static final float PRESS_SCALE_EXTRA = 0.08f;
    /** 着印时刻 */
    private static final long IMPACT = PRESS_MS;
    private static final long SPLAT_ALPHA_MS = 60;
    private static final long SPLAT_GROW_MS = 130;
    /** 压扁阶段时长；后续回弹持续该值的 0.7 倍 */
    private static final long SQUASH_MS = 110;
    /** 大印停留后开始淡出、左栏小印出现的时刻 */
    private static final long HOLD_END = IMPACT + 2400;
    private static final long FADE_MS = 220;
    private static final long END = HOLD_END + FADE_MS;

    private static final Timer TIMER = new Timer(16, e -> tick());

    private static boolean active;
    private static long startNanos;
    private static Audio sound;
    private static boolean soundPlayed;
    private static boolean revealed;

    private ResultStampAnimation() {
    }

    /**
     * 播放结束动效；会先取消上一次未播完的动画
     */
    public static void play() {
        cancel();
        active = true;
        startNanos = System.nanoTime();
        soundPlayed = false;
        revealed = false;
        sound = GlobalParams.sound ? SOUND_CACHE.computeIfAbsent(ResultArt.outcomeSound(), Audio::new) : null;
        TIMER.start();
        repaintBoard();
    }

    /**
     * 取消动效（新局、切模式、导入棋局时调用），并让左栏按当前状态刷新
     */
    public static void cancel() {
        if (!active) {
            return;
        }
        finish();
        LeftPanel left = ComponentFactory.getLeftPanel();
        if (left != null) {
            left.revealResult();
        }
    }

    /**
     * 由棋盘组件在绘制完棋子后调用，把当前帧叠加在棋盘上
     */
    public static void paintOverlay(Graphics2D g, int width, int height) {
        if (!active) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        setup(g2);
        paintFrame(g2, elapsed(), new Point(width / 2, height / 2));
        g2.dispose();
    }

    /**
     * 按动画开始后的毫秒数绘制一帧，供棋盘绘制和离屏检查使用
     */
    public static void paintFrame(Graphics2D g, long t, Point center) {
        float fade = t <= HOLD_END ? 1f
                : Math.max(0f, 1f - (t - HOLD_END) / (float) FADE_MS);
        int sealAlpha = Math.round(255 * fade);

        float press = Math.min(1f, t / (float) PRESS_MS);
        float ease = press * press * press;
        float offsetY = PRESS_OFFSET_Y * (1 - ease);
        float rot = PRESS_ROT * (1 - ease);
        float scale = 1 + PRESS_SCALE_EXTRA * (1 - ease);

        float squash = 0f;
        if (t > IMPACT) {
            float q = (t - IMPACT) / (float) SQUASH_MS;
            if (q <= 1f) {
                squash = (float) (Math.sin(Math.PI * q) * 0.10);
            } else if (q <= 1.7f) {
                squash = (float) (-Math.sin(Math.PI * (q - 1f) / 0.7f) * 0.035);
            }
        }

        if (t >= IMPACT) {
            float grow = Math.min(1f, (t - IMPACT) / (float) SPLAT_GROW_MS);
            float alphaRamp = Math.min(1f, (t - IMPACT) / (float) SPLAT_ALPHA_MS);
            float eased = 1 - (1 - grow) * (1 - grow) * (1 - grow);
            float splatScale = ResultArt.BOARD_SPLAT_SCALE * (0.78f + 0.22f * eased);
            ResultArt.paintSplat(g, center.x, center.y, splatScale, Math.round(255 * alphaRamp * fade));
        }

        Graphics2D gs = (Graphics2D) g.create();
        gs.translate(center.x, center.y + offsetY);
        gs.rotate(Math.toRadians(rot));
        gs.scale(scale * (1 + squash), scale * (1 - squash));
        ResultArt.paintSeal(gs, 0, 0, ResultArt.BOARD_SEAL_SCALE, sealAlpha, Color.WHITE);
        gs.dispose();
    }

    private static void tick() {
        if (!active) {
            TIMER.stop();
            return;
        }
        long t = elapsed();
        if (!soundPlayed && t >= IMPACT) {
            soundPlayed = true;
            if (sound != null) {
                sound.play();
            }
        }
        if (!revealed && t >= HOLD_END) {
            revealed = true;
            WinLineAnimation.begin();
            LeftPanel left = ComponentFactory.getLeftPanel();
            if (left != null) {
                left.revealResult();
            }
        }
        if (t >= END) {
            finish();
        }
        repaintBoard();
    }

    private static void finish() {
        active = false;
        TIMER.stop();
        if (sound != null && soundPlayed) {
            sound.stop();
        }
    }

    private static long elapsed() {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    private static void repaintBoard() {
        try {
            ComponentFactory.getChessBoardFull().repaint();
        } catch (Exception e) {
        }
    }

    private static void setup(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
}
