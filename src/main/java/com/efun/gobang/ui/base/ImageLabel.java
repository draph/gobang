package com.efun.gobang.ui.base;

import java.awt.Dimension;
import java.awt.Graphics;

import javax.swing.ImageIcon;
import javax.swing.JLabel;

import com.efun.gobang.util.Resource;

/**
 * 图片标签
 */
@SuppressWarnings("serial")
public class ImageLabel extends JLabel {
	ImageIcon icon;
	
	public ImageLabel(String imgPath){
		icon = Resource.getImage(imgPath);
		createImageLabel();
	}
	
	public ImageLabel(String imgPath, int width, int height){
		icon = Resource.getImage(imgPath);
		createImageLabel(width,height);
	}
    
	private void createImageLabel(){
		createImageLabel(icon.getImage().getWidth(null),
				icon.getImage().getHeight(null));
	}
	
    private void createImageLabel(int width,int height){
    	Dimension size = new Dimension(width, height);
    	setSize(size);
    	setPreferredSize(size);
    	setMaximumSize(size);
    	setMinimumSize(size);
    }
    
    public void paint(Graphics g) {
        if(icon!=null)
        	g.drawImage(icon.getImage(), 0, 0, this.getWidth(), this.getHeight(), this);
    }
    
    public void refreshBackground(String imgPath){
		if(imgPath==null) icon=null;
		else
			icon =Resource.getImage(imgPath);
		repaint();
	}
}

