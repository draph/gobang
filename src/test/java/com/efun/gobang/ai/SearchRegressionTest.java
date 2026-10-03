package com.efun.gobang.ai;

import org.junit.Test;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Random;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class SearchRegressionTest {
    @Test public void fortyWinningAndFortyDefensePositionsAcrossAllLevels() {
        SearchEngine engine = new SearchEngine();
        int positions=0;
        for(int color=1;color<=2;color++) for(int d=0;d<4;d++) for(int gap=0;gap<5;gap++) {
            int dx=PatternAnalyzer.DX[d], dy=PatternAnalyzer.DY[d];
            int[][] board=new int[15][15];
            for(int k=0;k<5;k++) if(k!=gap) board[5+k*dx][7+k*dy]=color;
            board[5-dx][7-dy]=3-color;
            board[5+5*dx][7+5*dy]=3-color;
            int expected=Board.index(5+gap*dx,7+gap*dy);
            for(Difficulty level:Difficulty.values()) {
                assertEquals("直接取胜 "+color+"/"+d+"/"+gap+"/"+level,expected,engine.search(board,color,level,true));
                assertEquals("唯一挡五 "+color+"/"+d+"/"+gap+"/"+level,expected,engine.search(board,3-color,level,true));
            }
            positions+=2;
        }
        assertEquals(80,positions);
    }

    @Test public void deterministicNodeBudgetAndNoMutation() {
        int[][] b = new int[15][15]; b[7][7]=1;b[7][8]=2;b[5][9]=1;b[8][7]=2;
        SearchEngine a=new SearchEngine(new Random(1)), c=new SearchEngine(new Random(99));
        int first=a.search(b,2,Difficulty.AMATEUR,true,()->false,1000,0);
        int second=c.search(b,2,Difficulty.AMATEUR,true,()->false,1000,0);
        assertEquals(first,second); assertEquals(a.getNodes(),c.getNodes());
        assertTrue(a.getNodes()<=1000); assertEquals("nodes",a.getStopReason());
        assertEquals(1,b[7][7]); assertEquals(0,b[first/15][first%15]);
    }

    @Test public void cancellationDoesNotPoisonNextSearch() {
        SearchEngine engine=new SearchEngine();
        int[][] b=new int[15][15];b[4][6]=1;
        AtomicInteger checks=new AtomicInteger();
        try { engine.search(b,2,Difficulty.MASTER,true,()->checks.incrementAndGet()>30,100000,0); fail(); }
        catch(CancellationException expected) { }
        assertEquals(1,b[4][6]);
        for(int x=3;x<7;x++)b[x][5]=2;
        int mv=engine.search(b,2,Difficulty.AMATEUR,true);
        assertTrue(mv==Board.index(2,5)||mv==Board.index(7,5));
        assertEquals(0,engine.getLastDepth());
    }

    @Test public void blackNeverSelectsLongLineShortcut() {
        int[][] b=new int[15][15];for(int x:new int[]{3,4,5,7,8})b[x][7]=1;
        int mv=new SearchEngine().search(b,1,Difficulty.AMATEUR,true);
        assertNotEquals(Board.index(6,7),mv);
        byte[] cells=flatten(b);
        assertTrue(PatternAnalyzer.isLegalMove(cells,mv/15,mv%15,1,true));
    }

    @Test public void vcfRejectsOpponentsImmediateCounterWin() throws Exception {
        SearchEngine engine=initializedEngine(); Board board=privateBoard(engine);
        int[][] b=new int[15][15];
        for(int x=4;x<8;x++){b[x][5]=2;b[x][9]=1;}
        board.syncFrom(b,1);
        Method m=SearchEngine.class.getDeclaredMethod("vcfAfterThreat",int.class,int.class,int.class,int.class);m.setAccessible(true);
        assertEquals(1_000_000,((Number)m.invoke(engine,Board.index(7,5),2,1,3)).intValue());
        assertArrayEquals(flatten(b),board.cells);
    }

    @Test public void quiescenceSearchesForcedDefenseInsteadOfStandPat() throws Exception {
        SearchEngine engine=initializedEngine(); Board board=privateBoard(engine);
        int[][] b=new int[15][15];for(int x=3;x<7;x++)b[x][7]=1;b[2][7]=2;
        board.syncFrom(b,2);long before=engine.getNodes();
        Method m=SearchEngine.class.getDeclaredMethod("quiescence",int.class,int.class,int.class);m.setAccessible(true);
        m.invoke(engine,-SearchEngine.WIN,-SearchEngine.WIN/2,1);
        assertTrue("必须实际展开挡五",engine.getNodes()>before+1);
        assertArrayEquals(flatten(b),board.cells);
    }

    private static SearchEngine initializedEngine() {
        SearchEngine engine=new SearchEngine();int[][] b=new int[15][15];for(int x=3;x<7;x++)b[x][7]=2;
        engine.search(b,2,Difficulty.AMATEUR,true,()->false,10000,0);return engine;
    }
    private static Board privateBoard(SearchEngine engine) throws Exception {
        Field f=SearchEngine.class.getDeclaredField("board");f.setAccessible(true);return (Board)f.get(engine);
    }
    private static byte[] flatten(int[][] b){byte[] a=new byte[225];for(int x=0;x<15;x++)for(int y=0;y<15;y++)a[x*15+y]=(byte)b[x][y];return a;}
}
