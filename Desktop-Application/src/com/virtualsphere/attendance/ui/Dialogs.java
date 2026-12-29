package com.virtualsphere.attendance.ui;

import java.awt.Component;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;

import com.virtualsphere.attendance.net.ApiClient;
import com.virtualsphere.attendance.net.ApiException;

/** Message, confirmation and save-file prompts. */
public final class Dialogs {

	private static File lastDirectory;

	public static void info(Component owner, String title, String message) {
		JOptionPane.showMessageDialog(owner, message, title, JOptionPane.INFORMATION_MESSAGE);
	}

	public static void error(Component owner, Exception error) {
		String title = error instanceof ApiException api && api.isOffline() ? "Server unreachable" : "Something went wrong";
		String message = error.getMessage() != null ? error.getMessage() : error.toString();
		JOptionPane.showMessageDialog(owner, message, title, JOptionPane.ERROR_MESSAGE);
	}

	public static boolean confirm(Component owner, String title, String message) {
		return JOptionPane.showConfirmDialog(owner, message, title, JOptionPane.YES_NO_OPTION,
				JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
	}

	/** Lets the user pick where to save a download, writes it, then offers to open it. */
	public static void saveDownload(Component owner, ApiClient.Download download) {
		JFileChooser chooser = new JFileChooser(lastDirectory);
		chooser.setDialogTitle("Save export");
		chooser.setSelectedFile(new File(lastDirectory, download.filename()));
		if (chooser.showSaveDialog(owner) != JFileChooser.APPROVE_OPTION) {
			return;
		}
		File file = chooser.getSelectedFile();
		lastDirectory = file.getParentFile();
		try {
			Files.write(file.toPath(), download.bytes());
		} catch (IOException e) {
			error(owner, e);
			return;
		}
		int choice = JOptionPane.showConfirmDialog(owner, "Saved " + file.getName() + ".\nOpen it now?", "Export complete",
				JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
		if (choice == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
			try {
				Desktop.getDesktop().open(file);
			} catch (IOException e) {
				error(owner, e);
			}
		}
	}

	private Dialogs() {
	}
}
