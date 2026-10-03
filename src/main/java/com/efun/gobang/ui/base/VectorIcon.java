package com.efun.gobang.ui.base;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

import javax.swing.Icon;

/**
 * 使用 Java2D 绘制图标，并按目标尺寸缩放。
 */
public class VectorIcon implements Icon {

    /** 图标图形 */
    public enum Glyph {
        GEAR, PALETTE, MINIMIZE, CLOSE, MUSIC, MUSIC_OFF, SPEAKER, SPEAKER_OFF,
        PLAY, PAUSE, STOP, FLAG, UNDO, NEXT, REPLAY, SAVE, FOLDER, EXIT, RESTART, SWITCH, INFO, WARNING, ERROR, DIALOG_CLOSE
    }

    /** 所有图形均按 24x24 的坐标系绘制，再缩放到目标尺寸 */
    private static final int GRID = 24;

    private Glyph glyph;
    private Color color;
    private int size;
    private BufferedImage cache;

    public VectorIcon(Glyph glyph, Color color, int size) {
        this.glyph = glyph;
        this.color = color;
        this.size = size;
    }

    public void setGlyph(Glyph glyph) {
        if (this.glyph != glyph) {
            this.glyph = glyph;
            cache = null;
        }
    }

    public void setColor(Color color) {
        if (this.color == null ? color != null : !this.color.equals(color)) {
            this.color = color;
            cache = null;
        }
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        if (cache == null) {
            cache = render();
        }
        g.drawImage(cache, x, y, null);
    }

