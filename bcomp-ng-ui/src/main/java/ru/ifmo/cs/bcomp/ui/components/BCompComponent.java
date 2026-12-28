/*
 * $Id$
 */

package ru.ifmo.cs.bcomp.ui.components;

import ru.ifmo.cs.components.Utils;

import javax.swing.*;
import java.awt.*;

import static ru.ifmo.cs.bcomp.ui.components.DisplayStyles.*;

/**
 *
 * @author dima
 */
public class BCompComponent extends BorderedComponent {
	protected JLabel title;
	private final Color fixedTitleColor;

	 BCompComponent(String title, int ncells, Color color) {
		super(3 + CELL_HEIGHT * (ncells + 1));

		this.fixedTitleColor = (color == COLOR_TITLE) ? null : color;
		this.title = addLabel(title, FONT_COURIER_BOLD_18, color);
		this.title.setForeground(COLOR_TEXT);
		DisplayStyles.addThemeChangeListener(this::updateTheme);
	}

	public void updateTheme() {
		if (title != null) {
			title.setBackground(fixedTitleColor != null ? fixedTitleColor : COLOR_TITLE);
			title.setForeground(COLOR_TEXT);
		}
		repaint();
	}

	public BCompComponent(String title, Color colorTitleBG) {
		this(title, 1, colorTitleBG);
	}

	public BCompComponent(String title, int ncells) {
		this(title, ncells, COLOR_TITLE);
	}

	private final JLabel addValueLabel(String value, Color color) {
		return addLabel(value, FONT_COURIER_BOLD_21, color);
	}

	protected final JLabel addValueLabel(Color color) {
		return addValueLabel("", color);
	}

	protected  JLabel addValueLabel(String value) {
		return addValueLabel(value, COLOR_VALUE);
	}

	protected final JLabel addValueLabel() {
		return addValueLabel("", COLOR_VALUE);
	}

	@Override
	protected void setBounds(int x, int y, int width) {
		super.setBounds(x, y, width);
		title.setBounds(1, 1, width - 2, CELL_HEIGHT);
	}

	protected int getValueY(int n) {
		return 2 + CELL_HEIGHT * (n + 1);
	}



	private int getPixelWidth(int chars) {
		return 2 + FONT_COURIER_BOLD_21_WIDTH * (1 + chars);
	}

	protected int getValueWidth(int width) {
		return getPixelWidth(Utils.getHexWidth(width));
	}

	protected int getValueWidth(int width, boolean hex) {
		return hex ? getValueWidth(width) : getPixelWidth(Utils.getBinaryWidth(width));
	}

	public void setTitle(String title) {
		this.title.setText(title);
	}

	@Override
	public void paintComponent(Graphics g) {
		g.setColor(COLOR_TEXT);
		g.drawLine(1, 26, this.width - 2, 26);
		g.setColor(DisplayStyles.COLOR_BACKGROUND_STYLE);
		g.fillRect(0, 0, this.width, this.height);
		super.paintComponent(g);

	}
}
