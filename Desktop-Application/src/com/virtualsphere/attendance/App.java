package com.virtualsphere.attendance;

import java.awt.Font;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

import com.virtualsphere.attendance.model.Session;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.rfid.DeskReader;
import com.virtualsphere.attendance.ui.Theme;

/**
 * Entry point of the Virtualsphere Attendance desktop app: a plain Swing client (no framework,
 * starts in about a second) that talks to the attendance backend over its REST API only.
 * Starts on the login window and swaps to the main window after sign-in.
 */
public final class App {

	private static JFrame current;

	public static void main(String[] args) {
		Runtime.getRuntime().addShutdownHook(new Thread(DeskReader::disconnect, "reader-shutdown"));
		System.setProperty("awt.useSystemAAFontSettings", "on");
		try {
			UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
		} catch (Exception ignored) {
			// keep the default look and feel
		}
		Theme.install();
		FontUIResource dialogFont = new FontUIResource(Theme.FONT_FAMILY, Font.PLAIN, 13);
		UIManager.put("OptionPane.messageFont", dialogFont);
		UIManager.put("OptionPane.buttonFont", dialogFont);
		UIManager.put("ToolTip.font", new FontUIResource(Theme.FONT_FAMILY, Font.PLAIN, 12));
		UIManager.put("PopupMenu.border", javax.swing.BorderFactory.createLineBorder(Theme.CARD_BORDER));
		UIManager.put("MenuItem.font", dialogFont);

		BackendApi.client().addUnauthorizedListener(error -> SwingUtilities.invokeLater(App::sessionExpired));
		SwingUtilities.invokeLater(App::showLogin);
	}

	/** A call came back 401 while signed in: the token expired (24 h) or the account was disabled. */
	private static void sessionExpired() {
		if (current instanceof MainFrame frame && frame.isDisplayable()) {
			current = null;
			javax.swing.JOptionPane.showMessageDialog(frame, "Your session has expired. Please sign in again.",
					"Signed out", javax.swing.JOptionPane.INFORMATION_MESSAGE);
			BackendApi.logout();
			LoginFrame login = new LoginFrame();
			login.setVisible(true);
			current = login;
			frame.dispose();
		}
	}

	/** Closes whatever window is open and shows the login screen. */
	public static void showLogin() {
		BackendApi.logout();
		swap(new LoginFrame());
	}

	/** Called by the login screen once the backend accepted the credentials. */
	public static void showMain(Session session) {
		swap(new MainFrame(session));
	}

	private static void swap(JFrame next) {
		JFrame previous = current;
		current = next;
		if (previous != null) {
			next.setExtendedState(previous.getExtendedState() & JFrame.MAXIMIZED_BOTH);
			previous.dispose();
		}
		next.setVisible(true);
	}

	private App() {
	}
}