    private BufferedImage render() {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double scale = size / (double) GRID;
        g.scale(scale, scale);
        g.setColor(color);
        switch (glyph) {
            case GEAR:
                drawGear(g);
                break;
            case PALETTE:
                drawPalette(g);
                break;
            case MINIMIZE:
                drawMinimize(g);
                break;
            case CLOSE:
                drawClose(g);
                break;
            case DIALOG_CLOSE:
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(2, 2, 22, 22));
                g.draw(new Line2D.Double(22, 2, 2, 22));
                break;
            case MUSIC:
                drawMusic(g, false);
                break;
            case MUSIC_OFF:
                drawMusic(g, true);
                break;
            case SPEAKER:
                drawSpeaker(g, false);
                break;
            case SPEAKER_OFF:
                drawSpeaker(g, true);
                break;
            case PLAY:
                drawPlay(g);
                break;
            case PAUSE:
                drawPause(g);
                break;
            case STOP:
                drawStop(g);
                break;
            case FLAG:
                drawFlag(g);
                break;
            case UNDO:
                drawUndo(g);
                break;
            case NEXT:
                drawNext(g);
                break;
            case REPLAY:
                drawReplay(g);
                break;
            case SAVE:
                drawSave(g);
                break;
            case FOLDER:
                drawFolder(g);
                break;
            case EXIT:
                drawExit(g);
                break;
            case RESTART:
                drawRestart(g);
                break;
            case SWITCH:
                drawSwitch(g);
                break;
            case INFO:
            case WARNING:
            case ERROR:
                drawMessage(g, glyph);
                break;
            default:
                break;
        }
        g.dispose();
        return image;
    }

    private void drawExit(Graphics2D g) {
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(10, 4, 4, 4));
        g.draw(new Line2D.Double(4, 4, 4, 20));
        g.draw(new Line2D.Double(4, 20, 10, 20));
        g.draw(new Line2D.Double(9, 12, 21, 12));
        g.draw(new Line2D.Double(17, 8, 21, 12));
        g.draw(new Line2D.Double(21, 12, 17, 16));
    }

    private void drawRestart(Graphics2D g) {
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(4, 4, 16, 16, 135, -300, Arc2D.OPEN));
        g.draw(new Line2D.Double(3, 4, 3, 10));
        g.draw(new Line2D.Double(3, 10, 9, 10));
    }

    private void drawSwitch(Graphics2D g) {
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(4, 7, 20, 7));
        g.draw(new Line2D.Double(16, 3, 20, 7));
        g.draw(new Line2D.Double(20, 7, 16, 11));
        g.draw(new Line2D.Double(20, 17, 4, 17));
        g.draw(new Line2D.Double(8, 13, 4, 17));
        g.draw(new Line2D.Double(4, 17, 8, 21));
    }

    private void drawMessage(Graphics2D g, Glyph type) {
        if (type == Glyph.WARNING) {
            Path2D triangle = new Path2D.Double();
            triangle.moveTo(12, 2); triangle.lineTo(23, 21); triangle.lineTo(1, 21); triangle.closePath();
            g.fill(triangle);
        } else g.fill(new Ellipse2D.Double(1, 1, 22, 22));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (type == Glyph.ERROR) {
            g.draw(new Line2D.Double(8, 8, 16, 16));
            g.draw(new Line2D.Double(16, 8, 8, 16));
        } else if (type == Glyph.INFO) {
            g.fill(new Ellipse2D.Double(11, 6, 2, 2));
            g.draw(new Line2D.Double(12, 11, 12, 17));
        } else {
            g.draw(new Line2D.Double(12, 8, 12, 13));
            g.fill(new Ellipse2D.Double(11, 16, 2, 2));
        }
    }

    /** 齿轮：平顶齿 + 中心圆孔 */
    private void drawGear(Graphics2D g) {
        int teeth = 8;
        double cx = 12;
        double cy = 12;
        double rOuter = 10.2;
        double rInner = 7.4;
        double toothAngle = 2 * Math.PI / teeth;
        double outerHalf = toothAngle * 0.19;
        double innerHalf = toothAngle * 0.34;

        Path2D.Double gear = new Path2D.Double();
        for (int i = 0; i < teeth; i++) {
            double a = i * toothAngle - Math.PI / 2;
            point(gear, cx, cy, a - innerHalf, rInner, i == 0);
            point(gear, cx, cy, a - outerHalf, rOuter, false);
            point(gear, cx, cy, a + outerHalf, rOuter, false);
            point(gear, cx, cy, a + innerHalf, rInner, false);
        }
        gear.closePath();
        g.fill(gear);

        g.setComposite(AlphaComposite.Clear);
        g.fill(new Ellipse2D.Double(cx - 3.1, cy - 3.1, 6.2, 6.2));
        g.setComposite(AlphaComposite.SrcOver);
    }

    private void point(Path2D path, double cx, double cy, double angle, double radius, boolean move) {
        double x = cx + radius * Math.cos(angle);
        double y = cy + radius * Math.sin(angle);
        if (move) {
            path.moveTo(x, y);
        } else {
            path.lineTo(x, y);
        }
    }

    /** 调色盘：盘面 + 拇指孔 + 颜料孔 */
    private void drawPalette(Graphics2D g) {
        g.fill(new Ellipse2D.Double(2.8, 4.0, 18.4, 15.8));
        g.setComposite(AlphaComposite.Clear);
        g.fill(new Ellipse2D.Double(6.4, 14.2, 3.4, 2.8));
        g.fill(new Ellipse2D.Double(8.8, 7.2, 2.6, 2.4));
        g.fill(new Ellipse2D.Double(13.4, 6.4, 2.6, 2.4));
        g.fill(new Ellipse2D.Double(16.8, 9.4, 2.4, 2.2));
        g.setComposite(AlphaComposite.SrcOver);
    }

    private void drawMinimize(Graphics2D g) {
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(6, 12, 18, 12));
    }

    private void drawClose(Graphics2D g) {
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(7, 7, 17, 17));
        g.draw(new Line2D.Double(17, 7, 7, 17));
    }

    /** 音符，off 时叠加斜杠 */
    private void drawMusic(Graphics2D g, boolean off) {
        AffineTransform old = g.getTransform();
        g.rotate(Math.toRadians(-22), 9.2, 17.0);
        g.fill(new Ellipse2D.Double(5.6, 14.0, 7.2, 6.0));
        g.setTransform(old);

        g.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(12.4, 16.6, 12.4, 5.4));

        Path2D.Double flag = new Path2D.Double();
        flag.moveTo(12.4, 5.4);
        flag.curveTo(16.0, 6.0, 18.2, 8.0, 18.4, 11.6);
        flag.curveTo(16.6, 9.2, 14.6, 8.2, 12.4, 8.0);
        flag.closePath();
        g.fill(flag);

        if (off) {
            slash(g);
        }
    }

    /** 喇叭，off 时用叉号表示静音 */
    private void drawSpeaker(Graphics2D g, boolean off) {
        Path2D.Double body = new Path2D.Double();
        body.moveTo(3.4, 9.2);
        body.lineTo(7.6, 9.2);
        body.lineTo(11.8, 4.8);
        body.lineTo(11.8, 19.2);
        body.lineTo(7.6, 14.8);
        body.lineTo(3.4, 14.8);
        body.closePath();
        g.fill(body);

        if (off) {
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(14.8, 9.4, 20.2, 15.2));
            g.draw(new Line2D.Double(20.2, 9.4, 14.8, 15.2));
        } else {
            g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(10.0, 7.2, 6.0, 9.6, -60, 120, Arc2D.OPEN));
            g.draw(new Arc2D.Double(10.2, 4.0, 10.0, 16.0, -60, 120, Arc2D.OPEN));
        }
    }

    /** 开始/继续：实心三角 */
    private void drawPlay(Graphics2D g) {
        Path2D.Double triangle = new Path2D.Double();
        triangle.moveTo(8.0, 5.2);
        triangle.lineTo(19.0, 12.0);
        triangle.lineTo(8.0, 18.8);
        triangle.closePath();
        g.fill(triangle);
    }

    /** 暂停：双竖条 */
    private void drawPause(Graphics2D g) {
        g.fill(new RoundRectangle2D.Double(7.0, 5.4, 3.8, 13.2, 2.6, 2.6));
        g.fill(new RoundRectangle2D.Double(13.2, 5.4, 3.8, 13.2, 2.6, 2.6));
    }

    /** 结束：圆角方块 */
    private void drawStop(Graphics2D g) {
        g.fill(new RoundRectangle2D.Double(6.4, 6.4, 11.2, 11.2, 2.8, 2.8));
    }

    /** 认输：旗杆上的飘旗 */
    private void drawFlag(Graphics2D g) {
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(6.0, 3.8, 6.0, 20.0));
        g.draw(new Line2D.Double(3.8, 20.0, 8.2, 20.0));

        Path2D.Double flag = new Path2D.Double();
        flag.moveTo(6.8, 4.8);
        flag.curveTo(10.5, 3.5, 14.5, 6.5, 19.0, 4.8);
        flag.lineTo(18.0, 11.5);
        flag.curveTo(14.0, 13.0, 10.5, 10.0, 6.8, 11.5);
        flag.closePath();
        g.fill(flag);
    }

    /** 悔棋：逆时针回退弧线与箭头 */
    private void drawUndo(Graphics2D g) {
        double cx = 12.2;
        double cy = 12.4;
        double r = 6.8;
        double endDeg = 165;
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 10, endDeg - 10, Arc2D.OPEN));

        double a = Math.toRadians(endDeg);
        double ex = cx + r * Math.cos(a);
        double ey = cy - r * Math.sin(a);
        double dx = -Math.sin(a);
        double dy = -Math.cos(a);
        double head = 3.6;
        g.draw(new Line2D.Double(ex, ey, ex + rotateX(dx, dy, 38) * head, ey + rotateY(dx, dy, 38) * head));
        g.draw(new Line2D.Double(ex, ey, ex + rotateX(dx, dy, -38) * head, ey + rotateY(dx, dy, -38) * head));
    }

    /** 下一步：顺时针前进弧线与箭头（悔棋图标镜像） */
    private void drawNext(Graphics2D g) {
        double cx = 11.8;
        double cy = 12.4;
        double r = 6.8;
        double endDeg = 15;
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, endDeg + 155, -155, Arc2D.OPEN));

        double a = Math.toRadians(endDeg);
        double ex = cx + r * Math.cos(a);
        double ey = cy - r * Math.sin(a);
        double dx = Math.sin(a);
        double dy = Math.cos(a);
        double head = 3.6;
        g.draw(new Line2D.Double(ex, ey, ex + rotateX(dx, dy, 38) * head, ey + rotateY(dx, dy, 38) * head));
        g.draw(new Line2D.Double(ex, ey, ex + rotateX(dx, dy, -38) * head, ey + rotateY(dx, dy, -38) * head));
    }

    /** 复盘：顺时针环形箭头 */
    private void drawReplay(Graphics2D g) {
        double cx = 12;
        double cy = 12;
        double r = 6.6;
        double endDeg = 70;
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, endDeg, -300, Arc2D.OPEN));

        double a = Math.toRadians(endDeg);
        double ex = cx + r * Math.cos(a);
        double ey = cy - r * Math.sin(a);
        double dx = Math.sin(a);
        double dy = Math.cos(a);
        double head = 3.8;
        g.draw(new Line2D.Double(ex, ey, ex + rotateX(dx, dy, 35) * head, ey + rotateY(dx, dy, 35) * head));
        g.draw(new Line2D.Double(ex, ey, ex + rotateX(dx, dy, -35) * head, ey + rotateY(dx, dy, -35) * head));
    }

    /** 保存：软盘轮廓、滑片与标签 */
    private void drawSave(Graphics2D g) {
        g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Double(4.4, 4.4, 15.2, 15.2, 3.2, 3.2));
        g.fill(new RoundRectangle2D.Double(9.0, 4.4, 6.0, 4.8, 1.2, 1.2));
        g.fill(new RoundRectangle2D.Double(7.6, 13.2, 8.8, 6.4, 1.2, 1.2));
    }

    /** 导入：带标签的文件夹 */
    private void drawFolder(Graphics2D g) {
        g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D.Double folder = new Path2D.Double();
        folder.moveTo(3.2, 18.6);
        folder.lineTo(3.2, 6.0);
        folder.quadTo(3.2, 4.8, 4.4, 4.8);
        folder.lineTo(8.6, 4.8);
        folder.quadTo(9.3, 4.8, 9.7, 5.3);
        folder.lineTo(11.4, 7.6);
        folder.lineTo(19.6, 7.6);
        folder.quadTo(20.8, 7.6, 20.8, 8.8);
        folder.lineTo(20.8, 18.6);
        folder.closePath();
        g.draw(folder);
    }

    private double rotateX(double dx, double dy, double deg) {
        double t = Math.toRadians(deg);
        return dx * Math.cos(t) - dy * Math.sin(t);
    }

    private double rotateY(double dx, double dy, double deg) {
        double t = Math.toRadians(deg);
        return dx * Math.sin(t) + dy * Math.cos(t);
    }

    /** 先沿斜线清出一条空隙，再绘制斜杠 */
    private void slash(Graphics2D g) {
        g.setComposite(AlphaComposite.Clear);
        g.setStroke(new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(18.8, 5.2, 5.2, 18.8));
        g.setComposite(AlphaComposite.SrcOver);
        g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(18.8, 5.2, 5.2, 18.8));
    }
}
