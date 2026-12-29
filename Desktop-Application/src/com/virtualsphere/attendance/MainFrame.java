package com.virtualsphere.attendance;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;

import com.virtualsphere.attendance.model.Session;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.pages.AttendancePage;
import com.virtualsphere.attendance.pages.DashboardPage;
import com.virtualsphere.attendance.pages.DoorPage;
import com.virtualsphere.attendance.pages.EmployeesPage;
import com.virtualsphere.attendance.pages.MonthlyPage;
import com.virtualsphere.attendance.pages.Navigator;
import com.virtualsphere.attendance.pages.OfficePage;
import com.virtualsphere.attendance.pages.SettingsPage;
import com.virtualsphere.attendance.pages.UsersPage;
import com.virtualsphere.attendance.rfid.DeskReader;
import com.virtualsphere.attendance.ui.Async;
import com.virtualsphere.attendance.ui.Dialogs;
import com.virtualsphere.attendance.ui.FormFields;
import com.virtualsphere.attendance.ui.Glyph;
import com.virtualsphere.attendance.ui.GlyphIcon;
import com.virtualsphere.attendance.ui.Images;
import com.virtualsphere.attendance.ui.Page;
import com.virtualsphere.attendance.ui.RoundedPanel;
import com.virtualsphere.attendance.ui.Theme;
import com.virtualsphere.attendance.ui.Widgets;
import com.virtualsphere.attendance.ui.Widgets.Avatar;
import com.virtualsphere.attendance.ui.Widgets.HintTextField;

/**
 * Main window, laid out like the RFID Reader Manager: a full-height sidebar (logo, page menu,
 * help card), a header (menu toggle, employee search, refresh, theme toggle, user menu), the
 * page area and a footer with the live server connection.
 */
public final class MainFrame extends JFrame implements Navigator {

	private static final long serialVersionUID = 1L;

	private record NavItem(String key, String label, Glyph glyph, boolean adminOnly) {
	}

	private static final NavItem[] NAV_ITEMS = {
			new NavItem(DASHBOARD, "Dashboard", Glyph.GRID, false),
			new NavItem(ATTENDANCE, "Daily Attendance", Glyph.CALENDAR, false),
			new NavItem(MONTHLY, "Monthly Report", Glyph.CLIPBOARD, false),
			new NavItem(EMPLOYEES, "Employees", Glyph.USERS, false),
			new NavItem(OFFICE, "Office Hours", Glyph.CLOCK, false),
			new NavItem(DOOR, "Door Reader", Glyph.ANTENNA, true),
			new NavItem(USERS, "App Users", Glyph.USER, true),
			new NavItem(SETTINGS, "Settings", Glyph.GEAR, false),
	};

	private static final int SIDEBAR_WIDTH = 220;
	private static final int SIDEBAR_COLLAPSED_WIDTH = 64;
	private static final int HEADER_CONTROL_HEIGHT = 34;

	private final Session session;
	private final CardLayout cardLayout = new CardLayout();
	private final JPanel content = new JPanel(cardLayout);
	private final Map<String, Page> pages = new LinkedHashMap<>();
	private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
	private final HintTextField searchField = new HintTextField("Search employees by name, ID or tag…");
	private final JLabel footerStatus = new JLabel();
	private final Timer healthTimer = new Timer(30_000, e -> checkHealth());

	private JPanel sidebar;
	private JComponent logo;
	private JComponent helpCard;
	private JComponent menuCaption;
	private boolean sidebarCollapsed;
	private String currentPage;

