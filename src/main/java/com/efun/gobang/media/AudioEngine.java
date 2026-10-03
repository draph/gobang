package com.efun.gobang.media;

import lombok.extern.slf4j.Slf4j;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 统一音频输出：背景音乐与音效共用一个 SourceDataLine，在应用内做软件混音。
 */
@Slf4j
public final class AudioEngine {

    /** 引擎统一的 PCM 输出格式 */
    public static final AudioFormat FORMAT = new AudioFormat(44100f, 16, 2, true, false);

    private static final int CHUNK_FRAMES = 1024;
    private static final int CHUNK_BYTES = CHUNK_FRAMES * FORMAT.getFrameSize();
    private static final int MUSIC_QUEUE_CAPACITY = 8;
    private static final float FADE_SECONDS = 0.003f;
    private static final float SFX_GAIN = 0.9f;

    private static AudioEngine instance;

    public static synchronized AudioEngine getInstance() {
        if (instance == null) {
            instance = new AudioEngine();
        }
        return instance;
    }

    private final Object oneShotLock = new Object();
    private final List<OneShot> oneShots = new ArrayList<>();
    private final AtomicInteger nextId = new AtomicInteger();
    private final ArrayBlockingQueue<byte[]> musicQueue = new ArrayBlockingQueue<>(MUSIC_QUEUE_CAPACITY);
    private final float[] mixBuffer = new float[CHUNK_FRAMES * 2];
    private final byte[] outBuffer = new byte[CHUNK_BYTES];

    private SourceDataLine line;
    private boolean lineFailed;

    private AudioEngine() {
    }

    /**
     * 将引擎格式的背景音乐 PCM 放入队列；队列满时最多等待 500ms，超时丢弃本块数据。
     * @return 空数据直接返回 true；输出线不可用或等待被中断时返回 false；入队或超时丢弃时返回 true
     */
    public boolean enqueueMusic(byte[] data, int length) {
        if (length <= 0) {
            return true;
        }
        if (!ensureLine()) {
            return false;
        }
        try {
            if (!musicQueue.offer(Arrays.copyOf(data, length), 500, TimeUnit.MILLISECONDS)) {
                log.warn("音乐缓冲积压，丢弃一块数据");
            }
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * 丢弃尚未播放的音乐数据（停止/切换音乐时调用）
     */
    public void flushMusic() {
        musicQueue.clear();
    }

    /**
     * 叠加播放一次音效
     * @param pcm 引擎格式的 PCM 采样
     * @return 播放句柄，可用于中止
     */
    public int playOneShot(short[] pcm) {
        if (pcm == null || pcm.length == 0 || !ensureLine()) {
            return -1;
        }
        OneShot shot = new OneShot(nextId.incrementAndGet(), pcm);
        synchronized (oneShotLock) {
            oneShots.add(shot);
        }
        return shot.id;
    }

    public void stopOneShot(int id) {
        if (id < 0) {
            return;
        }
        synchronized (oneShotLock) {
            for (OneShot shot : oneShots) {
                if (shot.id == id) {
                    shot.fadeOut();
                    return;
                }
            }
        }
    }

    private synchronized boolean ensureLine() {
        if (line != null) {
            return true;
        }
        if (lineFailed) {
            return false;
        }
        try {
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, FORMAT);
            SourceDataLine opened = (SourceDataLine) AudioSystem.getLine(info);
            opened.open(FORMAT, CHUNK_BYTES * 8);
            opened.start();
            line = opened;
            Thread mixer = new Thread(this::mixLoop, "audio-mixer");
            mixer.setDaemon(true);
            mixer.start();
            log.info("音频输出初始化完成: {}", FORMAT);
            return true;
        } catch (Exception e) {
            log.error("音频输出初始化失败，将静音运行", e);
            lineFailed = true;
            return false;
        }
    }

    private void mixLoop() {
        while (true) {
            Arrays.fill(mixBuffer, 0f);

            byte[] music = musicQueue.poll();
            if (music != null) {
                int samples = Math.min(mixBuffer.length, music.length / 2);
                for (int i = 0; i < samples; i++) {
                    mixBuffer[i] += (short) ((music[i * 2] & 0xFF) | (music[i * 2 + 1] << 8)) / 32768f;
                }
            }

            List<OneShot> finished = null;
            synchronized (oneShotLock) {
                for (OneShot shot : oneShots) {
                    if (shot.done()) {
                        if (finished == null) {
                            finished = new ArrayList<>();
                        }
                        finished.add(shot);
                        continue;
                    }
                    shot.mixInto(mixBuffer);
                }
                if (finished != null) {
                    oneShots.removeAll(finished);
                }
            }

            for (int i = 0; i < mixBuffer.length; i++) {
                float v = mixBuffer[i];
                if (v > 1f) {
                    v = 1f;
                } else if (v < -1f) {
                    v = -1f;
                }
                int s = Math.round(v * 32767f);
                outBuffer[i * 2] = (byte) (s & 0xFF);
                outBuffer[i * 2 + 1] = (byte) ((s >> 8) & 0xFF);
            }

            SourceDataLine out = line;
            if (out == null) {
                return;
            }
            try {
                out.write(outBuffer, 0, outBuffer.length);
            } catch (Exception e) {
                log.error("音频输出异常，停止混音线程", e);
                synchronized (this) {
                    if (line == out) {
                        line = null;
                    }
                }
                return;
            }
        }
    }

    /**
     * 一次性音效：与音乐、其他音效叠加，首尾淡入淡出以减小采样突变。
     * 当前按交错采样计数，双声道下各约 1.5ms；短音效的淡入淡出更短。
     */
    private static final class OneShot {
        private final int id;
        private final short[] pcm;
        private final int fade;
        private int pos;

        OneShot(int id, short[] pcm) {
            this.id = id;
            this.pcm = pcm;
            int f = Math.round(FORMAT.getSampleRate() * FADE_SECONDS);
            this.fade = Math.max(1, Math.min(f, Math.max(1, pcm.length / 4)));
        }

        boolean done() {
            return pos >= pcm.length;
        }

        void fadeOut() {
            int tail = pcm.length - fade;
            if (pos < tail) {
                pos = tail;
            }
        }

        void mixInto(float[] mix) {
            int n = Math.min(mix.length, pcm.length - pos);
            for (int i = 0; i < n; i++) {
                float in = Math.min(1f, (pos + i + 1) / (float) fade);
                float out = Math.min(1f, (pcm.length - pos - i) / (float) fade);
                mix[i] += pcm[pos + i] / 32768f * SFX_GAIN * Math.min(in, out);
            }
            pos += n;
        }
    }
}
