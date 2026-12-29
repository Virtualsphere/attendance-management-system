package com.virtualsphere.attendance;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import com.virtualsphere.attendance.net.ApiException;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.ui.Async;
import com.virtualsphere.attendance.ui.FormFields;
import com.virtualsphere.attendance.ui.Glyph;
import com.virtualsphere.attendance.ui.GlyphIcon;
import com.virtualsphere.attendance.ui.Images;
import com.virtualsphere.attendance.ui.PillButton;
import com.virtualsphere.attendance.ui.RoundedPanel;
import com.virtualsphere.attendance.ui.Widgets;
import com.virtualsphere.attendance.ui.Widgets.HintPasswordField;
import com.virtualsphere.attendance.ui.Widgets.HintTextField;

/**
 * Sign-in window: a blue brand panel on the left and the sign-in card on the right, with the
 * backend address (and a live reachability dot) editable under the form.
 */
public final class LoginFrame extends JFrame {

	private static final long serialVersionUID = 1L;
	private static final Font FONT_HERO = new Font(FONT_FAMILY, Font.BOLD, 30);
	private static final Font FONT_FORM_TITLE = new Font(FONT_FAMILY, Font.BOLD, 24);

	private final HintTextField usernameField = new HintTextField("Username");
	private final HintPasswordField passwordField = new HintPasswordField("Password");
	private final JCheckBox rememberBox = FormFields.checkbox(new JCheckBox("Remember username"));
	private final PillButton signInButton = new PillButton("Sign In", Glyph.ARROW_RIGHT, PillButton.Style.PRIMARY);
	private final JLabel errorLabel = new JLabel();
	private final RoundedPanel errorBanner = new RoundedPanel(new BorderLayout(10, 0), 10, DANGER_SOFT, DANGER_BORDER);

	private final HintTextField serverField = new HintTextField(AppSettings.DEFAULT_SERVER_URL);
	private final JLabel serverStatus = new JLabel();
	private final JLabel serverText = new JLabel();
	private JComponent serverEditor;

	public LoginFrame() {
		super(AppSettings.APP_NAME + " — Sign In");
		setDefaultCloseOperation(EXIT_ON_CLOSE);
		setIconImage(Images.windowIcon());
		setMinimumSize(new Dimension(940, 600));

		JPanel root = new JPanel(new GridLayout(1, 2));
		root.add(new BrandPanel());
		root.add(buildFormSide());
		setContentPane(root);

		String remembered = AppSettings.rememberedUsername();
		usernameField.setText(remembered);
		rememberBox.setSelected(!remembered.isEmpty());
		serverField.setText(AppSettings.serverUrl());
		updateServerText();

		signInButton.addActionListener(e -> signIn());
		usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
		passwordField.addActionListener(e -> signIn());
		getRootPane().setDefaultButton(signInButton);

		setSize(1040, 640);
		setLocationRelativeTo(null);
		checkServer();
		if (!remembered.isEmpty()) {
			addWindowListener(new java.awt.event.WindowAdapter() {
				@Override
				public void windowOpened(java.awt.event.WindowEvent e) {
					passwordField.requestFocusInWindow();
				}
			});
		}
	}

	// ---- Form side -------------------------------------------------------------

