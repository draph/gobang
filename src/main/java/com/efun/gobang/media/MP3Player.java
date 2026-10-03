package com.efun.gobang.media;

import com.efun.gobang.ui.constant.ViewConst;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import lombok.extern.slf4j.Slf4j;

/** 单一播放任务拥有解码流；停止和切歌使旧任务失效。 */
@Slf4j
public class MP3Player {
    private volatile String mp3;
    private volatile AudioInputStream currentStream;
    private volatile Thread playbackThread;
    private final Object playbackLock = new Object();
    private final AtomicLong generation = new AtomicLong();
    private volatile float level;

    public void setMP3(String mp3) { this.mp3 = ViewConst.MUSICPATH + mp3; }
    public float getLevel() { return level; }

    public void start(boolean repeat) { play(repeat, () -> true); }

    void play(boolean repeat, BooleanSupplier requested) {
        long token = generation.get();
        String track = mp3;
        synchronized (playbackLock) {
            if (!active(token, requested)) return;
            Thread.interrupted();
            playbackThread = Thread.currentThread();
            try {
                do {
                    boolean hasData = false;
                    // 每轮关闭旧流后重新打开，循环次数不增加调用栈。
                    try (AudioInputStream stream = openTrack(track)) {
                        currentStream = stream;
                        if (!active(token, requested)) break;
                        byte[] data = new byte[4096];
                        int count;
                        while (active(token, requested) && (count = stream.read(data)) != -1) {
                            if (!active(token, requested)) break;
                            if (count == 0) continue;
                            hasData = true;
                            updateLevel(data, count);
                            if (!enqueue(data, count)) {
                                AudioFormat format = stream.getFormat();
                                long ms = Math.round(count * 1000.0 / (format.getFrameRate() * format.getFrameSize()));
                                Thread.sleep(Math.max(1, ms));
                            }
                        }
                    } finally {
                        currentStream = null;
                        level = 0;
                    }
                    if (!hasData) break;
                } while (repeat && active(token, requested));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                if (active(token, requested)) log.error("播放mp3失败", e);
            } finally {
                playbackThread = null;
                currentStream = null;
                level = 0;
                if (!active(token, requested)) AudioEngine.getInstance().flushMusic();
            }
        }
    }

    private boolean active(long token, BooleanSupplier requested) {
        return token == generation.get() && requested.getAsBoolean();
    }

    AudioInputStream openTrack(String track) throws Exception {
        AudioInputStream input = AudioSystem.getAudioInputStream(new File(track));
        try {
            AudioFormat base = input.getFormat();
            AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, base.getSampleRate(), 16,
                    base.getChannels(), base.getChannels() * 2, base.getSampleRate(), false);
            AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, input);
            try {
                return AudioSystem.getAudioInputStream(AudioEngine.FORMAT, decoded);
            } catch (Exception e) {
                decoded.close();
                throw e;
            }
        } catch (Exception e) {
            input.close();
            throw e;
        }
    }

    boolean enqueue(byte[] data, int length) { return AudioEngine.getInstance().enqueueMusic(data, length); }

    public void stop() {
        generation.incrementAndGet();
        Thread thread = playbackThread;
        if (thread != null) thread.interrupt();
        AudioInputStream stream = currentStream;
        if (stream != null) {
            try { stream.close(); } catch (IOException e) { log.debug("关闭音乐流", e); }
        }
        level = 0;
        AudioEngine.getInstance().flushMusic();
    }

    public void close() { stop(); }

	/**
	 * 根据 PCM16 数据计算简易 RMS 振幅（0~1），放大 4 倍并限制到 1，供音乐图标显示起伏
	 */
	private void updateLevel(byte[] data, int length) {
		if (length < 2) {
			return;
		}
		long sum = 0;
		int samples = length / 2;
		for (int i = 0; i + 1 < length; i += 2) {
			int sample = (short) ((data[i] & 0xFF) | (data[i + 1] << 8));
			sum += (long) sample * sample;
		}
		double rms = Math.sqrt(sum / (double) samples) / 32768.0;
		level = (float) Math.min(1.0, rms * 4.0);
	}
}
