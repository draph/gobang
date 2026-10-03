package com.efun.gobang.ui.base;

import java.awt.Container;
import javax.swing.JComponent;
import javax.swing.RepaintManager;
import com.efun.gobang.ui.GobangPanel;

public class FullRepaintManager extends RepaintManager {

	public void addDirtyRegion(JComponent comp, int x, int y, int w, int h) {
		super.addDirtyRegion(comp, x, y, w, h);
		Container current = comp;
		while (current != null && !(current instanceof GobangPanel))
			current = current.getParent();
		if (current instanceof GobangPanel game && comp != game)
			super.addDirtyRegion(game, 0, 0, game.getWidth(), game.getHeight());
	}

}
