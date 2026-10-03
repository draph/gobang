package com.efun.gobang.media;

import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.base.MusicBarsIcon;
import java.awt.EventQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JLabel;

/**
 * @description: 背景音乐控制线程
 * @author: efun
 * @create: 2019/8/12 18:34
 */
public class MusicThread extends Thread {
	private final MP3Player mp;
	private static MusicThread mt = null;
	private final AtomicBoolean isStop = new AtomicBoolean(false);
	private final java.util.concurrent.atomic.AtomicLong selection = new java.util.concurrent.atomic.AtomicLong();
	private final AtomicInteger currentMusicId = new AtomicInteger(0);
	private JLabel musicLabel;
	private MusicBarsIcon barsIcon;

	private MusicThread() {
		mp = new MP3Player();
	}

	public static MusicThread getInstance() {
		if (null == mt)
			mt = new MusicThread();
		return mt;
	}

	public void setMusicLabel(JLabel musicLabel) {
		this.musicLabel = musicLabel;
		if (musicLabel != null) {
			if (barsIcon == null) {
				barsIcon = new MusicBarsIcon(16, 14);
				barsIcon.setLevelSupplier(() -> mp == null ? 0f : mp.getLevel());
			}
			musicLabel.setIcon(barsIcon);
			musicLabel.setIconTextGap(4);
		}
		if (GlobalParams.musicList != null && GlobalParams.musicList.length > 0) {
			updateMusicLabelEDT(currentMusicId.get());
		}
	}

	public void run() {
        int count = GlobalParams.musicList.length;
        if (count == 0 || isStop.get()) return;
        currentMusicId.set(GlobalParams.musicId >= 0 && GlobalParams.musicId < count ? GlobalParams.musicId : 0);
        while (!isStop.get()) {
            long selected;
            int id;
            synchronized (this) {
                selected = selection.get();
                id = currentMusicId.get();
            }
            mp.setMP3(GlobalParams.musicList[id]);
            updateMusicLabelEDT(id, selected);
            mp.play(count == 1, () -> !isStop.get() && selection.get() == selected);
            if (isStop.get()) break;
            synchronized (this) {
                if (selection.get() == selected) {
                    currentMusicId.set((id + 1) % count);
                    GlobalParams.musicId = currentMusicId.get();
                }
            }
            if (selection.get() == selected) {
                // 无法播放的文件也应节流，避免整个播放列表空转。
                try { Thread.sleep(100); } catch (InterruptedException e) { Thread.interrupted(); }
            }
        }
    }

	private void updateMusicLabelEDT(final int musicId) {
        updateMusicLabelEDT(musicId, selection.get());
    }

    private void updateMusicLabelEDT(int musicId, long selected) {
        EventQueue.invokeLater(() -> {
            if (!isStop.get() && selection.get() == selected) updateMusicLabel(musicId);
        });
	}

	public void stopMusic() {
		isStop.set(true);
		mp.stop();
		mp.close();

		mt = null;
        EventQueue.invokeLater(() -> {
            if (barsIcon != null) barsIcon.stop();
            // 快速关闭再开启时，旧播放器只能清理仍属于自己的标签。
            if (musicLabel != null && musicLabel.getIcon() == barsIcon) {
                musicLabel.setIcon(null);
                musicLabel.setText("");
                musicLabel.setToolTipText("点击选择音乐");
            }
        });
	}

	public void changeMusic(boolean repeat) {
        switchMusic(currentMusicId.get());
    }

    /** 切歌时更新选择并停止当前解码，由播放线程开始播放选中的曲目。 */
    public synchronized void switchMusic(int musicId) {
        if (isStop.get() || musicId < 0 || musicId >= GlobalParams.musicList.length) return;
        currentMusicId.set(musicId);
        GlobalParams.musicId = musicId;
        selection.incrementAndGet();
        mp.stop();
        updateMusicLabelEDT(musicId);
    }

	private void updateMusicLabel(int musicId) {
		if (musicLabel != null && GlobalParams.musicList != null && musicId >= 0 && musicId < GlobalParams.musicList.length) {
			String fileName = getMusicName(GlobalParams.musicList[musicId]);
			musicLabel.setText(fileName);
			musicLabel.setToolTipText("当前播放：" + fileName + "（点击选择音乐）");
			if (barsIcon != null)
				barsIcon.start();
		}
	}

	/**
	 * 从文件名中提取音乐名称（去除扩展名）
	 * @param fileName 音乐文件名
	 * @return 去除扩展名后的音乐名称
	 */
	public static String getMusicName(String fileName) {
		int dotIndex = fileName.lastIndexOf(".");
		if (dotIndex > 0)
			fileName = fileName.substring(0, dotIndex);
		return fileName;
	}
}
