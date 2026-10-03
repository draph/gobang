package com.efun.gobang.ui;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.util.Resource;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 对局结果的绘制工具：棋盘随形大印、溅墨与双方信息区的单字随形印。
 * 大印和小印共用随形轮廓、溅墨、印色与字体。
 */
public final class ResultArt {

    /** 朱砂 */
    public static final Color CINNABAR = new Color(0xA8, 0x32, 0x2A);
    /** 墨青（负局） */
    public static final Color INK_BLUE = new Color(0x46, 0x54, 0x5C);
    /** 灰褐（平局） */
    public static final Color INK_DRAW = new Color(0x78, 0x69, 0x59);

    /** 印内文字字号 */
    public static final float SEAL_TEXT_SIZE = 14f;
    /** 印内竖排文字的行距 */
    private static final int CHAR_SPACING = 16;

    /** 溅墨贴图的逻辑尺寸（贴图为 4 倍精度） */
    public static final int SPLAT_W = 120;
    public static final int SPLAT_H = 160;

    /** 左栏常驻印与溅墨的缩放 */
    public static final float LEFT_SEAL_SCALE = 1.3f;
    public static final float LEFT_SPLAT_SCALE = 1.25f;
    /** 棋盘盖章的缩放 */
    public static final float BOARD_SEAL_SCALE = 3.0f;
    public static final float BOARD_SPLAT_SCALE = 2.9f;

    private static final String SPLAT_PATH = "image/splat.png";
    private static final String SOUND_WIN = ViewConst.SOUNDPATH + "result-win.wav";
    private static final String SOUND_LOSE = ViewConst.SOUNDPATH + "result-lose.wav";

    private static final Font KAI = resolveKaiFont();
    private static final Map<Color, Image> SPLAT_TINTS = new HashMap<>();
    private static Shape sealShape;
    private static Image splatImage;

    private ResultArt() {
    }

    // ---------- 状态 ----------

    /** 当前对局结果文案：人机按"你"、双人按黑/白方 */
    public static String outcomeText() {
        ChessRecord record = ChessRecord.getInstance();
        int winner = record.getWinner();
        if (winner == GameConst.CHESS_NULL) {
            return record.getStatus() == GameConst.STATE_END && record.getChessSum() >= 15 * 15
                    ? "平局" : "";
        }
        if (record.getMode() == GameConst.MODE_AI) {
            return winner == record.getPlayerSide() ? "你赢了" : "你输了";
        }
        return winner == GameConst.CHESS_BLACK ? "黑方胜" : "白方胜";
    }

    /** 结束音效：平局与人机负局用低沉下行，其余用上行胜音 */
    public static String outcomeSound() {
        return sealInk() == INK_BLUE || sealInk() == INK_DRAW ? SOUND_LOSE : SOUND_WIN;
    }

    /** 印面与溅墨颜色：平局灰褐、人机负局墨青，其余朱砂 */
    public static Color sealInk() {
        ChessRecord record = ChessRecord.getInstance();
        if ("平局".equals(outcomeText())) {
            return INK_DRAW;
        }
        if (record.getMode() == GameConst.MODE_AI && record.getWinner() != record.getPlayerSide()) {
            return INK_BLUE;
        }
        return CINNABAR;
    }

    // ---------- 几何 ----------

    /** 印章轮廓，包含三处缺口 */
    public static Shape sealShape() {
        if (sealShape == null) {
            double[][] points = {
                {0, -27}, {9, -24}, {13, -14}, {11, -2}, {14, 10}, {9, 22}, {0, 27},
                {-9, 24}, {-14, 12}, {-12, 0}, {-14, -12}, {-9, -23}
            };
            double[][] notches = {{12.5, -19, 2.6}, {-13.5, 5, 2.4}, {6, 26.5, 2.2}};
            Area area = new Area(catmullRom(points));
            for (double[] notch : notches) {
                area.subtract(new Area(new Ellipse2D.Double(
                        notch[0] - notch[2], notch[1] - notch[2], notch[2] * 2, notch[2] * 2)));
            }
            sealShape = area;
        }
        return sealShape;
    }

    private static Path2D catmullRom(double[][] pts) {
        Path2D path = new Path2D.Double();
        int n = pts.length;
        path.moveTo(pts[0][0], pts[0][1]);
        for (int i = 0; i < n; i++) {
            double[] p0 = pts[(i - 1 + n) % n];
            double[] p1 = pts[i];
            double[] p2 = pts[(i + 1) % n];
            double[] p3 = pts[(i + 2) % n];
            double c1x = p1[0] + (p2[0] - p0[0]) / 6.0;
            double c1y = p1[1] + (p2[1] - p0[1]) / 6.0;
            double c2x = p2[0] - (p3[0] - p1[0]) / 6.0;
            double c2y = p2[1] - (p3[1] - p1[1]) / 6.0;
            path.curveTo(c1x, c1y, c2x, c2y, p2[0], p2[1]);
        }
        path.closePath();
        return path;
    }

    // ---------- 静态结果 ----------

    /** 常驻结果：溅墨 + 实心随形印 + 白字；alphaK 支持左栏落印淡入 */
    public static void paintResult(Graphics2D g, float cx, float cy, float alphaK) {
        int alpha = Math.round(255 * Math.max(0f, Math.min(1f, alphaK)));
        paintSplat(g, cx, cy, LEFT_SPLAT_SCALE, alpha);
        paintSeal(g, cx, cy, LEFT_SEAL_SCALE, alpha, Color.WHITE);
    }

