package com.virtualsphere.attendance.ui;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.KeyEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import com.virtualsphere.attendance.net.ApiException;

/**
 * Modal create/edit dialog in the app's card style: icon + title header, a white form card,
 * a red error strip for validation or server errors, and Cancel / primary buttons. The primary
 * action runs off the Swing thread and closes the dialog when it succeeds.
 */
public abstract class FormDialog<R> extends JDialog {

	private static final long serialVersionUID = 1L;
	private static final Font FONT_DIALOG_TITLE = new Font(FONT_FAMILY, Font.BOLD, 20);

	private final JLabel errorLabel = new JLabel();
	private final RoundedPanel errorBanner;
	private final PillButton saveButton;
	private final PillButton cancelButton = new PillButton("Cancel", null, PillButton.Style.SECONDARY);
	private R result;

	private final Component owner;
	private final Glyph glyph;
	private final String subtitle;
	private boolean assembled;

	protected FormDialog(Component owner, Glyph glyph, String title, String subtitle, String saveText) {
		super(SwingUtilities.getWindowAncestor(owner), title, ModalityType.APPLICATION_MODAL);
		this.owner = owner;
		this.glyph = glyph;
		this.subtitle = subtitle;
		saveButton = new PillButton(saveText, Glyph.SAVE, PillButton.Style.PRIMARY);
		errorBanner = new RoundedPanel(new BorderLayout(10, 0), 10, DANGER_SOFT, DANGER_BORDER);
	}

	/** Builds the content once subclass fields exist (so not from the constructor). */
	private void assemble() {
		JPanel root = new JPanel(new BorderLayout(0, 14));
		root.setBackground(PAGE_BG);
		root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

		JPanel header = new JPanel(new BorderLayout(14, 0));
		header.setOpaque(false);
		header.add(new SectionCard.IconBadge(glyph, 44), BorderLayout.WEST);
		JPanel titles = new JPanel();
		titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
		titles.setOpaque(false);
		titles.add(Widgets.label(getTitle(), FONT_DIALOG_TITLE, TEXT_PRIMARY));
		titles.add(Box.createVerticalStrut(2));
		titles.add(Widgets.label(subtitle, FONT_SUBTITLE, TEXT_MUTED));
		header.add(titles, BorderLayout.CENTER);
		root.add(header, BorderLayout.NORTH);

		RoundedPanel card = new RoundedPanel(new BorderLayout(), 12, CARD_BG, CARD_BORDER);
		card.setBorder(BorderFactory.createEmptyBorder(16, 18, 18, 18));
		JPanel body = new JPanel();
		body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
		body.setOpaque(false);
		buildForm(body);
		card.add(body, BorderLayout.CENTER);

		errorLabel.setFont(FONT_LABEL);
		errorLabel.setForeground(DANGER);
		errorBanner.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
		errorBanner.add(new JLabel(new GlyphIcon(Glyph.ALERT, 16, DANGER)), BorderLayout.WEST);
		errorBanner.add(errorLabel, BorderLayout.CENTER);
		errorBanner.setVisible(false);

		JPanel center = new JPanel(new BorderLayout(0, 12));
		center.setOpaque(false);
		center.add(card, BorderLayout.CENTER);
		center.add(errorBanner, BorderLayout.SOUTH);
		root.add(center, BorderLayout.CENTER);

		JPanel buttons = new JPanel(new BorderLayout());
		buttons.setOpaque(false);
		buttons.add(Widgets.row(cancelButton, saveButton), BorderLayout.EAST);
		JComponent extra = footerLeft();
		if (extra != null) {
			buttons.add(extra, BorderLayout.WEST);
		}
		root.add(buttons, BorderLayout.SOUTH);

		cancelButton.addActionListener(e -> dispose());
		saveButton.addActionListener(e -> submit());
		getRootPane().setDefaultButton(saveButton);
		getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
				JComponent.WHEN_IN_FOCUSED_WINDOW);

		setContentPane(root);
		setResizable(false);
		pack();
		setSize(Math.max(getWidth(), 560), getHeight());
		setLocationRelativeTo(SwingUtilities.getWindowAncestor(owner));
		assembled = true;
	}

	/** Adds the form rows to {@code body} (a vertical box). */
	protected abstract void buildForm(JPanel body);

	/** Checks the input; return an error message to show, or null if it is fine. Runs on the Swing thread. */
	protected abstract String validateInput();

	/** Sends the input to the backend. Runs off the Swing thread. */
	protected abstract R save() throws Exception;

	/** Optional component at the left of the button row. */
	protected JComponent footerLeft() {
		return null;
	}

	/** Shows the dialog and returns the saved record, or null if it was cancelled. */
	public R showDialog() {
		if (!assembled) {
			assemble();
		}
		setVisible(true);
		return result;
	}

	protected void showError(String message) {
		errorLabel.setText(message == null ? "" : "<html>" + escape(message).replace("\n", "<br>") + "</html>");
		errorBanner.setVisible(message != null);
		pack();
		setSize(Math.max(getWidth(), 560), getHeight());
	}

	private void submit() {
		String problem = validateInput();
		if (problem != null) {
			showError(problem);
			return;
		}
		showError(null);
		saveButton.setEnabled(false);
		cancelButton.setEnabled(false);
		Async.run(this::save, saved -> {
			result = saved;
			dispose();
		}, error -> {
			saveButton.setEnabled(true);
			cancelButton.setEnabled(true);
			showError(error instanceof ApiException ? error.getMessage() : "Error: " + error.getMessage());
		});
	}

	/** One form row: label-over-field columns sharing the width (see {@link FormFields#row}). */
	protected static JPanel formRow(JPanel body, Object... labelsAndFields) {
		JPanel row = FormFields.row(labelsAndFields, null);
		if (body.getComponentCount() > 0) {
			body.add(Box.createVerticalStrut(14));
		}
		body.add(row);
		return row;
	}

	protected static String text(javax.swing.text.JTextComponent field) {
		String value = field.getText().trim();
		return value.isEmpty() ? null : value;
	}

	private static String escape(String s) {
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

}
