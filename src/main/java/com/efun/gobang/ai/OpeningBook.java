package com.efun.gobang.ai;

import com.efun.gobang.constant.GameConst;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 只读开局库。加载时展开旋转和镜像共八种对称局面；按棋盘、行棋方和规则查询，再按难度过滤。 */
public final class OpeningBook {
    private static final String RESOURCE = "/ai/opening-book.tsv";
    private static final OpeningBook DEFAULT = load(RESOURCE);
    private final Map<Key, List<Candidate>> positions;

    private OpeningBook(Map<Key, List<Candidate>> positions) {
        this.positions = positions;
    }

    public static OpeningBook defaultBook() { return DEFAULT; }

    /** 测试和离线校验入口；文件必须是 classpath 资源。 */
    static OpeningBook load(String resource) {
        InputStream stream = OpeningBook.class.getResourceAsStream(resource);
        if (stream == null) throw new IllegalStateException("OpeningBook resource missing: " + resource);
        Map<Key, List<Candidate>> result = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            int number = 0;
            while ((line = reader.readLine()) != null) {
                number++;
                if (line.isBlank() || line.startsWith("#")) continue;
                try {
                    String[] fields = line.split("\t", -1);
                    if (fields.length != 6) throw new IllegalArgumentException("expected 6 TSV fields");
                    boolean ban = switch (fields[0]) {
                        case "FORBIDDEN" -> true;
                        case "FREESTYLE" -> false;
                        default -> throw new IllegalArgumentException("unknown rule");
                    };
                    Difficulty minimum = Difficulty.valueOf(fields[1]);
                    if (minimum != Difficulty.PROFESSIONAL && minimum != Difficulty.MASTER)
                        throw new IllegalArgumentException("minDifficulty must be PROFESSIONAL or MASTER");
                    Type type = Type.valueOf(fields[2]);
                    int[] sequence = parseMoves(fields[3], true);
                    int[] moves = parseMoves(fields[4], false);
                    if (fields[5].isBlank()) throw new IllegalArgumentException("empty source");
                    byte[] cells = new byte[Board.CELLS];
                    for (int i = 0; i < sequence.length; i++) {
                        int move = sequence[i], side = i % 2 == 0 ? GameConst.CHESS_BLACK : GameConst.CHESS_WHITE;
                        if (!legal(cells, move, side, ban)) throw new IllegalArgumentException("illegal sequence move " + (i + 1));
                        if (PatternAnalyzer.isWinningMove(cells, Board.xOf(move), Board.yOf(move), side, ban))
                            throw new IllegalArgumentException("sequence continues after winning move");
                        cells[move] = (byte) side;
                    }
                    int side = sequence.length % 2 == 0 ? GameConst.CHESS_BLACK : GameConst.CHESS_WHITE;
                    for (int move : moves)
                        if (!legal(cells, move, side, ban)) throw new IllegalArgumentException("illegal recommended move " + move);
                    for (int transform = 0; transform < 8; transform++) {
                        byte[] rotated = new byte[Board.CELLS];
                        for (int i = 0; i < cells.length; i++) rotated[transform(i, transform)] = cells[i];
                        Key key = new Key(rotated, side, ban);
                        List<Candidate> candidates = result.computeIfAbsent(key, ignored -> new ArrayList<>());
                        for (int move : moves) {
                            Candidate candidate = new Candidate(transform(move, transform), minimum, type);
                            if (!candidates.contains(candidate)) candidates.add(candidate);
                        }
                    }
                } catch (IllegalArgumentException ex) {
                    throw new IllegalStateException(resource + ":" + number + ": " + ex.getMessage(), ex);
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("OpeningBook read failed: " + resource, ex);
        }
        Map<Key, List<Candidate>> immutable = new LinkedHashMap<>();
        result.forEach((key, moves) -> immutable.put(key, List.copyOf(moves)));
        return new OpeningBook(Map.copyOf(immutable));
    }

    /** 顺序保持资源行与 moves 声明顺序；调用方仍需二次验证合法性。 */
    List<Integer> candidates(byte[] cells, int side, boolean ban, Difficulty difficulty) {
        if (difficulty == Difficulty.BEGINNER || difficulty == Difficulty.AMATEUR) return List.of();
        List<Candidate> entries = positions.get(new Key(cells, side, ban));
        if (entries == null) return List.of();
        List<Integer> moves = new ArrayList<>();
        for (Candidate entry : entries)
            if (difficulty.ordinal() >= entry.minimum.ordinal() && !moves.contains(entry.move)) moves.add(entry.move);
        return List.copyOf(moves);
    }

    private static boolean legal(byte[] cells, int move, int side, boolean ban) {
        return cells[move] == 0 && PatternAnalyzer.isLegalMove(cells, Board.xOf(move), Board.yOf(move), side, ban);
    }

    private static int[] parseMoves(String value, boolean allowEmpty) {
        if (value.isEmpty() && allowEmpty) return new int[0];
        String[] tokens = value.split(";", -1);
        int[] moves = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            String[] xy = tokens[i].split(",", -1);
            if (xy.length != 2) throw new IllegalArgumentException("bad coordinate: " + tokens[i]);
            int x = Integer.parseInt(xy[0]), y = Integer.parseInt(xy[1]);
            if (x < 0 || x >= Board.SIZE || y < 0 || y >= Board.SIZE)
                throw new IllegalArgumentException("out-of-range coordinate: " + tokens[i]);
            moves[i] = Board.index(x, y);
        }
        return moves;
    }

    static int transform(int move, int symmetry) {
        int x = Board.xOf(move), y = Board.yOf(move);
        if (symmetry >= 4) y = Board.SIZE - 1 - y;
        for (int i = 0; i < symmetry % 4; i++) {
            int oldX = x;
            x = y;
            y = Board.SIZE - 1 - oldX;
        }
        return Board.index(x, y);
    }

    private enum Type { BOOK, PROVEN_WIN }
    private record Candidate(int move, Difficulty minimum, Type type) { }

    private static final class Key {
        private final byte[] cells;
        private final int side;
        private final boolean ban;
        private final int hash;

        Key(byte[] cells, int side, boolean ban) {
            this.cells = cells.clone();
            this.side = side;
            this.ban = ban;
            this.hash = 31 * (31 * Arrays.hashCode(this.cells) + side) + Boolean.hashCode(ban);
        }

        @Override public int hashCode() { return hash; }
        @Override public boolean equals(Object other) {
            return other instanceof Key key && side == key.side && ban == key.ban && Arrays.equals(cells, key.cells);
        }
    }
}
