package com.virtualsphere.attendance.ui;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Small building blocks shared by the pages: labels, rows, search boxes, stat tiles and badges. */
public final class Widgets {

	public static final Font FONT_STAT = new Font(FONT_FAMILY, Font.BOLD, 26);

	public static JLabel label(String text, Font font, Color color) {
		JLabel label = new JLabel(text);
		label.setFont(font);
		label.setForeground(color);
		label.setAlignmentX(0f);
		return label;
	}

	/** Left-to-right row with an 8px gap between components. */
	public static JPanel row(JComponent... components) {
		JPanel row = new JPanel();
		row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
		row.setOpaque(false);
		for (int i = 0; i < components.length; i++) {
			if (i > 0) {
				row.add(Box.createHorizontalStrut(8));
			}
			row.add(components[i]);
		}
		return row;
	}

	/** Vertically centers {@code component} inside its slot. */
	public static JPanel centered(JComponent component) {
		JPanel wrap = new JPanel(new GridBagLayout());
		wrap.setOpaque(false);
		wrap.add(component);
		return wrap;
	}

	/** Stops BoxLayout from stretching a component past its preferred size. */
	public static <C extends JComponent> C fixed(C component) {
		component.setMaximumSize(component.getPreferredSize());
		component.setMinimumSize(component.getPreferredSize());
		return component;
	}

	/** Toolbar strip: {@code left} components flush left, {@code right} flush right. */
	public static JPanel toolbar(JComponent[] left, JComponent[] right) {
		JPanel bar = new JPanel(new BorderLayout(12, 0));
		bar.setOpaque(false);
		bar.add(row(left), BorderLayout.WEST);
		if (right != null && right.length > 0) {
			bar.add(row(right), BorderLayout.EAST);
		}
		return bar;
	}

	/** Rounded search box with a magnifier; {@code onChange} fires 350 ms after typing stops. */
	public static RoundedPanel searchBox(HintTextField field, int width, Runnable onChange) {
		RoundedPanel box = FormFields.text(field, Glyph.SEARCH);
		box.setWidthHint(width);
		Timer debounce = new Timer(350, e -> onChange.run());
		debounce.setRepeats(false);
		field.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				debounce.restart();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				debounce.restart();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				debounce.restart();
			}
		});
		field.addActionListener(e -> {
			debounce.stop();
			onChange.run();
		});
		return fixed(box);
	}

	/** White card with a round tinted icon, a big number and a caption; {@link StatTile#set} updates it. */
	public static StatTile statTile(Glyph glyph, Color color, Color soft, String caption) {
		return new StatTile(glyph, color, soft, caption);
	}

	public static final class StatTile extends RoundedPanel {
		private static final long serialVersionUID = 1L;
		private final JLabel value = label("—", FONT_STAT, TEXT_PRIMARY);
		private final JLabel detail = label(" ", FONT_HINT, TEXT_MUTED);

		StatTile(Glyph glyph, Color color, Color soft, String caption) {
			super(new BorderLayout(14, 0), 12, CARD_BG, CARD_BORDER);
			setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
			add(centered(new CircleBadge(glyph, color, soft, 46)), BorderLayout.WEST);
			JPanel text = new JPanel();
			text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
			text.setOpaque(false);
			text.add(label(caption, FONT_LABEL, TEXT_MUTED));
			text.add(value);
			text.add(detail);
			JPanel wrap = new JPanel(new GridBagLayout());
			wrap.setOpaque(false);
			java.awt.GridBagConstraints c = new java.awt.GridBagConstraints();
			c.anchor = java.awt.GridBagConstraints.WEST;
			c.weightx = 1;
			wrap.add(text, c);
			add(wrap, BorderLayout.CENTER);
		}

		public void set(String number, String detailText) {
			value.setText(number);
			detail.setText(detailText == null || detailText.isEmpty() ? " " : detailText);
		}
	}

	/** Glyph centered in a soft-tinted circle. */
	public static final class CircleBadge extends JComponent {
		private static final long serialVersionUID = 1L;
		private final Glyph glyph;
		private final Color color;
		private final Color soft;
		private final int size;

		public CircleBadge(Glyph glyph, Color color, Color soft, int size) {
			this.glyph = glyph;
			this.color = color;
			this.soft = soft;
			this.size = size;
			Dimension d = new Dimension(size, size);
			setPreferredSize(d);
			setMinimumSize(d);
			setMaximumSize(d);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(soft);
			g2.fillOval(0, 0, size, size);
			int icon = size * 9 / 20;
			GlyphIcon.draw(g2, glyph, (size - icon) / 2.0, (size - icon) / 2.0, icon, color);
			g2.dispose();
		}
	}

	/** Initials in an accent circle, for the signed-in user. */
	public static final class Avatar extends JComponent {
		private static final long serialVersionUID = 1L;
		private String initials;
		private final int size;

		public Avatar(String initials, int size) {
			this.initials = initials;
			this.size = size;
			Dimension d = new Dimension(size, size);
			setPreferredSize(d);
			setMinimumSize(d);
			setMaximumSize(d);
		}

		public void setInitials(String initials) {
			this.initials = initials;
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g2.setColor(ACCENT);
			g2.fillOval(0, 0, size, size);
			g2.setColor(Color.WHITE);
			g2.setFont(new Font(FONT_FAMILY_SEMIBOLD, Font.PLAIN, size * 2 / 5));
			FontMetrics fm = g2.getFontMetrics();
			g2.drawString(initials, (size - fm.stringWidth(initials)) / 2, (size - fm.getHeight()) / 2 + fm.getAscent());
			g2.dispose();
		}
	}

	/** Text field that shows a muted placeholder while empty. */
	public static class HintTextField extends JTextField {
		private static final long serialVersionUID = 1L;
		private String hint;

		public HintTextField(String hint) {
			this.hint = hint;
		}

		public void setHint(String hint) {
			this.hint = hint;
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			paintHint(this, g, hint);
		}
	}

	/** Password field with a placeholder. */
	public static class HintPasswordField extends JPasswordField {
		private static final long serialVersionUID = 1L;
		private final String hint;

		public HintPasswordField(String hint) {
			this.hint = hint;
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			paintHint(this, g, hint);
		}
	}

	private static void paintHint(JTextField field, Graphics g, String hint) {
		if (field.getDocument().getLength() > 0 || hint == null) {
			return;
		}
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setFont(field.getFont());
		g2.setColor(TEXT_MUTED);
		FontMetrics fm = g2.getFontMetrics();
		Insets insets = field.getInsets();
		g2.drawString(hint, insets.left + 2, (field.getHeight() - fm.getHeight()) / 2 + fm.getAscent());
		g2.dispose();
	}

	/** An ActionListener that ignores its event. */
	public static ActionListener run(Runnable action) {
		return (ActionEvent e) -> action.run();
	}

	private Widgets() {
	}
}
