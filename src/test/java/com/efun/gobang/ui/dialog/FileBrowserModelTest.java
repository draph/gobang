package com.efun.gobang.ui.dialog;

import java.nio.file.*;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class FileBrowserModelTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();

    @Test public void directoryListingFiltersAndSortsWithoutReadingContents() throws Exception {
        Path directory = temporary.getRoot().toPath();
        Files.createDirectory(directory.resolve("z目录"));
        Files.createDirectory(directory.resolve("a目录"));
        Files.writeString(directory.resolve("z.save"), "not a serialized game");
        Files.writeString(directory.resolve("a.save"), "");
        Files.writeString(directory.resolve("ignored.txt"), "");
        Files.writeString(directory.resolve("ignored.SAVE"), "");
        var result = FileBrowserModel.readDirectory(directory);
        assertEquals(java.util.List.of("a目录", "z目录", "a.save", "z.save"),
                result.entries().stream().map(FileBrowserModel.Entry::name).toList());
        assertTrue(result.entries().getFirst().directory());
        assertEquals(directory.toAbsolutePath().normalize(), result.path());
        assertTrue(result.entries().getLast().modified() > 0);
        assertTrue(FileBrowserModel.readDirectory(Files.createDirectory(directory.resolve("empty"))).entries().isEmpty());
    }

    @Test public void filenameValidationAndSuffixPreserveSelectionRules() throws Exception {
        Path directory = temporary.getRoot().toPath();
        Path existing = Files.writeString(directory.resolve("已保存.save"), "old");
        assertEquals(existing, FileBrowserModel.selectedFile(directory, "已保存.save", false));
        assertEquals(directory.resolve("新棋局.save"), FileBrowserModel.selectedFile(directory, "新棋局", true));
        for (String name : new String[]{"", "  ", ".", "..", ".save", "../bad", "sub/bad", "sub\\bad", "bad\u0000name"}) {
            assertThrows(IllegalArgumentException.class, () -> FileBrowserModel.selectedFile(directory, name, true));
        }
        if (java.io.File.separatorChar == '\\') {
            assertThrows(IllegalArgumentException.class, () -> FileBrowserModel.selectedFile(directory, "C:game", true));
            assertThrows(IllegalArgumentException.class, () -> FileBrowserModel.selectedFile(directory, "C:game.save", false));
        }
        Files.createDirectory(directory.resolve("directory.save"));
        assertThrows(IllegalArgumentException.class, () -> FileBrowserModel.selectedFile(directory, "directory.save", true));
        assertThrows(IllegalArgumentException.class, () -> FileBrowserModel.selectedFile(directory, "missing.save", false));
        assertThrows(IllegalArgumentException.class, () -> FileBrowserModel.selectedFile(directory, "ignored.SAVE", false));
        assertEquals("old", Files.readString(existing));
    }

    @Test public void pathsResolveRelativeToCurrentAndMissingDirectoriesFail() throws Exception {
        Path directory = temporary.getRoot().toPath();
        assertEquals(directory.getParent(), FileBrowserModel.directoryInput(directory, ".."));
        assertEquals(directory, FileBrowserModel.directoryInput(directory, directory.toString()));
        assertThrows(IllegalArgumentException.class, () -> FileBrowserModel.directoryInput(directory, ""));
        assertThrows(java.io.IOException.class, () -> FileBrowserModel.readDirectory(directory.resolve("missing")));
        Path file = Files.writeString(directory.resolve("file.save"), "");
        assertThrows(java.io.IOException.class, () -> FileBrowserModel.readDirectory(file));
    }
}
