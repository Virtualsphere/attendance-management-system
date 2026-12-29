import java.awt.RenderingHints;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

/**
 * Builds the Windows .ico for the packaged app from icon.png, the same image
 * MainFrame.loadWindowIcon() uses, so the .exe icon matches the window icon. A
 * non-square source is cropped to its leftmost square. Entries are PNG-compressed,
 * which Windows supports since Vista.
 *
 * Usage: java tools/MakeIcon.java icon.png build/icon.ico
 */
public final class MakeIcon {

	private static final int[] SIZES = { 256, 64, 48, 32, 24, 16 };

	public static void main(String[] args) throws IOException {
		BufferedImage logo = ImageIO.read(new File(args[0]));
		int side = Math.min(logo.getHeight(), logo.getWidth());
		BufferedImage square = logo.getSubimage(0, 0, side, side);

		List<byte[]> pngs = new ArrayList<>();
		for (int size : SIZES) {
			pngs.add(toPng(scale(square, size)));
		}

		try (DataOutputStream out = new DataOutputStream(new FileOutputStream(args[1]))) {
			out.write(le(6).putShort((short) 0).putShort((short) 1).putShort((short) SIZES.length).array());
			int offset = 6 + 16 * SIZES.length;
			for (int i = 0; i < SIZES.length; i++) {
				int size = SIZES[i];
				out.write(le(16)
						.put((byte) (size >= 256 ? 0 : size))
						.put((byte) (size >= 256 ? 0 : size))
						.put((byte) 0)
						.put((byte) 0)
						.putShort((short) 1)
						.putShort((short) 32)
						.putInt(pngs.get(i).length)
						.putInt(offset)
						.array());
				offset += pngs.get(i).length;
			}
			for (byte[] png : pngs) {
				out.write(png);
			}
		}
	}

	private static BufferedImage scale(BufferedImage src, int size) {
		BufferedImage dst = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = dst.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.drawImage(src, 0, 0, size, size, null);
		g.dispose();
		return dst;
	}

	private static byte[] toPng(BufferedImage image) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		ImageIO.write(image, "png", bytes);
		return bytes.toByteArray();
	}

	private static ByteBuffer le(int capacity) {
		return ByteBuffer.allocate(capacity).order(ByteOrder.LITTLE_ENDIAN);
	}

	private MakeIcon() {
	}
}
