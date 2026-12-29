package com.virtualsphere.attendance.ui;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JButton;

/** Flat rounded button with a leading glyph; painted entirely by hand so it looks the same under any LAF. */
public final class PillButton extends JButton {

	public enum Style { PRIMARY, SUCCESS, SECONDARY, DANGER, SEGMENT }

	public static final int HEIGHT = 36;

	private static final int PADDING_X = 16;
	private static final int ICON_SIZE = 15;
	private static final int ICON_GAP = 8;
	private static final int CHEVRON_SIZE = 12;

	private final Style style;
	private final Glyph glyph;
	private boolean active;
	private boolean trailingChevron;

	public PillButton(String text, Glyph glyph, Style style) {
		super(text);
		this.style = style;
		this.glyph = glyph;
		setFont(FONT_BUTTON);
		setContentAreaFilled(false);
		setBorderPainted(false);
		setFocusPainted(false);
		setOpaque(false);
		setRolloverEnabled(true);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	/** Marks a SEGMENT button as the selected option. */
	public void setActive(boolean active) {
		this.active = active;
		repaint();
	}

	/** Adds a dropdown chevron after the text, for buttons that open a menu. */
	public void setTrailingChevron(boolean trailingChevron) {
		this.trailingChevron = trailingChevron;
		revalidate();
		repaint();
	}

	@Override
	public Dimension getPreferredSize() {
		FontMetrics fm = getFontMetrics(getFont());
		int chevron = trailingChevron ? ICON_GAP + CHEVRON_SIZE : 0;
		return new Dimension(PADDING_X * 2 + iconWidth() + fm.stringWidth(getText()) + chevron, HEIGHT);
	}

	/** Space the leading glyph takes, or 0 for a text-only button ({@code glyph} null). */
	private int iconWidth() {
		return glyph == null ? 0 : ICON_SIZE + ICON_GAP;
	}

	@Override
	public Dimension getMinimumSize() {
		return getPreferredSize();
	}

	@Override
	public Dimension getMaximumSize() {
		return getPreferredSize();
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		boolean hover = isEnabled() && getModel().isRollover();
		Color fill;
		Color line;
		Color text;
		if (!isEnabled()) {
			fill = DISABLED_FILL;
			line = null;
			text = DISABLED_TEXT;
		} else {
			switch (style) {
				case PRIMARY -> {
					fill = hover ? ACCENT_HOVER : ACCENT;
					line = null;
					text = Color.WHITE;
				}
				case SUCCESS -> {
					fill = hover ? SUCCESS_HOVER : SUCCESS;
					line = null;
					text = Color.WHITE;
				}
				case DANGER -> {
					fill = hover ? DANGER_SOFT : FIELD_BG;
					line = DANGER_BORDER;
					text = DANGER;
				}
				case SEGMENT -> {
					fill = active ? ACCENT_SOFT : hover ? SUBTLE_BG : FIELD_BG;
					line = active ? ACCENT : FIELD_BORDER;
					text = active ? ACCENT : TEXT_SECONDARY;
				}
				default -> {
					fill = hover ? SUBTLE_BG : FIELD_BG;
					line = FIELD_BORDER;
					text = TEXT_SECONDARY;
				}
			}
		}

		g2.setColor(fill);
		g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
		if (line != null) {
			g2.setColor(line);
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
		}

		g2.setFont(getFont());
		FontMetrics fm = g2.getFontMetrics();
		int chevron = trailingChevron ? ICON_GAP + CHEVRON_SIZE : 0;
		int contentWidth = iconWidth() + fm.stringWidth(getText()) + chevron;
		int x = (getWidth() - contentWidth) / 2;
		if (glyph != null) {
			Graphics2D iconGraphics = (Graphics2D) g2.create();
			GlyphIcon.draw(iconGraphics, glyph, x, (getHeight() - ICON_SIZE) / 2.0, ICON_SIZE, text);
			iconGraphics.dispose();
		}

		int textX = x + iconWidth();
		g2.setColor(text);
		g2.drawString(getText(), textX, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());

		if (trailingChevron) {
			Graphics2D chevronGraphics = (Graphics2D) g2.create();
			GlyphIcon.draw(chevronGraphics, Glyph.CHEVRON, textX + fm.stringWidth(getText()) + ICON_GAP,
					(getHeight() - CHEVRON_SIZE) / 2.0, CHEVRON_SIZE, text);
			chevronGraphics.dispose();
		}
		g2.dispose();
	}
}
