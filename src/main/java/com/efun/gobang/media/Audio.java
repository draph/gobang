package com.efun.gobang.media;

import lombok.extern.slf4j.Slf4j;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 音效播放：资源在首次使用时解码为引擎统一格式的 PCM 并缓存，
 * 播放时叠加进统一混音输出，可与背景音乐、其他音效同时发声。
 */
@Slf4j
public class Audio {

    private static final Map<String, short[]> PCM_CACHE = new ConcurrentHashMap<>();

    private final short[] pcm;
    private int handle = -1;

    public Audio(String resourcePath) {
        this.pcm = PCM_CACHE.computeIfAbsent(resourcePath, Audio::loadPcm);
    }

    public void play() {
        stop();
        if (pcm == null) {
            return;
        }
        handle = AudioEngine.getInstance().playOneShot(pcm);
    }

    public void stop() {
        if (handle >= 0) {
            AudioEngine.getInstance().stopOneShot(handle);
            handle = -1;
        }
    }

    public void close() {
        stop();
    }

    private static short[] loadPcm(String resourcePath) {
        try (InputStream is = Audio.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                log.warn("无法找到音效资源: {}", resourcePath);
                return null;
            }
            try (AudioInputStream source = AudioSystem.getAudioInputStream(new BufferedInputStream(is));
                 AudioInputStream converted = AudioSystem.getAudioInputStream(AudioEngine.FORMAT, source)) {
                byte[] bytes = converted.readAllBytes();
                short[] pcm = new short[bytes.length / 2];
                for (int i = 0; i < pcm.length; i++) {
                    pcm[i] = (short) ((bytes[i * 2] & 0xFF) | (bytes[i * 2 + 1] << 8));
                }
                log.info("音效加载成功: {}", resourcePath);
                return pcm;
            }
        } catch (Exception e) {
            log.error("音效加载失败: {}", resourcePath, e);
            return null;
        }
    }
}
