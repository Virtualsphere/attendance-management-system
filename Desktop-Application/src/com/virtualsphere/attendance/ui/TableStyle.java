package com.virtualsphere.attendance.ui;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;

/** Shared look for data tables. */
public final class TableStyle {

	private static final Font FONT_TABLE_HEADER = new Font(FONT_FAMILY_SEMIBOLD, Font.PLAIN, 12);

	/** Taller rows, hairline row dividers, light header, blue checkboxes. */
	public static void apply(JTable table) {
		table.setRowHeight(36);
		table.setFont(FONT_LABEL);
		table.setShowGrid(false);
		table.setIntercellSpacing(new Dimension(0, 0));
		table.setSelectionBackground(ROW_SELECTED);
		table.setSelectionForeground(TEXT_PRIMARY);
		table.setFillsViewportHeight(true);
		table.setBackground(CARD_BG);

		DefaultTableCellRenderer bodyRenderer = new DefaultTableCellRenderer() {
			@Override
			public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
					boolean hasFocus, int row, int column) {
				JLabel cell = (JLabel) super.getTableCellRendererComponent(t, value, isSelected, false, row, column);
				cell.setHorizontalAlignment(SwingConstants.LEFT);
				cell.setBorder(BorderFactory.createCompoundBorder(
						BorderFactory.createMatteBorder(0, 0, 1, 0, ROW_LINE),
						BorderFactory.createEmptyBorder(0, 12, 0, 12)));
				cell.setForeground(TEXT_PRIMARY);
				if (!isSelected) {
					cell.setBackground(CARD_BG);
				}
				return cell;
			}
		};
		table.setDefaultRenderer(Object.class, bodyRenderer);
		table.setDefaultRenderer(Integer.class, bodyRenderer);

		if (table.getDefaultRenderer(Boolean.class) instanceof JCheckBox booleanRenderer) {
			styleTableCheckBox(booleanRenderer);
		}
		if (table.getDefaultEditor(Boolean.class) instanceof DefaultCellEditor editor
				&& editor.getComponent() instanceof JCheckBox booleanEditor) {
			styleTableCheckBox(booleanEditor);
		}

		table.getTableHeader().setDefaultRenderer((t, value, isSelected, hasFocus, row, column) -> {
			JLabel header = new JLabel(String.valueOf(value));
			header.setOpaque(true);
			header.setBackground(SUBTLE_BG);
			header.setForeground(TEXT_SECONDARY);
			header.setFont(FONT_TABLE_HEADER);
			header.setHorizontalAlignment(SwingConstants.LEFT);
			header.setBorder(BorderFactory.createCompoundBorder(
					BorderFactory.createMatteBorder(0, 0, 1, column == t.getColumnCount() - 1 ? 0 : 1, CARD_BORDER),
					BorderFactory.createEmptyBorder(0, 12, 0, 12)));
			return header;
		});
		table.getTableHeader().setPreferredSize(new Dimension(0, 40));
		table.getTableHeader().setReorderingAllowed(false);
	}

	private static void styleTableCheckBox(JCheckBox box) {
		FormFields.checkbox(box);
		box.setOpaque(true);
		box.setBackground(CARD_BG);
		box.setHorizontalAlignment(SwingConstants.LEFT);
		box.setBorderPainted(true);
		box.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 1, 0, ROW_LINE),
				BorderFactory.createEmptyBorder(0, 12, 0, 12)));
	}

	private TableStyle() {
	}
}