	public MainFrame(Session session) {
		super(AppSettings.APP_NAME);
		this.session = session;
		setDefaultCloseOperation(EXIT_ON_CLOSE);
		setMinimumSize(new Dimension(1180, 720));
		setIconImage(Images.windowIcon());

		setLayout(new BorderLayout());
		sidebar = buildSidebar();
		add(sidebar, BorderLayout.WEST);

		JPanel main = new JPanel(new BorderLayout());
		main.setBackground(PAGE_BG);
		main.add(buildHeader(), BorderLayout.NORTH);
		content.setBackground(PAGE_BG);
		main.add(content, BorderLayout.CENTER);
		main.add(buildFooter(), BorderLayout.SOUTH);
		add(main, BorderLayout.CENTER);

		addPage(DASHBOARD, new DashboardPage(this));
		addPage(ATTENDANCE, new AttendancePage());
		addPage(MONTHLY, new MonthlyPage());
		addPage(EMPLOYEES, new EmployeesPage());
		addPage(OFFICE, new OfficePage());
		if (session.isAdmin()) {
			addPage(DOOR, new DoorPage());
			addPage(USERS, new UsersPage());
		}
		addPage(SETTINGS, new SettingsPage());

		installShortcuts();
		updateFooter(true, null);
		healthTimer.start();
		addWindowListener(new java.awt.event.WindowAdapter() {
			@Override
			public void windowClosed(java.awt.event.WindowEvent e) {
				healthTimer.stop();
				DeskReader.clearListeners();
				new Thread(DeskReader::disconnect, "reader-shutdown").start();
			}
		});

		setSize(1360, 840);
		setLocationRelativeTo(null);
		showPage(DASHBOARD);
	}

	private void addPage(String key, Page page) {
		pages.put(key, page);
		content.add(page, key);
	}

	// ---- Navigator ---------------------------------------------------------------

	@Override
	public void showPage(String key) {
		Page page = pages.get(key);
		if (page == null) {
			return;
		}
		currentPage = key;
		cardLayout.show(content, key);
		navButtons.forEach((k, button) -> button.setActive(k.equals(key)));
		page.onShow();
	}

	@Override
	public void showAttendance(String filter) {
		((AttendancePage) pages.get(ATTENDANCE)).showToday(filter);
		showPage(ATTENDANCE);
	}

	// ---- Header ------------------------------------------------------------------

