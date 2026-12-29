package com.virtualsphere.attendance.rfid;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.virtualsphere.attendance.AppSettings;

/**
 * The UDR-105 on this computer's USB port, used to read an employee's tag when registering.
 * Methods that touch hardware block; call them off the Swing thread.
 */
public final class DeskReader {

	private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
	private static volatile UsbDeskReader current;

	/** The connected reader, or null. */
	public static UsbDeskReader connected() {
		UsbDeskReader r = current;
		return r != null && r.isConnected() ? r : null;
	}

	public static synchronized UsbDeskReader connect() {
		disconnect();
		UsbDeskReader reader = UsbDeskReader.open(null);
		try {
			reader.setPower(AppSettings.deskPower());
		} catch (RuntimeException ignored) {
			// keep the reader's own power if it refuses
		}
		current = reader;
		fireChange();
		return reader;
	}

	public static synchronized void disconnect() {
		UsbDeskReader r = current;
		current = null;
		if (r != null) {
			r.disconnect();
			fireChange();
		}
	}

	/** One scan for a tag, connecting first if needed; tries a little longer when nothing was seen at once. */
	public static List<String> scan() {
		UsbDeskReader reader = connected();
		if (reader == null) {
			reader = connect();
		}
		List<String> epcs = reader.scanOnce(1000);
		return epcs.isEmpty() ? reader.scanOnce(3000) : epcs;
	}

	/** Remembers the read range and applies it to a connected reader. */
	public static void setPower(int dbm) {
		AppSettings.setDeskPower(dbm);
		UsbDeskReader reader = connected();
		if (reader != null) {
			reader.setPower(dbm);
		}
	}

	/** Runs after every connect / disconnect, on whatever thread caused it. */
	public static void addChangeListener(Runnable listener) {
		LISTENERS.add(listener);
	}

	/** Called when the main window closes, so old pages aren't kept alive. */
	public static void clearListeners() {
		LISTENERS.clear();
	}

	static void fireChange() {
		LISTENERS.forEach(Runnable::run);
	}

	private DeskReader() {
	}
}
