package com.efun.gobang.ui;

import java.io.File;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class SplashResourcesTest {
    @Rule public TemporaryFolder temporary = new TemporaryFolder();
    @Test public void missingAndEmptyMusicDirectoriesAreAllowed() throws Exception {
        assertEquals(0, Splash.findMusic(new File(temporary.getRoot(), "missing")).length);
        assertEquals(0, Splash.findMusic(temporary.newFolder()).length);
    }
    @Test public void listsOnlyReadableMp3Files() throws Exception {
        temporary.newFile("b.MP3"); temporary.newFile("a.mp3"); temporary.newFile("notes.txt"); temporary.newFolder("folder.mp3");
        assertArrayEquals(new String[]{"a.mp3", "b.MP3"}, Splash.findMusic(temporary.getRoot()));
    }
    @Test public void saveExtensionRetainsSelectedDirectory() throws Exception {
        File dir = temporary.newFolder();
        assertEquals(new File(dir, "game.save"), ControlPanel.withSaveExtension(new File(dir, "game")));
        assertEquals(new File(dir, "game.save"), ControlPanel.withSaveExtension(new File(dir, "game.save")));
    }
}
