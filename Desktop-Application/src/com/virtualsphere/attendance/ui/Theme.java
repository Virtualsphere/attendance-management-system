package com.virtualsphere.attendance.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.prefs.Preferences;

import javax.swing.JScrollBar;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.ScrollBarUI;

/**
 * Shared palette and type scale for the card-based app theme, in a light and a dark variant.
 * Every palette color is an adaptive {@link Color} that reports its light or dark value at the
 * moment it is painted, so components built once keep following {@link #setDark}; switching
 * only needs a repaint.
 */
public final class Theme {

	private static final String PREF_DARK = "darkMode";
	private static final Preferences PREFS = Preferences.userNodeForPackage(Theme.class);
	private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
	private static volatile boolean dark = PREFS.getBoolean(PREF_DARK, false);

	public static final Color PAGE_BG = adaptive(0xF6F7F9, 0x111318);
	public static final Color CARD_BG = adaptive(0xFFFFFF, 0x1A1D24);
	public static final Color FIELD_BG = adaptive(0xFFFFFF, 0x14171D);
	public static final Color CARD_BORDER = adaptive(0xE4E7EC, 0x2C313B);
	public static final Color FIELD_BORDER = adaptive(0xD5D9E0, 0x3A404C);
	public static final Color SUBTLE_BG = adaptive(0xF9FAFB, 0x20242C);
	public static final Color HOVER_BG = adaptive(0xF2F4F7, 0x282D37);
	public static final Color TABLE_LABEL_BG = adaptive(0xFAFBFC, 0x1E2129);
	public static final Color ROW_LINE = adaptive(0xEEF0F3, 0x262A33);
	public static final Color ROW_SELECTED = adaptive(0xEAF1FE, 0x1F2B45);
	public static final Color TEXT_PRIMARY = adaptive(0x111827, 0xF3F4F6);
	public static final Color TEXT_SECONDARY = adaptive(0x374151, 0xD1D5DB);
	public static final Color TEXT_MUTED = adaptive(0x6B7280, 0x9CA3AF);
	public static final Color ACCENT = adaptive(0x2563EB, 0x3B82F6);
	public static final Color ACCENT_HOVER = adaptive(0x1D4ED8, 0x60A5FA);
	public static final Color ACCENT_SOFT = adaptive(0xEFF5FF, 0x1C2840);
	public static final Color ACCENT_BORDER = adaptive(0xD6E4FD, 0x2A3F66);
	public static final Color INDIGO = adaptive(0x818CF8, 0x6366F1);
	public static final Color INDIGO_DISABLED = adaptive(0xC7CCFB, 0x3A3D6B);
	public static final Color SWITCH_OFF = adaptive(0xCCCED8, 0x4B5260);
	public static final Color DISABLED_FILL = adaptive(0xD5D9E0, 0x2A2F38);
	public static final Color DISABLED_TEXT = adaptive(0xFFFFFF, 0x6B7280);
	public static final Color DISABLED_CONTROL = adaptive(0xB8BAC6, 0x4B5260);
	public static final Color SUCCESS = adaptive(0x16A34A, 0x22A55A);
	public static final Color SUCCESS_HOVER = adaptive(0x15803D, 0x16A34A);
	public static final Color SUCCESS_SOFT = adaptive(0xE8F7EE, 0x15281D);
	public static final Color LIME = adaptive(0x65A30D, 0x84CC16);
	public static final Color PURPLE = adaptive(0x7C3AED, 0xA78BFA);
	public static final Color PURPLE_SOFT = adaptive(0xF3EEFF, 0x261F3D);
	public static final Color ORANGE = adaptive(0xEA580C, 0xFB923C);
	public static final Color ORANGE_SOFT = adaptive(0xFFF1E6, 0x33231A);
	public static final Color DANGER = adaptive(0xDC2626, 0xEF4444);
	public static final Color DANGER_SOFT = adaptive(0xFEF2F2, 0x3A1D21);
	public static final Color DANGER_BORDER = adaptive(0xF5B5B5, 0x7F2D33);
	public static final Color PENDING = adaptive(0xD97706, 0xF59E0B);
	public static final Color SPARKLE = adaptive(0x93B4F5, 0x4F74B8);

