package com.virtualsphere.attendance.pages;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

import com.virtualsphere.attendance.model.Dashboard;
import com.virtualsphere.attendance.model.Dashboard.RecentPass;
import com.virtualsphere.attendance.model.EmployeeDay;
import com.virtualsphere.attendance.model.Fields;
import com.virtualsphere.attendance.net.ApiException;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.ui.Async;
import com.virtualsphere.attendance.ui.DataTable;
import com.virtualsphere.attendance.ui.DataTable.Kind;
import com.virtualsphere.attendance.ui.Glyph;
import com.virtualsphere.attendance.ui.GlyphIcon;
import com.virtualsphere.attendance.ui.Page;
import com.virtualsphere.attendance.ui.PillButton;
import com.virtualsphere.attendance.ui.Pills;
import com.virtualsphere.attendance.ui.RoundedPanel;
import com.virtualsphere.attendance.ui.ScrollablePanel;
import com.virtualsphere.attendance.ui.SectionCard;
import com.virtualsphere.attendance.ui.Widgets;
import com.virtualsphere.attendance.ui.Widgets.StatTile;

/** Today at a glance: who is inside, outside, late or missing, and the latest door movements. Updates every 5 s. */
public final class DashboardPage extends Page {

	private static final long serialVersionUID = 1L;
	private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale.ENGLISH);

	private final StatTile insideTile = Widgets.statTile(Glyph.CHECK, SUCCESS, SUCCESS_SOFT, "Inside Now");
	private final StatTile outsideTile = Widgets.statTile(Glyph.LOGOUT, ORANGE, ORANGE_SOFT, "Went Outside");
	private final StatTile lateTile = Widgets.statTile(Glyph.CLOCK, PURPLE, PURPLE_SOFT, "Late Today");
	private final StatTile missingTile = Widgets.statTile(Glyph.ALERT, DANGER, DANGER_SOFT, "Not In");
	private final JLabel dayLabel = Widgets.label(" ", FONT_LABEL, TEXT_SECONDARY);
	private final JLabel doorLabel = Widgets.label(" ", FONT_LABEL, TEXT_SECONDARY);
	private final JLabel updatedLabel = Widgets.label(" ", FONT_HINT, TEXT_MUTED);
	private final ScrollablePanel feed = new ScrollablePanel(null);
	private final DataTable<EmployeeDay> table = new DataTable<>(
			DataTable.<EmployeeDay>col("Name", 170, Kind.BOLD, EmployeeDay::fullName),
			DataTable.<EmployeeDay>col("Now", 110, Kind.PILL, e -> e.day().presence()),
			DataTable.<EmployeeDay>col("In", 85, Kind.TIME, e -> e.day().firstIn()),
			DataTable.<EmployeeDay>col("Out", 85, Kind.TIME, e -> e.day().lastOut()),
			DataTable.<EmployeeDay>col("Inside", 80, Kind.MINUTES, e -> e.day().workedMinutes()),
			DataTable.<EmployeeDay>col("Outside", 80, Kind.MINUTES, e -> e.day().outsideMinutes()),
			DataTable.<EmployeeDay>col("Remarks", 190, Kind.TEXT, e -> e.day().remarks()));
	private LocalDate today = LocalDate.now();
	private Dashboard shown;
	private boolean loading;

	public DashboardPage(Navigator navigator) {
		super("Dashboard", "Who is in the office right now, live from the door reader.");
		JPanel tiles = new JPanel(new GridLayout(1, 4, 16, 0));
		tiles.setOpaque(false);
		String tip = "Show these employees";
		tiles.add(Ui.clickable(insideTile, tip, () -> navigator.showAttendance("INSIDE")));
		tiles.add(Ui.clickable(outsideTile, tip, () -> navigator.showAttendance("OUTSIDE")));
		tiles.add(Ui.clickable(lateTile, tip, () -> navigator.showAttendance("LATE")));
		tiles.add(Ui.clickable(missingTile, tip, () -> navigator.showAttendance("MISSING")));

		JPanel info = new JPanel(new BorderLayout());
		info.setOpaque(false);
		info.add(dayLabel, BorderLayout.WEST);
		info.add(doorLabel, BorderLayout.EAST);
		JPanel top = new JPanel(new BorderLayout(0, 12));
		top.setOpaque(false);
		top.add(info, BorderLayout.NORTH);
		top.add(tiles, BorderLayout.CENTER);

		table.withEmptyState(Glyph.USERS, "No employees yet", "Register them on the Employees page.");
		table.onDoubleClick(e -> {
			if (new DayDialog(this, e.employeeId(), e.fullName(), today).showDialog()) {
				refresh();
			}
		});

		feed.setLayout(new BoxLayout(feed, BoxLayout.Y_AXIS));
		feed.setOpaque(false);
		RoundedPanel feedCard = SectionCard.create(Glyph.ACTIVITY, "At the Door", "Latest entries and exits today", null,
				Ui.scroll(feed));
		feedCard.setPreferredSize(new Dimension(320, 100));

		JPanel body = new JPanel(new BorderLayout(16, 16));
		body.setOpaque(false);
		body.add(top, BorderLayout.NORTH);
		body.add(table.card(), BorderLayout.CENTER);
		body.add(feedCard, BorderLayout.EAST);
		add(body, BorderLayout.CENTER);

		Timer timer = new Timer(5000, e -> {
			if (!isDisplayable()) {
				((Timer) e.getSource()).stop();
			} else if (isShowing()) {
				refresh();
			}
		});
		timer.start();
	}

	@Override
	protected JComponent headerActions() {
		PillButton refresh = new PillButton("Refresh", Glyph.REFRESH, PillButton.Style.SECONDARY);
		refresh.addActionListener(e -> refresh());
		return Widgets.row(Widgets.centered(updatedLabel), refresh);
	}

	@Override
	public void onShow() {
		if (loading) {
			return;
		}
		loading = true;
		Async.run(BackendApi::dashboard, d -> {
			loading = false;
			apply(d);
		}, error -> {
			// Shown inline rather than as a dialog, since this also runs on the timer.
			loading = false;
			updatedLabel.setForeground(DANGER);
			updatedLabel.setText(error instanceof ApiException api && api.isOffline() ? "Server offline — retrying"
					: "Could not refresh: " + error.getMessage());
		});
	}

	private void apply(Dashboard d) {
		today = d.date();
		insideTile.set(String.valueOf(d.inside()), "of " + d.employees() + " employees");
		outsideTile.set(String.valueOf(d.outside()), d.left() == 0 ? "during office hours" : d.left() + " gone home");
		lateTile.set(String.valueOf(d.late()), "after " + Fields.time(d.officeHours().inTime()) + " + "
				+ d.officeHours().graceMinutes() + " min");
		missingTile.set(String.valueOf(d.notIn() + d.absent()), d.absent() > 0 ? "absent today" : "not in yet");
		dayLabel.setText(d.date().format(LONG_DATE) + "   ·   " + (d.holiday() != null ? "Holiday: " + d.holiday()
				: d.dayOff() ? "Weekly off" : "Office hours " + Fields.time(d.officeHours().inTime()) + " – "
						+ Fields.time(d.officeHours().outTime())));
		doorLabel.setIcon(new GlyphIcon(Glyph.DOT, 10, d.doorOnline() ? SUCCESS : DANGER));
		doorLabel.setText(d.doorOnline() ? "Door reader online" : d.doorLastMessageAt() == null
				? "Door reader not connected" : "Door reader offline since " + Fields.format(d.doorLastMessageAt()));
		// Leave the table alone when nothing changed, so the 5 s refresh doesn't drop the selection.
		if (shown == null || !shown.days().equals(d.days())) {
			table.setRows(d.days());
			table.setStatus("Double-click an employee to see every entry and exit");
		}
		if (shown == null || !shown.recent().equals(d.recent())) {
			fillFeed(d);
		}
		shown = d;
		updatedLabel.setForeground(TEXT_MUTED);
		updatedLabel.setText("Updated " + Fields.time(d.serverTime()));
	}

	private void fillFeed(Dashboard d) {
		feed.removeAll();
		if (d.recent().isEmpty()) {
			feed.add(Widgets.label("Nobody came through the door yet today.", FONT_LABEL, TEXT_MUTED));
		}
		for (RecentPass pass : d.recent()) {
			feed.add(feedRow(pass));
		}
		feed.revalidate();
		feed.repaint();
	}

	private static JComponent feedRow(RecentPass pass) {
		JPanel row = new JPanel(new BorderLayout(10, 0));
		row.setOpaque(false);
		row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, ROW_LINE),
				BorderFactory.createEmptyBorder(8, 0, 8, 6)));
		JComponent pill = Pills.pill(pass.direction());
		pill.setPreferredSize(new Dimension(52, pill.getPreferredSize().height)); // names line up for In and Out
		row.add(Widgets.centered(pill), BorderLayout.WEST);
		JPanel text = Ui.column();
		text.add(Widgets.label(pass.fullName(), FONT_BUTTON, TEXT_PRIMARY));
		String detail = pass.reason() != null ? pass.reason() : Fields.orDash(pass.department());
		Color color = pass.reason() != null ? TEXT_SECONDARY : TEXT_MUTED;
		text.add(Widgets.label(detail, FONT_HINT, color));
		row.add(text, BorderLayout.CENTER);
		row.add(Widgets.label(Fields.time(pass.time()), FONT_HINT, TEXT_SECONDARY), BorderLayout.EAST);
		row.setAlignmentX(0f);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
		return row;
	}
}
