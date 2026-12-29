package com.virtualsphere.attendance.pages;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import com.virtualsphere.attendance.model.Fields;
import com.virtualsphere.attendance.model.Holiday;
import com.virtualsphere.attendance.model.OfficeHours;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.ui.Async;
import com.virtualsphere.attendance.ui.DataTable;
import com.virtualsphere.attendance.ui.DataTable.Kind;
import com.virtualsphere.attendance.ui.FormDialog;
import com.virtualsphere.attendance.ui.FormFields;
import com.virtualsphere.attendance.ui.Glyph;
import com.virtualsphere.attendance.ui.Page;
import com.virtualsphere.attendance.ui.PillButton;
import com.virtualsphere.attendance.ui.RoundedPanel;
import com.virtualsphere.attendance.ui.SectionCard;
import com.virtualsphere.attendance.ui.Widgets;

/** Office in / out time, weekly off days and holidays. Viewers see them, admins change them. */
public final class OfficePage extends Page {

	private static final long serialVersionUID = 1L;

	private final JSpinner inSpinner = Ui.timeSpinner(LocalTime.of(9, 30));
	private final JSpinner outSpinner = Ui.timeSpinner(LocalTime.of(18, 30));
	private final JSpinner graceSpinner = new JSpinner(new SpinnerNumberModel(10, 0, 240, 5));
	private final JSpinner repeatSpinner = new JSpinner(new SpinnerNumberModel(60, 5, 1800, 10));
	private final JSpinner dayStartSpinner = Ui.timeSpinner(LocalTime.of(4, 0));
	private final JSpinner fromSpinner = Ui.dateSpinner(LocalDate.now());
	private final Map<DayOfWeek, JCheckBox> offBoxes = new EnumMap<>(DayOfWeek.class);
	private final JLabel message = Widgets.label(" ", FONT_LABEL, TEXT_SECONDARY);
	private final JLabel history = Widgets.label(" ", FONT_HINT, TEXT_MUTED);
	private final PillButton removeButton = new PillButton("Remove", Glyph.TRASH, PillButton.Style.DANGER);
	private final DataTable<Holiday> holidays = new DataTable<>(
			DataTable.<Holiday>col("Date", 110, Kind.DATE, Holiday::date),
			DataTable.<Holiday>col("Holiday", 190, Kind.BOLD, Holiday::name));

	private record Loaded(OfficeHours current, List<OfficeHours> history, List<Holiday> holidays) {
	}

	public OfficePage() {
		super("Office Hours", "Decides who is late, who left early and which days are off.");
		boolean admin = BackendApi.isAdmin();
		JPanel form = Ui.column();
		form.add(FormFields.row(new Object[] { "Office in time", inSpinner, "Office out time", outSpinner }, null));
		form.add(Box.createVerticalStrut(14));
		form.add(FormFields.row(new Object[] { "Late after (minutes past in time)", graceSpinner,
				"Same person again after (seconds)", repeatSpinner }, null));
		form.add(Box.createVerticalStrut(4));
		form.add(Widgets.label("<html><div style='width:430px'>Somebody standing at the door is read many times. Reads count"
				+ " as one walk until the tag was away from the door for this many seconds.</div></html>", FONT_HINT, TEXT_MUTED));
		form.add(Box.createVerticalStrut(14));
		form.add(FormFields.row(new Object[] { "New day starts at", dayStartSpinner, "Use these timings from", fromSpinner },
				null));
		form.add(Box.createVerticalStrut(4));
		form.add(Widgets.label("<html><div style='width:430px'>Leaving after midnight but before the new day starts still"
				+ " counts for the day before. Days before \"from\" keep their old timings.</div></html>", FONT_HINT, TEXT_MUTED));
		form.add(Box.createVerticalStrut(14));
		form.add(FormFields.label("Weekly off"));
		form.add(Box.createVerticalStrut(6));
		for (DayOfWeek day : DayOfWeek.values()) {
			JCheckBox box = FormFields.checkbox(new JCheckBox(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)));
			box.setEnabled(admin);
			offBoxes.put(day, box);
		}
		form.add(Widgets.row(offBoxes.values().toArray(new JComponent[0])));
		form.add(Box.createVerticalStrut(18));
		if (admin) {
			PillButton save = new PillButton("Save Office Hours", Glyph.SAVE, PillButton.Style.PRIMARY);
			save.addActionListener(e -> save(save));
			form.add(Widgets.row(save, message));
			form.add(Box.createVerticalStrut(12));
		}
		form.add(history);
		for (JSpinner s : List.of(inSpinner, outSpinner, graceSpinner, repeatSpinner, dayStartSpinner, fromSpinner)) {
			s.setEnabled(admin);
		}
		JPanel formTop = new JPanel(new BorderLayout());
		formTop.setOpaque(false);
		formTop.add(form, BorderLayout.NORTH);
		RoundedPanel hoursCard = SectionCard.create(Glyph.CLOCK, "Office Timings", "The same for all employees", null,
				formTop);

