package com.virtualsphere.attendance.pages;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;

import com.virtualsphere.attendance.ui.FlatCombo;
import com.virtualsphere.attendance.ui.FormFields;
import com.virtualsphere.attendance.ui.RoundedPanel;
import com.virtualsphere.attendance.ui.Widgets;

/** Layout and input helpers shared by the pages. */
final class Ui {

	static JComponent combo(JComboBox<?> combo, int width) {
		RoundedPanel field = FlatCombo.field(combo, false, FormFields.HEIGHT);
		field.setWidthHint(width);
		return Widgets.fixed(field);
	}

	/** Makes a combo show {@code label} of each value instead of the value itself. */
	static void labels(JComboBox<String> combo, Function<String, String> label) {
		combo.setRenderer(new DefaultListCellRenderer() {
			private static final long serialVersionUID = 1L;

			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
					boolean cellHasFocus) {
				return super.getListCellRendererComponent(list, value == null ? "" : label.apply((String) value), index,
						isSelected, cellHasFocus);
			}
		});
	}

	// ---- Date and time inputs -------------------------------------------------------

	static JSpinner dateSpinner(LocalDate value) {
		return spinner("dd MMM yyyy", toDate(value, LocalTime.NOON), java.util.Calendar.DAY_OF_MONTH);
	}

	static JSpinner timeSpinner(LocalTime value) {
		return spinner("hh:mm a", toDate(LocalDate.now(), value), java.util.Calendar.MINUTE);
	}

	private static JSpinner spinner(String pattern, Date value, int step) {
		JSpinner spinner = new JSpinner(new SpinnerDateModel(value, null, null, step));
		JSpinner.DateEditor editor = new JSpinner.DateEditor(spinner, pattern);
		editor.getFormat().setDateFormatSymbols(java.text.DateFormatSymbols.getInstance(Locale.ENGLISH));
		spinner.setEditor(editor);
		editor.getTextField().setValue(value); // the text was written before the English AM/PM was set
		spinner.setValue(value);
		return spinner;
	}

	static void setDate(JSpinner spinner, LocalDate value) {
		spinner.setValue(toDate(value, LocalTime.NOON));
	}

	static void setTime(JSpinner spinner, LocalTime value) {
		spinner.setValue(toDate(LocalDate.now(), value));
	}

	static LocalDate date(JSpinner spinner) {
		return ((Date) committed(spinner)).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
	}

	static LocalTime time(JSpinner spinner) {
		return ((Date) committed(spinner)).toInstant().atZone(ZoneId.systemDefault()).toLocalTime().withSecond(0)
				.withNano(0);
	}

	/** True when the typed text of every spinner is understood; {@link #date} would silently use the old value otherwise. */
	static boolean valid(JSpinner... spinners) {
		for (JSpinner s : spinners) {
			try {
				s.commitEdit();
			} catch (ParseException e) {
				return false;
			}
		}
		return true;
	}

	private static Object committed(JSpinner spinner) {
		valid(spinner);
		return spinner.getValue();
	}

	private static Date toDate(LocalDate date, LocalTime time) {
		return Date.from(date.atTime(time).atZone(ZoneId.systemDefault()).toInstant());
	}

	static JComponent spinnerField(JSpinner spinner, int width) {
		RoundedPanel field = FormFields.spinner(spinner);
		field.setWidthHint(width);
		return Widgets.fixed(field);
	}

	// ---- Layout --------------------------------------------------------------------

	/** Vertical box that left-aligns everything added to it. */
	static JPanel column() {
		JPanel panel = new JPanel() {
			private static final long serialVersionUID = 1L;

			@Override
			protected void addImpl(Component comp, Object constraints, int index) {
				if (comp instanceof JComponent jc) {
					jc.setAlignmentX(0f);
				}
				super.addImpl(comp, constraints, index);
			}
		};
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setOpaque(false);
		return panel;
	}

	static JComponent fact(String label, JLabel value) {
		JPanel row = new JPanel(new BorderLayout(12, 0));
		row.setOpaque(false);
		row.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
		JLabel l = Widgets.label(label, FONT_LABEL, TEXT_MUTED);
		l.setPreferredSize(new Dimension(130, l.getPreferredSize().height));
		row.add(l, BorderLayout.WEST);
		row.add(value, BorderLayout.CENTER);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height + 6));
		return row;
	}

	static JComponent fact(String label, String value) {
		return fact(label, Widgets.label(value, FONT_LABEL, TEXT_PRIMARY));
	}

	static JScrollPane scroll(JComponent body) {
		JScrollPane scroll = new JScrollPane(body);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		scroll.setOpaque(false);
		scroll.getViewport().setOpaque(false);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		return scroll;
	}

	static <C extends RoundedPanel> C clickable(C tile, String tooltip, Runnable action) {
		tile.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
		tile.setToolTipText(tooltip);
		tile.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				action.run();
			}

			@Override
			public void mouseEntered(MouseEvent e) {
				tile.setFill(HOVER_BG);
			}

			@Override
			public void mouseExited(MouseEvent e) {
				tile.setFill(CARD_BG);
			}
		});
		return tile;
	}

	static boolean matches(String query, List<String> values) {
		String q = query.trim().toLowerCase();
		return q.isEmpty() || values.stream().anyMatch(v -> v != null && v.toLowerCase().contains(q));
	}

	static List<String> listOf(String... values) {
		return java.util.Arrays.asList(values);
	}

	private Ui() {
	}
}
