package com.virtualsphere.attendance.ui;

import static com.virtualsphere.attendance.ui.Theme.*;

import java.awt.BorderLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * Base for the main-window screens: page background, a title + subtitle header with optional
 * actions on the right, and the page body below. {@link #onShow} runs each time the page is opened.
 */
public abstract class Page extends JPanel {

	private static final long serialVersionUID = 1L;

	private final JPanel actionsSlot = new JPanel(new java.awt.GridBagLayout());
	private boolean actionsInstalled;

	protected Page(String title, String subtitle) {
		super(new BorderLayout(0, 16));
		setBackground(PAGE_BG);
		setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));

		JPanel header = new JPanel(new BorderLayout(16, 0));
		header.setOpaque(false);
		JPanel titles = new JPanel();
		titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
		titles.setOpaque(false);
		titles.add(Widgets.label(title, FONT_TITLE, TEXT_PRIMARY));
		titles.add(Box.createVerticalStrut(2));
		titles.add(Widgets.label(subtitle, FONT_SUBTITLE, TEXT_MUTED));
		header.add(titles, BorderLayout.WEST);
		actionsSlot.setOpaque(false);
		header.add(actionsSlot, BorderLayout.EAST);
		add(header, BorderLayout.NORTH);
	}

	/** Adds the header actions once the subclass is fully built (they may use its fields). */
	@Override
	public void addNotify() {
		if (!actionsInstalled) {
			actionsInstalled = true;
			JComponent actions = headerActions();
			if (actions != null) {
				actionsSlot.add(actions);
			}
		}
		super.addNotify();
	}

	/** Buttons shown at the right of the page title, or null. Called once, when the page is first displayed. */
	protected JComponent headerActions() {
		return null;
	}

	/** Called whenever the page becomes visible; reload data here. */
	public void onShow() {
	}

	/** Reloads the page's data on request (header refresh button, F5). */
	public void refresh() {
		onShow();
	}
}
