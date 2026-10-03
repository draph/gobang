package com.efun.gobang.media;

import java.io.ByteArrayInputStream;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sound.sampled.AudioInputStream;
import org.junit.Test;
import static org.junit.Assert.*;

public class MP3PlayerTest {
    @Test public void thousandsOfRepeatsUseConstantStackAndStopPromptly() throws Exception {
        AtomicInteger opens = new AtomicInteger(); AtomicInteger closes = new AtomicInteger();
        CountDownLatch repeated = new CountDownLatch(1);
        MP3Player player = new MP3Player() {
            @Override AudioInputStream openTrack(String track) {
                if (opens.incrementAndGet() == 10000) repeated.countDown();
                return new AudioInputStream(new ByteArrayInputStream(new byte[4]), AudioEngine.FORMAT, 1) {
                    private boolean closed;
                    @Override public synchronized void close() throws java.io.IOException {
                        if (!closed) { closed = true; closes.incrementAndGet(); }
                        super.close();
                    }
                };
            }
            @Override boolean enqueue(byte[] data, int length) { return true; }
        };
        Thread worker = new Thread(() -> player.start(true)); worker.start();
        try { assertTrue(repeated.await(5, TimeUnit.SECONDS)); }
        finally { player.stop(); worker.join(3000); }
        assertFalse(worker.isAlive()); assertEquals(opens.get(), closes.get());
        int stopped = opens.get(); Thread.sleep(20); assertEquals(stopped, opens.get());
    }
    @Test public void stopDuringPrepareCannotStartOldTrack() throws Exception {
        CountDownLatch opening = new CountDownLatch(1), release = new CountDownLatch(1);
        AtomicInteger chunks = new AtomicInteger();
        MP3Player player = new MP3Player() {
            @Override AudioInputStream openTrack(String track) {
                opening.countDown();
                boolean interrupted = false;
                for (;;) {
                    try { release.await(); break; }
                    catch (InterruptedException e) { interrupted = true; }
                }
                if (interrupted) Thread.currentThread().interrupt();
                return new AudioInputStream(new ByteArrayInputStream(new byte[4]), AudioEngine.FORMAT, 1);
            }
            @Override boolean enqueue(byte[] data, int length) { chunks.incrementAndGet(); return true; }
        };
        Thread worker = new Thread(() -> player.start(true)); worker.start();
        try { assertTrue(opening.await(3, TimeUnit.SECONDS)); player.stop(); }
        finally { release.countDown(); worker.join(3000); }
        assertFalse(worker.isAlive()); assertEquals(0, chunks.get());
    }
    @Test public void failedPrepareAndCancelledSelectionDoNotRepeat() throws Exception {
        AtomicInteger opens = new AtomicInteger();
        MP3Player player = new MP3Player() {
            @Override AudioInputStream openTrack(String track) throws Exception { opens.incrementAndGet(); throw new java.io.IOException(); }
        };
        player.play(true, () -> false); assertEquals(0, opens.get());
        player.start(true); assertEquals(1, opens.get()); player.stop();
    }
}
