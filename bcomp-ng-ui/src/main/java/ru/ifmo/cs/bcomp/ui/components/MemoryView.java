/*
 * $Id$
 */

package ru.ifmo.cs.bcomp.ui.components;

import ru.ifmo.cs.components.Utils;
import ru.ifmo.cs.components.Memory;
import ru.ifmo.cs.components.Messages;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static ru.ifmo.cs.bcomp.ui.components.DisplayStyles.*;

/**
 *
 * @author Dmitry Afanasiev <KOT@MATPOCKuH.Ru>
 */
public class MemoryView extends BCompComponent {
	private Memory mem;
	private int addrBitWidth;
	private int valueBitWidth;
	private int lineX;
	private volatile int lastPage = 0;
	private final AtomicBoolean updatePending = new AtomicBoolean(false);
	private volatile boolean needFullUpdate = false;
	// Components
	private JLabel[] addrs = new JLabel[16];
	private JLabel[] values = new JLabel[16];

	public MemoryView(Memory mem, int x, int y) {
		super(Messages.get("gui.label.ram"), 16);
		this.mem = mem;

		addrBitWidth = (int)mem.getAddrWidth() ;
		int addrWidth = FONT_COURIER_BOLD_21_WIDTH * (1 + Utils.getHexWidth(addrBitWidth));
		valueBitWidth =(int) mem.width;
		int valueWidth = FONT_COURIER_BOLD_21_WIDTH * (1 + Utils.getHexWidth(valueBitWidth));
		lineX = 1 + addrWidth;

		setBounds(x, y, 3 + addrWidth + valueWidth);

		for (int i = 0; i < 16; i++) {
			addrs[i] = addValueLabel(COLOR_TITLE);
			addrs[i].setBounds(1, getValueY(i), addrWidth, CELL_HEIGHT);
			addrs[i].setForeground(COLOR_TEXT);

			values[i] = addValueLabel(COLOR_VALUE);
			values[i].setBounds(lineX + 1, getValueY(i), valueWidth, CELL_HEIGHT);
			values[i].setForeground(COLOR_TEXT);
		}
	}

	@Override
	public void updateTheme() {
		super.updateTheme();
		if (addrs != null) {
			for (JLabel addr : addrs) {
				if (addr != null) {
					addr.setBackground(COLOR_TITLE);
					addr.setForeground(COLOR_TEXT);
				}
			}
		}
		if (values != null) {
			for (JLabel val : values) {
				if (val != null) {
					val.setBackground(COLOR_VALUE);
					val.setForeground(COLOR_TEXT);
				}
			}
		}
		repaint();
	}

	@Override
	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		g.drawLine(lineX, CELL_HEIGHT + 2, lineX, height - 2);
		g.drawLine(1, CELL_HEIGHT + 1, width - 2, CELL_HEIGHT + 1);
	}

	void updateValue(JLabel label, int value) {
		label.setText(Utils.toHex(value, valueBitWidth));
	}

	private void updateValue(int offset) {
		updateValue(values[offset],(int) mem.getValue(lastPage + offset));
	}

	public void updateMemory() {
		for (int i = 0; i < 16; i++) {
			addrs[i].setText(Utils.toHex(lastPage + i, addrBitWidth));
			updateValue(i);
		}
	}

	private int getPage(int addr) {
		return addr & (~0xf);
	}

	private int getPage() {
		return getPage((int)mem.getLastAccessedAddress());
	}

	public void updateLastAddr() {
		lastPage = getPage();
	}

	public void eventRead() {
		final int addr = (int)mem.getLastAccessedAddress();
		final int page = getPage(addr);

		if (page != lastPage) {
			lastPage = page;
			needFullUpdate = true;
			scheduleMemoryUpdate();
		}
	}

	public void eventWrite() {
		final int addr = (int)mem.getLastAccessedAddress();
		final int page = getPage(addr);

		if (page != lastPage) {
			lastPage = page;
			needFullUpdate = true;
		}
		scheduleMemoryUpdate();
	}

	private void scheduleMemoryUpdate() {
		if (updatePending.compareAndSet(false, true)) {
			SwingUtilities.invokeLater(this::flushMemory);
		}
	}

	private void flushMemory() {
		updatePending.set(false);
		if (needFullUpdate) {
			needFullUpdate = false;
			updateMemory();
		} else {
			for (int i = 0; i < 16; i++) {
				updateValue(i);
			}
		}
	}

	public int getLastPage() {
		return lastPage;
	}

	public String getAddrText(int index) {
		return (index >= 0 && index < 16 && addrs[index] != null) ? addrs[index].getText() : null;
	}

	public String getValueText(int index) {
		return (index >= 0 && index < 16 && values[index] != null) ? values[index].getText() : null;
	}
}
