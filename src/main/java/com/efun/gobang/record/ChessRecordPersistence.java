package com.efun.gobang.record;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import lombok.extern.slf4j.Slf4j;

/** 持久化棋局；读取和校验不修改当前对局。 */
@Slf4j
public class ChessRecordPersistence {
    private static final ChessRecordPersistence INSTANCE = new ChessRecordPersistence();
    private static final long MAX_BYTES = 1024 * 1024;

    private ChessRecordPersistence() {}

    public static ChessRecordPersistence getInstance() { return INSTANCE; }

    public boolean save(String path) {
        Path temporary = null;
        try {
            Path target = Path.of(path).toAbsolutePath();
            temporary = Files.createTempFile(target.getParent(), ".gobang-", ".tmp");
            // 关闭成功才替换旧档；不支持原子替换的文件系统明确报告失败。
            try (ObjectOutputStream output = new ObjectOutputStream(Files.newOutputStream(temporary))) {
                output.writeObject(ChessRecord.getInstance().snapshotForSave());
            }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException | RuntimeException e) {
            log.error("棋局保存失败", e);
            return false;
        } finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); }
                catch (IOException e) { log.warn("清理临时存档失败: {}", temporary, e); }
            }
        }
    }

    /** 可在后台调用；返回独立且已校验的对象，失败不影响原局或 AI。 */
    public ChessRecord readValidated(String path) throws IOException, ClassNotFoundException {
        Path source = Path.of(path);
        if (Files.size(source) > MAX_BYTES) throw new IOException("存档超过大小限制");
        try (ObjectInputStream input = new ObjectInputStream(new LimitedInputStream(Files.newInputStream(source)))) {
            input.setObjectInputFilter(info -> {
                if (info.depth() > 10 || info.references() > 2000 || info.streamBytes() > MAX_BYTES
                        || info.arrayLength() > 225) return ObjectInputFilter.Status.REJECTED;
                Class<?> type = info.serialClass();
                if (type == null) return ObjectInputFilter.Status.UNDECIDED;
                return type == ChessRecord.class || type == ChessProperties.class || type == ArrayList.class
                        || type == int[].class || type == int[][].class || type == Object[].class
                        ? ObjectInputFilter.Status.ALLOWED : ObjectInputFilter.Status.REJECTED;
            });
            Object value = input.readObject();
            if (!(value instanceof ChessRecord record)) throw new IOException("非棋局存档");
            record.validateForLoad();
            return record;
        }
    }

    /** 同步兼容入口；UI 使用 readValidated 后在 EDT 提交。 */
    public boolean load(String path) {
        try {
            ChessRecord loaded = readValidated(path);
            ChessRecord.getInstance().stopTimer();
            ChessRecord.setChessRecord(loaded);
            return true;
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            log.error("棋局读取失败", e);
            return false;
        }
    }

    /** 文件读取期间增长也不能突破限制，包含过滤器不会逐个检查的字符串。 */
    private static final class LimitedInputStream extends FilterInputStream {
        private long remaining = MAX_BYTES;
        LimitedInputStream(InputStream input) { super(input); }
        @Override public int read() throws IOException {
            if (remaining == 0) throw new IOException("存档超过大小限制");
            int value = super.read();
            if (value >= 0) remaining--;
            return value;
        }
        @Override public int read(byte[] bytes, int offset, int length) throws IOException {
            if (length == 0) return 0;
            if (remaining == 0) throw new IOException("存档超过大小限制");
            int count = in.read(bytes, offset, (int) Math.min(length, remaining));
            if (count > 0) remaining -= count;
            return count;
        }
    }
}
