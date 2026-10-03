package com.efun.gobang.ui.popwin.style;

import com.efun.gobang.ui.constant.ViewConst;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

import com.efun.gobang.params.GlobalParams;
import com.efun.gobang.ui.factory.ComponentFactory;
import com.efun.gobang.util.Resource;

/**
 * @description: 样式选择项的组件
 * @author: efun
 * @create: 2019/8/12 19:38
 */
public class StyleImageLabel extends JLabel {
    private Image image;
    private String s = null;
    int x,y;
    private int id;	//组件ID
    public StyleImageLabel(int x,int y){
    	this.x=x;
    	this.y=y;
    	setProperties();
    	addAction();
    }
    
    private void setProperties(){
    	Dimension size = new Dimension(x, y);
    	setSize(size);
    	setOpaque(false);
    	setPreferredSize(size);
    	setMaximumSize(size);
    	setMinimumSize(size);
    	setSelected(false);
    }
    
    String[] stylePics = null;
    private void addAction(){
    	addMouseListener(new MouseAdapter(){
			@Override
			public void mouseEntered(MouseEvent e) {
				setSelected(true);
				setToolTipText(ViewConst.IMGS_BG_TIP[id]);
				ComponentFactory.getGobangPanel().refreshBackground(ViewConst.IMGS_BG[id]);
			}
			@Override
			public void mouseExited(MouseEvent e) {
				setSelected(false);
				ComponentFactory.getGobangPanel().refreshBackground(ViewConst.IMGS_BG[GlobalParams.bgId]);
			}
			@Override
			public void mouseClicked(MouseEvent e) {
				GlobalParams.bgId = id;
				ComponentFactory.getGobangPanel().refreshBackground(ViewConst.IMGS_BG[id]);
				ComponentFactory.getStyleChangeWindow().close();
			}
		});
    }
    
    public void paint(Graphics g) {
    	super.paint(g);
        if(image!=null)
        	g.drawImage(image, 1, 1, this.getWidth()-2, this.getHeight()-2, this);
    }

    /**
     * 设置图片
     *
     * @param s : 图片路径
     */
    public void setImage(String s) {
    	if(s==null) image=null;
    	else
    		image = Resource.getImage(s).getImage();
        this.s = s;
    }
    /**
     *
     * @return 图片路径
     */
    public String getImg() {
        return s;
    }
    
    public void setSelected(boolean sel){
    	if(sel)
    		setBorder(BorderFactory.createLineBorder(Color.BLACK,1));
    	else
    		setBorder(BorderFactory.createLineBorder(Color.WHITE,1));
    }
    
    public void setId(int id){
    	this.id = id;
    }
    
}
