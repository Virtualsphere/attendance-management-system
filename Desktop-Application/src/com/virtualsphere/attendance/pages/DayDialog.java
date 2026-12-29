package com.virtualsphere.attendance.pages;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.LocalTime;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import com.virtualsphere.attendance.model.DayDetail;
import com.virtualsphere.attendance.model.DayDetail.Pass;
import com.virtualsphere.attendance.model.DayResult;
import com.virtualsphere.attendance.model.Fields;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.ui.Async;
import com.virtualsphere.attendance.ui.DataTable;
import com.virtualsphere.attendance.ui.DataTable.Kind;
import com.virtualsphere.attendance.ui.FormDialog;
import com.virtualsphere.attendance.ui.Glyph;
import com.virtualsphere.attendance.ui.PillButton;
import com.virtualsphere.attendance.ui.Pills;
import com.virtualsphere.attendance.ui.Widgets;

/**
 * One employee's day: every entry and exit. Admins set the reason for going out, add an entry the
 * reader missed, or ignore a wrong one; in / out of the rest of the day follows by itself.
 */
final class DayDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final long employeeId;
	private final String name;
	private final LocalDate date;
	private final JLabel summary = Widgets.label(" ", FONT_LABEL, TEXT_SECONDARY);
	private final PillButton reasonButton = new PillButton("Set Reason", Glyph.PENCIL, PillButton.Style.PRIMARY);
	private final PillButton ignoreButton = new PillButton("Ignore Entry", Glyph.CLOSE, PillButton.Style.DANGER);
	private final DataTable<Pass> table = new DataTable<>(
			DataTable.<Pass>col("Time", 90, Kind.TIME, Pass::time),
			DataTable.<Pass>col("Direction", 100, Kind.PILL, p -> p.ignored() ? "IGNORED" : p.direction()),
			DataTable.<Pass>col("Reason", 260, Kind.TEXT, Pass::reason),
			DataTable.<Pass>col("Recorded by", 110, Kind.PILL, Pass::source),
			DataTable.<Pass>col("Last edit", 200, Kind.TEXT,
					p -> p.editedBy() == null ? null : p.editedBy() + ", " + Fields.format(p.editedAt())));
	private boolean changed;

	DayDialog(Component owner, long employeeId, String name, LocalDate date) {
		super(SwingUtilities.getWindowAncestor(owner), name + " — " + Fields.date(date), ModalityType.APPLICATION_MODAL);
		this.employeeId = employeeId;
		this.name = name;
		this.date = date;

		JPanel root = new JPanel(new BorderLayout(0, 14));
		root.setBackground(PAGE_BG);
		root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
		JPanel header = Ui.column();
		header.add(Widgets.label(name, FONT_TITLE.deriveFont(20f), TEXT_PRIMARY));
		header.add(Widgets.label(Fields.date(date), FONT_SUBTITLE, TEXT_MUTED));
		header.add(javax.swing.Box.createVerticalStrut(8));
		header.add(summary);
		root.add(header, BorderLayout.NORTH);

		table.withEmptyState(Glyph.CLOCK, "No entries on this day", "The employee did not pass the door.");
		root.add(table.card(), BorderLayout.CENTER);

		PillButton close = new PillButton("Close", null, PillButton.Style.SECONDARY);
		close.addActionListener(e -> dispose());
		JPanel buttons = new JPanel(new BorderLayout());
		buttons.setOpaque(false);
		buttons.add(close, BorderLayout.EAST);
		if (BackendApi.isAdmin()) {
			PillButton add = new PillButton("Add Missed Entry", Glyph.PLUS, PillButton.Style.SECONDARY);
			add.addActionListener(e -> showIfSaved(new AddPassDialog().showDialog()));
			reasonButton.addActionListener(e -> editReason(table.selected()));
			ignoreButton.addActionListener(e -> toggleIgnored(table.selected()));
			table.onSelectionChange(this::updateButtons);
			table.onDoubleClick(this::editReason);
			buttons.add(Widgets.row(reasonButton, add, ignoreButton), BorderLayout.WEST);
		}
		root.add(buttons, BorderLayout.SOUTH);
		getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
				JComponent.WHEN_IN_FOCUSED_WINDOW);

		setContentPane(root);
		setSize(new Dimension(860, 540));
		setLocationRelativeTo(getOwner());
		updateButtons();
	}

	/** Shows the dialog; true when something was changed. */
	boolean showDialog() {
		table.setLoading(true);
		Async.run(this, () -> BackendApi.day(employeeId, date), this::apply);
		setVisible(true);
		return changed;
	}

	private void apply(DayDetail detail) {
		DayResult d = detail.summary().day();
		StringBuilder text = new StringBuilder(Pills.label(d.status()));
		if (d.firstIn() != null) {
			text.append("   ·   In ").append(Fields.time(d.firstIn())).append("   ·   Out ").append(Fields.time(d.lastOut()))
					.append("   ·   Inside ").append(Fields.minutes(d.workedMinutes())).append("   ·   Outside ")
					.append(Fields.minutes(d.outsideMinutes()));
		}
		if (d.lateMinutes() > 0) {
			text.append("   ·   Late by ").append(Fields.minutes(d.lateMinutes()));
		}
		if (d.earlyMinutes() > 0) {
			text.append("   ·   Left ").append(Fields.minutes(d.earlyMinutes())).append(" early");
		}
		if (d.exitMissing()) {
			text.append("   ·   Exit not recorded");
		}
		summary.setText(text.toString());
		table.setRows(detail.passes());
		table.setStatus(BackendApi.isAdmin() ? "Select an exit and press Set Reason to note why the employee went out" : null);
		updateButtons();
	}

	private void showIfSaved(DayDetail detail) {
		if (detail != null) {
			changed = true;
			apply(detail);
		}
	}

	private void updateButtons() {
		Pass p = table.selected();
		reasonButton.setEnabled(p != null);
		ignoreButton.setEnabled(p != null);
		ignoreButton.setText(p != null && p.ignored() ? "Restore Entry" : "Ignore Entry");
	}

	private void editReason(Pass p) {
		if (p != null) {
			showIfSaved(new ReasonDialog(p).showDialog());
		}
	}

	private void toggleIgnored(Pass p) {
		if (p != null) {
			Async.run(this, () -> BackendApi.setIgnored(p.id(), !p.ignored()), this::showIfSaved);
		}
	}

	private final class ReasonDialog extends FormDialog<DayDetail> {
		private static final long serialVersionUID = 1L;
		private final Pass pass;
		private final JTextField reasonField = new JTextField();

		ReasonDialog(Pass pass) {
			super(DayDialog.this, Glyph.PENCIL, "Set Reason", name + ", " + Fields.time(pass.time())
					+ ("OUT".equals(pass.direction()) ? " (went out)" : ""), "Save Reason");
			this.pass = pass;
			reasonField.setText(pass.reason());
		}

		@Override
		protected void buildForm(JPanel body) {
			formRow(body, "Reason (leave empty to remove it)", reasonField);
		}

		@Override
		protected String validateInput() {
			return reasonField.getText().length() > 300 ? "Please keep the reason under 300 characters." : null;
		}

		@Override
		protected DayDetail save() throws Exception {
			return BackendApi.setReason(pass.id(), reasonField.getText().trim());
		}
	}

	private final class AddPassDialog extends FormDialog<DayDetail> {
		private static final long serialVersionUID = 1L;
		private final JSpinner timeSpinner = Ui.timeSpinner(LocalTime.now().withSecond(0));
		private final JTextField reasonField = new JTextField();

		AddPassDialog() {
			super(DayDialog.this, Glyph.PLUS, "Add Missed Entry",
					"For " + name + " on " + Fields.date(date) + ", when the reader missed the tag.", "Add Entry");
		}

		@Override
		protected void buildForm(JPanel body) {
			formRow(body, "Time at the door *", timeSpinner, "Reason", reasonField);
			JPanel note = Ui.column();
			note.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
			note.add(Widgets.label("In or out follows from the order of the day: first in, then out, then in …", FONT_HINT,
					TEXT_MUTED));
			body.add(note);
		}

		@Override
		protected String validateInput() {
			return Ui.valid(timeSpinner) ? null : "Enter the time like 01:30 PM.";
		}

		@Override
		protected DayDetail save() throws Exception {
			return BackendApi.addPass(employeeId, date, Ui.time(timeSpinner), text(reasonField));
		}
	}
}
