package com.efun.gobang.ui.dialog;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 文件浏览只读取目录；保存及棋局读取仍交给现有持久化层。 */
final class FileBrowserModel {
    record Entry(Path path, boolean directory, long modified) {
        String name() { return path.getFileName().toString(); }
    }
    record Directory(Path path, List<Entry> entries) { }
    @FunctionalInterface interface Reader { Directory read(Path path) throws IOException; }

    static Directory readDirectory(Path path) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        if (!Files.isDirectory(absolute)) throw new IOException("目录不存在或不可访问");
        List<Entry> entries = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(absolute)) {
            for (Path child : stream) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("目录读取已取消");
                BasicFileAttributes attributes;
                try { attributes = Files.readAttributes(child, BasicFileAttributes.class); }
                catch (IOException e) { continue; } // 单个已删除或不可访问的条目不阻断目录列表。
                if (attributes.isDirectory() || (attributes.isRegularFile() && child.getFileName().toString().endsWith(".save"))) {
                    entries.add(new Entry(child, attributes.isDirectory(), attributes.lastModifiedTime().toMillis()));
                }
            }
        }
        entries.sort(Comparator.comparing(Entry::directory).reversed()
                .thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER).thenComparing(Entry::name));
        return new Directory(absolute, List.copyOf(entries));
    }

    static Path directoryInput(Path current, String value) {
        if (value.isBlank()) throw new IllegalArgumentException("请输入目录路径");
        Path path = Path.of(value);
        return (path.isAbsolute() ? path : current.resolve(path)).toAbsolutePath().normalize();
    }

    static Path selectedFile(Path directory, String name, boolean save) {
        if (name.isBlank() || name.equals(".") || name.equals("..") || name.contains("/") || name.contains("\\")
                || name.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("请输入有效文件名，不要包含目录路径");
        }
        Path filename = Path.of(name);
        if (filename.getRoot() != null || !filename.equals(filename.getFileName()) || filename.getNameCount() != 1) throw new IllegalArgumentException("请输入有效文件名");
        if (save && !name.endsWith(".save")) name += ".save";
        if (name.equals(".save")) throw new IllegalArgumentException("请输入棋局名称");
        Path target = directory.resolve(name).toAbsolutePath().normalize();
        if (!directory.toAbsolutePath().normalize().equals(target.getParent())) throw new IllegalArgumentException("文件名不能指向其他目录");
        if (save) {
            if (Files.exists(target) && !Files.isRegularFile(target)) throw new IllegalArgumentException("该名称已被目录或其他文件占用");
        } else if (!name.endsWith(".save") || !Files.isRegularFile(target)) {
            throw new IllegalArgumentException("请选择存在的 .save 棋局文件");
        }
        return target;
    }
}
