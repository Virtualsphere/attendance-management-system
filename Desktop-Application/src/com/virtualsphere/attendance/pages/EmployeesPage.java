package com.virtualsphere.attendance.pages;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.time.LocalDate;
import java.util.List;

import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;

import com.virtualsphere.attendance.model.Employee;
import com.virtualsphere.attendance.net.BackendApi;
import com.virtualsphere.attendance.rfid.DeskReader;
import com.virtualsphere.attendance.ui.Async;
import com.virtualsphere.attendance.ui.DataTable;
import com.virtualsphere.attendance.ui.DataTable.Kind;
import com.virtualsphere.attendance.ui.Dialogs;
import com.virtualsphere.attendance.ui.FormDialog;
import com.virtualsphere.attendance.ui.FormFields;
import com.virtualsphere.attendance.ui.Glyph;
import com.virtualsphere.attendance.ui.Page;
import com.virtualsphere.attendance.ui.PillButton;
import com.virtualsphere.attendance.ui.Widgets;
import com.virtualsphere.attendance.ui.Widgets.HintTextField;

/** Registered employees and their tags. New ones are registered by scanning a tag with the UDR-105. */
public final class EmployeesPage extends Page {

	private static final long serialVersionUID = 1L;

	private final HintTextField searchField = new HintTextField("Name, ID, department or tag…");
	private final PillButton editButton = new PillButton("Edit", Glyph.PENCIL, PillButton.Style.SECONDARY);
	private final PillButton deleteButton = new PillButton("Delete", Glyph.TRASH, PillButton.Style.DANGER);
	private final DataTable<Employee> table = new DataTable<>(
			DataTable.<Employee>col("ID", 80, Kind.TEXT, Employee::employeeCode),
			DataTable.<Employee>col("Name", 170, Kind.BOLD, Employee::fullName),
			DataTable.<Employee>col("Department", 120, Kind.TEXT, Employee::department),
			DataTable.<Employee>col("Designation", 140, Kind.TEXT, Employee::designation),
			DataTable.<Employee>col("Phone", 110, Kind.TEXT, Employee::phone),
			DataTable.<Employee>col("Tag (EPC)", 230, Kind.MONO, Employee::epc),
			DataTable.<Employee>col("Joined", 105, Kind.DATE, Employee::joiningDate),
			DataTable.<Employee>col("Status", 95, Kind.PILL, e -> e.active() ? "ACTIVE" : "INACTIVE"));
	private List<Employee> all = List.of();

	public EmployeesPage() {
		super("Employees", "Everybody who carries a tag through the door.");
		boolean admin = BackendApi.isAdmin();
		table.withToolbar(Widgets.toolbar(new JComponent[] { Widgets.searchBox(searchField, 280, this::apply) },
				admin ? new JComponent[] { editButton, deleteButton } : null));
		table.withEmptyState(Glyph.USERS, "No employees yet", "Press \"Register Employee\" and scan a tag with the UDR-105.");
		if (admin) {
			editButton.addActionListener(e -> edit(table.selected()));
			deleteButton.addActionListener(e -> delete(table.selected()));
			table.onSelectionChange(this::updateButtons);
			table.onDoubleClick(this::edit);
		}
		add(table.card(), BorderLayout.CENTER);
		updateButtons();
	}

	public void search(String query) {
		searchField.setText(query);
	}

	@Override
	protected JComponent headerActions() {
		if (!BackendApi.isAdmin()) {
			return null;
		}
		PillButton add = new PillButton("Register Employee", Glyph.PLUS, PillButton.Style.PRIMARY);
		add.addActionListener(e -> {
			if (new EmployeeDialog(this, null).showDialog() != null) {
				onShow();
			}
		});
		return add;
	}

	@Override
	public void onShow() {
		table.setLoading(true);
		Async.run(this, BackendApi::employees, rows -> {
			all = rows;
			apply();
		});
	}

	private void apply() {
		table.setRows(all.stream().filter(e -> Ui.matches(searchField.getText(),
				Ui.listOf(e.fullName(), e.employeeCode(), e.department(), e.epc()))).toList());
		long active = all.stream().filter(Employee::active).count();
		table.setStatus(active + " active  ·  " + (all.size() - active) + " inactive");
		updateButtons();
	}

	private void updateButtons() {
		editButton.setEnabled(table.selected() != null);
		deleteButton.setEnabled(table.selected() != null);
	}

	private void edit(Employee e) {
		if (e != null && new EmployeeDialog(this, e).showDialog() != null) {
			onShow();
		}
	}

