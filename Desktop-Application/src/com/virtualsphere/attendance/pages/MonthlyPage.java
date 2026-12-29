package com.virtualsphere.attendance.pages;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import com.virtualsphere.attendance.model.DayResult;
import com.virtualsphere.attendance.model.MonthlySummary;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.ui.Async;
import com.virtualsphere.attendance.ui.DataTable;
import com.virtualsphere.attendance.ui.DataTable.Kind;
import com.virtualsphere.attendance.ui.Dialogs;
import com.virtualsphere.attendance.ui.Glyph;
import com.virtualsphere.attendance.ui.Page;
import com.virtualsphere.attendance.ui.PillButton;
import com.virtualsphere.attendance.ui.Widgets;
import com.virtualsphere.attendance.ui.Widgets.HintTextField;

/** Totals per employee for a month, and the Excel export. */
public final class MonthlyPage extends Page {

	private static final long serialVersionUID = 1L;
	private static final DateTimeFormatter TITLE = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

	private final JLabel monthLabel = Widgets.label(" ", FONT_CARD_TITLE.deriveFont(15f), TEXT_PRIMARY);
	private final HintTextField searchField = new HintTextField("Name, ID or department…");
	private final DataTable<MonthlySummary> table = new DataTable<>(
			DataTable.<MonthlySummary>col("ID", 70, Kind.TEXT, MonthlySummary::employeeCode),
			DataTable.<MonthlySummary>col("Name", 160, Kind.BOLD, MonthlySummary::fullName),
			DataTable.<MonthlySummary>col("Department", 110, Kind.TEXT, MonthlySummary::department),
			DataTable.<MonthlySummary>col("Work Days", 95, Kind.NUMBER, MonthlySummary::workingDays),
			DataTable.<MonthlySummary>col("Present", 70, Kind.NUMBER, MonthlySummary::presentDays),
			DataTable.<MonthlySummary>col("Absent", 70, Kind.NUMBER, MonthlySummary::absentDays),
			DataTable.<MonthlySummary>col("Late", 60, Kind.NUMBER, MonthlySummary::lateDays),
			DataTable.<MonthlySummary>col("Left Early", 80, Kind.NUMBER, MonthlySummary::leftEarlyDays),
			DataTable.<MonthlySummary>col("Went Out", 80, Kind.NUMBER, MonthlySummary::trips),
			DataTable.<MonthlySummary>col("Hours Inside", 100, Kind.MINUTES, MonthlySummary::workedMinutes),
			DataTable.<MonthlySummary>col("Avg / Day", 85, Kind.MINUTES, MonthlySummary::averageMinutes),
			DataTable.<MonthlySummary>col("Outside", 85, Kind.MINUTES, MonthlySummary::outsideMinutes));
	private YearMonth month = YearMonth.now();
	private List<MonthlySummary> all = List.of();

	public MonthlyPage() {
		super("Monthly Report", "Totals per employee, with an Excel sheet of the whole month.");
		monthLabel.setHorizontalAlignment(SwingConstants.CENTER);
		monthLabel.setPreferredSize(new Dimension(150, 34));
		PillButton previous = new PillButton("Previous", null, PillButton.Style.SECONDARY);
		PillButton next = new PillButton("Next", null, PillButton.Style.SECONDARY);
		PillButton days = new PillButton("Day by Day", Glyph.CALENDAR, PillButton.Style.SECONDARY);
		previous.addActionListener(e -> go(month.minusMonths(1)));
		next.addActionListener(e -> go(month.plusMonths(1)));
		days.addActionListener(e -> open(table.selected()));
		days.setEnabled(false);
		table.onSelectionChange(() -> days.setEnabled(table.selected() != null));
		table.onDoubleClick(this::open);
		table.withToolbar(Widgets.toolbar(new JComponent[] { previous, Widgets.fixed(monthLabel), next,
				Widgets.searchBox(searchField, 220, this::apply) }, new JComponent[] { days }));
		table.withEmptyState(Glyph.CLIPBOARD, "No employees in this month", "Nobody was registered yet.");
		add(table.card(), BorderLayout.CENTER);
	}

	@Override
	protected JComponent headerActions() {
		PillButton export = new PillButton("Export to Excel", Glyph.DOWNLOAD, PillButton.Style.SUCCESS);
		export.addActionListener(e -> export(this, export, month, null));
		return export;
	}