		PillButton add = new PillButton("Add Holiday", Glyph.PLUS, PillButton.Style.SECONDARY);
		add.addActionListener(e -> {
			if (new HolidayDialog().showDialog() != null) {
				onShow();
			}
		});
		removeButton.addActionListener(e -> removeHoliday(holidays.selected()));
		removeButton.setEnabled(false);
		holidays.onSelectionChange(() -> removeButton.setEnabled(holidays.selected() != null));
		holidays.withToolbar(Widgets.toolbar(
				new JComponent[] { Widgets.label("Holidays", FONT_CARD_TITLE, TEXT_PRIMARY) },
				admin ? new JComponent[] { add, removeButton } : null));
		holidays.withEmptyState(Glyph.CALENDAR, "No holidays", "Nobody is absent on a holiday.");
		RoundedPanel holidayCard = holidays.card();
		holidayCard.setPreferredSize(new Dimension(420, 100));

		JPanel body = new JPanel(new BorderLayout(16, 0));
		body.setOpaque(false);
		body.add(Ui.scroll(hoursCard), BorderLayout.CENTER);
		body.add(holidayCard, BorderLayout.EAST);
		add(body, BorderLayout.CENTER);
	}

	@Override
	public void onShow() {
		Async.run(this, () -> new Loaded(BackendApi.officeHours(), BackendApi.officeHoursHistory(), BackendApi.holidays()),
				this::apply);
	}

	private void apply(Loaded data) {
		OfficeHours h = data.current();
		Ui.setTime(inSpinner, h.inTime());
		Ui.setTime(outSpinner, h.outTime());
		graceSpinner.setValue(h.graceMinutes());
		repeatSpinner.setValue(h.repeatSeconds());
		Ui.setTime(dayStartSpinner, h.dayStartsAt());
		Ui.setDate(fromSpinner, LocalDate.now());
		offBoxes.forEach((day, box) -> box.setSelected(h.weeklyOffs().contains(day.name())));
		history.setText("<html>" + data.history().stream().map(x -> "From " + Fields.date(x.effectiveFrom()) + ": "
				+ Fields.time(x.inTime()) + " – " + Fields.time(x.outTime())).collect(Collectors.joining("<br>")) + "</html>");
		holidays.setRows(data.holidays());
	}

	private void save(PillButton button) {
		if (!Ui.valid(inSpinner, outSpinner, graceSpinner, repeatSpinner, dayStartSpinner, fromSpinner)) {
			show("Please check the values; times look like 09:30 AM.", true);
			return;
		}
		OfficeHours hours = new OfficeHours(Ui.date(fromSpinner), Ui.time(inSpinner), Ui.time(outSpinner),
				(Integer) graceSpinner.getValue(), offBoxes.entrySet().stream().filter(e -> e.getValue().isSelected())
						.map(e -> e.getKey().name()).toList(), (Integer) repeatSpinner.getValue(), Ui.time(dayStartSpinner));
		button.setEnabled(false);
		Async.run(() -> BackendApi.saveOfficeHours(hours), saved -> {
			button.setEnabled(true);
			show("Saved, used from " + Fields.date(saved.effectiveFrom()) + ".", false);
			onShow();
		}, error -> {
			button.setEnabled(true);
			show(error.getMessage(), true);
		});
	}

	private void show(String text, boolean problem) {
		message.setForeground(problem ? DANGER : SUCCESS);
		message.setText(text);
	}

	private void removeHoliday(Holiday h) {
		if (h != null) {
			Async.run(this, () -> {
				BackendApi.deleteHoliday(h.date());
				return true;
			}, ok -> onShow());
		}
	}

	private final class HolidayDialog extends FormDialog<Holiday> {
		private static final long serialVersionUID = 1L;
		private final JSpinner dateSpinner = Ui.dateSpinner(LocalDate.now());
		private final JTextField nameField = new JTextField();

		HolidayDialog() {
			super(OfficePage.this, Glyph.CALENDAR, "Add Holiday", "The office is closed on this day.", "Add Holiday");
		}

		@Override
		protected void buildForm(JPanel body) {
			formRow(body, "Date *", dateSpinner, "Name *", nameField);
		}

		@Override
		protected String validateInput() {
			return !Ui.valid(dateSpinner) ? "Enter the date like 26 Jan 2027."
					: text(nameField) == null ? "Enter the holiday's name." : null;
		}

		@Override
		protected Holiday save() throws Exception {
			return BackendApi.saveHoliday(Ui.date(dateSpinner), text(nameField));
		}
	}
}
