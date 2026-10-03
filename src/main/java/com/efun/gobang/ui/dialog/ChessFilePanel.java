package com.efun.gobang.ui.dialog;

import com.efun.gobang.ui.base.UiColors;
import com.efun.gobang.ui.base.VectorIcon;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/** 只管理选择，不写入棋局。目录后台读取，以代次保护导航结果。 */
class ChessFilePanel extends DialogStyle {
    private final boolean save;
    private final Path saveDirectory;
    private final FileBrowserModel.Reader reader;
    private final Consumer<Path> selected;
    private final Predicate<Path> overwrite;
    private final JPanel main = new JPanel(new BorderLayout(0, 14));
    final JTextField directoryField = field();
    final JTextField filename = field();
    final JTable table;
    final JButton approve;
    final JButton close;
    final JLabel status = new JLabel(" ");
    private final JButton up;
    private final EntryTable model = new EntryTable();
    private SwingWorker<FileBrowserModel.Directory, Void> worker;
    private long generation;
    private boolean closed;
    private boolean loading;
    private Path currentDirectory;

    ChessFilePanel(boolean save, Path saveDirectory, Consumer<Path> selected,
                   Predicate<Path> overwrite, Runnable cancel) {
        this(save, saveDirectory, selected, overwrite, cancel, FileBrowserModel::readDirectory, currentBackground());
    }

    ChessFilePanel(boolean save, Path saveDirectory, Consumer<Path> selected, Predicate<Path> overwrite,
                   Runnable cancel, FileBrowserModel.Reader reader, String backgroundPath) {
        super(null, backgroundPath);
        this.save = save;
        this.saveDirectory = saveDirectory.toAbsolutePath().normalize();
        this.selected = selected;
        this.overwrite = overwrite;
        this.reader = reader;
        main.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout(0, 14));
        top.setOpaque(false);
        JLabel title = new JLabel(save ? "保存棋局" : "导入棋局",
                new VectorIcon(save ? VectorIcon.Glyph.SAVE : VectorIcon.Glyph.FOLDER, UiColors.NORMAL, 24), JLabel.LEFT);
        title.setFont(new Font(Font.DIALOG, Font.BOLD, 16));
        title.setForeground(UiColors.NORMAL);
        title.setIconTextGap(10);
        title.setBorder(new EmptyBorder(0, 0, 0, 24));
        top.add(title, BorderLayout.NORTH);
        JPanel navigation = new JPanel(new BorderLayout(0, 8));
        navigation.setOpaque(false);
        JPanel shortcuts = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        shortcuts.setOpaque(false);
        shortcuts.add(button("存档目录", false, false, () -> navigate(this.saveDirectory)));
        shortcuts.add(button("用户目录", false, false, () -> navigate(Path.of(System.getProperty("user.home")))));
        up = button("上一级", false, false, () -> {
            if (currentDirectory != null && currentDirectory.getParent() != null) navigate(currentDirectory.getParent());
        });
        up.setEnabled(false);
        shortcuts.add(up);
        navigation.add(shortcuts, BorderLayout.NORTH);
        JPanel path = new JPanel(new BorderLayout(8, 0));
        path.setOpaque(false);
        path.add(new JLabel("目录"), BorderLayout.WEST);
        directoryField.getAccessibleContext().setAccessibleName("目录路径");
        path.add(directoryField, BorderLayout.CENTER);
        path.add(button("前往", false, false, this::navigateInput), BorderLayout.EAST);
        directoryField.addActionListener(e -> navigateInput());
        navigation.add(path, BorderLayout.SOUTH);
        top.add(navigation, BorderLayout.CENTER);
        main.add(top, BorderLayout.NORTH);

