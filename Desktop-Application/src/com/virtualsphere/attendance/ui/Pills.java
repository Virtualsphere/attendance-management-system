package com.virtualsphere.attendance.ui;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

/** Colored rounded labels for statuses, roles and directions, in tables and elsewhere. */
public final class Pills {

	/** Text color for a status-like value; the pill fill is a soft tint of it. */
	public static Color colorFor(String value) {
		if (value == null) {
			return TEXT_MUTED;
		}
		return switch (value) {
			case "IN", "INSIDE", "PRESENT", "ACTIVE", "RECORDED" -> SUCCESS;
			case "OUT", "OUTSIDE", "LATE", "OUT_NOW", "LEFT_EARLY" -> ORANGE;
			case "ABSENT", "INACTIVE", "UNKNOWN_TAG", "INACTIVE_EMPLOYEE" -> DANGER;
			case "ADMIN", "MANUAL", "HOLIDAY" -> PURPLE;
			case "VIEWER", "READER", "TRIP", "LEFT" -> ACCENT;
			default -> TEXT_MUTED;
		};
	}

	public static String label(String value) {
		if (value == null) {
			return "—";
		}
		return switch (value) {
			case "ADMIN" -> "Administrator";
			case "NOT_IN" -> "Not in yet";
			case "NOT_COUNTED" -> "—";
			case "LEFT" -> "Gone home";
			case "OUT_NOW" -> "Outside now";
			case "TRIP" -> "Came back";
			case "REPEAT" -> "Still at door";
			default -> value.charAt(0) + value.substring(1).toLowerCase().replace('_', ' ');
		};
	}

	/** A standalone pill component. */
	public static JComponent pill(String value) {
		Pill pill = new Pill();
		pill.value = value;
		return pill;
	}

	/** Table renderer drawing the cell value as a pill. */
	public static TableCellRenderer renderer() {
		return new PillRenderer();
	}

	private static class Pill extends JComponent {
		private static final long serialVersionUID = 1L;
		private static final Font FONT = new Font(FONT_FAMILY_SEMIBOLD, Font.PLAIN, 11);
		String value;

		@Override
		public Dimension getPreferredSize() {
			FontMetrics fm = getFontMetrics(FONT);
			return new Dimension(fm.stringWidth(label(value)) + 30, 22);
		}

		@Override
		protected void paintComponent(Graphics g) {
			if (value == null) {
				return;
			}
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			Color color = colorFor(value);
			String text = label(value);
			g2.setFont(FONT);
			FontMetrics fm = g2.getFontMetrics();
			int w = fm.stringWidth(text) + 26;
			int h = 22;
			int x = paintX();
			int y = (getHeight() - h) / 2;
			g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), Theme.isDark() ? 50 : 30));
			g2.fillRoundRect(x, y, w, h, h, h);
			g2.setColor(color);
			g2.fillOval(x + 9, y + h / 2 - 3, 6, 6);
			g2.drawString(text, x + 19, y + (h - fm.getHeight()) / 2 + fm.getAscent());
			g2.dispose();
		}

		int paintX() {
			return 0;
		}
	}

	private static final class PillRenderer extends Pill implements TableCellRenderer {
		private static final long serialVersionUID = 1L;
		private boolean selected;

		@Override
		public Component getTableCellRendererComponent(JTable table, Object v, boolean isSelected, boolean hasFocus,
				int row, int column) {
			value = v == null ? null : v.toString();
			selected = isSelected;
			return this;
		}

		@Override
		int paintX() {
			return 12;
		}

		@Override
		protected void paintComponent(Graphics g) {
			g.setColor(selected ? ROW_SELECTED : CARD_BG);
			g.fillRect(0, 0, getWidth(), getHeight());
			g.setColor(ROW_LINE);
			g.fillRect(0, getHeight() - 1, getWidth(), 1);
			super.paintComponent(g);
		}
	}

	private Pills() {
	}
}
