package com.virtualsphere.attendance.pages;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;

import com.virtualsphere.attendance.model.DoorInfo;
import com.virtualsphere.attendance.model.DoorInfo.Read;
import com.virtualsphere.attendance.model.Fields;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.ui.Async;
import com.virtualsphere.attendance.ui.DataTable;
import com.virtualsphere.attendance.ui.DataTable.Kind;
import com.virtualsphere.attendance.ui.Dialogs;
import com.virtualsphere.attendance.ui.FormFields;
import com.virtualsphere.attendance.ui.Glyph;
import com.virtualsphere.attendance.ui.GlyphIcon;
import com.virtualsphere.attendance.ui.Page;
import com.virtualsphere.attendance.ui.PillButton;
import com.virtualsphere.attendance.ui.SectionCard;
import com.virtualsphere.attendance.ui.Widgets;

/** Admin only: the URL for the door reader's auto mode, whether the reader is online, and what it reads. */
public final class DoorPage extends Page {

	private static final long serialVersionUID = 1L;

	private final JTextField urlField = new JTextField();
	private final JComboBox<String> addressCombo = new JComboBox<>();
	private final JPanel addressRow = Ui.column();
	private final JLabel status = Widgets.label("Checking…", FONT_BUTTON, TEXT_PRIMARY);
	private final DataTable<Read> table = new DataTable<>(
			DataTable.<Read>col("Time", 90, Kind.TIME, Read::time),
			DataTable.<Read>col("Employee", 180, Kind.BOLD, Read::employee),
			DataTable.<Read>col("Tag (EPC)", 240, Kind.MONO, Read::epc),
			DataTable.<Read>col("Antenna", 70, Kind.NUMBER, Read::antenna),
			DataTable.<Read>col("Result", 140, Kind.PILL, Read::outcome));
	private DoorInfo info;
	private boolean loading;

	public DoorPage() {
		super("Door Reader", "Connect the reader at the door and check that it works.");
		urlField.setEditable(false);
		JPanel urlRow = new JPanel(new BorderLayout(8, 0));
		urlRow.setOpaque(false);
		urlRow.add(FormFields.text(urlField, Glyph.LINK), BorderLayout.CENTER);
		urlField.setFont(new Font("Consolas", Font.PLAIN, 14));
		PillButton copy = new PillButton("Copy URL", Glyph.CLIPBOARD, PillButton.Style.PRIMARY);
		copy.addActionListener(e -> {
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(urlField.getText()), null);
			copy.setText("Copied");
			Timer reset = new Timer(1500, x -> copy.setText("Copy URL"));
			reset.setRepeats(false);
			reset.start();
		});
		PillButton renew = new PillButton("New URL", Glyph.REFRESH, PillButton.Style.SECONDARY);
		renew.addActionListener(e -> renew());
		urlRow.add(Widgets.row(copy, renew), BorderLayout.EAST);
		addressCombo.addActionListener(e -> updateUrl());
		addressRow.add(Box.createVerticalStrut(10));
		addressRow.add(FormFields.label("This server's address in the office network"));
		addressRow.add(Box.createVerticalStrut(6));
		addressRow.add(Ui.combo(addressCombo, 220));

		JPanel content = Ui.column();
		content.add(FormFields.label("URL for the reader's auto mode"));
		content.add(Box.createVerticalStrut(6));
		content.add(urlRow);
		content.add(addressRow);
		content.add(Box.createVerticalStrut(12));
		content.add(Widgets.label("""
				<html><div style='width:640px'>In the RFID Reader Manager, connect the door reader and open
				<b>Auto Mode › Advanced Parameter Configuration</b>:<br>
				1.&nbsp; Hardware Interface <b>Ethernet</b> (or WIFI), Communication Protocol <b>HTTP</b>, and paste this URL.<br>
				2.&nbsp; Switch on <b>Tag Data</b>, <b>Heartbeat</b> and <b>Time Synchronization</b>; leave Tag Enter off.<br>
				3.&nbsp; Use the <b>New format</b> with First Timestamp and Last Timestamp, Data Processing Cycle <b>500</b> ms.<br>
				4.&nbsp; Press <b>Set Active</b>. The status here turns green within about 10 seconds.</div></html>""",
				FONT_LABEL, TEXT_SECONDARY));
		JComponent setup = SectionCard.create(Glyph.ANTENNA, "Reader Setup", "One reader for both going in and going out",
				status, content);

		table.withToolbar(Widgets.toolbar(
				new JComponent[] { Widgets.label("Latest reads at the door", FONT_CARD_TITLE, TEXT_PRIMARY) }, null));
		table.withEmptyState(Glyph.TAG, "No reads yet", "Hold a tag near the door reader.");
		JPanel body = new JPanel(new BorderLayout(0, 16));
		body.setOpaque(false);
		body.add(setup, BorderLayout.NORTH);
		body.add(table.card(), BorderLayout.CENTER);
		add(body, BorderLayout.CENTER);

		new Timer(3000, e -> {
			if (!isDisplayable()) {
				((Timer) e.getSource()).stop();
			} else if (isShowing()) {
				onShow();
			}
		}).start();
	}

	@Override
	public void onShow() {
		if (loading) {
			return;
		}
		loading = true;
		Async.run(BackendApi::door, d -> {
			loading = false;
			apply(d);
		}, error -> {
			loading = false;
			status.setIcon(new GlyphIcon(Glyph.DOT, 10, DANGER));
			status.setText("Server not reachable");
		});
	}

	private void apply(DoorInfo d) {
		boolean first = info == null;
		boolean newReads = first || !info.reads().equals(d.reads());
		info = d;
		if (first) {
			List<String> bases = serverAddresses(d);
			bases.forEach(addressCombo::addItem);
			addressRow.setVisible(bases.size() > 1);
		}
		updateUrl();
		status.setIcon(new GlyphIcon(Glyph.DOT, 10, d.online() ? SUCCESS : DANGER));
		status.setText(d.online() ? "Online — " + Fields.orDash(d.readerName()) + " (" + d.lastIp() + ")"
				: d.lastMessageAt() == null ? "Not connected yet" : "Offline since " + Fields.format(d.lastMessageAt()));
		if (newReads) {
			table.setRows(d.reads());
		}
	}

	/** "localhost" would mean the reader itself, so on the server PC its network addresses are offered instead. */
	private static List<String> serverAddresses(DoorInfo d) {
		String base = BackendApi.client().getBaseUrl();
		String host = URI.create(base).getHost();
		List<String> result = new ArrayList<>();
		if ("localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)) {
			d.lanAddresses().forEach(ip -> result.add("http://" + ip + ":" + d.port()));
		}
		if (result.isEmpty()) {
			result.add(base);
		}
		return result;
	}

	private void updateUrl() {
		if (info != null && addressCombo.getSelectedItem() != null) {
			String url = addressCombo.getSelectedItem() + info.path();
			if (!url.equals(urlField.getText())) {
				urlField.setText(url);
			}
		}
	}

	private void renew() {
		if (Dialogs.confirm(this, "New URL", "Create a new URL?\nThe reader stops working until you enter the new URL in it.")) {
			Async.run(this, BackendApi::newDoorUrl, this::apply);
		}
	}
}