	private void delete(Employee e) {
		if (e != null && Dialogs.confirm(this, "Delete employee", "Delete " + e.fullName() + "?")) {
			Async.run(this, () -> {
				BackendApi.deleteEmployee(e.id());
				return true;
			}, ok -> onShow());
		}
	}

	private static final class EmployeeDialog extends FormDialog<Employee> {
		private static final long serialVersionUID = 1L;
		private final Employee existing;
		private final JTextField epcField = new JTextField();
		private final JTextField codeField = new JTextField();
		private final JTextField nameField = new JTextField();
		private final JTextField departmentField = new JTextField();
		private final JTextField designationField = new JTextField();
		private final JTextField phoneField = new JTextField();
		private final JTextField emailField = new JTextField();
		private final JSpinner joiningSpinner;
		private final JCheckBox activeBox = FormFields.switchBox(new JCheckBox("Works here"));
		private final PillButton scanButton = new PillButton("Scan Tag", Glyph.SCAN, PillButton.Style.SECONDARY);

		EmployeeDialog(Component owner, Employee existing) {
			super(owner, Glyph.USER, existing == null ? "Register Employee" : "Edit Employee",
					existing == null ? "Hold the employee's tag on the UDR-105 and press Scan Tag."
							: "To replace a lost tag, scan the new one and save.",
					existing == null ? "Register" : "Save Changes");
			this.existing = existing;
			joiningSpinner = Ui.dateSpinner(existing == null ? LocalDate.now() : existing.joiningDate());
			activeBox.setSelected(existing == null || existing.active());
			if (existing != null) {
				epcField.setText(existing.epc());
				codeField.setText(existing.employeeCode());
				nameField.setText(existing.fullName());
				departmentField.setText(existing.department());
				designationField.setText(existing.designation());
				phoneField.setText(existing.phone());
				emailField.setText(existing.email());
			}
			scanButton.addActionListener(e -> scan());
		}

		@Override
		protected void buildForm(JPanel body) {
			JPanel epcRow = new JPanel(new BorderLayout(8, 0));
			epcRow.setOpaque(false);
			epcRow.add(FormFields.text(epcField, Glyph.TAG), BorderLayout.CENTER);
			epcField.setFont(new Font("Consolas", Font.PLAIN, 13));
			epcRow.add(scanButton, BorderLayout.EAST);
			formRow(body, "Tag (EPC) *", epcRow);
			formRow(body, "Full name *", nameField, "Employee ID *", codeField);
			formRow(body, "Department", departmentField, "Designation", designationField);
			formRow(body, "Phone", phoneField, "Email", emailField);
			formRow(body, "Joining date (not absent before it)", joiningSpinner, "Status", activeBox);
		}

		@Override
		protected String validateInput() {
			String epc = text(epcField);
			if (epc == null && activeBox.isSelected()) {
				return "Scan the employee's tag first.";
			}
			if (epc != null && !epc.matches("[0-9A-Fa-f]+")) {
				return "The EPC must be hexadecimal (0-9, A-F).";
			}
			if (text(nameField) == null) {
				return "Enter the employee's name.";
			}
			if (text(codeField) == null) {
				return "Enter an employee ID.";
			}
			return Ui.valid(joiningSpinner) ? null : "Enter the joining date like 05 Jan 2027.";
		}

		@Override
		protected Employee save() throws Exception {
			return BackendApi.saveEmployee(new Employee(existing == null ? null : existing.id(), text(codeField),
					text(nameField), text(departmentField), text(designationField), text(phoneField), text(emailField),
					text(epcField), Ui.date(joiningSpinner), activeBox.isSelected(), null));
		}

		private void scan() {
			showError(null);
			scanButton.setEnabled(false);
			scanButton.setText("Scanning…");
			Async.run(DeskReader::scan, epcs -> {
				scanDone();
				if (epcs.size() == 1) {
					epcField.setText(epcs.get(0));
					nameField.requestFocusInWindow();
				} else if (epcs.isEmpty()) {
					showError("No tag found. Hold the tag on the reader and try again.");
				} else {
					// Picking one could register the wrong person's tag.
					showError(epcs.size() + " tags are near the reader. Keep only this employee's tag there and scan again.");
				}
			}, error -> {
				scanDone();
				showError(error.getMessage());
			});
		}

		private void scanDone() {
			scanButton.setEnabled(true);
			scanButton.setText("Scan Tag");
		}
	}
}
