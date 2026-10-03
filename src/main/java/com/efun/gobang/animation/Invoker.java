package com.efun.gobang.animation;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.Timer;

/**
 * 一个简单的窗口动画显示工具
 */
public class Invoker implements ActionListener{
    private static final int ANIMATION_INTERVAL=10;
    private static final int ANIMATION_FRAMES=10;
    /**
     * 调用此静态方法显示窗口，可以出现动画效果
     * 被显示的窗口是任何继承自Window的窗口，包括显示模态的对话框
     */
    public static void show(Window w){
        if(w.isVisible())
            w.setVisible(false);
        new Invoker(w).invoke();
    }
    //要被显示的窗口
    private Window window;
    //窗口全部展开时大小
    private Dimension full_size;
    //动画定时器
    private Timer timer;
    //当前动画帧
    private int frameIndex;
    private Invoker(Window w){
        window=w;
        full_size=window.getSize();
        Point loc = window.getLocation();  // 保存位置
        timer=new Timer(15, this);
        frameIndex=0;
        window.setSize(0, 0);
        window.setLocation(loc);  // 恢复位置，避免动画导致位置漂移
    }
    private void invoke(){
        if(!window.isVisible()){
            timer.start();
            window.setVisible(true);
        }
    }
    public void actionPerformed(ActionEvent e) {
        int w=full_size.width*frameIndex/ANIMATION_FRAMES;
        int h=full_size.height*frameIndex/ANIMATION_FRAMES;
        window.setSize(w, h);
        window.repaint();
        if(frameIndex==ANIMATION_FRAMES){
            //最后一帧，停止时钟，释放资源
            timer.stop();
            timer=null;
            window=null;
            full_size=null;
        }else
            frameIndex++;
    }
}
