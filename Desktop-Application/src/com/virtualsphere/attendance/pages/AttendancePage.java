package com.virtualsphere.attendance.pages;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JSpinner;

import com.virtualsphere.attendance.model.DayResult;
import com.virtualsphere.attendance.model.EmployeeDay;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.ui.Async;
import com.virtualsphere.attendance.ui.DataTable;
import com.virtualsphere.attendance.ui.DataTable.Kind;
import com.virtualsphere.attendance.ui.Glyph;
import com.virtualsphere.attendance.ui.Page;
import com.virtualsphere.attendance.ui.PillButton;
import com.virtualsphere.attendance.ui.Widgets;
import com.virtualsphere.attendance.ui.Widgets.HintTextField;

/** Everybody's attendance on one day. */
public final class AttendancePage extends Page {

	private static final long serialVersionUID = 1L;

	/** MISSING = absent or not in yet; WENT_OUT = has at least one trip outside or left early. */
	static final String[] FILTERS = { "ALL", "INSIDE", "OUTSIDE", "LATE", "MISSING", "WENT_OUT", "EXIT_MISSING" };

	private final JSpinner dateSpinner = Ui.dateSpinner(LocalDate.now());
	private final HintTextField searchField = new HintTextField("Name, ID or department…");
	private final JComboBox<String> filter = new JComboBox<>(FILTERS);
	private final DataTable<EmployeeDay> table = new DataTable<>(
			DataTable.<EmployeeDay>col("ID", 75, Kind.TEXT, EmployeeDay::employeeCode),
			DataTable.<EmployeeDay>col("Name", 160, Kind.BOLD, EmployeeDay::fullName),
			DataTable.<EmployeeDay>col("Department", 110, Kind.TEXT, EmployeeDay::department),
			DataTable.<EmployeeDay>col("Status", 110, Kind.PILL, e -> e.day().status()),
			DataTable.<EmployeeDay>col("In Time", 90, Kind.TIME, e -> e.day().firstIn()),
			DataTable.<EmployeeDay>col("Out Time", 90, Kind.TIME, e -> e.day().lastOut()),
			DataTable.<EmployeeDay>col("Inside", 80, Kind.MINUTES, e -> e.day().workedMinutes()),
			DataTable.<EmployeeDay>col("Outside", 80, Kind.MINUTES, e -> e.day().outsideMinutes()),
			DataTable.<EmployeeDay>col("Remarks", 260, Kind.TEXT, e -> e.day().remarks()));
	private List<EmployeeDay> all = List.of();
	private int request;

	public AttendancePage() {
		super("Daily Attendance", "In time, out time and trips outside for any day.");
		Ui.labels(filter, AttendancePage::filterLabel);
		PillButton previous = new PillButton("Previous", null, PillButton.Style.SECONDARY);
		PillButton next = new PillButton("Next", null, PillButton.Style.SECONDARY);
		PillButton today = new PillButton("Today", Glyph.CALENDAR, PillButton.Style.SECONDARY);
		PillButton open = new PillButton("Details / Reason", Glyph.EYE, PillButton.Style.PRIMARY);
		previous.addActionListener(e -> Ui.setDate(dateSpinner, Ui.date(dateSpinner).minusDays(1)));
		next.addActionListener(e -> Ui.setDate(dateSpinner, Ui.date(dateSpinner).plusDays(1)));
		today.addActionListener(e -> Ui.setDate(dateSpinner, LocalDate.now()));
		open.addActionListener(e -> open(table.selected()));
		dateSpinner.addChangeListener(e -> onShow());
		filter.addActionListener(e -> apply());
		open.setEnabled(false);
		table.onSelectionChange(() -> open.setEnabled(table.selected() != null));

		table.withToolbar(Widgets.toolbar(
				new JComponent[] { previous, Ui.spinnerField(dateSpinner, 140), next, today,
						Ui.combo(filter, 170), Widgets.searchBox(searchField, 200, this::apply) },
				new JComponent[] { open }));
		table.withEmptyState(Glyph.CALENDAR, "No employees on this day", "Register employees on the Employees page.");
		table.onDoubleClick(this::open);
		add(table.card(), BorderLayout.CENTER);
	}

	public void showToday(String filterKey) {
		searchField.setText("");
		filter.setSelectedItem(filterKey);
		Ui.setDate(dateSpinner, LocalDate.now());
	}

	@Override
	public void onShow() {
		LocalDate date = Ui.date(dateSpinner);
		int mine = ++request;
		table.setLoading(true);
		Async.run(this, () -> BackendApi.daily(date), days -> {
			if (mine == request) { // a slower answer for a date left in the meantime is dropped
				all = days;
				apply();
			}
		});
	}

	private void apply() {
		String key = (String) filter.getSelectedItem();
		table.setRows(all.stream().filter(e -> passes(key, e.day()))
				.filter(e -> Ui.matches(searchField.getText(), Ui.listOf(e.fullName(), e.employeeCode(), e.department())))
				.toList());
		long present = all.stream().filter(e -> e.day().firstIn() != null).count();
		long late = all.stream().filter(e -> "LATE".equals(e.day().status())).count();
		long absent = all.stream().filter(e -> "ABSENT".equals(e.day().status())).count();
		table.setStatus(present + " came in  ·  " + late + " late  ·  " + absent + " absent");
	}

	private static boolean passes(String key, DayResult d) {
		return switch (key) {
			case "INSIDE", "OUTSIDE" -> key.equals(d.presence());
			case "LATE" -> "LATE".equals(d.status());
			case "MISSING" -> "ABSENT".equals(d.status()) || "NOT_IN".equals(d.status());
			case "WENT_OUT" -> !d.movements().isEmpty();
			case "EXIT_MISSING" -> d.exitMissing();
			default -> true;
		};
	}

	private static String filterLabel(String key) {
		return switch (key) {
			case "INSIDE" -> "Inside now";
			case "OUTSIDE" -> "Outside now";
			case "LATE" -> "Late";
			case "MISSING" -> "Absent / not in";
			case "WENT_OUT" -> "Went out / left early";
			case "EXIT_MISSING" -> "Exit not recorded";
			default -> "Everybody";
		};
	}

	private void open(EmployeeDay e) {
		if (e != null && new DayDialog(this, e.employeeId(), e.fullName(), e.day().date()).showDialog()) {
			onShow();
		}
	}
}