        table = new JTable(model);
        table.setFont(new Font(Font.DIALOG, Font.PLAIN, 14));
        table.setForeground(UiColors.NORMAL);
        table.setRowHeight(30);
        table.setOpaque(false);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(0xDDE8D9));
        table.setSelectionForeground(UiColors.NORMAL);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(new Font(Font.DIALOG, Font.PLAIN, 13));
        table.getTableHeader().setForeground(new Color(0x69716B));
        table.getTableHeader().setBackground(PAPER);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                                     boolean focus, int row, int column) {
                super.getTableCellRendererComponent(table, value, false, false, row, column);
                setFont(new Font(Font.DIALOG, Font.PLAIN, 13));
                setForeground(new Color(0x69716B)); setBackground(PAPER);
                setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xD9DDD5)),
                        new EmptyBorder(3, 10, 3, 8)));
                return this;
            }
        });
        table.getColumnModel().getColumn(0).setPreferredWidth(340);
        table.getColumnModel().getColumn(1).setPreferredWidth(160);
        table.setDefaultRenderer(Object.class, new EntryRenderer());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !loading && table.getSelectedRow() >= 0) {
                FileBrowserModel.Entry entry = model.entry(table.getSelectedRow());
                if (!entry.directory()) filename.setText(entry.name());
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1 && e.getClickCount() == 2 && table.isEnabled()) {
                    int row = table.rowAtPoint(e.getPoint());
                    if (row >= 0) activate(row);
                }
            }
        });
        table.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "activate");
        table.getActionMap().put("activate", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { activate(table.getSelectedRow()); }
        });
        JScrollPane files = new JScrollPane(table);
        files.setColumnHeaderView(table.getTableHeader());
        files.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
        files.getVerticalScrollBar().setUI(new BasicScrollBarUI() {
            @Override protected void configureScrollBarColors() { trackColor = PAPER; }
            @Override protected JButton createDecreaseButton(int orientation) { return zeroButton(); }
            @Override protected JButton createIncreaseButton(int orientation) { return zeroButton(); }
            private JButton zeroButton() {
                JButton button = new JButton();
                button.setFocusable(false);
                button.setPreferredSize(new Dimension(0, 0));
                button.setMinimumSize(new Dimension(0, 0));
                button.setMaximumSize(new Dimension(0, 0));
                return button;
            }
            @Override protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
                if (bounds.isEmpty() || !scrollbar.isEnabled()) return;
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(isThumbRollover() ? new Color(0x899781) : new Color(0xB5BEB0));
                g.fillRoundRect(bounds.x + 2, bounds.y + 2, bounds.width - 4, bounds.height - 4, 6, 6);
                g.dispose();
            }
        });
        files.setOpaque(false);
        files.getViewport().setOpaque(false);
        files.setBorder(BorderFactory.createLineBorder(new Color(0xD9DDD5)));
        main.add(files, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        JPanel name = new JPanel(new BorderLayout(8, 0));
        name.setOpaque(false);
        name.add(new JLabel("文件名"), BorderLayout.WEST);
        filename.getAccessibleContext().setAccessibleName("棋局文件名");
        name.add(filename, BorderLayout.CENTER);
        bottom.add(name, BorderLayout.NORTH);
        status.setFont(new Font(Font.DIALOG, Font.PLAIN, 12));
        status.setBorder(new EmptyBorder(0, 2, 0, 0));
        bottom.add(status, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(button("取消", false, false, cancel));
        approve = button(save ? "保存棋局" : "导入棋局", true, false, this::approveSelection);
        approve.setEnabled(false);
        buttons.add(approve);
        bottom.add(buttons, BorderLayout.SOUTH);
        main.add(bottom, BorderLayout.SOUTH);
        filename.addActionListener(e -> approveSelection());
        filename.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateApproval(); }
            public void removeUpdate(DocumentEvent e) { updateApproval(); }
            public void changedUpdate(DocumentEvent e) { updateApproval(); }
        });
        directoryField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateApproval(); }
            public void removeUpdate(DocumentEvent e) { updateApproval(); }
            public void changedUpdate(DocumentEvent e) { updateApproval(); }
        });
        if (save) filename.setText("棋局_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".save");
        close = DialogStyle.closeButton(cancel);
        add(close);
        add(main);
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ESCAPE"), "cancel");
        getActionMap().put("cancel", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { cancel.run(); }
        });
    }

    void start() { navigate(saveDirectory); }
    Path currentDirectory() { return currentDirectory; }
    boolean isLoading() { return loading; }

    void navigateInput() {
        try {
            navigate(FileBrowserModel.directoryInput(currentDirectory == null ? saveDirectory : currentDirectory, directoryField.getText()));
        } catch (IllegalArgumentException e) { error(e.getMessage()); }
    }

    void navigate(Path requested) {
        if (closed) return;
        long request = ++generation;
        if (worker != null) worker.cancel(true);
        loading = true;
        table.setEnabled(false);
        up.setEnabled(false);
        updateApproval();
        status.setForeground(new Color(0x69716B));
        status.setText("正在读取目录…");
        status.setToolTipText(null);
        directoryField.setText(requested.toAbsolutePath().normalize().toString());
        worker = new SwingWorker<>() {
            @Override protected FileBrowserModel.Directory doInBackground() throws Exception { return reader.read(requested); }
            @Override protected void done() {
                if (closed || request != generation) return;
                loading = false;
                try {
                    FileBrowserModel.Directory directory = get();
                    currentDirectory = directory.path();
                    model.set(directory.entries());
                    if (!save) filename.setText("");
                    status.setForeground(new Color(0x69716B));
                    status.setToolTipText(null);
                    status.setText(model.getRowCount() == 0 ? "此目录没有文件夹或 .save 棋局" : "仅显示文件夹和 .save 棋局");
                } catch (CancellationException ignored) {
                    // 窗口关闭或下一次导航取消了本次任务。
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    error("目录读取被中断，请重试");
                } catch (ExecutionException e) {
                    error("无法读取目录，请检查路径与访问权限");
                }
                directoryField.setText(currentDirectory == null ? requested.toString() : currentDirectory.toString());
                table.setEnabled(currentDirectory != null);
                up.setEnabled(currentDirectory != null && currentDirectory.getParent() != null);
                updateApproval();
            }
        };
        worker.execute();
    }

    private void activate(int row) {
        if (loading || closed || row < 0 || row >= model.getRowCount()) return;
        FileBrowserModel.Entry entry = model.entry(row);
        if (entry.directory()) navigate(entry.path());
        else {
            filename.setText(entry.name());
            if (!save) approveSelection();
        }
    }

    void approveSelection() {
        if (closed || loading || currentDirectory == null) return;
        if (!directoryMatches()) { error("目录已修改，请先点击前往或按 Enter 打开目录"); return; }
        try {
            Path file = FileBrowserModel.selectedFile(currentDirectory, filename.getText(), save);
            if (save && Files.exists(file) && !overwrite.test(file)) return;
            selected.accept(file);
        } catch (IllegalArgumentException e) { error(e.getMessage()); }
    }

    void disposeBrowser() {
        closed = true;
        generation++;
        if (worker != null) worker.cancel(true);
    }

    private boolean directoryMatches() {
        if (currentDirectory == null) return false;
        try { return FileBrowserModel.directoryInput(currentDirectory, directoryField.getText()).equals(currentDirectory); }
        catch (IllegalArgumentException e) { return false; }
    }

    private void updateApproval() { approve.setEnabled(!closed && !loading && directoryMatches() && !filename.getText().isBlank()); }
    private void error(String message) { status.setForeground(new Color(0xC64141)); status.setText(message); status.setToolTipText(message); }

    @Override public Dimension getPreferredSize() { return new Dimension(600, 420); }
    @Override public void doLayout() {
        main.setBounds(24, 24, Math.max(0, getWidth() - 48), Math.max(0, getHeight() - 48));
        close.setBounds(getWidth() - 38, 10, 28, 28);
    }

    private static JTextField field() {
        JTextField field = new JTextField();
        field.setFont(new Font(Font.DIALOG, Font.PLAIN, 14));
        field.setForeground(UiColors.NORMAL);
        field.setBackground(new Color(248, 249, 246));
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xC5CEC0)), new EmptyBorder(5, 7, 5, 7)));
        return field;
    }

    private static class EntryTable extends AbstractTableModel {
        private java.util.List<FileBrowserModel.Entry> entries = java.util.List.of();
        void set(java.util.List<FileBrowserModel.Entry> entries) { this.entries = entries; fireTableDataChanged(); }
        FileBrowserModel.Entry entry(int row) { return entries.get(row); }
        public int getRowCount() { return entries.size(); }
        public int getColumnCount() { return 2; }
        public String getColumnName(int column) { return column == 0 ? "名称" : "修改时间"; }
        public Object getValueAt(int row, int column) {
            FileBrowserModel.Entry entry = entries.get(row);
            return column == 0 ? entry.name() : DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                    .format(Instant.ofEpochMilli(entry.modified()).atZone(ZoneId.systemDefault()));
        }
    }

    private class EntryRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                                 boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            setOpaque(true);
            setBackground(selected ? new Color(0xDDE8D9) : new Color(248, 249, 246, 210));
            setForeground(UiColors.NORMAL);
            setBorder(new EmptyBorder(0, 10, 0, 8));
            setIcon(column == 0 ? new VectorIcon(model.entry(row).directory() ? VectorIcon.Glyph.FOLDER : VectorIcon.Glyph.SAVE,
                    new Color(0x69716B), 16) : null);
            setToolTipText(column == 0 ? model.entry(row).path().toString() : value.toString());
            return this;
        }
    }
}
