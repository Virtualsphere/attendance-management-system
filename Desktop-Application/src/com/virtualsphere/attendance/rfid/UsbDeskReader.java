package com.virtualsphere.attendance.rfid;

import java.util.ArrayList;
import java.util.Hashtable;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.hid4java.HidDevice;

import com.gg.reader.api.dal.GClient;
import com.gg.reader.api.protocol.gx.EnumG;
import com.gg.reader.api.protocol.gx.LogBaseEpcInfo;
import com.gg.reader.api.protocol.gx.MsgBaseGetCapabilities;
import com.gg.reader.api.protocol.gx.MsgBaseInventoryEpc;
import com.gg.reader.api.protocol.gx.MsgBaseSetPower;
import com.gg.reader.api.protocol.gx.MsgBaseStop;
import com.virtualsphere.attendance.rfid.usb.HidTransport;
import com.virtualsphere.attendance.rfid.usb.UsbReaders;

/**
 * UDR-105 desktop reader on USB, driven through the vendor's Java SDK (GClient) over the
 * USB-HID transport from the UDR-105 reader app. Reads the tag of a
 * new employee at the registration desk.
 */
public final class UsbDeskReader {

	private static final int TIMEOUT_MS = 3000;
	private final GClient client = new GClient();
	private final HidTransport transport = new HidTransport();
	private final Object commandLock = new Object();
	private final String name;

	private volatile boolean connected;
	private volatile long antennaMask = 1;
	private volatile Consumer<LogBaseEpcInfo> tagSink;

	private UsbDeskReader(String name) {
		this.name = name;
		client.onTagEpcLog = (n, info) -> {
			Consumer<LogBaseEpcInfo> sink = tagSink;
			if (sink != null && info != null && info.getResult() == 0 && info.getEpc() != null) {
				sink.accept(info);
			}
		};
		client.onDisconnected = n -> {
			boolean was = connected;
			connected = false;
			if (was) {
				DeskReader.fireChange();
			}
		};
	}

	/** Every UDR-105 currently attached to USB (empty if none). */
	public static List<UsbReaders.Device> attached() {
		return UsbReaders.find(UsbReaders.DEFAULT_VENDOR_ID, UsbReaders.DEFAULT_PRODUCT_ID);
	}

	/** Opens the given reader, or the first attached UDR-105 when {@code device} is null. */
	public static UsbDeskReader open(UsbReaders.Device device) {
		UsbReaders.Device target = device;
		if (target == null) {
			List<UsbReaders.Device> found = attached();
			if (found.isEmpty()) {
				throw new IllegalStateException("No UDR-105 reader found on USB. Plug it in, wait a few seconds and try again.");
			}
			target = found.get(0);
		}
		HidDevice hid = UsbReaders.resolve(target);
		if (hid == null) {
			throw new IllegalStateException("The USB reader is no longer attached — was it unplugged?");
		}
		UsbDeskReader reader = new UsbDeskReader(target.product() == null || target.product().isBlank()
				? "UDR-105 USB" : target.product().trim() + " (USB)");
		if (!reader.transport.openDevice(hid)) {
			String reason = hid.getLastErrorMessage();
			throw new IllegalStateException("Could not open the USB reader" + (reason == null || reason.isBlank() ? "" : ": " + reason)
					+ ". Close any other program using it (e.g. the vendor demo or the UDR-105 app).");
		}
		if (!reader.client.open(target.address(), reader.transport, TIMEOUT_MS)) {
			reader.transport.close();
			throw new IllegalStateException("The reader SDK could not attach to the USB device.");
		}
		MsgBaseStop stop = new MsgBaseStop();
		reader.client.sendSynMsg(stop, 2000);
		if (stop.getRtCode() == -1) {
			reader.client.close();
			reader.transport.close();
			throw new IllegalStateException("The USB device opened but the reader did not answer. If it is in USB keyboard"
					+ " mode, switch it back to HID mode with the UDR-105 app first.");
		}
		reader.connected = true;
		MsgBaseGetCapabilities caps = new MsgBaseGetCapabilities();
		reader.client.sendSynMsg(caps, TIMEOUT_MS);
		if (caps.getRtCode() == 0 && caps.getAntennaCount() > 0) {
			int count = Math.min(32, caps.getAntennaCount());
			reader.antennaMask = count >= 32 ? 0xFFFFFFFFL : (1L << count) - 1;
		}
		return reader;
	}

	public String describe() {
		return name;
	}

	public boolean isConnected() {
		return connected;
	}

	public void disconnect() {
		if (!connected) {
			return;
		}
		connected = false;
		try {
			client.close();
		} catch (RuntimeException ignored) {
			// transport already gone
		}
		transport.close();
	}

	/** Reads for {@code windowMs}; returns every distinct EPC seen, in order of first sighting (upper-case hex). */
	public synchronized List<String> scanOnce(int windowMs) {
		requireConnected();
		Set<String> epcs = new LinkedHashSet<>();
		tagSink = info -> {
			synchronized (epcs) {
				epcs.add(info.getEpc().toUpperCase());
			}
		};
		try {
			if (!startInventory()) {
				throw new IllegalStateException("The reader refused the inventory command.");
			}
			Thread.sleep(windowMs);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} finally {
			stopInventory();
			tagSink = null;
		}
		synchronized (epcs) {
			return new ArrayList<>(epcs);
		}
	}

	/** Lower power = shorter range, so only the tag in your hand is read (the earlier app used 5 dBm). */
	public boolean setPower(int dbm) {
		requireConnected();
		MsgBaseSetPower msg = new MsgBaseSetPower();
		Hashtable<Integer, Integer> power = new Hashtable<>();
		for (int ant = 1; ant <= Math.max(1, Long.bitCount(antennaMask)); ant++) {
			power.put(ant, dbm);
		}
		msg.setDicPower(power);
		synchronized (commandLock) {
			client.sendSynMsg(msg, TIMEOUT_MS);
		}
		return msg.getRtCode() == 0;
	}

	private boolean startInventory() {
		MsgBaseInventoryEpc msg = new MsgBaseInventoryEpc();
		msg.setAntennaEnable(antennaMask);
		msg.setInventoryMode(EnumG.InventoryMode_Inventory);
		synchronized (commandLock) {
			client.sendSynMsg(msg, TIMEOUT_MS);
		}
		return msg.getRtCode() == 0;
	}

	private void stopInventory() {
		if (!connected) {
			return;
		}
		synchronized (commandLock) {
			client.sendSynMsg(new MsgBaseStop(), TIMEOUT_MS);
		}
	}

	private void requireConnected() {
		if (!connected) {
			throw new IllegalStateException("The USB reader is not connected.");
		}
	}
}
