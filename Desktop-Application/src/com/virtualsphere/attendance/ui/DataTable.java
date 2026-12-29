package com.virtualsphere.attendance.ui;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;

import com.virtualsphere.attendance.model.Fields;

/**
 * A themed, sortable table of typed rows inside a rounded card, with an optional toolbar on top,
 * a status/count footer and a friendly empty state. Columns read their raw value from the row
 * (so dates and numbers sort correctly) and a column kind decides how it is drawn.
 */
public final class DataTable<T> {

	public enum Kind { TEXT, MONO, PILL, DATE, TIME, MINUTES, NUMBER, BOLD }

	public record Column<T>(String header, int width, Kind kind, Function<T, Object> value) {
	}

	private static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 13);

	private final List<Column<T>> columns;
	private final List<T> rows = new ArrayList<>();
	private final Model model = new Model();
	private final EmptyTable table = new EmptyTable();
	private final TableRowSorter<Model> sorter = new TableRowSorter<>(model);
	private final JLabel statusLabel = new JLabel(" ");
	private final JLabel countLabel = new JLabel(" ");
	private final RoundedPanel card = new RoundedPanel(new BorderLayout(), 12, CARD_BG, CARD_BORDER);

	private Glyph emptyGlyph = Glyph.BOX;
	private String emptyTitle = "Nothing here yet";
	private String[] emptyLines = {};
	private boolean loading;

	@SafeVarargs
	@SuppressWarnings("varargs")
	public DataTable(Column<T>... columns) {
		this.columns = List.of(columns);
		build();
	}

	public static <T> Column<T> col(String header, int width, Kind kind, Function<T, Object> value) {
		return new Column<>(header, width, kind, value);
	}

	private void build() {
		table.setModel(model);
		table.setRowSorter(sorter);
		TableStyle.apply(table);
		table.setRowHeight(40);
		table.setAutoCreateRowSorter(false);
		table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
		table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);

		for (int i = 0; i < columns.size(); i++) {
			Column<T> column = columns.get(i);
			table.getColumnModel().getColumn(i).setPreferredWidth(column.width());
			table.getColumnModel().getColumn(i).setCellRenderer(
					column.kind() == Kind.PILL ? Pills.renderer() : new CellRenderer(column.kind()));
			sorter.setComparator(i, comparatorFor(column.kind()));
		}

		card.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
		JScrollPane scroll = new JScrollPane(table);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		scroll.getViewport().setBackground(CARD_BG);
		scroll.setOpaque(false);
		card.add(scroll, BorderLayout.CENTER);

		JPanel footer = new JPanel(new BorderLayout());
		footer.setOpaque(false);
		footer.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(1, 0, 0, 0, ROW_LINE),
				BorderFactory.createEmptyBorder(8, 16, 8, 16)));
		statusLabel.setFont(FONT_HINT);
		statusLabel.setForeground(TEXT_SECONDARY);
		countLabel.setFont(FONT_HINT);
		countLabel.setForeground(TEXT_MUTED);
		footer.add(statusLabel, BorderLayout.WEST);
		footer.add(countLabel, BorderLayout.EAST);
		card.add(footer, BorderLayout.SOUTH);
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static Comparator<Object> comparatorFor(Kind kind) {
		return (a, b) -> {
			if (a == null || b == null) {
				return a == null ? (b == null ? 0 : -1) : 1;
			}
			if (a instanceof Comparable ca && a.getClass() == b.getClass()) {
				return a instanceof String sa ? sa.compareToIgnoreCase((String) b) : ca.compareTo(b);
			}
			return a.toString().compareToIgnoreCase(b.toString());
		};
	}

	/** Places {@code toolbar} above the table, separated by a hairline. */
	public DataTable<T> withToolbar(JComponent toolbar) {
		toolbar.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 1, 0, ROW_LINE),
				BorderFactory.createEmptyBorder(12, 14, 12, 14)));
		card.add(toolbar, BorderLayout.NORTH);
		return this;
	}

	public DataTable<T> withEmptyState(Glyph glyph, String title, String... lines) {
		emptyGlyph = glyph;
		emptyTitle = title;
		emptyLines = lines;
		return this;
	}

	public RoundedPanel card() {
		return card;
	}

	public JTable table() {
		return table;
	}

	public void setRows(List<T> newRows) {
		loading = false;
		rows.clear();
		rows.addAll(newRows);
		model.fireTableDataChanged();
		countLabel.setText(rows.size() + (rows.size() == 1 ? " record" : " records"));
	}

	public List<T> rows() {
		return List.copyOf(rows);
	}

	/** Shows a loading note in the empty area until {@link #setRows} is called. */
	public void setLoading(boolean loading) {
		this.loading = loading;
		table.repaint();
	}

	public void setStatus(String text) {
		statusLabel.setText(text == null || text.isEmpty() ? " " : text);
	}

	public T selected() {
		int view = table.getSelectedRow();
		return view < 0 ? null : rows.get(table.convertRowIndexToModel(view));
	}

	public List<T> selectedAll() {
		List<T> out = new ArrayList<>();
		for (int view : table.getSelectedRows()) {
			out.add(rows.get(table.convertRowIndexToModel(view)));
		}
		return out;
	}

	public void onSelectionChange(Runnable listener) {
		table.getSelectionModel().addListSelectionListener(e -> {
			if (!e.getValueIsAdjusting()) {
				listener.run();
			}
		});
	}

	public void onDoubleClick(Consumer<T> action) {
		table.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e) && selected() != null) {
					action.accept(selected());
				}
			}
		});
	}

	/** Right-click selects the row under the pointer and shows the menu {@code menu} builds for it. */
	public void onContextMenu(Function<T, JPopupMenu> menu) {
		table.addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				maybeShow(e);
			}

			@Override
			public void mouseReleased(MouseEvent e) {
				maybeShow(e);
			}

			private void maybeShow(MouseEvent e) {
				if (!e.isPopupTrigger()) {
					return;
				}
				int row = table.rowAtPoint(e.getPoint());
				if (row < 0) {
					return;
				}
				if (!table.isRowSelected(row)) {
					table.setRowSelectionInterval(row, row);
				}
				JPopupMenu popup = menu.apply(selected());
				if (popup != null) {
					popup.show(table, e.getX(), e.getY());
				}
			}
		});
	}

	private final class Model extends AbstractTableModel {
		private static final long serialVersionUID = 1L;

		@Override
		public int getRowCount() {
			return rows.size();
		}

		@Override
		public int getColumnCount() {
			return columns.size();
		}

		@Override
		public String getColumnName(int column) {
			return columns.get(column).header();
		}

		@Override
		public Object getValueAt(int row, int column) {
			return columns.get(column).value().apply(rows.get(row));
		}
	}

	private static final class CellRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;
		private final Kind kind;

		CellRenderer(Kind kind) {
			this.kind = kind;
		}

		@Override
		public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected, boolean hasFocus,
				int row, int column) {
			Object display = switch (kind) {
				case DATE -> value instanceof LocalDate d ? Fields.date(d) : "—";
				case TIME -> value instanceof LocalDateTime dt ? Fields.time(dt) : "—";
				case MINUTES -> value instanceof Number n && n.intValue() > 0 ? Fields.minutes(n.intValue()) : "—";
				default -> value == null || value.toString().isBlank() ? "—" : value;
			};
			JLabel cell = (JLabel) super.getTableCellRendererComponent(t, display, isSelected, false, row, column);
			cell.setHorizontalAlignment(kind == Kind.NUMBER ? SwingConstants.CENTER : SwingConstants.LEFT);
			cell.setBorder(BorderFactory.createCompoundBorder(
					BorderFactory.createMatteBorder(0, 0, 1, 0, ROW_LINE),
					BorderFactory.createEmptyBorder(0, 12, 0, 12)));
			cell.setFont(switch (kind) {
				case MONO -> FONT_MONO;
				case BOLD -> FONT_BUTTON;
				default -> FONT_LABEL;
			});
			cell.setForeground(value == null ? TEXT_MUTED : kind == Kind.DATE ? TEXT_SECONDARY : TEXT_PRIMARY);
			cell.setBackground(isSelected ? ROW_SELECTED : CARD_BG);
			cell.setToolTipText(display.toString().length() > 28 ? display.toString() : null);
			return cell;
		}
	}

	/** Paints the empty-state illustration (or a loading note) when there are no rows to show. */
	private final class EmptyTable extends JTable {
		private static final long serialVersionUID = 1L;

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			if (getRowCount() > 0) {
				return;
			}
			Graphics2D g2 = (Graphics2D) g.create();
			Rectangle area = getVisibleRect();
			if (loading) {
				EmptyState.paint(g2, area, Glyph.REFRESH, "Loading…", "Fetching data from the server.");
			} else if (!rows.isEmpty()) {
				EmptyState.paint(g2, area, Glyph.SEARCH, "No matches", "Try a different search or filter.");
			} else {
				EmptyState.paint(g2, area, emptyGlyph, emptyTitle, emptyLines);
			}
			g2.dispose();
		}
	}
}
