package com.virtualsphere.attendance.ui;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** Paints the "nothing here yet" illustration: a glyph in a soft circle with sparkles, a title and hint lines. */
public final class EmptyState {


	/** Draws into {@code g2} centered in {@code area}; pass a copy of the graphics. */
	public static void paint(Graphics2D g2, Rectangle area, Glyph glyph, String title, String... lines) {
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		int cx = area.x + area.width / 2;
		int circle = 76;
		int top = area.y + Math.max(24, (area.height - (circle + 80)) / 2);

		g2.setColor(ACCENT_SOFT);
		g2.fill(new Ellipse2D.Double(cx - circle / 2.0, top, circle, circle));
		g2.setColor(SPARKLE);
		fillSparkle(g2, cx + circle / 2.0 + 4, top + 2, 4);
		fillSparkle(g2, cx - circle / 2.0 - 8, top + 14, 3);
		fillSparkle(g2, cx + circle / 2.0 + 12, top + circle / 2.0 + 6, 2.5);
		g2.fill(new Ellipse2D.Double(cx - circle / 2.0 - 10, top + circle - 12, 3, 3));
		int iconSize = 34;
		Graphics2D iconGraphics = (Graphics2D) g2.create();
		GlyphIcon.draw(iconGraphics, glyph, cx - iconSize / 2.0, top + (circle - iconSize) / 2.0, iconSize, ACCENT);
		iconGraphics.dispose();

		int y = top + circle + 30;
		g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 16));
		g2.setColor(TEXT_PRIMARY);
		FontMetrics fm = g2.getFontMetrics();
		g2.drawString(title, cx - fm.stringWidth(title) / 2, y);
		g2.setFont(FONT_LABEL);
		g2.setColor(TEXT_MUTED);
		fm = g2.getFontMetrics();
		for (String line : lines) {
			y += fm.getHeight() + 2;
			g2.drawString(line, cx - fm.stringWidth(line) / 2, y);
		}
	}

	private static void fillSparkle(Graphics2D g2, double cx, double cy, double r) {
		Path2D.Double star = new Path2D.Double();
		star.moveTo(cx, cy - r);
		star.quadTo(cx, cy, cx + r, cy);
		star.quadTo(cx, cy, cx, cy + r);
		star.quadTo(cx, cy, cx - r, cy);
		star.quadTo(cx, cy, cx, cy - r);
		g2.fill(star);
	}

	private EmptyState() {
	}
}