	private void go(YearMonth target) {
		month = target;
		onShow();
	}

	@Override
	public void onShow() {
		YearMonth wanted = month;
		monthLabel.setText(wanted.format(TITLE));
		table.setLoading(true);
		Async.run(this, () -> BackendApi.monthly(wanted), rows -> {
			if (wanted.equals(month)) {
				all = rows;
				apply();
			}
		});
	}

	private void apply() {
		table.setRows(all.stream().filter(s -> Ui.matches(searchField.getText(),
				Ui.listOf(s.fullName(), s.employeeCode(), s.department()))).toList());
		table.setStatus("Days still to come are not counted  ·  double-click an employee for each day");
	}

	private static void export(java.awt.Component owner, PillButton button, YearMonth month, Long employeeId) {
		button.setEnabled(false);
		Async.run(() -> BackendApi.exportMonth(month, employeeId), file -> {
			button.setEnabled(true);
			Dialogs.saveDownload(owner, file);
		}, error -> {
			button.setEnabled(true);
			Dialogs.error(owner, error);
		});
	}

	private void open(MonthlySummary s) {
		if (s != null) {
			new MonthDialog(s, month).setVisible(true);
			onShow();
		}
	}

	/** Every day of one employee's month; double-click opens the day. */
	private final class MonthDialog extends JDialog {
		private static final long serialVersionUID = 1L;
		private final DataTable<DayResult> days = new DataTable<>(
				DataTable.<DayResult>col("Date", 105, Kind.DATE, DayResult::date),
				DataTable.<DayResult>col("Day", 60, Kind.TEXT,
						d -> d.date().getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH)),
				DataTable.<DayResult>col("Status", 110, Kind.PILL, DayResult::status),
				DataTable.<DayResult>col("In Time", 90, Kind.TIME, DayResult::firstIn),
				DataTable.<DayResult>col("Out Time", 90, Kind.TIME, DayResult::lastOut),
				DataTable.<DayResult>col("Inside", 80, Kind.MINUTES, DayResult::workedMinutes),
				DataTable.<DayResult>col("Outside", 80, Kind.MINUTES, DayResult::outsideMinutes),
				DataTable.<DayResult>col("Remarks", 300, Kind.TEXT, DayResult::remarks));
		private final MonthlySummary employee;
		private final YearMonth shownMonth;

		MonthDialog(MonthlySummary employee, YearMonth shownMonth) {
			super(SwingUtilities.getWindowAncestor(MonthlyPage.this), employee.fullName() + " — " + shownMonth.format(TITLE),
					ModalityType.APPLICATION_MODAL);
			this.employee = employee;
			this.shownMonth = shownMonth;
			JPanel root = new JPanel(new BorderLayout(0, 14));
			root.setBackground(PAGE_BG);
			root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
			JPanel titles = Ui.column();
			titles.add(Widgets.label(employee.fullName(), FONT_TITLE.deriveFont(20f), TEXT_PRIMARY));
			titles.add(Widgets.label(shownMonth.format(TITLE), FONT_SUBTITLE, TEXT_MUTED));
			root.add(titles, BorderLayout.NORTH);
			root.add(days.card(), BorderLayout.CENTER);
			PillButton export = new PillButton("Export to Excel", Glyph.DOWNLOAD, PillButton.Style.SUCCESS);
			export.addActionListener(e -> export(this, export, shownMonth, employee.employeeId()));
			PillButton close = new PillButton("Close", null, PillButton.Style.SECONDARY);
			close.addActionListener(e -> dispose());
			JPanel buttons = new JPanel(new BorderLayout());
			buttons.setOpaque(false);
			buttons.add(Widgets.row(export, close), BorderLayout.EAST);
			root.add(buttons, BorderLayout.SOUTH);
			days.onDoubleClick(d -> {
				if (new DayDialog(this.getContentPane(), employee.employeeId(), employee.fullName(), d.date()).showDialog()) {
					load();
				}
			});
			setContentPane(root);
			setSize(1000, 660);
			setLocationRelativeTo(getOwner());
			load();
		}

		private void load() {
			days.setLoading(true);
			Async.run(this, () -> BackendApi.month(employee.employeeId(), shownMonth), rows -> {
				days.setRows(rows);
				days.setStatus("Double-click a day to see every entry and exit");
			});
		}
	}
}
