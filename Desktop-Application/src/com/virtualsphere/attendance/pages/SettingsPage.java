package com.virtualsphere.attendance.pages;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.net.URI;

import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import com.virtualsphere.attendance.App;
import com.virtualsphere.attendance.AppSettings;
import com.virtualsphere.attendance.model.Session;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.rfid.DeskReader;
import com.virtualsphere.attendance.rfid.UsbDeskReader;
import com.virtualsphere.attendance.ui.Async;
import com.virtualsphere.attendance.ui.Dialogs;
import com.virtualsphere.attendance.ui.FormFields;
import com.virtualsphere.attendance.ui.Glyph;
import com.virtualsphere.attendance.ui.GlyphIcon;
import com.virtualsphere.attendance.ui.Page;
import com.virtualsphere.attendance.ui.PillButton;
import com.virtualsphere.attendance.ui.ScrollablePanel;
import com.virtualsphere.attendance.ui.SectionCard;
import com.virtualsphere.attendance.ui.Theme;
import com.virtualsphere.attendance.ui.Widgets;
import com.virtualsphere.attendance.ui.Widgets.HintTextField;

/** Backend address, UDR-105 registration reader, appearance and account details. */
public final class SettingsPage extends Page {

	private static final long serialVersionUID = 1L;
	private static final String[] POWER_LABELS = { "5 dBm · touching the reader", "10 dBm · a few cm", "15 dBm · ~10 cm",
			"20 dBm · ~30 cm", "25 dBm · ~1 m", "30 dBm · maximum" };

	private final HintTextField serverField = new HintTextField(AppSettings.DEFAULT_SERVER_URL);
	private final JLabel serverStatus = Widgets.label(" ", FONT_LABEL, TEXT_SECONDARY);
	private final JLabel usbFound = Widgets.label(" ", FONT_LABEL, TEXT_PRIMARY);
	private final JComboBox<String> powerCombo = new JComboBox<>(POWER_LABELS);
	private final PillButton connectButton = new PillButton("Connect", Glyph.LINK, PillButton.Style.PRIMARY);
	private final PillButton disconnectButton = new PillButton("Disconnect", Glyph.UNLINK, PillButton.Style.DANGER);
	private final PillButton testScanButton = new PillButton("Test Scan", Glyph.SCAN, PillButton.Style.SECONDARY);
	private final JLabel readerStatus = Widgets.label(" ", FONT_LABEL, TEXT_SECONDARY);

	public SettingsPage() {
		super("Settings", "Server connection, registration reader and appearance.");

		ScrollablePanel body = new ScrollablePanel(new GridBagLayout());
		body.setOpaque(false);
		GridBagConstraints c = new GridBagConstraints();
		c.gridx = 0;
		c.weightx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.anchor = GridBagConstraints.NORTH;
		c.insets = new Insets(0, 0, 16, 0);
		body.add(serverCard(), c);
		if (BackendApi.isAdmin()) {
			body.add(readerCard(), c);
		}
		body.add(appearanceCard(), c);
		body.add(accountCard(), c);
		c.weighty = 1;
		body.add(aboutCard(), c);

		add(Ui.scroll(body), BorderLayout.CENTER);

		DeskReader.addChangeListener(() -> SwingUtilities.invokeLater(this::syncReader));
		syncReader();
	}

	// ---- Server -------------------------------------------------------------------

