package com.virtualsphere.attendance.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JToggleButton;

/** iOS-style pill toggle switch, matching the vendor app's "Enable/Disable X" controls. */
public final class ToggleSwitch extends JToggleButton {

	private static final Color ON_COLOR = Theme.ACCENT;
	private static final Color OFF_COLOR = Theme.SWITCH_OFF;

	public ToggleSwitch(boolean selected) {
		super();
		setSelected(selected);
		Dimension size = new Dimension(40, 22);
		setPreferredSize(size);
		setMinimumSize(size);
		setMaximumSize(size);
		setContentAreaFilled(false);
		setBorderPainted(false);
		setFocusPainted(false);
		setCursor(new Cursor(Cursor.HAND_CURSOR));
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		int w = getWidth();
		int h = getHeight();
		g2.setColor(isSelected() ? ON_COLOR : OFF_COLOR);
		g2.fillRoundRect(0, 0, w, h, h, h);

		int knobDiameter = h - 4;
		int knobX = isSelected() ? w - knobDiameter - 2 : 2;
		g2.setColor(Color.WHITE);
		g2.fillOval(knobX, 2, knobDiameter, knobDiameter);

		g2.dispose();
	}
}
