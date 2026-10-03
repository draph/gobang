package com.efun.gobang.media;

import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.base.MusicBarsIcon;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import javax.swing.*;
import org.junit.*;
import static org.junit.Assert.*;

public class MusicThreadUiTest {
    private MusicThread music;
    private String[] oldList;
    private int oldId;
    private final List<String> updates = new ArrayList<>();
    private JLabel label;
    @Before public void setup() throws Exception {
        oldList = GlobalParams.musicList; oldId = GlobalParams.musicId;
        GlobalParams.musicList = new String[]{"old.mp3", "new.mp3"};
        Constructor<MusicThread> constructor = MusicThread.class.getDeclaredConstructor();
        constructor.setAccessible(true); music = constructor.newInstance();
        SwingUtilities.invokeAndWait(() -> {
            label = new JLabel() {
                @Override public void setText(String text) { super.setText(text); updates.add(text); }
            };
            music.setMusicLabel(label);
        });
        SwingUtilities.invokeAndWait(() -> updates.clear());
    }
    @After public void cleanup() throws Exception {
        music.stopMusic(); SwingUtilities.invokeAndWait(() -> {});
        GlobalParams.musicList = oldList; GlobalParams.musicId = oldId;
    }
    private void whileEdtBlocked(Runnable changes) throws Exception {
        CountDownLatch blocked = new CountDownLatch(1), release = new CountDownLatch(1);
        SwingUtilities.invokeLater(() -> {
            blocked.countDown();
            try { release.await(5, TimeUnit.SECONDS); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        try { assertTrue(blocked.await(3, TimeUnit.SECONDS)); changes.run(); }
        finally { release.countDown(); }
        SwingUtilities.invokeAndWait(() -> {});
    }
    private javax.swing.Timer iconTimer(MusicBarsIcon icon) throws Exception {
        Field timer = MusicBarsIcon.class.getDeclaredField("timer"); timer.setAccessible(true);
        return (javax.swing.Timer) timer.get(icon);
    }
    @Test public void queuedUpdateCannotRestartIconAfterStop() throws Exception {
        MusicBarsIcon icon = (MusicBarsIcon) label.getIcon();
        whileEdtBlocked(() -> { music.switchMusic(1); music.stopMusic(); });
        SwingUtilities.invokeAndWait(() -> {
            assertNull(label.getIcon()); assertEquals("", label.getText());
            assertFalse(updates.contains("new"));
        });
        assertFalse(iconTimer(icon).isRunning());
    }
    @Test public void oldStopCannotClearLabelOwnedByReplacementPlayer() throws Exception {
        Constructor<MusicThread> constructor = MusicThread.class.getDeclaredConstructor();
        constructor.setAccessible(true); MusicThread replacement = constructor.newInstance();
        MusicBarsIcon oldIcon = (MusicBarsIcon) label.getIcon();
        try {
            whileEdtBlocked(() -> {
                // 新播放器先接管同一个标签，然后旧播放器排队清理。
                SwingUtilities.invokeLater(() -> replacement.setMusicLabel(label));
                music.stopMusic();
            });
            SwingUtilities.invokeAndWait(() -> {}); // 等待替换播放器的标签更新执行完。
            SwingUtilities.invokeAndWait(() -> {
                assertNotNull(label.getIcon()); assertNotSame(oldIcon, label.getIcon());
                assertEquals("old", label.getText());
            });
            assertFalse(iconTimer(oldIcon).isRunning());
            assertTrue(iconTimer((MusicBarsIcon) label.getIcon()).isRunning());
        } finally { replacement.stopMusic(); SwingUtilities.invokeAndWait(() -> {}); }
    }
    @Test public void queuedOldSelectionsCannotOverrideLatestLabel() throws Exception {
        whileEdtBlocked(() -> { music.switchMusic(0); music.switchMusic(1); });
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("new", label.getText());
            assertEquals(List.of("new"), updates);
        });
    }
}
