package com.efun.gobang.ai;

import com.efun.gobang.constant.GameConst;
import com.efun.gobang.control.ChessCtrl;
import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.record.ChessRecord;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import javax.swing.SwingUtilities;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import static org.junit.Assert.*;

public class AIControllerTest {
    private final ChessRecord record=ChessRecord.getInstance();
    private AIController controller;
    private int oldDifficulty;
    private boolean oldBan;
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r);t.setDaemon(true);return t;});

    @Before public void before() throws Exception {
        oldDifficulty=GlobalParams.difficulty;oldBan=GlobalParams.ban;
        SwingUtilities.invokeAndWait(()->{
            record.stopTimer();record.clearChess();record.getChessList().clear();
            record.setMode(GameConst.MODE_AI);record.setPlayerSide(GameConst.CHESS_BLACK);
            record.setStatus(GameConst.STATE_START);
            record.setChessType(GameConst.CHESS_WHITE);record.setChess(7,7,1);
            GlobalParams.difficulty=0;GlobalParams.ban=false;
        });
    }
    @After public void after() throws Exception {
        if(controller!=null)controller.shutdown();worker.shutdownNow();
        SwingUtilities.invokeAndWait(()->{
            record.stopTimer();record.clearChess();record.getChessList().clear();record.setStatus(GameConst.STATE_END);
            GlobalParams.difficulty=oldDifficulty;GlobalParams.ban=oldBan;
        });
    }
    private static void await(CountDownLatch latch) throws Exception { assertTrue(latch.await(10,TimeUnit.SECONDS)); }
    private static void uninterruptible(CountDownLatch latch) {
        boolean interrupted=false;
        for(;;)try { latch.await();break; }catch(InterruptedException e){interrupted=true;}
        if(interrupted)Thread.currentThread().interrupt();
    }
    private class FakeCtrl extends ChessCtrl {
        final CountDownLatch moved=new CountDownLatch(1);
        final AtomicInteger moves=new AtomicInteger();
        volatile int last=-1;
        volatile boolean offEdt;
        FakeCtrl(){super(record,null,null);}
        @Override public void chess(int x,int y){
            offEdt|=!SwingUtilities.isEventDispatchThread();last=Board.index(x,y);moves.incrementAndGet();
            record.setChess(x,y,2);record.setChessType(1);moved.countDown();
        }
        @Override public void updateControlButton(){offEdt|=!SwingUtilities.isEventDispatchThread();}
    }

    @Test public void oldTaskCannotLandOrClearNewTask() throws Exception {
        CountDownLatch oldStarted=new CountDownLatch(1),oldRelease=new CountDownLatch(1);
        CountDownLatch newStarted=new CountDownLatch(1),newRelease=new CountDownLatch(1);
        AtomicInteger calls=new AtomicInteger();FakeCtrl ctrl=new FakeCtrl();
        GameAI ai=new GameAI(){
            @Override public SearchResult search(SearchRequest request,BooleanSupplier cancelled){
                if(calls.incrementAndGet()==1){oldStarted.countDown();uninterruptible(oldRelease);return SearchResult.fallback(Board.index(8,8),null);}
                newStarted.countDown();uninterruptible(newRelease);return SearchResult.fallback(Board.index(9,9),null);
            }
        };
        controller=new AIController(record,ctrl,worker,ai);
        try {
            SwingUtilities.invokeAndWait(controller::makeMove);await(oldStarted);
            SwingUtilities.invokeAndWait(()->{controller.newGame();controller.makeMove();});
            oldRelease.countDown();await(newStarted);
            SwingUtilities.invokeAndWait(()->{assertTrue(controller.isThinking());assertEquals(0,ctrl.moves.get());});
            newRelease.countDown();await(ctrl.moved);
            SwingUtilities.invokeAndWait(()->{assertFalse(controller.isThinking());assertEquals(1,ctrl.moves.get());});
            assertEquals(Board.index(9,9),ctrl.last);assertFalse(ctrl.offEdt);
        } finally {oldRelease.countDown();newRelease.countDown();}
    }

    @Test public void invalidImportLeavesPendingAiAndTimerRunning() throws Exception {
        CountDownLatch started = new CountDownLatch(1), release = new CountDownLatch(1);
        FakeCtrl ctrl = new FakeCtrl();
        GameAI ai = new GameAI() {
            @Override public SearchResult search(SearchRequest request, BooleanSupplier cancelled) {
                started.countDown(); uninterruptible(release);
                return SearchResult.fallback(Board.index(8, 8), null);
            }
        };
        controller = new AIController(record, ctrl, worker, ai);
        java.nio.file.Path invalid = java.nio.file.Files.createTempFile("invalid-gobang-", ".save");
        try {
            java.nio.file.Files.writeString(invalid, "not a serialized record");
            SwingUtilities.invokeAndWait(() -> { record.startTimer(); controller.makeMove(); });
            await(started);
            long revision = record.getRevision();
            try {
                com.efun.gobang.record.ChessRecordPersistence.getInstance().readValidated(invalid.toString());
                fail("invalid import should fail");
            } catch (java.io.IOException expected) {
                assertEquals(revision, record.getRevision());
                assertTrue(record.isTimerRunning());
                assertTrue(controller.isThinking());
            }
            release.countDown(); await(ctrl.moved); assertEquals(1, ctrl.moves.get());
        } finally { release.countDown(); java.nio.file.Files.deleteIfExists(invalid); }
    }

    @Test public void pauseCancelsThenResumeUsesFreshTask() throws Exception {
        CountDownLatch started=new CountDownLatch(1),release=new CountDownLatch(1);AtomicInteger calls=new AtomicInteger();
        FakeCtrl ctrl=new FakeCtrl();
        GameAI ai=new GameAI(){
            @Override public SearchResult search(SearchRequest request,BooleanSupplier cancelled){
                if(calls.incrementAndGet()==1){started.countDown();uninterruptible(release);}
                return SearchResult.fallback(Board.index(8,8),null);
            }
        };
        controller=new AIController(record,ctrl,worker,ai);
        try {
            SwingUtilities.invokeAndWait(controller::makeMove);await(started);
            SwingUtilities.invokeAndWait(()->{controller.pause();record.setStatus(GameConst.STATE_PAUSE);assertFalse(controller.isThinking());});
            release.countDown();worker.submit(()->{}).get(10,TimeUnit.SECONDS);
            SwingUtilities.invokeAndWait(()->{assertEquals(0,ctrl.moves.get());record.setStatus(GameConst.STATE_START);controller.makeMove();});
            await(ctrl.moved);assertEquals(2,calls.get());assertFalse(ctrl.offEdt);
        } finally {release.countDown();}
    }

    @Test public void resignationCancelsPendingAiMove() throws Exception {
        CountDownLatch started = new CountDownLatch(1), release = new CountDownLatch(1);
        FakeCtrl ctrl = new FakeCtrl();
        GameAI ai = new GameAI() {
            @Override public SearchResult search(SearchRequest request, BooleanSupplier cancelled) {
                started.countDown();
                uninterruptible(release);
                return SearchResult.fallback(Board.index(8, 8), null);
            }
        };
        controller = new AIController(record, ctrl, worker, ai);
        ctrl.setAiController(controller);
        try {
            SwingUtilities.invokeAndWait(controller::makeMove);
            await(started);
            SwingUtilities.invokeAndWait(ctrl::resign);
            release.countDown();
            worker.submit(() -> {}).get(10, TimeUnit.SECONDS);
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(GameConst.STATE_END, record.getStatus());
                assertEquals(GameConst.CHESS_WHITE, record.getWinner());
                assertEquals(0, ctrl.moves.get());
                assertFalse(controller.isThinking());
            });
        } finally {
            release.countDown();
        }
    }

    @Test public void modeSwitchDiscardsPendingResultEvenAfterPause() throws Exception {
        CountDownLatch started = new CountDownLatch(1), release = new CountDownLatch(1);
        FakeCtrl ctrl = new FakeCtrl();
        GameAI ai = new GameAI() {
            @Override public SearchResult search(SearchRequest request, BooleanSupplier cancelled) {
                started.countDown(); uninterruptible(release);
                return SearchResult.fallback(Board.index(8, 8), null);
            }
        };
        controller = new AIController(record, ctrl, worker, ai);
        ctrl.setAiController(controller);
        try {
            SwingUtilities.invokeAndWait(controller::makeMove); await(started);
            SwingUtilities.invokeAndWait(() -> {
                ctrl.pause();
                ctrl.changeMode(GameConst.MODE_PERSONAL);
            });
            release.countDown(); worker.submit(() -> {}).get(10, TimeUnit.SECONDS);
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(0, ctrl.moves.get());
                assertFalse(controller.isThinking());
                assertEquals(GameConst.STATE_END, record.getStatus());
                assertEquals(GameConst.MODE_PERSONAL, record.getMode());
                assertEquals(0, record.getChess(7, 7));
            });
        } finally { release.countDown(); }
    }

    @Test public void aiCanOpenWhenPlayerUsesWhite() throws Exception {
        FakeCtrl ctrl = new FakeCtrl();
        record.setPlayerSide(GameConst.CHESS_WHITE);
        record.setChessType(GameConst.CHESS_BLACK);
        GameAI ai = new GameAI() {
            @Override public SearchResult search(SearchRequest request, BooleanSupplier cancelled) {
                assertEquals(GameConst.CHESS_BLACK, request.getSide());
                return SearchResult.fallback(Board.index(8, 8), null);
            }
        };
        controller = new AIController(record, ctrl, worker, ai);
        SwingUtilities.invokeAndWait(controller::makeMove);
        await(ctrl.moved);
        assertEquals(1, ctrl.moves.get());
    }

    @Test public void exceptionUsesLegalFallbackAndFinishes() throws Exception {
        FakeCtrl ctrl=new FakeCtrl();
        GameAI ai=new GameAI(){@Override public SearchResult search(SearchRequest r,BooleanSupplier c){throw new IllegalStateException("test failure");}};
        controller=new AIController(record,ctrl,worker,ai);
        SwingUtilities.invokeAndWait(controller::makeMove);await(ctrl.moved);
        SwingUtilities.invokeAndWait(()->assertFalse(controller.isThinking()));
        assertEquals(1,ctrl.moves.get());assertNotEquals(Board.index(7,7),ctrl.last);assertFalse(ctrl.offEdt);
    }

    @Test public void changedRulesDiscardAndRestartSnapshot() throws Exception {
        CountDownLatch started=new CountDownLatch(1),release=new CountDownLatch(1);AtomicInteger calls=new AtomicInteger();
        FakeCtrl ctrl=new FakeCtrl();
        GameAI ai=new GameAI(){@Override public SearchResult search(SearchRequest r,BooleanSupplier c){
            if(calls.incrementAndGet()==1){started.countDown();uninterruptible(release);}
            else assertTrue(r.isBanEnabled());
            return SearchResult.fallback(Board.index(8,8),null);
        }};
        controller=new AIController(record,ctrl,worker,ai);
        try {
            SwingUtilities.invokeAndWait(controller::makeMove);await(started);
            SwingUtilities.invokeAndWait(()->GlobalParams.ban=true);release.countDown();await(ctrl.moved);
            assertEquals(2,calls.get());assertEquals(1,ctrl.moves.get());
        }finally{release.countDown();}
    }

    @Test public void snapshotIsDefensiveAndRecordImportIncrementsRevision() {
        int[][] board=new int[15][15];board[7][7]=1;
        SearchRequest r=new SearchRequest(board,4,2,Difficulty.AMATEUR,true,GameConst.MODE_AI);
        board[7][7]=0;r.getBoard()[7][7]=2;assertEquals(1,r.getBoard()[7][7]);
        long rev=record.getRevision();ChessRecord.setChessRecord(record);
        assertTrue(record.getRevision()>rev);assertEquals(1,record.getChess(7,7));
    }

    @Test public void fullBoardEndsAsDrawWithoutMove() throws Exception {
        FakeCtrl ctrl=new FakeCtrl();
        GameAI ai=new GameAI(){@Override public SearchResult search(SearchRequest r,BooleanSupplier c){return SearchResult.fallback(-1,null);}};
        controller=new AIController(record,ctrl,worker,ai);
        CountDownLatch finished=new CountDownLatch(1);
        SwingUtilities.invokeAndWait(()->{
            for(int x=0;x<15;x++)for(int y=0;y<15;y++)record.setChess(x,y,(x+y)%2+1);
            controller.makeMove();
            javax.swing.Timer check=new javax.swing.Timer(10,e->{
                if(!controller.isThinking()){((javax.swing.Timer)e.getSource()).stop();finished.countDown();}
            });check.start();
        });
        await(finished);
        assertEquals(GameConst.STATE_END,record.getStatus());assertEquals(0,record.getWinner());assertEquals(0,ctrl.moves.get());
    }
}
