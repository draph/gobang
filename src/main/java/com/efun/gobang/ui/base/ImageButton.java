package com.efun.gobang.ui.base;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Insets;

import javax.swing.ImageIcon;
import javax.swing.JButton;

import com.efun.gobang.util.Resource;

/**
 * 图片按钮
 */
@SuppressWarnings("serial")
public class ImageButton extends JButton {
	ImageIcon icon;
	
	public ImageButton(String imgPath){
		icon = Resource.getImage(imgPath);
		createImageButton();
	}
	
	public ImageButton(String imgPath, int width, int height){
		icon = Resource.getImage(imgPath);
		createImageButton(width,height);
	}
	
	
	private void createImageButton(){
		createImageButton(icon.getImage().getWidth(null),
				icon.getImage().getHeight(null));
	}
	
	private void createImageButton(int width, int height){
		Dimension size = new Dimension(width,height);
		setSize(size);
		setPreferredSize(size);
		setMaximumSize(size);
		setMinimumSize(size);
		setMargin(new Insets(0,0,0,0));
		setIconTextGap(0);
		setBorder(null);
		setContentAreaFilled(false);
		setText(null);
		setOpaque(false);
	}
	
	 protected void paintComponent(Graphics g){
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