	private JComponent buildFormSide() {
		JPanel side = new JPanel(new GridBagLayout());
		side.setBackground(PAGE_BG);

		JPanel form = new JPanel();
		form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
		form.setOpaque(false);
		form.setPreferredSize(new Dimension(360, 470));

		form.add(Widgets.label("Welcome back", FONT_FORM_TITLE, TEXT_PRIMARY));
		form.add(Box.createVerticalStrut(4));
		form.add(Widgets.label("Sign in to see your attendance.", FONT_SUBTITLE, TEXT_MUTED));
		form.add(Box.createVerticalStrut(26));

		form.add(FormFields.label("Username"));
		form.add(Box.createVerticalStrut(6));
		form.add(stretch(FormFields.text(usernameField, Glyph.USER)));
		form.add(Box.createVerticalStrut(14));
		form.add(FormFields.label("Password"));
		form.add(Box.createVerticalStrut(6));
		form.add(stretch(FormFields.text(passwordField, Glyph.LOCK)));
		form.add(Box.createVerticalStrut(12));
		rememberBox.setAlignmentX(0f);
		form.add(rememberBox);
		form.add(Box.createVerticalStrut(18));

		JPanel buttonWrap = new JPanel(new BorderLayout());
		buttonWrap.setOpaque(false);
		buttonWrap.add(signInButton, BorderLayout.CENTER);
		buttonWrap.setPreferredSize(new Dimension(360, PillButton.HEIGHT + 4));
		form.add(stretch(buttonWrap));
		form.add(Box.createVerticalStrut(14));

		errorLabel.setFont(FONT_LABEL);
		errorLabel.setForeground(DANGER);
		errorBanner.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
		errorBanner.add(new JLabel(new GlyphIcon(Glyph.ALERT, 16, DANGER)), BorderLayout.WEST);
		errorBanner.add(errorLabel, BorderLayout.CENTER);
		errorBanner.setVisible(false);
		form.add(stretch(errorBanner));
		form.add(Box.createVerticalGlue());
		form.add(buildServerRow());

		side.add(form);

		JLabel footer = Widgets.label("© Virtualsphere Technologies  ·  Version " + AppSettings.APP_VERSION, FONT_HINT,
				TEXT_MUTED);
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = 1;
		c.insets = new java.awt.Insets(28, 0, 0, 0);
		side.add(footer, c);
		return side;
	}

