package com.virtualsphere.attendance.ui;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicSpinnerUI;

/** Rounded text fields, spinners and checkboxes matching {@link FlatCombo}. */
public final class FormFields {

	public static final int HEIGHT = 34;

	private static final Font FONT_FIELD_LABEL = new Font(FONT_FAMILY_SEMIBOLD, Font.PLAIN, 12);

	/** Small semibold caption shown above a field. */
	public static JLabel label(String text) {
		JLabel label = new JLabel(text);
		label.setFont(FONT_FIELD_LABEL);
		label.setForeground(TEXT_SECONDARY);
		label.setAlignmentX(0f);
		return label;
	}

	/**
	 * Label-over-field columns that share the row width; {@code labelsAndFields} alternates caption and
	 * field, and {@code weights} null means equal widths.
	 */
	public static JPanel row(Object[] labelsAndFields, double[] weights) {
		JPanel row = new JPanel(new GridBagLayout());
		row.setOpaque(false);
		row.setAlignmentX(0f);
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = 0;
		c.anchor = GridBagConstraints.NORTHWEST;
		c.fill = GridBagConstraints.HORIZONTAL;
		int columns = labelsAndFields.length / 2;

		for (int i = 0; i < columns; i++) {
			JPanel column = new JPanel(new BorderLayout(0, 5));
			column.setOpaque(false);
			column.add(label((String) labelsAndFields[i * 2]), BorderLayout.NORTH);
			JComponent field = styled((Component) labelsAndFields[i * 2 + 1]);
			// Equal-weight columns only stay equal if they start from the same preferred width.
			field.setPreferredSize(new Dimension(60, HEIGHT));
			column.add(field, BorderLayout.CENTER);
			column.setPreferredSize(new Dimension(60, column.getPreferredSize().height));
			c.gridx = i;
			c.weightx = weights == null ? 1 : weights[i];
			c.insets = new Insets(0, 0, 0, i == columns - 1 ? 0 : 16);
			row.add(column, c);
		}
		return row;
	}

	/** Puts text fields, combos and spinners into their rounded field boxes; anything else passes through. */
	public static JComponent styled(Component field) {
		if (field instanceof RoundedPanel wrapped) {
			return wrapped;
		}
		if (field instanceof JTextField text) {
			return text(text, null);
		}
		if (field instanceof JComboBox<?> combo) {
			return FlatCombo.field(combo, combo.isEditable(), HEIGHT);
		}
		if (field instanceof JSpinner spinner) {
			return spinner(spinner);
		}
		return (JComponent) field;
	}

