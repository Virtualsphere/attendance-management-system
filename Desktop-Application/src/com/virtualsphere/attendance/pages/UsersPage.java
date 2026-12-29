package com.virtualsphere.attendance.pages;

import java.awt.BorderLayout;
import java.awt.Component;
import java.util.List;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import com.virtualsphere.attendance.model.AppUser;
import com.virtualsphere.attendance.net.BackendApi;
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

/** Admin only: the accounts that can sign in to this app. */
public final class UsersPage extends Page {

	private static final long serialVersionUID = 1L;

	private final HintTextField searchField = new HintTextField("Search users…");
	private final PillButton editButton = new PillButton("Edit", Glyph.PENCIL, PillButton.Style.SECONDARY);
	private final PillButton deleteButton = new PillButton("Delete", Glyph.TRASH, PillButton.Style.DANGER);
	private final DataTable<AppUser> table = new DataTable<>(
			DataTable.<AppUser>col("Username", 140, Kind.BOLD, AppUser::username),
			DataTable.<AppUser>col("Full Name", 180, Kind.TEXT, AppUser::fullName),
			DataTable.<AppUser>col("Role", 100, Kind.PILL, AppUser::role),
			DataTable.<AppUser>col("Status", 100, Kind.PILL, u -> u.active() ? "ACTIVE" : "INACTIVE"),
			DataTable.<AppUser>col("Created", 140, Kind.DATE, u -> u.createdAt() == null ? null : u.createdAt().toLocalDate()));
	private List<AppUser> allUsers = List.of();

	public UsersPage() {
		super("App Users", "Who may sign in to this app. Employees with a tag do not need an account.");
		PillButton refresh = new PillButton("Refresh", Glyph.REFRESH, PillButton.Style.SECONDARY);
		refresh.addActionListener(e -> onShow());
		table.withToolbar(Widgets.toolbar(new JComponent[] { Widgets.searchBox(searchField, 280, this::applySearch) },
				new JComponent[] { editButton, deleteButton, refresh }));
		table.withEmptyState(Glyph.USERS, "No users", "Add an account with \"Add User\".");
		add(table.card(), BorderLayout.CENTER);
		editButton.addActionListener(e -> edit(table.selected()));
		deleteButton.addActionListener(e -> delete(table.selected()));
		table.onSelectionChange(this::updateButtons);
		table.onDoubleClick(this::edit);
		updateButtons();
	}

	@Override
	protected JComponent headerActions() {
		PillButton add = new PillButton("Add User", Glyph.PLUS, PillButton.Style.PRIMARY);
		add.addActionListener(e -> edit(null));
		return add;
	}

	@Override
	public void onShow() {
		table.setLoading(true);
		Async.run(this, BackendApi::users, users -> {
			allUsers = users;
			applySearch();
		});
	}

	private void applySearch() {
		String q = searchField.getText().trim().toLowerCase();
		table.setRows(allUsers.stream().filter(u -> q.isEmpty() || contains(u.username(), q) || contains(u.fullName(), q)).toList());
		long admins = allUsers.stream().filter(u -> "ADMIN".equals(u.role())).count();
		long active = allUsers.stream().filter(AppUser::active).count();
		table.setStatus(admins + " administrators  ·  " + (allUsers.size() - admins) + " viewers  ·  " + active + " active");
		updateButtons();
	}

	private static boolean contains(String value, String q) {
		return value != null && value.toLowerCase().contains(q);
	}

	private void updateButtons() {
		AppUser selected = table.selected();
		editButton.setEnabled(selected != null);
		boolean self = selected != null && BackendApi.session() != null
				&& selected.username().equalsIgnoreCase(BackendApi.session().username());
		deleteButton.setEnabled(selected != null && !self);
		deleteButton.setToolTipText(self ? "You cannot delete your own account" : null);
	}

	private void edit(AppUser user) {
		if (new UserDialog(this, user).showDialog() != null) {
			onShow();
		}
	}

	private void delete(AppUser user) {
		if (user != null && Dialogs.confirm(this, "Delete user",
				"Delete the account \"" + user.username() + "\"?\nThey will no longer be able to sign in.")) {
			Async.run(this, () -> {
				BackendApi.deleteUser(user.id());
				return true;
			}, ok -> onShow());
		}
	}

	private static final class UserDialog extends FormDialog<AppUser> {
		private static final long serialVersionUID = 1L;
		private final AppUser existing;
		private final JTextField usernameField = new JTextField();
		private final JTextField fullNameField = new JTextField();
		private final JPasswordField passwordField = new JPasswordField();
		private final JComboBox<String> roleCombo = new JComboBox<>(AppUser.ROLES);
		private final JCheckBox activeBox = FormFields.switchBox(new JCheckBox("Account active"));

		UserDialog(Component owner, AppUser existing) {
			super(owner, Glyph.USER, existing == null ? "Add User" : "Edit User",
					existing == null ? "Create a login for this app."
							: "Update " + existing.username() + "'s account.",
					existing == null ? "Create User" : "Save Changes");
			this.existing = existing;
			Ui.labels(roleCombo, r -> "ADMIN".equals(r) ? "Administrator (full access)" : "Viewer (sees and exports only)");
			activeBox.setSelected(true);
			roleCombo.setSelectedItem("VIEWER");
			if (existing != null) {
				usernameField.setText(existing.username());
				fullNameField.setText(existing.fullName());
				roleCombo.setSelectedItem(existing.role());
				activeBox.setSelected(existing.active());
			}
		}

		@Override
		protected void buildForm(JPanel body) {
			formRow(body, "Username *", usernameField, "Full name", fullNameField);
			formRow(body, existing == null ? "Password *" : "New password (leave blank to keep)", passwordField,
					"Role", roleCombo);
			formRow(body, "Status", activeBox);
		}

		@Override
		protected String validateInput() {
			if (text(usernameField) == null) {
				return "Enter a username.";
			}
			String password = new String(passwordField.getPassword());
			if (existing == null && password.length() < 6) {
				return "The password must be at least 6 characters.";
			}
			if (existing != null && !password.isEmpty() && password.length() < 6) {
				return "The new password must be at least 6 characters.";
			}
			return null;
		}

		@Override
		protected AppUser save() throws Exception {
			return BackendApi.saveUser(existing == null ? null : existing.id(), text(usernameField),
					new String(passwordField.getPassword()), fullNameField.getText().trim(),
					(String) roleCombo.getSelectedItem(), activeBox.isSelected());
		}
	}

}
