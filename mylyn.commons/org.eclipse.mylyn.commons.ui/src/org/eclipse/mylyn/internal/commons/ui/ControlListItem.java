/*******************************************************************************
 * Copyright (c) 2005, 2011 IBM Corporation and others.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License v. 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 *     IBM Corporation - initial API and implementation
 *******************************************************************************/

package org.eclipse.mylyn.internal.commons.ui;

import java.util.Objects;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.events.MouseTrackAdapter;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;

/**
 * Based on <code>org.eclipse.ui.internal.progress.ProgressInfoItem</code>.
 *
 * @author Steffen Pingel
 * @deprecated use {@link org.eclipse.mylyn.commons.ui.ControlListItem} instead
 */
@Deprecated
public abstract class ControlListItem extends Composite {

	@Deprecated
	private static final String STRIPE_CSS_CLASS = "MylynControlListItemStripe"; //$NON-NLS-1$

	private static final String CSS_CLASS_KEY = "org.eclipse.e4.ui.css.CssClassName"; //$NON-NLS-1$

	@Deprecated
	interface IndexListener {

		/**
		 * Select the item previous to the receiver.
		 */
		@Deprecated
		void selectPrevious();

		/**
		 * Select the next previous to the receiver.
		 */
		@Deprecated
		void selectNext();

		/**
		 * Select the receiver.
		 */
		@Deprecated
		void select();

		@Deprecated
		void open();

	}

	@Deprecated
	IndexListener indexListener;

	private int currentIndex;

	private boolean selected;

	private final MouseAdapter mouseListener;

	private boolean isShowing = true;

	private final MouseTrackAdapter mouseTrackListener;

	private boolean hot;

	/**
	 * Create a new instance of the receiver with the specified parent, style and info object/
	 *
	 * @param parent
	 * @param style
	 * @param progressInfo
	 */
	@Deprecated
	public ControlListItem(Composite parent, int style, Object element) {
		super(parent, style | SWT.NO_FOCUS);
		setData(element);
		setLayoutData(new GridData(SWT.FILL, SWT.NONE, true, false));
		mouseListener = doCreateMouseListener();
		mouseTrackListener = doCreateMouseTrackListener();
		createContent();
		registerChild(this);
		Control[] children = getChildren();
		for (Control child : children) {
			registerChild(child);
		}
		setHot(false);
		refresh();
	}

	private MouseTrackAdapter doCreateMouseTrackListener() {
		return new MouseTrackAdapter() {
			private int enterCount;

			@Override
			public void mouseEnter(MouseEvent e) {
				enterCount++;
				updateHotState();
			}

			@Override
			public void mouseExit(MouseEvent e) {
				enterCount--;
				getDisplay().asyncExec(() -> {
					if (!isDisposed()) {
						updateHotState();
					}
				});
			}

			private void updateHotState() {
				if (enterCount == 0) {
					if (isHot()) {
						setHot(false);
					}
				} else if (!isHot()) {
					setHot(true);
				}
			}
		};
	}

	private MouseAdapter doCreateMouseListener() {
		return new MouseAdapter() {
			@Override
			public void mouseDown(MouseEvent e) {
				if (indexListener != null) {
					if (e.count == 2) {
						indexListener.open();
					} else {
						indexListener.select();
					}
				}
			}
		};
	}

	/**
	 * Create the child widgets of the receiver.
	 */
	@Deprecated
	protected abstract void createContent();

	@Deprecated
	public boolean isHot() {
		return hot;
	}

	@Deprecated
	public void setHot(boolean hot) {
		this.hot = hot;
	}

	@Deprecated
	protected void registerChild(Control child) {
		child.addMouseListener(mouseListener);
		child.addMouseTrackListener(mouseTrackListener);

	}

	/**
	 * Refresh the contents of the receiver.
	 */
	@Deprecated
	protected abstract void refresh();

	/**
	 * Sets the colors for the given row index, striping every second row.
	 *
	 * @param index
	 */
	@Deprecated
	public void updateColors(int index) {
		currentIndex = index;

		if (selected) {
			setBackground(getDisplay().getSystemColor(SWT.COLOR_LIST_SELECTION));
			setForeground(getDisplay().getSystemColor(SWT.COLOR_LIST_SELECTION_TEXT));
		} else {
			if (index % 2 == 0) {
				setBackground(getStripeColor());
			} else {
				setBackground(getDisplay().getSystemColor(SWT.COLOR_LIST_BACKGROUND));
			}
			setForeground(getDisplay().getSystemColor(SWT.COLOR_LIST_FOREGROUND));
		}
		// lets a theme stylesheet stripe the row, since theme CSS overrides colors set here
		String cssClass = index % 2 == 0 ? STRIPE_CSS_CLASS : null;
		if (!Objects.equals(getData(CSS_CLASS_KEY), cssClass)) {
			setData(CSS_CLASS_KEY, cssClass);
			reskin(SWT.ALL);
		}
	}

	private Color getStripeColor() {
		RGB list = getDisplay().getSystemColor(SWT.COLOR_LIST_BACKGROUND).getRGB();
		// shift towards the middle so the stripe stays visible on light and dark backgrounds
		int shift = list.red + list.green + list.blue > 3 * 128 ? -10 : 10;
		return new Color(clamp(list.red + shift), clamp(list.green + shift), clamp(list.blue + shift));
	}

	private static int clamp(int value) {
		return Math.max(0, Math.min(255, value));
	}

	@Deprecated
	@Override
	public void setForeground(Color color) {
		super.setForeground(color);
		Control[] children = getChildren();
		for (Control child : children) {
			child.setForeground(color);
		}
	}

	@Deprecated
	@Override
	public void setBackground(Color color) {
		super.setBackground(color);
		Control[] children = getChildren();
		for (Control child : children) {
			child.setBackground(color);
		}
	}

	/**
	 * Set the selection colors.
	 *
	 * @param select
	 *            boolean that indicates whether or not to show selection.
	 */
	@Deprecated
	public void setSelected(boolean select) {
		selected = select;
		updateColors(currentIndex);
	}

	/**
	 * Set the listener for index changes.
	 *
	 * @param indexListener
	 */
	@Deprecated
	void setIndexListener(IndexListener indexListener) {
		this.indexListener = indexListener;
	}

	/**
	 * Return whether or not the receiver is selected.
	 *
	 * @return boolean
	 */
	@Deprecated
	public boolean isSelected() {
		return selected;
	}

	/**
	 * Set whether or not the receiver is being displayed based on the top and bottom of the currently visible area.
	 *
	 * @param top
	 * @param bottom
	 */
	@Deprecated
	void setDisplayed(int top, int bottom) {
		int itemTop = getLocation().y;
		int itemBottom = itemTop + getBounds().height;
		setDisplayed(itemTop <= bottom && itemBottom > top);

	}

	/**
	 * Set whether or not the receiver is being displayed
	 *
	 * @param displayed
	 */
	private void setDisplayed(boolean displayed) {
		// See if this element has been turned off
		boolean refresh = !isShowing && displayed;
		isShowing = displayed;
		if (refresh) {
			refresh();
		}
	}

}