	private JComponent serverCard() {
		serverField.setText(AppSettings.serverUrl());
		PillButton test = new PillButton("Test Connection", Glyph.ACTIVITY, PillButton.Style.SECONDARY);
		PillButton save = new PillButton("Save & Sign In Again", Glyph.SAVE, PillButton.Style.PRIMARY);
		test.addActionListener(e -> testServer());
		save.addActionListener(e -> saveServer());

		JPanel content = Ui.column();
		JPanel fieldRow = new JPanel(new BorderLayout(8, 0));
		fieldRow.setOpaque(false);
		fieldRow.setAlignmentX(0f);
		fieldRow.add(FormFields.text(serverField, Glyph.SERVER), BorderLayout.CENTER);
		fieldRow.add(Widgets.row(test, save), BorderLayout.EAST);
		content.add(FormFields.label("Backend API address"));
		content.add(Box.createVerticalStrut(6));
		content.add(fieldRow);
		content.add(Box.createVerticalStrut(10));
		serverStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, SUCCESS));
		serverStatus.setText("Connected to " + BackendApi.client().getBaseUrl());
		content.add(serverStatus);
		content.add(Box.createVerticalStrut(10));
		return SectionCard.create(Glyph.SERVER, "Backend Server", "Where the attendance server is running", null, content);
	}

	private void testServer() {
		String url = AppSettings.normalizeUrl(serverField.getText());
		serverStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, TEXT_MUTED));
		serverStatus.setText("Checking " + url + " …");
		Async.run(() -> BackendApi.ping(url), up -> {
			serverStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, up ? SUCCESS : DANGER));
			serverStatus.setText(up ? "Server at " + url + " is online." : "Server at " + url + " answered but is not ready.");
		}, error -> {
			serverStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, DANGER));
			serverStatus.setText(error.getMessage());
		});
	}

	private void saveServer() {
		String url = AppSettings.normalizeUrl(serverField.getText());
		if (url.isEmpty()) {
			Dialogs.info(this, "Backend Server", "Enter the server address, e.g. " + AppSettings.DEFAULT_SERVER_URL);
			return;
		}
		if (Dialogs.confirm(this, "Change server", "Switch to " + url + "?\nYou will be signed out and can sign in on the new server.")) {
			AppSettings.setServerUrl(url);
			BackendApi.client().setBaseUrl(url);
			App.showLogin();
		}
	}

	// ---- Registration reader --------------------------------------------------------

	private JComponent readerCard() {
		connectButton.addActionListener(e -> connectReader());
		disconnectButton.addActionListener(e -> Async.run(this, () -> {
			DeskReader.disconnect();
			return true;
		}, ok -> syncReader()));
		testScanButton.addActionListener(e -> testScan());
		PillButton detect = new PillButton("Detect", Glyph.REFRESH, PillButton.Style.SECONDARY);
		detect.addActionListener(e -> detectUsb());
		powerCombo.setSelectedIndex(Math.max(0, Math.min(POWER_LABELS.length - 1, AppSettings.deskPower() / 5 - 1)));
		powerCombo.addActionListener(e -> {
			int dbm = (powerCombo.getSelectedIndex() + 1) * 5;
			Async.run(this, () -> {
				DeskReader.setPower(dbm);
				return true;
			}, ok -> {
			});
		});

		JPanel content = Ui.column();
		content.add(Widgets.row(usbFound, detect));
		content.add(Box.createVerticalStrut(14));
		content.add(FormFields.label("Read range (RF power)"));
		content.add(Box.createVerticalStrut(6));
		content.add(Ui.combo(powerCombo, 260));
		content.add(Box.createVerticalStrut(4));
		content.add(Widgets.label("Keep it low so only the tag held at the reader is read.", FONT_HINT, TEXT_MUTED));
		content.add(Box.createVerticalStrut(14));
		content.add(Widgets.row(connectButton, disconnectButton, testScanButton));
		content.add(Box.createVerticalStrut(10));
		content.add(readerStatus);
		detectUsb();
		return SectionCard.create(Glyph.PLUG, "UDR-105 Registration Reader",
				"Reads the tag when an employee is registered; plug it into any USB port", null, content);
	}

	private void detectUsb() {
		usbFound.setText("Looking for a UDR-105 on USB…");
		usbFound.setIcon(new GlyphIcon(Glyph.DOT, 10, TEXT_MUTED));
		Async.run(UsbDeskReader::attached, found -> {
			usbFound.setIcon(new GlyphIcon(Glyph.DOT, 10, found.isEmpty() ? PENDING : SUCCESS));
			usbFound.setText(found.isEmpty() ? "No UDR-105 detected. Plug it in and press Detect." : found.get(0).toString());
		}, error -> {
			usbFound.setIcon(new GlyphIcon(Glyph.DOT, 10, DANGER));
			usbFound.setText("USB detection failed: " + error.getMessage());
		});
	}

	private void connectReader() {
		connectButton.setEnabled(false);
		readerStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, PENDING));
		readerStatus.setText("Connecting…");
		Async.run(DeskReader::connect, reader -> syncReader(), this::showReaderError);
	}

	private void testScan() {
		testScanButton.setEnabled(false);
		readerStatus.setText("Scanning… hold a tag near the reader.");
		Async.run(DeskReader::scan, epcs -> {
			syncReader();
			readerStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, epcs.isEmpty() ? PENDING : SUCCESS));
			readerStatus.setText(epcs.isEmpty() ? "No tag in range." : epcs.size() + " tag(s): " + String.join(", ", epcs));
		}, this::showReaderError);
	}

	private void showReaderError(Exception error) {
		syncReader();
		readerStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, DANGER));
		readerStatus.setText("<html>" + error.getMessage() + "</html>");
	}

	private void syncReader() {
		UsbDeskReader reader = DeskReader.connected();
		connectButton.setEnabled(reader == null);
		disconnectButton.setEnabled(reader != null);
		testScanButton.setEnabled(true);
		readerStatus.setIcon(new GlyphIcon(Glyph.DOT, 10, reader != null ? SUCCESS : TEXT_MUTED));
		readerStatus.setText(reader != null ? "Connected: " + reader.describe()
				: "Not connected. Scanning a tag connects automatically.");
	}

	// ---- Appearance / account / about ------------------------------------------------

	private JComponent appearanceCard() {
		JCheckBox dark = FormFields.switchBox(new JCheckBox("Dark mode"));
		dark.setSelected(Theme.isDark());
		dark.addActionListener(e -> Theme.setDark(dark.isSelected()));
		Theme.addChangeListener(() -> dark.setSelected(Theme.isDark()));
		JPanel content = Ui.column();
		content.add(dark);
		content.add(Box.createVerticalStrut(6));
		content.add(Widgets.label("Also available from the moon / sun button in the header. Remembered for next time.",
				FONT_HINT, TEXT_MUTED));
		return SectionCard.create(Glyph.MOON, "Appearance", "Light or dark theme", null, content);
	}

	private JComponent accountCard() {
		Session session = BackendApi.session();
		JPanel content = Ui.column();
		if (session != null) {
			content.add(Ui.fact("Signed in as", session.displayName() + "  (" + session.username() + ")"));
			content.add(Ui.fact("Role", session.isAdmin() ? "Administrator — full access" : "Viewer — sees and exports everything"));
		}
		content.add(Box.createVerticalStrut(8));
		PillButton signOut = new PillButton("Sign Out", Glyph.LOGOUT, PillButton.Style.DANGER);
		signOut.addActionListener(e -> App.showLogin());
		content.add(signOut);
		return SectionCard.create(Glyph.USER, "Account", "Your session on this computer", null, content);
	}

	private JComponent aboutCard() {
		JPanel content = Ui.column();
		content.add(Ui.fact("Application", AppSettings.APP_NAME + " Desktop"));
		content.add(Ui.fact("Version", AppSettings.APP_VERSION));
		content.add(Ui.fact("Java", System.getProperty("java.version")));
		content.add(Box.createVerticalStrut(8));
		PillButton docs = new PillButton("Open API Docs", Glyph.CODE, PillButton.Style.SECONDARY);
		docs.addActionListener(e -> {
			try {
				Desktop.getDesktop().browse(URI.create(BackendApi.client().getBaseUrl() + "/swagger-ui.html"));
			} catch (Exception ex) {
				Dialogs.error(this, ex);
			}
		});
		content.add(docs);
		return SectionCard.create(Glyph.INFO, "About", "© Virtualsphere Technologies", null, content);
	}
}