	/** "Server: http://… ● Change" line, expanding into an address field with Save. */
	private JComponent buildServerRow() {
		JPanel box = new JPanel();
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setOpaque(false);
		box.setAlignmentX(0f);

		serverText.setFont(FONT_HINT);
		serverText.setForeground(TEXT_MUTED);
		serverText.setIconTextGap(6);
		JLabel change = new JLabel("Change");
		change.setFont(FONT_HINT.deriveFont(Font.BOLD));
		change.setForeground(ACCENT);
		change.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		serverStatus.setFont(FONT_HINT);
		JPanel line = Widgets.row(serverStatus, serverText, change);
		line.setAlignmentX(0f);
		box.add(line);

		PillButton save = new PillButton("Save", null, PillButton.Style.SECONDARY);
		RoundedPanel field = FormFields.text(serverField, Glyph.SERVER);
		JPanel editor = new JPanel(new BorderLayout(8, 0));
		editor.setOpaque(false);
		editor.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
		editor.add(field, BorderLayout.CENTER);
		editor.add(save, BorderLayout.EAST);
		editor.setVisible(false);
		serverEditor = stretch(editor);
		box.add(serverEditor);

		change.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				serverEditor.setVisible(!serverEditor.isVisible());
				if (serverEditor.isVisible()) {
					serverField.requestFocusInWindow();
				}
				revalidate();
			}
		});
		Runnable apply = () -> {
			AppSettings.setServerUrl(serverField.getText());
			serverField.setText(AppSettings.serverUrl());
			BackendApi.client().setBaseUrl(AppSettings.serverUrl());
			updateServerText();
			serverEditor.setVisible(false);
			checkServer();
			revalidate();
		};
		save.addActionListener(e -> apply.run());
		serverField.addActionListener(e -> apply.run());
		return box;
	}

	private void updateServerText() {
		serverText.setText("Server: " + AppSettings.serverUrl());
	}

	private void checkServer() {
		String url = AppSettings.serverUrl();
		serverStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, TEXT_MUTED));
		serverStatus.setToolTipText("Checking server…");
		Async.run(() -> BackendApi.ping(url), up -> setServerState(up, up ? "Server online" : "Server not ready"),
				error -> setServerState(false, error.getMessage()));
	}

	private void setServerState(boolean up, String tooltip) {
		serverStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, up ? SUCCESS : DANGER));
		serverStatus.setToolTipText(tooltip);
	}

	private void signIn() {
		String username = usernameField.getText().trim();
		String password = new String(passwordField.getPassword());
		if (username.isEmpty() || password.isEmpty()) {
			showError("Enter your username and password.");
			return;
		}
		showError(null);
		signInButton.setEnabled(false);
		signInButton.setText("Signing in…");
		BackendApi.client().setBaseUrl(AppSettings.serverUrl());
		Async.run(() -> BackendApi.login(username, password), session -> {
			AppSettings.setRememberedUsername(rememberBox.isSelected() ? username : null);
			App.showMain(session);
		}, error -> {
			signInButton.setEnabled(true);
			signInButton.setText("Sign In");
			String message = error.getMessage();
			if (error instanceof ApiException api && api.isOffline()) {
				setServerState(false, message);
			}
			showError(message);
			passwordField.selectAll();
			passwordField.requestFocusInWindow();
		});
	}

	private void showError(String message) {
		errorLabel.setText(message == null ? "" : "<html>" + message + "</html>");
		errorBanner.setVisible(message != null);
		revalidate();
	}

	private static <C extends JComponent> C stretch(C component) {
		component.setAlignmentX(0f);
		component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
		return component;
	}

	// ---- Brand side ------------------------------------------------------------

	/** Blue gradient panel with the logo, a headline and the app's three main capabilities. */
	private static final class BrandPanel extends JPanel {
		private static final long serialVersionUID = 1L;
		private static final Color TOP = new Color(0x1E40AF);
		private static final Color BOTTOM = new Color(0x4F46E5);
		private static final Color SOFT_WHITE = new Color(255, 255, 255, 200);

		BrandPanel() {
			super(new BorderLayout());
			setBorder(BorderFactory.createEmptyBorder(40, 48, 36, 48));

			JLabel logo = new JLabel(Images.logo(80, true));
			logo.setHorizontalAlignment(SwingConstants.LEFT);
			add(logo, BorderLayout.NORTH);

			JPanel middle = new JPanel();
			middle.setLayout(new BoxLayout(middle, BoxLayout.Y_AXIS));
			middle.setOpaque(false);
			middle.add(Widgets.label("<html>Employee attendance,<br>recorded at the door.</html>", FONT_HERO, Color.WHITE));
			middle.add(Box.createVerticalStrut(12));
			middle.add(Widgets.label("<html><div style='width:300px'>Employees walk through the door with their RFID tag; arrival,"
					+ " leaving and every trip outside are stored by themselves.</div></html>", FONT_SUBTITLE.deriveFont(14f), SOFT_WHITE));
			middle.add(Box.createVerticalStrut(28));
			middle.add(feature(Glyph.USERS, "See who is inside, outside or late right now"));
			middle.add(Box.createVerticalStrut(14));
			middle.add(feature(Glyph.CLOCK, "Every trip outside, with the reason for it"));
			middle.add(Box.createVerticalStrut(14));
			middle.add(feature(Glyph.CLIPBOARD, "Monthly report as an Excel sheet"));
			JPanel middleWrap = new JPanel(new GridBagLayout());
			middleWrap.setOpaque(false);
			GridBagConstraints c = new GridBagConstraints();
			c.weightx = 1;
			c.fill = GridBagConstraints.HORIZONTAL;
			middleWrap.add(middle, c);
			add(middleWrap, BorderLayout.CENTER);

			add(Widgets.label("Virtualsphere Technologies", FONT_HINT, SOFT_WHITE), BorderLayout.SOUTH);
		}

		private static JComponent feature(Glyph glyph, String text) {
			JLabel label = new JLabel(text, new GlyphIcon(glyph, 18, Color.WHITE), SwingConstants.LEFT);
			label.setFont(FONT_LABEL.deriveFont(14f));
			label.setForeground(Color.WHITE);
			label.setIconTextGap(14);
			label.setAlignmentX(0f);
			return label;
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setPaint(new GradientPaint(0, 0, TOP, getWidth(), getHeight(), BOTTOM));
			g2.fillRect(0, 0, getWidth(), getHeight());
			// Soft decorative rings, echoing RFID radio waves.
			g2.setColor(new Color(255, 255, 255, 18));
			int cx = getWidth() - 40;
			int cy = getHeight() - 60;
			for (int r = 90; r <= 330; r += 80) {
				g2.setStroke(new java.awt.BasicStroke(18f));
				g2.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2.0, r * 2.0));
			}
			g2.dispose();
		}
	}
}
