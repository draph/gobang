package com.efun.gobang.ui.popwin;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.record.ChessProperties;
import com.efun.gobang.record.ChessRecord;
import com.efun.gobang.ui.base.CellRenderer;
import com.efun.gobang.ui.base.SidebarBackgroundPanel;
import com.efun.gobang.ui.base.UiColors;
import com.efun.gobang.ui.chessboard.ChessLabel;
import com.efun.gobang.ui.constant.ViewConst;
import com.efun.gobang.ui.factory.ComponentFactory;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.util.ChessUtil;
import com.efun.gobang.util.Resource;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;

/** 棋谱侧栏。保留记录接口，供对局和复盘控制器调用。 */
public class ChessRecordWindow extends SidebarBackgroundPanel {
    public static final int WIDTH = 144;
    private final DefaultListModel<Object[]> model = new DefaultListModel<>();
    private final JList<Object[]> list = new JList<>(model);
    private final ImageIcon blackIcon = Resource.getScaledImage(ViewConst.IMG_BLACK, 17);
    private final ImageIcon whiteIcon = Resource.getScaledImage(ViewConst.IMG_WHITE, 17);

    public ChessRecordWindow() {
        super(true, ViewConst.IMGS_BG[GlobalParams.bgId]);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(0xD9DDD5)));
        setPreferredSize(new Dimension(WIDTH, ViewConst.GOBANG_HEIGHT));

        JLabel title = new JLabel("棋谱");
        title.setHorizontalAlignment(JLabel.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        title.setForeground(UiColors.NORMAL);
        title.setBorder(BorderFactory.createEmptyBorder(17, 0, 13, 0));
        add(title, BorderLayout.NORTH);

        list.setCellRenderer(new CellRenderer());
        list.setFixedCellHeight(28);
        list.setOpaque(false);
        list.setFocusable(false);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(28);
        add(scroll, BorderLayout.CENTER);
    }

    public Object[] getRecord(int x, int y, ChessLabel label) {
        return row(ChessRecord.getInstance().getChessSum(), label.getImg(), x, y);
    }

    private Object[] row(int number, String imagePath, int x, int y) {
        ImageIcon image = ViewConst.IMG_WHITE.equals(imagePath) ? whiteIcon : blackIcon;
        return new Object[] { image, number, ChessUtil.coordinateConvert(x, y) };
    }

    public void addRecord(Object[] records) {
        model.addElement(records);
        list.ensureIndexIsVisible(model.size() - 1);
        list.repaint();
    }

    public void removeRecord() {
        if (!model.isEmpty()) {
            model.remove(model.size() - 1);
            list.repaint();
        }
    }

    public void appendReplayRecord(int number, ChessProperties properties) {
        model.addElement(row(number, imagePath(properties), properties.getX(), properties.getY()));
        list.ensureIndexIsVisible(model.size() - 1);
        list.repaint();
    }

    public void clearAllRecord() {
        model.clear();
    }

    public void reloadRecords() {
        model.clear();
        int number = 1;
        for (ChessProperties properties : ChessRecord.getInstance().getChessList()) {
            model.addElement(row(number++, imagePath(properties), properties.getX(), properties.getY()));
        }
        if (!model.isEmpty()) list.ensureIndexIsVisible(model.size() - 1);
    }

    private String imagePath(ChessProperties properties) {
        return properties.getType() == GameConst.CHESS_WHITE ? ViewConst.IMG_WHITE : ViewConst.IMG_BLACK;
    }

    public void open() {
        if (ComponentFactory.getSettingWindow().isVisible()
                && !ComponentFactory.getGobang().canShowBothSidebars()) {
            ComponentFactory.getSettingWindow().close();
        }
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
