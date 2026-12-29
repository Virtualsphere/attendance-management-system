package com.virtualsphere.attendance.ui;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Slim, arrowless scroll bar for dark mode, where the system one would stay light. Installed by {@link Theme}. */
public final class DarkScrollBarUI extends BasicScrollBarUI {

	private static final int THICKNESS = 12;

	public static ComponentUI createUI(JComponent c) {
		return new DarkScrollBarUI();
	}

	@Override
	protected JButton createDecreaseButton(int orientation) {
		return zeroButton();
	}

	@Override
	protected JButton createIncreaseButton(int orientation) {
		return zeroButton();
	}

	@Override
	public Dimension getPreferredSize(JComponent c) {
		return scrollbar.getOrientation() == VERTICAL ? new Dimension(THICKNESS, 48) : new Dimension(48, THICKNESS);
	}

	@Override
	protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
		g.setColor(Theme.CARD_BG);
		g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
	}

	@Override
	protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
		if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
			return;
		}
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(isDragging || isThumbRollover() ? Theme.TEXT_MUTED : Theme.FIELD_BORDER);
		int inset = 3;
		int arc = THICKNESS - inset * 2;
		g2.fillRoundRect(thumbBounds.x + inset, thumbBounds.y + inset,
				thumbBounds.width - inset * 2, thumbBounds.height - inset * 2, arc, arc);
		g2.dispose();
	}

	private static JButton zeroButton() {
		JButton button = new JButton();
		Dimension zero = new Dimension(0, 0);
		button.setPreferredSize(zero);
		button.setMinimumSize(zero);
		button.setMaximumSize(zero);
		return button;
	}
}