	/** Wraps a text field in a rounded box, with an optional leading glyph. */
	public static RoundedPanel text(JTextField field, Glyph glyph) {
		field.setFont(FONT_LABEL);
		field.setOpaque(false);
		field.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));

		RoundedPanel wrap = new RoundedPanel(new BorderLayout(8, 0), 8, fillFor(field), FIELD_BORDER);
		wrap.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
		if (glyph != null) {
			wrap.add(new JLabel(new GlyphIcon(glyph, 15, TEXT_MUTED)), BorderLayout.WEST);
		}
		wrap.add(field, BorderLayout.CENTER);
		wrap.setHeightHint(HEIGHT);
		field.addPropertyChangeListener("enabled", e -> wrap.setFill(fillFor(field)));
		return wrap;
	}

	/** Wraps a spinner in a rounded box with flat up/down chevrons. */
	public static RoundedPanel spinner(JSpinner spinner) {
		spinner.setUI(new BasicSpinnerUI() {
			@Override
			protected Component createNextButton() {
				JButton button = arrowButton(Glyph.CHEVRON_UP);
				installNextButtonListeners(button);
				return button;
			}

			@Override
			protected Component createPreviousButton() {
				JButton button = arrowButton(Glyph.CHEVRON);
				installPreviousButtonListeners(button);
				return button;
			}
		});
		spinner.setOpaque(false);
		spinner.setBorder(BorderFactory.createEmptyBorder());
		spinner.setFont(FONT_LABEL);
		if (spinner.getEditor() instanceof JSpinner.DefaultEditor editor) {
			editor.setOpaque(false);
			editor.setBorder(BorderFactory.createEmptyBorder());
			JTextField text = editor.getTextField();
			text.setOpaque(false);
			text.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
			text.setFont(FONT_LABEL);
			text.setHorizontalAlignment(SwingConstants.LEFT);
		}

		RoundedPanel wrap = new RoundedPanel(new BorderLayout(), 8, fillFor(spinner), FIELD_BORDER);
		wrap.setBorder(BorderFactory.createEmptyBorder(1, 8, 1, 4));
		wrap.add(spinner, BorderLayout.CENTER);
		wrap.setHeightHint(HEIGHT);
		spinner.addPropertyChangeListener("enabled", e -> wrap.setFill(fillFor(spinner)));
		return wrap;
	}

	/** Square blue checkbox. */
	public static <T extends AbstractButton> T checkbox(T box) {
		styleToggle(box);
		box.setIcon(new CheckIcon(false, true));
		box.setSelectedIcon(new CheckIcon(true, true));
		box.setDisabledIcon(new CheckIcon(false, false));
		box.setDisabledSelectedIcon(new CheckIcon(true, false));
		return box;
	}

	/** Round blue radio button. */
	public static <T extends AbstractButton> T radio(T button) {
		styleToggle(button);
		button.setIcon(new RadioIcon(false, true));
		button.setSelectedIcon(new RadioIcon(true, true));
		button.setDisabledIcon(new RadioIcon(false, false));
		button.setDisabledSelectedIcon(new RadioIcon(true, false));
		return button;
	}

	/** Checkbox drawn as a pill switch, for "Enable" options laid out like toggles. */
	public static <T extends AbstractButton> T switchBox(T box) {
		styleToggle(box);
		box.setIcon(new SwitchIcon(false, true));
		box.setSelectedIcon(new SwitchIcon(true, true));
		box.setDisabledIcon(new SwitchIcon(false, false));
		box.setDisabledSelectedIcon(new SwitchIcon(true, false));
		return box;
	}

	private static void styleToggle(AbstractButton box) {
		box.setOpaque(false);
		box.setFont(FONT_LABEL);
		box.setForeground(TEXT_SECONDARY);
		box.setFocusPainted(false);
		box.setIconTextGap(8);
		box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
	}

	private static Color fillFor(JComponent component) {
		return component.isEnabled() ? FIELD_BG : SUBTLE_BG;
	}

	private static JButton arrowButton(Glyph glyph) {
		JButton button = new JButton(new GlyphIcon(glyph, 10, TEXT_MUTED));
		button.setContentAreaFilled(false);
		button.setBorderPainted(false);
		button.setFocusPainted(false);
		button.setFocusable(false);
		button.setBorder(BorderFactory.createEmptyBorder());
		button.setPreferredSize(new Dimension(18, 14));
		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		return button;
	}

	private static final class CheckIcon implements Icon {
		private final boolean checked;
		private final boolean enabled;

		CheckIcon(boolean checked, boolean enabled) {
			this.checked = checked;
			this.enabled = enabled;
		}

		@Override
		public int getIconWidth() {
			return 16;
		}

		@Override
		public int getIconHeight() {
			return 16;
		}

		@Override
		public void paintIcon(Component c, Graphics g, int x, int y) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			if (checked) {
				g2.setColor(enabled ? ACCENT : DISABLED_FILL);
				g2.fillRoundRect(x, y, 15, 15, 5, 5);
				g2.setColor(Color.WHITE);
				g2.setStroke(new java.awt.BasicStroke(1.8f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
				g2.drawPolyline(new int[] { x + 4, x + 7, x + 12 }, new int[] { y + 8, y + 11, y + 5 }, 3);
			} else {
				g2.setColor(enabled ? FIELD_BG : SUBTLE_BG);
				g2.fillRoundRect(x, y, 15, 15, 5, 5);
				g2.setColor(FIELD_BORDER);
				g2.drawRoundRect(x, y, 15, 15, 5, 5);
			}
			g2.dispose();
		}
	}

	private static final class RadioIcon implements Icon {
		private final boolean selected;
		private final boolean enabled;

		RadioIcon(boolean selected, boolean enabled) {
			this.selected = selected;
			this.enabled = enabled;
		}

		@Override
		public int getIconWidth() {
			return 16;
		}

		@Override
		public int getIconHeight() {
			return 16;
		}

		@Override
		public void paintIcon(Component c, Graphics g, int x, int y) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(enabled ? FIELD_BG : SUBTLE_BG);
			g2.fillOval(x, y, 15, 15);
			g2.setColor(selected ? (enabled ? ACCENT : DISABLED_FILL) : FIELD_BORDER);
			g2.setStroke(new java.awt.BasicStroke(selected ? 1.6f : 1f));
			g2.drawOval(x, y, 15, 15);
			if (selected) {
				g2.fillOval(x + 4, y + 4, 8, 8);
			}
			g2.dispose();
		}
	}

	private static final class SwitchIcon implements Icon {
		private final boolean on;
		private final boolean enabled;

		SwitchIcon(boolean on, boolean enabled) {
			this.on = on;
			this.enabled = enabled;
		}

		@Override
		public int getIconWidth() {
			return 36;
		}

		@Override
		public int getIconHeight() {
			return 20;
		}

		@Override
		public void paintIcon(Component c, Graphics g, int x, int y) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(!enabled ? DISABLED_FILL : on ? ACCENT : SWITCH_OFF);
			g2.fillRoundRect(x, y, 36, 20, 20, 20);
			g2.setColor(Color.WHITE);
			int knob = 16;
			g2.fillOval(on ? x + 36 - knob - 2 : x + 2, y + 2, knob, knob);
			g2.dispose();
		}
	}

	private FormFields() {
	}
}