	public static final String FONT_FAMILY = "Segoe UI";
	public static final String FONT_FAMILY_SEMIBOLD = "Segoe UI Semibold";
	public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 26);
	public static final Font FONT_SUBTITLE = new Font(FONT_FAMILY, Font.PLAIN, 13);
	public static final Font FONT_CARD_TITLE = new Font(FONT_FAMILY_SEMIBOLD, Font.PLAIN, 14);
	public static final Font FONT_CARD_SUBTITLE = new Font(FONT_FAMILY, Font.PLAIN, 12);
	public static final Font FONT_LABEL = new Font(FONT_FAMILY, Font.PLAIN, 13);
	public static final Font FONT_BUTTON = new Font(FONT_FAMILY_SEMIBOLD, Font.PLAIN, 13);
	public static final Font FONT_HINT = new Font(FONT_FAMILY, Font.PLAIN, 12);

	/** For text that switches language: Segoe UI has no CJK glyphs, so use a font that covers both. */
	public static final Font FONT_LOCALIZED = localizedFont(Font.PLAIN, 13);
	public static final Font FONT_LOCALIZED_BOLD = localizedFont(Font.BOLD, 13);

	/** Look-and-feel defaults that follow the theme: their light value stays whatever the system L&F set. */
	private static final String[][] UI_DEFAULTS = {
			{ "Panel.background", "111318" },
			{ "OptionPane.background", "1A1D24" },
			{ "OptionPane.messageForeground", "F3F4F6" },
			{ "Label.foreground", "F3F4F6" },
			{ "Label.disabledForeground", "6B7280" },
			{ "CheckBox.background", "1A1D24" },
			{ "CheckBox.foreground", "D1D5DB" },
			{ "RadioButton.background", "1A1D24" },
			{ "RadioButton.foreground", "D1D5DB" },
			{ "TextField.background", "14171D" },
			{ "TextField.foreground", "F3F4F6" },
			{ "TextField.caretForeground", "F3F4F6" },
			{ "TextField.inactiveBackground", "20242C" },
			{ "FormattedTextField.background", "14171D" },
			{ "FormattedTextField.foreground", "F3F4F6" },
			{ "FormattedTextField.caretForeground", "F3F4F6" },
			{ "FormattedTextField.inactiveBackground", "20242C" },
			{ "TextArea.background", "14171D" },
			{ "TextArea.foreground", "F3F4F6" },
			{ "TextArea.caretForeground", "F3F4F6" },
			{ "List.background", "14171D" },
			{ "List.foreground", "F3F4F6" },
			{ "ComboBox.background", "14171D" },
			{ "ComboBox.foreground", "F3F4F6" },
			{ "Table.background", "1A1D24" },
			{ "Table.foreground", "F3F4F6" },
			{ "Viewport.background", "1A1D24" },
			{ "ScrollPane.background", "1A1D24" },
			{ "ToolTip.background", "282D37" },
			{ "ToolTip.foreground", "F3F4F6" },
			{ "PopupMenu.background", "1A1D24" },
			{ "MenuItem.background", "1A1D24" },
			{ "MenuItem.foreground", "F3F4F6" },
			{ "CheckBoxMenuItem.background", "1A1D24" },
			{ "CheckBoxMenuItem.foreground", "F3F4F6" },
			{ "RadioButtonMenuItem.background", "1A1D24" },
			{ "RadioButtonMenuItem.foreground", "F3F4F6" },
	};

	public static boolean isDark() {
		return dark;
	}

	/**
	 * Adapts the system look-and-feel defaults (labels, dialogs, popups, tooltips) to the theme.
	 * Call once after setting the look and feel and before building any UI.
	 */
	public static void install() {
		for (String[] entry : UI_DEFAULTS) {
			Color current = UIManager.getColor(entry[0]);
			int light = current != null ? current.getRGB() : 0xFFFFFF;
			UIManager.put(entry[0], new AdaptiveColorUIResource(light, Integer.parseInt(entry[1], 16)));
		}
		applyScrollBarDefault();
	}

	/** Switches the theme, remembers the choice for the next start and repaints every open window. */
	public static void setDark(boolean value) {
		if (dark == value) {
			return;
		}
		dark = value;
		PREFS.putBoolean(PREF_DARK, value);
		applyScrollBarDefault();
		for (Window window : Window.getWindows()) {
			updateScrollBars(window);
			window.repaint();
		}
		LISTENERS.forEach(Runnable::run);
	}

	/** Runs {@code listener} after every theme switch, for things that can't just repaint (images, icons). */
	public static void addChangeListener(Runnable listener) {
		LISTENERS.add(listener);
	}

	/** A color with a light and a dark value, chosen when it is read. */
	public static Color adaptive(int lightRgb, int darkRgb) {
		return new AdaptiveColor(lightRgb, darkRgb);
	}

	/** The system scroll bars stay light, so dark mode swaps in {@link DarkScrollBarUI}. */
	private static void applyScrollBarDefault() {
		UIManager.put("ScrollBarUI", dark ? DarkScrollBarUI.class.getName() : null);
	}

	private static void updateScrollBars(Component component) {
		if (component instanceof JScrollBar bar) {
			bar.setUI((ScrollBarUI) UIManager.getUI(bar));
		}
		if (component instanceof Container container) {
			for (Component child : container.getComponents()) {
				updateScrollBars(child);
			}
		}
	}

	private static int pick(int lightRgb, int darkRgb) {
		return 0xFF000000 | (dark ? darkRgb : lightRgb);
	}

	private static final class AdaptiveColor extends Color {
		private static final long serialVersionUID = 1L;
		private final int lightRgb;
		private final int darkRgb;

		AdaptiveColor(int lightRgb, int darkRgb) {
			super(lightRgb);
			this.lightRgb = lightRgb;
			this.darkRgb = darkRgb;
		}

		@Override
		public int getRGB() {
			return pick(lightRgb, darkRgb);
		}
	}

	/** Same as {@link AdaptiveColor}, marked as a look-and-feel default so it is installed like one. */
	private static final class AdaptiveColorUIResource extends ColorUIResource {
		private static final long serialVersionUID = 1L;
		private final int lightRgb;
		private final int darkRgb;

		AdaptiveColorUIResource(int lightRgb, int darkRgb) {
			super(lightRgb);
			this.lightRgb = lightRgb;
			this.darkRgb = darkRgb;
		}

		@Override
		public int getRGB() {
			return pick(lightRgb, darkRgb);
		}
	}

	private static Font localizedFont(int style, int size) {
		List<String> installed = Arrays.asList(
				GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
		for (String family : new String[] { "Microsoft YaHei UI", "Microsoft YaHei" }) {
			if (installed.contains(family)) {
				return new Font(family, style, size);
			}
		}
		return new Font(Font.DIALOG, style, size);
	}

	private Theme() {
	}
}
