package com.efun.gobang.util;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.status.Status;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipFile;

import static org.junit.Assert.*;

public class LogbackConfigurationTest {
    @Test public void configurationWritesAndRollsWithoutWarnings() throws Exception {
        Path temporary = Files.createTempDirectory("gobang-logback-");
        LoggerContext context = new LoggerContext();
        context.setMDCAdapter(new ch.qos.logback.classic.util.LogbackMDCAdapter());
        try {
            String xml;
            try (var input = getClass().getResourceAsStream("/logback.xml")) {
                assertNotNull(input);
                xml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }
            xml = xml.replace("logs/", temporary.toString() + "/")
                    .replace("100MB", "1KB");
            JoranConfigurator configurator = new JoranConfigurator();
            configurator.setContext(context);
            configurator.doConfigure(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
            var logger = context.getLogger("gobang.compatibility");
            logger.info("before-rollover");
            Path active = temporary.resolve("gobang.log");
            assertTrue(Files.readString(active).contains("before-rollover"));
            RollingFileAppender<?> file = (RollingFileAppender<?>) context.getLogger("ROOT").getAppender("file");
            assertTrue(file.isStarted());
            logger.info("{}", "x".repeat(2048));
            logger.warn("after-rollover");
            assertTrue(Files.readString(active).contains("after-rollover"));
            Path archive = null;
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (System.nanoTime() < deadline) {
                try (var paths = Files.walk(temporary)) {
                    archive = paths.filter(p -> p.toString().endsWith(".zip")).findFirst().orElse(null);
                }
                if (archive != null) {
                    try (ZipFile zip = new ZipFile(archive.toFile())) {
                        var entry = zip.entries().nextElement();
                        try (var input = zip.getInputStream(entry)) {
                            if (new String(input.readAllBytes(), StandardCharsets.UTF_8).contains("before-rollover")) break;
                        }
                    } catch (java.io.IOException incomplete) { /* 异步压缩尚未完成。 */ }
                }
                archive = null;
                Thread.sleep(20);
            }
            assertNotNull("应生成包含旧日志的 ZIP 归档", archive);
            assertFalse(context.getStatusManager().getCopyOfStatusList().stream()
                    .anyMatch(status -> status.getEffectiveLevel() >= Status.WARN));
        } finally {
            context.stop();
            try (var paths = Files.walk(temporary)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }
}
