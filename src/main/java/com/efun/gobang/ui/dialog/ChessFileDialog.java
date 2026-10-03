package com.efun.gobang.ui.dialog;

import java.awt.Component;
import java.io.File;
import java.util.Objects;

/** 文件窗口仅返回选择；取消返回 null，不执行保存或读取。 */
public final class ChessFileDialog {
    private ChessFileDialog() { }

    public static File chooseSave(Component parent, File directory) { return choose(parent, directory, true); }
    public static File chooseOpen(Component parent, File directory) { return choose(parent, directory, false); }

    private static File choose(Component parent, File directory, boolean save) {
        Objects.requireNonNull(directory);
        return AppDialogs.onEdt(() -> {
            DialogWindow dialog = new DialogWindow(parent, save ? "保存棋局" : "导入棋局");
            File[] selected = {null};
            ChessFilePanel panel = new ChessFilePanel(save, directory.toPath(), path -> {
                selected[0] = path.toFile();
                dialog.dispose();
            }, path -> AppDialogs.confirm(dialog, "覆盖棋局", "已存在同名棋局：" + path.getFileName()
                    + "\n覆盖后将替换原存档，是否继续？", AppDialogs.Action.OVERWRITE, "覆盖保存", "取消"), dialog::dispose);
            dialog.setContentPane(panel);
            dialog.fitAndCenter(600, 420);
            try {
                panel.start();
                dialog.showModal(panel.filename);
            } finally {
                panel.disposeBrowser();
                dialog.dispose();
            }
            return selected[0];
        });
    }
}
