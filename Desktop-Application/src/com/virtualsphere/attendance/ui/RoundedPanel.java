package com.virtualsphere.attendance.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

import javax.swing.JPanel;

/** Rounded panel with a fill and optional outline; optional width/height hints override its preferred size. */
public class RoundedPanel extends JPanel {

	private final int radius;
	private Color fill;
	private final Color outline;
	private int widthHint = -1;
	private int heightHint = -1;

	public RoundedPanel(LayoutManager layout, int radius, Color fill, Color outline) {
		super(layout);
		this.radius = radius;
		this.fill = fill;
		this.outline = outline;
		setOpaque(false);
	}

	public void setFill(Color fill) {
		this.fill = fill;
		repaint();
	}

	public void setWidthHint(int width) {
		widthHint = width;
	}

	public void setHeightHint(int height) {
		heightHint = height;
	}

	@Override
	public Dimension getPreferredSize() {
		Dimension size = super.getPreferredSize();
		if (widthHint > 0) {
			size.width = widthHint;
		}
		if (heightHint > 0) {
			size.height = heightHint;
		}
		return size;
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(fill);
		g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
		if (outline != null) {
			g2.setColor(outline);
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
		}
		g2.dispose();
	}
}
