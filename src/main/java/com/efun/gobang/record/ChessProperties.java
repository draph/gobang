package com.efun.gobang.record;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @description: 棋子属性
 * @author: efun
 * @create: 2019/8/12 18:29
 */
@Getter
@Setter
public class ChessProperties implements Serializable {
	private static final long serialVersionUID = 3364788164660958414L;
	private int x;
	private int y;
	private int type;	//黑|白
	
	
}
