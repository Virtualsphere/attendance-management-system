package com.virtualsphere.attendance.ui;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** White rounded section card with an icon badge, title and subtitle, plus the blue info banner. */
public final class SectionCard {


	public static RoundedPanel create(Glyph glyph, String title, String subtitle, JComponent headerRight,
			JComponent body) {
		RoundedPanel card = new RoundedPanel(new BorderLayout(0, 14), 12, CARD_BG, CARD_BORDER);
		card.setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));
		card.add(header(glyph, title, subtitle, headerRight), BorderLayout.NORTH);
		if (body != null) {
			card.add(body, BorderLayout.CENTER);
		}
		return card;
	}

	private static JPanel header(Glyph glyph, String title, String subtitle, JComponent headerRight) {
		JPanel header = new JPanel(new BorderLayout(12, 0));
		header.setOpaque(false);
		header.add(new IconBadge(glyph, 36), BorderLayout.WEST);

		JPanel titles = new JPanel();
		titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
		titles.setOpaque(false);
		JLabel titleLabel = new JLabel(title);
		titleLabel.setFont(FONT_CARD_TITLE);
		titleLabel.setForeground(TEXT_PRIMARY);
		titles.add(titleLabel);
		if (subtitle != null) {
			titles.add(Box.createVerticalStrut(2));
			JLabel subtitleLabel = new JLabel(subtitle);
			subtitleLabel.setFont(FONT_CARD_SUBTITLE);
			subtitleLabel.setForeground(TEXT_MUTED);
			titles.add(subtitleLabel);
		}
		JPanel titlesWrap = new JPanel(new GridBagLayout());
		titlesWrap.setOpaque(false);
		GridBagConstraints c = new GridBagConstraints();
		c.anchor = GridBagConstraints.WEST;
		c.weightx = 1;
		titlesWrap.add(titles, c);
		header.add(titlesWrap, BorderLayout.CENTER);

		if (headerRight != null) {
			JPanel rightWrap = new JPanel(new GridBagLayout());
			rightWrap.setOpaque(false);
			rightWrap.add(headerRight);
			header.add(rightWrap, BorderLayout.EAST);
		}
		return header;
	}

	/** Soft-blue info strip with a round "i" badge, for notes and status messages. */
	public static RoundedPanel infoBanner(JComponent content) {
		RoundedPanel banner = new RoundedPanel(new BorderLayout(10, 0), 10, ACCENT_SOFT, ACCENT_BORDER);
		banner.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
		JLabel icon = new JLabel(new GlyphIcon(Glyph.INFO, 18, ACCENT));
		icon.setVerticalAlignment(SwingConstants.TOP);
		banner.add(icon, BorderLayout.WEST);
		banner.add(content, BorderLayout.CENTER);
		return banner;
	}

	/** Glyph centered in a soft-blue rounded square. */
	public static final class IconBadge extends JComponent {
		private final Glyph glyph;
		private final int size;

		public IconBadge(Glyph glyph, int size) {
			this.glyph = glyph;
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
			int y = (getHeight() - size) / 2;
			g2.setColor(ACCENT_SOFT);
			g2.fillRoundRect(0, y, size, size, 10, 10);
			int iconSize = size / 2;
			GlyphIcon.draw(g2, glyph, (size - iconSize) / 2.0, y + (size - iconSize) / 2.0, iconSize, ACCENT);
			g2.dispose();
		}
	}

	private SectionCard() {
	}
}
