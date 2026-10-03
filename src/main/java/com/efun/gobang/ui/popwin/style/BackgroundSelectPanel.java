package com.efun.gobang.ui.popwin.style;

import com.efun.gobang.ui.constant.ViewConst;
import java.awt.FlowLayout;

import javax.swing.JPanel;


/**
 * @description: 背景选择
 * @author: efun
 * @create: 2019/8/12 19:36
 */
public class BackgroundSelectPanel extends JPanel{
	public BackgroundSelectPanel(){
		init();
	}
	
	private void init(){
		setOpaque(false);
		setLayout(new FlowLayout(FlowLayout.CENTER,1,1));
		setSize(183,51);
		StyleImageLabel[] bgs = new StyleImageLabel[ViewConst.IMGS_BG.length];
		int index;	//序号
		int len = bgs.length;
		for(index=0;index<len;index++){
			bgs[index] = new StyleImageLabel(60,50);
			bgs[index].setImage(ViewConst.IMGS_BG[index]);
			bgs[index].setId(index);
			add(bgs[index]);
		}
	}
}



