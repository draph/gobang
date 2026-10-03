package com.efun.gobang.ui.base;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Image;

import com.efun.gobang.util.Resource;

/**
 * 图片面板
 */
public class ImagePanel extends AntiAliasedPanel {
	private Image img = null;
	
	public ImagePanel(String imgPath){
		img =Resource.getImage(imgPath).getImage();
		Dimension size = new Dimension(img.getWidth(null),
									   img.getHeight(null));
		setSize(size);
		setPreferredSize(size);
		setMinimumSize(size);
		setMaximumSize(size);
		setLayout(null);
	}
	
	public ImagePanel(String imgPath, int width, int height){
		if(imgPath != null)
			img =Resource.getImage(imgPath).getImage();
		Dimension size = new Dimension(width,height);
		setSize(size);
		setPreferredSize(size);
		setMinimumSize(size);
		setMaximumSize(size);
		setLayout(null);
	}

	  @Override
	  
	  protected void paintComponent(Graphics g){
		  if(img!=null)
			  g.drawImage(img, 0, 0, this.getWidth(), this.getHeight(), this);
	}
	
	public void refreshBackground(String imgPath){
		if(imgPath==null) img=null;
		else
			img =Resource.getImage(imgPath).getImage();
	}
}