    /** 绘制双方信息区的单字印章；progress 控制出现时的缩放和透明度。 */
    public static void paintPlayerSeal(Graphics2D g, float cx, float cy, String text, float progress) {
        Graphics2D g2 = (Graphics2D) g.create();
        setup(g2);
        g2.translate(cx, cy);
        float scale = 0.75f * (1.08f - 0.08f * progress);
        g2.scale(scale, scale);
        int alpha = Math.round(255 * Math.min(1f, Math.max(0f, progress) / 0.6f));
        Color ink = "胜".equals(text) ? CINNABAR : "负".equals(text) ? INK_BLUE : INK_DRAW;
        paintSplat(g2, 0, 0, LEFT_SPLAT_SCALE, alpha, ink);
        paintSeal(g2, 0, 0, LEFT_SEAL_SCALE, alpha, Color.WHITE, text, ink, 22f);
        g2.dispose();
    }

    /** 实心印章 + 白文；scale 统一缩放轮廓与文字，alpha 控制整体浓淡 */
    public static void paintSeal(Graphics2D g, float cx, float cy, float scale, int alpha, Color charColor) {
        paintSeal(g, cx, cy, scale, alpha, charColor, outcomeText(), sealInk(), SEAL_TEXT_SIZE);
    }

    private static void paintSeal(Graphics2D g, float cx, float cy, float scale, int alpha,
                                  Color charColor, String text, Color ink, float textSize) {
        Graphics2D g2 = (Graphics2D) g.create();
        setup(g2);
        g2.translate(cx, cy);
        g2.scale(scale, scale);
        Shape shape = sealShape();
        g2.setColor(new Color(60, 40, 30, Math.round(30 * alpha / 255f)));
        g2.translate(0.6, 1.0);
        g2.fill(shape);
        g2.translate(-0.6, -1.0);
        g2.setColor(withAlpha(ink, alpha));
        g2.fill(shape);

        Font font = KAI.deriveFont(textSize);
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < text.length(); i++) {
            String ch = text.substring(i, i + 1);
            float x = -fm.stringWidth(ch) / 2f;
            float baseline = (i - (text.length() - 1) / 2f) * CHAR_SPACING
                    + (fm.getAscent() - fm.getDescent()) / 2f;
            drawBold(g2, ch, x, baseline, font, withAlpha(charColor, alpha), 0.25f);
        }
        g2.dispose();
    }

    /** 溅墨贴图（scale/alpha 供盖章动画使用），按当前印色着色 */
    public static void paintSplat(Graphics2D g, float cx, float cy, float scale, int alpha) {
        paintSplat(g, cx, cy, scale, alpha, sealInk());
    }

    private static void paintSplat(Graphics2D g, float cx, float cy, float scale, int alpha, Color ink) {
        Image img = splatFor(ink);
        if (img == null || alpha <= 0) {
            return;
        }
        int w = Math.round(SPLAT_W * scale);
        int h = Math.round(SPLAT_H * scale);
        Graphics2D g2 = (Graphics2D) g.create();
        setup(g2);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha / 255f)));
        g2.drawImage(img, Math.round(cx - w / 2f), Math.round(cy - h / 2f), w, h, null);
        g2.dispose();
    }

    // ---------- 工具 ----------

    private static void drawBold(Graphics2D g, String text, float x, float baseline, Font font,
                                 Color color, float stroke) {
        FontRenderContext frc = g.getFontRenderContext();
        GlyphVector gv = font.createGlyphVector(frc, text);
        Shape outline = gv.getOutline(x, baseline);
        g.setColor(color);
        g.fill(outline);
        if (stroke > 0) {
            g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(outline);
        }
    }

    private static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    private static Image splatImage() {
        if (splatImage == null) {
            try {
                splatImage = new javax.swing.ImageIcon(Resource.class.getClassLoader().getResource(SPLAT_PATH)).getImage();
            } catch (Exception e) {
                splatImage = null;
            }
        }
        return splatImage;
    }

    private static Image splatFor(Color ink) {
        Image src = splatImage();
        if (src == null || CINNABAR.equals(ink)) {
            return src;
        }
        synchronized (SPLAT_TINTS) {
            return SPLAT_TINTS.computeIfAbsent(ink, color -> tint(src, color));
        }
    }

    private static Image tint(Image src, Color color) {
        int w = src.getWidth(null);
        int h = src.getHeight(null);
        if (w <= 0 || h <= 0) {
            return src;
        }
        BufferedImage buf = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = buf.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.setComposite(AlphaComposite.SrcAtop);
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return buf;
    }

    private static Font resolveKaiFont() {
        String[] candidates = {"行楷-简", "Xingkai SC", "楷体-简", "Kaiti SC", "STKaiti", "华文楷体", "宋体-简", "STSong"};
        Set<String> families = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String name : candidates) {
            if (!families.contains(name)) {
                continue;
            }
            Font font = new Font(name, Font.PLAIN, 14);
            if (font.canDisplay('你') && font.canDisplay('赢')) {
                return font;
            }
        }
        return new Font(Font.SERIF, Font.PLAIN, 14);
    }

    private static void setup(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
}