	private JPanel buildHeader() {
		JPanel header = new JPanel(new BorderLayout(12, 0));
		header.setBackground(CARD_BG);
		header.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER),
				BorderFactory.createEmptyBorder(10, 16, 10, 16)));

		JPanel left = horizontalBox();
		IconButton menuButton = new IconButton(Glyph.MENU, "Collapse / expand menu");
		menuButton.addActionListener(e -> toggleSidebar());
		left.add(menuButton);
		left.add(Box.createHorizontalStrut(10));
		left.add(buildSearchField());
		header.add(left, BorderLayout.WEST);

		JPanel right = horizontalBox();
		IconButton refresh = new IconButton(Glyph.REFRESH, "Refresh this page (F5)");
		refresh.addActionListener(e -> refreshCurrent());
		right.add(refresh);
		right.add(Box.createHorizontalStrut(4));
		right.add(buildThemeToggle());
		right.add(Box.createHorizontalStrut(12));
		right.add(buildUserChip());
		header.add(right, BorderLayout.EAST);
		return header;
	}

	private JComponent buildSearchField() {
		RoundedPanel field = FormFields.text(searchField, Glyph.SEARCH);
		JLabel shortcut = new JLabel("Ctrl K");
		shortcut.setFont(FONT_HINT.deriveFont(11f));
		shortcut.setForeground(TEXT_MUTED);
		RoundedPanel chip = new RoundedPanel(new BorderLayout(), 6, SUBTLE_BG, CARD_BORDER);
		chip.setBorder(BorderFactory.createEmptyBorder(1, 6, 1, 6));
		chip.add(shortcut, BorderLayout.CENTER);
		field.add(Widgets.centered(chip), BorderLayout.EAST);
		field.setWidthHint(380);
		field.setHeightHint(HEADER_CONTROL_HEIGHT);
		searchField.addActionListener(e -> {
			String query = searchField.getText().trim();
			if (!query.isEmpty()) {
				((EmployeesPage) pages.get(EMPLOYEES)).search(query);
				showPage(EMPLOYEES);
				searchField.setText("");
				content.requestFocusInWindow();
			}
		});
		return Widgets.fixed(field);
	}

	private JComponent buildThemeToggle() {
		IconButton button = new IconButton(Glyph.MOON, "");
		Runnable sync = () -> {
			button.setGlyph(Theme.isDark() ? Glyph.SUN : Glyph.MOON);
			button.setToolTipText(Theme.isDark() ? "Switch to light mode" : "Switch to dark mode");
		};
		sync.run();
		button.addActionListener(e -> Theme.setDark(!Theme.isDark()));
		Theme.addChangeListener(sync);
		return button;
	}

	/** Avatar, name and role; clicking opens a small account menu. */
	private JComponent buildUserChip() {
		RoundedPanel chip = new RoundedPanel(new BorderLayout(10, 0), 10, CARD_BG, null);
		chip.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 8));
		chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		chip.add(Widgets.centered(new Avatar(session.initials(), 32)), BorderLayout.WEST);
		JPanel text = new JPanel();
		text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
		text.setOpaque(false);
		text.add(Widgets.label(session.displayName(), FONT_BUTTON, TEXT_PRIMARY));
		text.add(Widgets.label(session.isAdmin() ? "Administrator" : "Viewer", FONT_HINT, TEXT_MUTED));
		chip.add(Widgets.centered(text), BorderLayout.CENTER);
		chip.add(new JLabel(new GlyphIcon(Glyph.CHEVRON, 12, TEXT_MUTED)), BorderLayout.EAST);

		chip.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				chip.setFill(HOVER_BG);
			}

			@Override
			public void mouseExited(MouseEvent e) {
				chip.setFill(CARD_BG);
			}

			@Override
			public void mouseClicked(MouseEvent e) {
				JPopupMenu menu = new JPopupMenu();
				menu.add(menuItem("Settings", Glyph.GEAR, () -> showPage(SETTINGS)));
				menu.add(menuItem("Help", Glyph.HELP, MainFrame.this::showHelp));
				menu.addSeparator();
				menu.add(menuItem("Sign out", Glyph.LOGOUT, MainFrame.this::signOut));
				menu.show(chip, 0, chip.getHeight() + 4);
			}
		});
		chip.setMaximumSize(chip.getPreferredSize());
		return chip;
	}

	private static javax.swing.JMenuItem menuItem(String text, Glyph glyph, Runnable action) {
		javax.swing.JMenuItem item = new javax.swing.JMenuItem(text, new GlyphIcon(glyph, 14, TEXT_SECONDARY));
		item.setFont(FONT_LABEL);
		item.setIconTextGap(10);
		item.addActionListener(e -> action.run());
		return item;
	}

	private void installShortcuts() {
		bind(KeyStroke.getKeyStroke(KeyEvent.VK_K, InputEvent.CTRL_DOWN_MASK), "focusSearch", () -> {
			searchField.requestFocusInWindow();
			searchField.selectAll();
		});
		bind(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refreshPage", this::refreshCurrent);
	}

	private void bind(KeyStroke key, String name, Runnable action) {
		getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, name);
		getRootPane().getActionMap().put(name, new AbstractAction() {
			private static final long serialVersionUID = 1L;

			@Override
			public void actionPerformed(ActionEvent e) {
				action.run();
			}
		});
	}

	private void refreshCurrent() {
		if (currentPage != null) {
			pages.get(currentPage).refresh();
		}
	}

	private void signOut() {
		if (Dialogs.confirm(this, "Sign out", "Sign out of " + AppSettings.APP_NAME + "?")) {
			App.showLogin();
		}
	}

	// ---- Sidebar -----------------------------------------------------------------

	private JPanel buildSidebar() {
		JPanel nav = new JPanel(new BorderLayout());
		nav.setBackground(CARD_BG);
		nav.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, CARD_BORDER));
		nav.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));

		JPanel top = new JPanel();
		top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
		top.setOpaque(false);

		ImageIcon lightLogo = Images.logo(40, false);
		ImageIcon darkLogo = Images.logo(40, true);
		JLabel logoLabel = new JLabel(Theme.isDark() ? darkLogo : lightLogo);
		Theme.addChangeListener(() -> logoLabel.setIcon(Theme.isDark() ? darkLogo : lightLogo));
		JPanel logoWrap = new JPanel(new BorderLayout());
		logoWrap.setOpaque(false);
		logoWrap.setAlignmentX(0f);
		logoWrap.setBorder(BorderFactory.createEmptyBorder(14, 14, 12, 14));
		logoWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
		logoWrap.add(logoLabel, BorderLayout.WEST);
		JPanel logoBlock = new JPanel();
		logoBlock.setLayout(new BoxLayout(logoBlock, BoxLayout.Y_AXIS));
		logoBlock.setOpaque(false);
		logoBlock.setAlignmentX(0f);
		logoBlock.add(logoWrap);
		logo = logoBlock;
		top.add(logoBlock);
		top.add(Box.createVerticalStrut(4));

		menuCaption = Widgets.label("MENU", FONT_HINT.deriveFont(java.awt.Font.BOLD, 10.5f), TEXT_MUTED);
		menuCaption.setBorder(BorderFactory.createEmptyBorder(0, 24, 6, 0));
		top.add(menuCaption);
		for (NavItem item : NAV_ITEMS) {
			if (item.adminOnly() && !session.isAdmin()) {
				continue;
			}
			NavButton button = new NavButton(item.label(), item.glyph());
			button.addActionListener(e -> showPage(item.key()));
			navButtons.put(item.key(), button);
			top.add(button);
		}
		nav.add(top, BorderLayout.NORTH);

		JPanel bottom = new JPanel();
		bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
		bottom.setOpaque(false);
		bottom.setBorder(BorderFactory.createEmptyBorder(0, 10, 14, 10));
		helpCard = buildHelpCard();
		bottom.add(helpCard);
		nav.add(bottom, BorderLayout.SOUTH);
		return nav;
	}

	private JComponent buildHelpCard() {
		RoundedPanel card = new RoundedPanel(new BorderLayout(10, 0), 10, SUBTLE_BG, CARD_BORDER);
		card.setAlignmentX(0f);
		card.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 10));
		card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		JLabel icon = new JLabel(new GlyphIcon(Glyph.HELP, 18, TEXT_SECONDARY));
		icon.setVerticalAlignment(SwingConstants.TOP);
		card.add(icon, BorderLayout.WEST);
		JPanel text = new JPanel();
		text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
		text.setOpaque(false);
		text.add(Widgets.label("Need Help?", FONT_BUTTON, TEXT_PRIMARY));
		text.add(Box.createVerticalStrut(2));
		text.add(Widgets.label("<html>Quick guide and<br>keyboard shortcuts.</html>", FONT_HINT, TEXT_MUTED));
		card.add(text, BorderLayout.CENTER);
		card.add(new JLabel(new GlyphIcon(Glyph.CHEVRON_RIGHT, 14, TEXT_MUTED)), BorderLayout.EAST);
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
		card.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				card.setFill(HOVER_BG);
			}

			@Override
			public void mouseExited(MouseEvent e) {
				card.setFill(SUBTLE_BG);
			}

			@Override
			public void mouseClicked(MouseEvent e) {
				showHelp();
			}
		});
		return card;
	}

	private void showHelp() {
		Dialogs.info(this, "Need Help?", """
				Dashboard — who is inside, outside, late or not in yet, updated live from the door.
				Daily Attendance — any day; double-click an employee to see every entry and exit, set the
				reason for going out, or add an entry the reader missed.
				Monthly Report — totals per employee and the Excel export.
				Employees — register people by scanning their tag with the UDR-105.
				Office Hours — in time, out time, weekly off and holidays.
				Door Reader — the URL to enter in the reader's auto mode, and its live status.

				Shortcuts:  Ctrl+K search employees  ·  F5 refresh page  ·  double-click a row to open it.

				All data comes from the backend server shown in the footer.
				""" + AppSettings.APP_NAME + " v" + AppSettings.APP_VERSION + "  ·  Virtualsphere Technologies");
	}

	private void toggleSidebar() {
		sidebarCollapsed = !sidebarCollapsed;
		sidebar.setPreferredSize(new Dimension(sidebarCollapsed ? SIDEBAR_COLLAPSED_WIDTH : SIDEBAR_WIDTH, 0));
		navButtons.values().forEach(b -> b.setCollapsed(sidebarCollapsed));
		logo.setVisible(!sidebarCollapsed);
		helpCard.setVisible(!sidebarCollapsed);
		menuCaption.setVisible(!sidebarCollapsed);
		revalidate();
		repaint();
	}

	// ---- Footer ------------------------------------------------------------------

	private JPanel buildFooter() {
		JPanel footer = new JPanel(new BorderLayout());
		footer.setBackground(CARD_BG);
		footer.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(1, 0, 0, 0, CARD_BORDER),
				BorderFactory.createEmptyBorder(6, 16, 6, 16)));
		footerStatus.setFont(FONT_HINT);
		footerStatus.setForeground(TEXT_SECONDARY);
		footerStatus.setIconTextGap(6);
		footer.add(footerStatus, BorderLayout.WEST);
		JLabel version = new JLabel("© Virtualsphere Technologies  ·  Version " + AppSettings.APP_VERSION);
		version.setFont(FONT_HINT);
		version.setForeground(TEXT_MUTED);
		footer.add(version, BorderLayout.EAST);
		return footer;
	}

	private void checkHealth() {
		String url = BackendApi.client().getBaseUrl();
		Async.run(() -> BackendApi.ping(url), up -> updateFooter(up, null), error -> updateFooter(false, error.getMessage()));
	}

	private void updateFooter(boolean online, String problem) {
		String url = BackendApi.client().getBaseUrl();
		footerStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, online ? SUCCESS : DANGER));
		footerStatus.setText(online
				? "Connected to " + url + "  ·  signed in as " + session.username()
						+ (session.isAdmin() ? " (Administrator)" : " (Viewer)")
				: "Server offline — " + url);
		footerStatus.setToolTipText(problem);
	}

	// ---- Shared bits ---------------------------------------------------------------

	private static JPanel horizontalBox() {
		JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.X_AXIS));
		box.setOpaque(false);
		return box;
	}

	/** Sidebar menu entry: icon + label, with a soft blue pill behind the selected page. */
	private static final class NavButton extends JButton {
		private static final long serialVersionUID = 1L;
		private static final int ICON_SIZE = 17;
		private static final int INSET_X = 10;

		private final Glyph glyph;
		private boolean active;
		private boolean collapsed;

		NavButton(String text, Glyph glyph) {
			super(text);
			this.glyph = glyph;
			setFont(FONT_LABEL);
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusPainted(false);
			setOpaque(false);
			setRolloverEnabled(true);
			setAlignmentX(0f);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		void setActive(boolean active) {
			this.active = active;
			repaint();
		}

		void setCollapsed(boolean collapsed) {
			this.collapsed = collapsed;
			setToolTipText(collapsed ? getText() : null);
			repaint();
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(SIDEBAR_WIDTH, 42);
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(Integer.MAX_VALUE, 42);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			boolean hover = getModel().isRollover();
			if (active || hover) {
				g2.setColor(active ? ACCENT_SOFT : HOVER_BG);
				g2.fillRoundRect(INSET_X, 2, getWidth() - INSET_X * 2, getHeight() - 4, 10, 10);
			}
			if (active && !collapsed) {
				g2.setColor(ACCENT);
				g2.fillRoundRect(INSET_X, 10, 3, getHeight() - 20, 3, 3);
			}
			int iconX = collapsed ? (getWidth() - ICON_SIZE) / 2 : INSET_X + 14;
			Graphics2D iconGraphics = (Graphics2D) g2.create();
			GlyphIcon.draw(iconGraphics, glyph, iconX, (getHeight() - ICON_SIZE) / 2.0, ICON_SIZE,
					active ? ACCENT : TEXT_MUTED);
			iconGraphics.dispose();
			if (!collapsed) {
				g2.setFont(active ? FONT_BUTTON : FONT_LABEL);
				g2.setColor(active ? ACCENT : TEXT_SECONDARY);
				FontMetrics fm = g2.getFontMetrics();
				g2.drawString(getText(), iconX + ICON_SIZE + 12, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
			}
			g2.dispose();
		}
	}

	/** Square, borderless header button showing a single glyph. */
	private static final class IconButton extends JButton {
		private static final long serialVersionUID = 1L;
		private Glyph glyph;

		IconButton(Glyph glyph, String tooltip) {
			this.glyph = glyph;
			setToolTipText(tooltip);
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusPainted(false);
			setOpaque(false);
			setRolloverEnabled(true);
			setMargin(new Insets(0, 0, 0, 0));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			Dimension size = new Dimension(HEADER_CONTROL_HEIGHT, HEADER_CONTROL_HEIGHT);
			setPreferredSize(size);
			setMinimumSize(size);
			setMaximumSize(size);
		}

		void setGlyph(Glyph glyph) {
			this.glyph = glyph;
			repaint();
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			if (getModel().isRollover()) {
				g2.setColor(HOVER_BG);
				g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
			}
			int iconSize = 18;
			GlyphIcon.draw(g2, glyph, (getWidth() - iconSize) / 2.0, (getHeight() - iconSize) / 2.0, iconSize, TEXT_SECONDARY);
			g2.dispose();
		}
	}
}
