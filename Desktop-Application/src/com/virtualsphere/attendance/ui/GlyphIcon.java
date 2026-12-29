package com.virtualsphere.attendance.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

/** Small vector line icons, drawn on a 16x16 grid and scaled to the requested size. */
public final class GlyphIcon implements Icon {

	private final Glyph glyph;
	private final int size;
	private final Color color;

	public GlyphIcon(Glyph glyph, int size, Color color) {
		this.glyph = glyph;
		this.size = size;
		this.color = color;
	}

	@Override
	public int getIconWidth() {
		return size;
	}

	@Override
	public int getIconHeight() {
		return size;
	}

	@Override
	public void paintIcon(Component c, Graphics g, int x, int y) {
		Graphics2D g2 = (Graphics2D) g.create();
		draw(g2, glyph, x, y, size, color);
		g2.dispose();
	}

	/** Draws into {@code g2}, changing its transform — pass a copy. */
	public static void draw(Graphics2D g2, Glyph glyph, double x, double y, int size, Color color) {
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g2.translate(x, y);
		g2.scale(size / 16.0, size / 16.0);
		g2.setColor(color);
		g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

		switch (glyph) {
			case LINK -> drawLink(g2);
			case UNLINK -> {
				drawLink(g2);
				g2.draw(new Line2D.Double(2.5, 2.5, 13.5, 13.5));
			}
			case BARS -> {
				g2.fill(new RoundRectangle2D.Double(2, 9, 3, 5.5, 1, 1));
				g2.fill(new RoundRectangle2D.Double(6.5, 5.5, 3, 9, 1, 1));
				g2.fill(new RoundRectangle2D.Double(11, 1.5, 3, 13, 1, 1));
			}
			case CHIP -> {
				g2.draw(new RoundRectangle2D.Double(4, 4, 8, 8, 2, 2));
				for (double v : new double[] { 6.5, 9.5 }) {
					g2.draw(new Line2D.Double(v, 1.5, v, 4));
					g2.draw(new Line2D.Double(v, 12, v, 14.5));
					g2.draw(new Line2D.Double(1.5, v, 4, v));
					g2.draw(new Line2D.Double(12, v, 14.5, v));
				}
			}
			case LAYERS -> {
				g2.draw(polygon(8, 1.5, 14.5, 5, 8, 8.5, 1.5, 5));
				g2.draw(polyline(1.5, 8, 8, 11.5, 14.5, 8));
				g2.draw(polyline(1.5, 11, 8, 14.5, 14.5, 11));
			}
			case INFO -> {
				g2.fill(new Ellipse2D.Double(0, 0, 16, 16));
				g2.setColor(Color.WHITE);
				g2.fill(new Ellipse2D.Double(7, 3.5, 2, 2));
				g2.fill(new RoundRectangle2D.Double(7, 6.8, 2, 6, 1, 1));
			}
			case CLOCK -> {
				g2.draw(new Ellipse2D.Double(1.5, 1.5, 13, 13));
				g2.draw(polyline(8, 4.5, 8, 8, 10.5, 9.5));
			}
			case GLOBE -> {
				g2.draw(new Ellipse2D.Double(1.5, 1.5, 13, 13));
				g2.draw(new Ellipse2D.Double(5, 1.5, 6, 13));
				g2.draw(new Line2D.Double(1.5, 8, 14.5, 8));
			}
			case SERIAL -> {
				g2.draw(new RoundRectangle2D.Double(1.5, 4.5, 13, 7, 2, 2));
				for (double cx : new double[] { 4.8, 8, 11.2 }) {
					g2.fill(new Ellipse2D.Double(cx - 0.9, 7.1, 1.8, 1.8));
				}
			}
			case SEARCH -> {
				g2.draw(new Ellipse2D.Double(2, 2, 9, 9));
				g2.draw(new Line2D.Double(10, 10, 14, 14));
			}
			case CLOSE -> {
				g2.draw(new Line2D.Double(4, 4, 12, 12));
				g2.draw(new Line2D.Double(12, 4, 4, 12));
			}
			case REFRESH -> {
				g2.draw(new Arc2D.Double(2, 2, 12, 12, 60, 290, Arc2D.OPEN));
				g2.draw(polyline(8.3, 1.4, 11, 2.8, 10, 5.6));
			}
			case CODE -> {
				g2.draw(polyline(5.5, 4, 1.5, 8, 5.5, 12));
				g2.draw(polyline(10.5, 4, 14.5, 8, 10.5, 12));
			}
			case HASH -> {
				g2.draw(new Line2D.Double(6.5, 2, 5, 14));
				g2.draw(new Line2D.Double(11, 2, 9.5, 14));
				g2.draw(new Line2D.Double(2.5, 6, 14, 6));
				g2.draw(new Line2D.Double(2, 10, 13.5, 10));
			}
			case DOC -> {
				g2.draw(polygon(3.5, 1.5, 9.5, 1.5, 12.5, 4.5, 12.5, 14.5, 3.5, 14.5));
				g2.draw(new Line2D.Double(6, 8.5, 10, 8.5));
				g2.draw(new Line2D.Double(6, 11.5, 10, 11.5));
			}
			case ANTENNA -> {
				g2.fill(new Ellipse2D.Double(6.3, 6.3, 3.4, 3.4));
				g2.draw(new Arc2D.Double(4, 4, 8, 8, 130, 100, Arc2D.OPEN));
				g2.draw(new Arc2D.Double(4, 4, 8, 8, -50, 100, Arc2D.OPEN));
				g2.draw(new Arc2D.Double(1, 1, 14, 14, 125, 110, Arc2D.OPEN));
				g2.draw(new Arc2D.Double(1, 1, 14, 14, -55, 110, Arc2D.OPEN));
			}
			case CHEVRON -> g2.draw(polyline(4, 6, 8, 10, 12, 6));
			case CHEVRON_RIGHT -> g2.draw(polyline(6, 4, 10, 8, 6, 12));
			case DOT -> g2.fill(new Ellipse2D.Double(3, 3, 10, 10));
			case WIFI -> {
				for (double r : new double[] { 3.5, 7, 10.5 }) {
					g2.draw(new Arc2D.Double(8 - r, 13 - r, r * 2, r * 2, 45, 90, Arc2D.OPEN));
				}
				g2.fill(new Ellipse2D.Double(7, 12, 2, 2));
			}
			case BOX -> {
				g2.draw(new RoundRectangle2D.Double(1.5, 2, 13, 3.5, 1.5, 1.5));
				g2.draw(polyline(2.5, 5.5, 2.5, 14, 13.5, 14, 13.5, 5.5));
				g2.draw(new Line2D.Double(6, 8.5, 10, 8.5));
			}
			case GEAR -> {
				g2.draw(new Ellipse2D.Double(5.5, 5.5, 5, 5));
				g2.draw(new Ellipse2D.Double(3, 3, 10, 10));
				for (int i = 0; i < 8; i++) {
					double a = Math.PI / 4 * i;
					g2.draw(new Line2D.Double(8 + 5 * Math.cos(a), 8 + 5 * Math.sin(a),
							8 + 6.8 * Math.cos(a), 8 + 6.8 * Math.sin(a)));
				}
			}
			case TAG -> {
				g2.draw(polygon(1.5, 1.5, 8, 1.5, 14.5, 8, 8, 14.5, 1.5, 8));
				g2.fill(new Ellipse2D.Double(4, 4, 2, 2));
			}
			case WRENCH -> {
				g2.draw(new Ellipse2D.Double(8, 2, 6, 6));
				g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g2.draw(new Line2D.Double(2.5, 13.5, 8.8, 7.2));
			}
			case DOWNLOAD -> {
				g2.draw(new Line2D.Double(8, 1.5, 8, 10));
				g2.draw(polyline(4.5, 6.5, 8, 10, 11.5, 6.5));
				g2.draw(polyline(2, 11, 2, 14, 14, 14, 14, 11));
			}
			case BOLT -> g2.draw(polygon(9, 1, 3, 9, 8, 9, 7, 15, 13, 7, 8, 7));
			case HELP -> {
				g2.draw(new Ellipse2D.Double(1.5, 1.5, 13, 13));
				g2.draw(new Arc2D.Double(5.75, 4, 4.5, 4.5, 160, -250, Arc2D.OPEN));
				g2.draw(new Line2D.Double(8, 8.5, 8, 9.6));
				g2.fill(new Ellipse2D.Double(7.25, 11, 1.5, 1.5));
			}
			case FILTER -> g2.draw(polygon(1.5, 2.5, 14.5, 2.5, 9.5, 8.5, 9.5, 14, 6.5, 12.5, 6.5, 8.5));
			case MONITOR -> {
				g2.draw(new RoundRectangle2D.Double(1.5, 2, 13, 9, 2, 2));
				g2.draw(new Line2D.Double(8, 11, 8, 14));
				g2.draw(new Line2D.Double(5.5, 14, 10.5, 14));
			}
			case PLAY -> g2.fill(polygon(4.5, 2.5, 13.5, 8, 4.5, 13.5));
			case STOP -> g2.fill(new RoundRectangle2D.Double(3.5, 3.5, 9, 9, 2, 2));
			case TRASH -> {
				g2.draw(new Line2D.Double(2, 4, 14, 4));
				g2.draw(polyline(6, 4, 6, 2, 10, 2, 10, 4));
				g2.draw(polyline(3.5, 4, 4.5, 14.5, 11.5, 14.5, 12.5, 4));
				g2.draw(new Line2D.Double(6.8, 7, 6.8, 11.5));
				g2.draw(new Line2D.Double(9.2, 7, 9.2, 11.5));
			}
			case EXPORT -> {
				g2.draw(new Line2D.Double(8, 10.5, 8, 1.5));
				g2.draw(polyline(4.5, 5, 8, 1.5, 11.5, 5));
				g2.draw(polyline(2, 9.5, 2, 14, 14, 14, 14, 9.5));
			}
			case SLIDERS -> {
				g2.draw(new Line2D.Double(2, 4, 14, 4));
				g2.draw(new Line2D.Double(2, 8, 14, 8));
				g2.draw(new Line2D.Double(2, 12, 14, 12));
				g2.fill(new Ellipse2D.Double(8.5, 2.2, 3.6, 3.6));
				g2.fill(new Ellipse2D.Double(3.5, 6.2, 3.6, 3.6));
				g2.fill(new Ellipse2D.Double(9.5, 10.2, 3.6, 3.6));
			}
			case COLUMNS -> {
				g2.draw(new RoundRectangle2D.Double(1.5, 2.5, 13, 11, 2, 2));
				g2.draw(new Line2D.Double(6, 2.5, 6, 13.5));
				g2.draw(new Line2D.Double(10, 2.5, 10, 13.5));
			}
			case STOPWATCH -> {
				g2.draw(new Ellipse2D.Double(2.5, 3.5, 11, 11));
				g2.draw(new Line2D.Double(6.5, 1.5, 9.5, 1.5));
				g2.draw(new Line2D.Double(8, 1.5, 8, 3.5));
				g2.draw(new Line2D.Double(8, 9, 10, 6.5));
			}
			case BROADCAST -> {
				g2.fill(new Ellipse2D.Double(6.6, 5.6, 2.8, 2.8));
				g2.draw(new Line2D.Double(8, 8.5, 8, 14.5));
				g2.draw(new Arc2D.Double(4.5, 3.5, 7, 7, 135, 90, Arc2D.OPEN));
				g2.draw(new Arc2D.Double(4.5, 3.5, 7, 7, -45, 90, Arc2D.OPEN));
				g2.draw(new Arc2D.Double(1.5, 0.5, 13, 13, 140, 80, Arc2D.OPEN));
				g2.draw(new Arc2D.Double(1.5, 0.5, 13, 13, -40, 80, Arc2D.OPEN));
			}
			case DATABASE -> {
				g2.draw(new Ellipse2D.Double(2.5, 1.5, 11, 4));
				g2.draw(new Line2D.Double(2.5, 3.5, 2.5, 12.5));
				g2.draw(new Line2D.Double(13.5, 3.5, 13.5, 12.5));
				g2.draw(new Arc2D.Double(2.5, 6, 11, 4, 180, 180, Arc2D.OPEN));
				g2.draw(new Arc2D.Double(2.5, 10.5, 11, 4, 180, 180, Arc2D.OPEN));
			}
			case BELL -> {
				g2.draw(polyline(3, 12, 4.5, 10, 4.5, 6.5));
				g2.draw(new Arc2D.Double(4.5, 2.5, 7, 8, 0, 180, Arc2D.OPEN));
				g2.draw(polyline(11.5, 6.5, 11.5, 10, 13, 12, 3, 12));
				g2.draw(new Arc2D.Double(6.5, 12.5, 3, 3, 180, 180, Arc2D.OPEN));
			}
			case ACTIVITY -> g2.draw(polyline(1.5, 8.5, 4.5, 8.5, 6.5, 3, 9.5, 13.5, 11.5, 8.5, 14.5, 8.5));
			case CHEVRON_UP -> g2.draw(polyline(4, 10, 8, 6, 12, 10));
			case PENCIL -> {
				g2.draw(polygon(10.5, 2.5, 13.5, 5.5, 5.5, 13.5, 2.5, 13.5, 2.5, 10.5));
				g2.draw(new Line2D.Double(8.5, 4.5, 11.5, 7.5));
			}
			case SAVE -> {
				g2.draw(polygon(2.5, 2.5, 11, 2.5, 13.5, 5, 13.5, 13.5, 2.5, 13.5));
				g2.draw(polyline(5, 2.5, 5, 6, 10, 6, 10, 2.5));
				g2.draw(new RoundRectangle2D.Double(5, 9, 6, 4.5, 1, 1));
			}
			case LOCK -> {
				g2.draw(new RoundRectangle2D.Double(3, 7, 10, 7.5, 2, 2));
				g2.draw(new Arc2D.Double(5, 2, 6, 8, 0, 180, Arc2D.OPEN));
				g2.draw(new Line2D.Double(5, 6, 5, 7));
				g2.draw(new Line2D.Double(11, 6, 11, 7));
				g2.fill(new Ellipse2D.Double(7.1, 9.6, 1.8, 1.8));
			}
			case PLUG -> {
				g2.draw(new Line2D.Double(6, 1.5, 6, 5));
				g2.draw(new Line2D.Double(10, 1.5, 10, 5));
				g2.draw(polyline(3.5, 5, 12.5, 5, 12.5, 8, 10, 11, 6, 11, 3.5, 8, 3.5, 5));
				g2.draw(new Line2D.Double(8, 11, 8, 14.5));
			}
			case BULB -> {
				g2.draw(new Arc2D.Double(3, 1.5, 10, 10, -40, 260, Arc2D.OPEN));
				g2.draw(polyline(4.2, 9.7, 6, 11.5, 6, 12.5));
				g2.draw(polyline(11.8, 9.7, 10, 11.5, 10, 12.5));
				g2.draw(new Line2D.Double(6, 12.5, 10, 12.5));
				g2.draw(new Line2D.Double(6.8, 14.5, 9.2, 14.5));
			}
			case CARD -> {
				g2.draw(new RoundRectangle2D.Double(1.5, 3, 13, 10, 2, 2));
				g2.draw(new Line2D.Double(1.5, 6.5, 14.5, 6.5));
				g2.draw(new Line2D.Double(4, 10, 7, 10));
			}
			case SEND -> {
				g2.draw(polygon(14.5, 1.5, 1.5, 7, 7, 9, 9, 14.5));
				g2.draw(new Line2D.Double(14.5, 1.5, 7, 9));
			}
			case ARROW_RIGHT -> {
				g2.draw(new Line2D.Double(3, 8, 13, 8));
				g2.draw(polyline(9, 4, 13, 8, 9, 12));
			}
			case FOLDER -> g2.draw(polygon(1.5, 3.5, 6, 3.5, 7.5, 5.5, 14.5, 5.5, 14.5, 13, 1.5, 13));
			case TERMINAL -> {
				g2.draw(new RoundRectangle2D.Double(1.5, 2.5, 13, 11, 2, 2));
				g2.draw(polyline(4.5, 6, 6.5, 8, 4.5, 10));
				g2.draw(new Line2D.Double(8, 10, 11, 10));
			}
			case GRID -> {
				g2.draw(new RoundRectangle2D.Double(1.5, 1.5, 5.5, 5.5, 1.5, 1.5));
				g2.draw(new RoundRectangle2D.Double(9, 1.5, 5.5, 5.5, 1.5, 1.5));
				g2.draw(new RoundRectangle2D.Double(1.5, 9, 5.5, 5.5, 1.5, 1.5));
				g2.draw(new RoundRectangle2D.Double(9, 9, 5.5, 5.5, 1.5, 1.5));
			}
			case USER -> {
				g2.draw(new Ellipse2D.Double(5, 1.5, 6, 6));
				g2.draw(new Arc2D.Double(2, 9, 12, 10, 0, 180, Arc2D.OPEN));
			}
			case USERS -> {
				g2.draw(new Ellipse2D.Double(2.5, 2.5, 5, 5));
				g2.draw(new Arc2D.Double(0.5, 9.5, 9, 8, 0, 180, Arc2D.OPEN));
				g2.draw(new Arc2D.Double(9, 2.5, 5, 5, -90, 240, Arc2D.OPEN));
				g2.draw(new Arc2D.Double(9.5, 9.5, 6, 8, 0, 100, Arc2D.OPEN));
			}
			case MAP_PIN -> {
				Path2D.Double pin = new Path2D.Double();
				pin.moveTo(8, 15);
				pin.curveTo(4, 10.5, 2.5, 8, 2.5, 6);
				pin.curveTo(2.5, 3, 5, 1, 8, 1);
				pin.curveTo(11, 1, 13.5, 3, 13.5, 6);
				pin.curveTo(13.5, 8, 12, 10.5, 8, 15);
				g2.draw(pin);
				g2.draw(new Ellipse2D.Double(6, 4, 4, 4));
			}
			case LOGOUT -> {
				g2.draw(polyline(6.5, 2, 2, 2, 2, 14, 6.5, 14));
				g2.draw(new Line2D.Double(6, 8, 14.5, 8));
				g2.draw(polyline(11, 4.5, 14.5, 8, 11, 11.5));
			}
			case PLUS -> {
				g2.draw(new Line2D.Double(8, 2.5, 8, 13.5));
				g2.draw(new Line2D.Double(2.5, 8, 13.5, 8));
			}
			case ALERT -> {
				g2.draw(polygon(8, 1.5, 15, 14, 1, 14));
				g2.draw(new Line2D.Double(8, 6, 8, 9.5));
				g2.fill(new Ellipse2D.Double(7.25, 11, 1.5, 1.5));
			}
			case CHECK -> g2.draw(polyline(2.5, 8.5, 6.5, 12.5, 13.5, 4));
			case SHIELD -> {
				Path2D.Double shield = new Path2D.Double();
				shield.moveTo(8, 1.5);
				shield.lineTo(13.5, 3.5);
				shield.curveTo(13.5, 9, 11.5, 12.5, 8, 14.5);
				shield.curveTo(4.5, 12.5, 2.5, 9, 2.5, 3.5);
				shield.closePath();
				g2.draw(shield);
				g2.draw(polyline(5.5, 8, 7.3, 9.8, 10.5, 6.3));
			}
			case EYE -> {
				Path2D.Double eye = new Path2D.Double();
				eye.moveTo(1, 8);
				eye.quadTo(8, 0, 15, 8);
				eye.quadTo(8, 16, 1, 8);
				g2.draw(eye);
				g2.draw(new Ellipse2D.Double(5.75, 5.75, 4.5, 4.5));
			}
			case CALENDAR -> {
				g2.draw(new RoundRectangle2D.Double(1.5, 3, 13, 11.5, 2, 2));
				g2.draw(new Line2D.Double(1.5, 6.5, 14.5, 6.5));
				g2.draw(new Line2D.Double(5, 1.5, 5, 4.5));
				g2.draw(new Line2D.Double(11, 1.5, 11, 4.5));
			}
			case SERVER -> {
				g2.draw(new RoundRectangle2D.Double(1.5, 1.5, 13, 5.5, 2, 2));
				g2.draw(new RoundRectangle2D.Double(1.5, 9, 13, 5.5, 2, 2));
				g2.fill(new Ellipse2D.Double(3.5, 3.5, 1.8, 1.8));
				g2.fill(new Ellipse2D.Double(3.5, 11, 1.8, 1.8));
			}
			case LIST -> {
				for (double row : new double[] { 3.5, 8, 12.5 }) {
					g2.fill(new Ellipse2D.Double(1.5, row - 1, 2, 2));
					g2.draw(new Line2D.Double(5.5, row, 14.5, row));
				}
			}
			case SCAN -> {
				g2.draw(polyline(1.5, 5, 1.5, 1.5, 5, 1.5));
				g2.draw(polyline(11, 1.5, 14.5, 1.5, 14.5, 5));
				g2.draw(polyline(14.5, 11, 14.5, 14.5, 11, 14.5));
				g2.draw(polyline(5, 14.5, 1.5, 14.5, 1.5, 11));
				g2.draw(new Line2D.Double(4, 8, 12, 8));
			}
			case CLIPBOARD -> {
				g2.draw(new RoundRectangle2D.Double(2.5, 2.5, 11, 12, 2, 2));
				g2.draw(new RoundRectangle2D.Double(5.5, 1, 5, 3, 1, 1));
				g2.draw(new Line2D.Double(5, 8, 11, 8));
				g2.draw(new Line2D.Double(5, 11, 9, 11));
			}
			case MENU -> {
				for (double row : new double[] { 4, 8, 12 }) {
					g2.draw(new Line2D.Double(2, row, 14, row));
				}
			}
			case SUN -> {
				g2.draw(new Ellipse2D.Double(5, 5, 6, 6));
				for (int i = 0; i < 8; i++) {
					double angle = i * Math.PI / 4;
					double cos = Math.cos(angle);
					double sin = Math.sin(angle);
					g2.draw(new Line2D.Double(8 + 5 * cos, 8 + 5 * sin, 8 + 6.8 * cos, 8 + 6.8 * sin));
				}
			}
			case MOON -> {
				Area moon = new Area(new Ellipse2D.Double(2, 2, 12, 12));
				moon.subtract(new Area(new Ellipse2D.Double(6, -0.5, 11, 11)));
				g2.draw(moon);
			}
		}
	}

	private static void drawLink(Graphics2D g2) {
		AffineTransform saved = g2.getTransform();
		g2.rotate(-Math.PI / 4, 8, 8);
		g2.draw(new RoundRectangle2D.Double(1, 5.5, 7.5, 5, 5, 5));
		g2.draw(new RoundRectangle2D.Double(7.5, 5.5, 7.5, 5, 5, 5));
		g2.setTransform(saved);
	}

	private static Path2D.Double polyline(double... points) {
		Path2D.Double path = new Path2D.Double();
		path.moveTo(points[0], points[1]);
		for (int i = 2; i < points.length; i += 2) {
			path.lineTo(points[i], points[i + 1]);
		}
		return path;
	}

	private static Path2D.Double polygon(double... points) {
		Path2D.Double path = polyline(points);
		path.closePath();
		return path;
	}
}
