package com.virtualsphere.attendance.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.ListCellRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;

/**
 * Flat, rounded combo boxes. The combo gets a plain Basic UI so the system look and feel
 * doesn't paint its own border and gray fill. {@link #field} wraps it in a rounded box;
 * {@link #styleInPlace} draws the box on the combo itself, for layouts that hold the combo directly.
 */
public final class FlatCombo {

	public static <T> RoundedPanel field(JComboBox<T> combo, boolean editable, int height) {
		combo.setUI(new FlatUI(false));
		combo.setEditable(editable);
		applyCommon(combo);
		combo.setBorder(BorderFactory.createEmptyBorder());

		RoundedPanel field = new RoundedPanel(new BorderLayout(4, 0), 8,
				combo.isEnabled() ? Theme.FIELD_BG : Theme.SUBTLE_BG, Theme.FIELD_BORDER);
		field.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 4));
		field.add(combo, BorderLayout.CENTER);
		field.setHeightHint(height);
		combo.addPropertyChangeListener("enabled",
				e -> field.setFill(combo.isEnabled() ? Theme.FIELD_BG : Theme.SUBTLE_BG));
		return field;
	}

	/** Same look as {@link #field}, painted by the combo itself (keeps its editable state). */
	public static <T> void styleInPlace(JComboBox<T> combo) {
		boolean editable = combo.isEditable();
		combo.setUI(new FlatUI(true));
		combo.setEditable(editable);
		applyCommon(combo);
		combo.setOpaque(false);
		combo.setBorder(new RoundedBorder(Theme.FIELD_BORDER, 8, new Insets(2, 8, 2, 4)));
	}

	private static void applyCommon(JComboBox<?> combo) {
		combo.setFont(Theme.FONT_LABEL);
		combo.setForeground(Theme.TEXT_PRIMARY);
		combo.setBackground(Theme.FIELD_BG);
		if (combo.getEditor().getEditorComponent() instanceof JComponent editor) {
			editor.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
			editor.setOpaque(false);
		}
	}

	private static final class FlatUI extends BasicComboBoxUI {
		/** Fill the rounded box behind the combo (in-place styling) rather than relying on a wrapper. */
		private final boolean paintBox;

		FlatUI(boolean paintBox) {
			this.paintBox = paintBox;
		}

		@Override
		protected JButton createArrowButton() {
			JButton arrow = new JButton(new GlyphIcon(Glyph.CHEVRON, 12, Theme.TEXT_MUTED));
			arrow.setContentAreaFilled(false);
			arrow.setOpaque(false);
			arrow.setBorderPainted(false);
			arrow.setFocusPainted(false);
			arrow.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
			return arrow;
		}

		@Override
		public void paint(Graphics g, JComponent c) {
			if (paintBox) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(c.isEnabled() ? Theme.FIELD_BG : Theme.SUBTLE_BG);
				g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 8, 8);
				g2.dispose();
			}
			super.paint(g, c);
		}

		@Override
		public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
			g.setColor(comboBox.isEnabled() ? Theme.FIELD_BG : Theme.SUBTLE_BG);
			g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
		}

		@Override
		@SuppressWarnings("unchecked")
		public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
			// The rounded box already frames the value, so skip the focus selection highlight.
			if (comboBox.isEnabled()) {
				super.paintCurrentValue(g, bounds, false);
				return;
			}
			// Basic UI paints disabled values on its own darker gray; match the field's fill instead.
			ListCellRenderer<Object> renderer = comboBox.getRenderer();
			Component c = renderer.getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
			c.setFont(comboBox.getFont());
			c.setForeground(Theme.TEXT_MUTED);
			c.setBackground(Theme.SUBTLE_BG);
			currentValuePane.paintComponent(g, c, comboBox, bounds.x, bounds.y, bounds.width, bounds.height, false);
		}
	}

	private FlatCombo() {
	}
}
