package com.virtualsphere.attendance.ui;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

/** Company logo and window icon, bundled on the classpath under /assets. */
public final class Images {

	public static Image windowIcon() {
		BufferedImage icon = read("/assets/icon.png");
		return icon == null ? new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB) : icon.getScaledInstance(64, 64, Image.SCALE_SMOOTH);
	}

	/** The logo scaled to {@code height}; {@code light} turns its dark lettering light for dark backgrounds. */
	public static ImageIcon logo(int height, boolean light) {
		BufferedImage logo = read("/assets/logo.png");
		if (logo == null) {
			return new ImageIcon();
		}
		if (light) {
			logo = lightenNeutrals(logo);
		}
		int width = height * logo.getWidth() / logo.getHeight();
		return new ImageIcon(logo.getScaledInstance(width, height, Image.SCALE_SMOOTH));
	}

	private static BufferedImage read(String resource) {
		try (InputStream in = Images.class.getResourceAsStream(resource)) {
			return in == null ? null : ImageIO.read(in);
		} catch (IOException e) {
			return null;
		}
	}

	/** Inverts the gray/black pixels (keeping alpha) and leaves colored ones, such as the red dot, untouched. */
	private static BufferedImage lightenNeutrals(BufferedImage src) {
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < src.getHeight(); y++) {
			for (int x = 0; x < src.getWidth(); x++) {
				int argb = src.getRGB(x, y);
				int r = (argb >> 16) & 0xFF;
				int g = (argb >> 8) & 0xFF;
				int b = argb & 0xFF;
				if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 40) {
					int v = 0xF3 - (r + g + b) / 3 * 0xF3 / 0xFF;
					argb = (argb & 0xFF000000) | (v << 16) | (v << 8) | v;
				}
				out.setRGB(x, y, argb);
			}
		}
		return out;
	}

	private Images() {
	}
}
