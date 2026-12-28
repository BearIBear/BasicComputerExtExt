/*
 * $Id$
 */

package ru.ifmo.cs.bcomp.ui.components;

import ru.ifmo.cs.components.Register;
import ru.ifmo.cs.components.Utils;

import java.awt.event.*;

import static ru.ifmo.cs.bcomp.ui.components.DisplayStyles.*;

/**
 *
 * @author Dmitry Afanasiev <KOT@MATPOCKuH.Ru>
 */
public class InputRegisterView extends RegisterView {
	private final ComponentManager cmanager;
	private final Register reg;
	private final ActiveBitView activeBitView;
	private final boolean hexMode;
	private boolean active = false;
	private int regWidth;
	private int bitno;
	private int formattedWidth;

	public InputRegisterView(ComponentManager cmgr, Register reg) {
		this(cmgr, reg, !DisplayStyles.isHonestMode());
	}

	public InputRegisterView(ComponentManager cmgr, Register reg, boolean hexMode) {
		super(reg, COLOR_TITLE);

		this.cmanager = cmgr;
		this.reg = reg;
		this.hexMode = hexMode;
		activeBitView = cmanager.getActiveBit();

		if (hexMode) {
			bitno = 0;
			formattedWidth = Utils.getBinaryWidth(4);
		} else {
			bitno = (regWidth = (int) reg.width) - 1;
			formattedWidth = Utils.getBinaryWidth(regWidth);
		}



		addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (!value.isFocusOwner())
					reqFocus();
			}
		});

		value.setFocusable(true);
		value.addFocusListener(new FocusListener() {

			@Override
			public void focusGained(FocusEvent e) {
				active = true;
				setActiveBit(bitno);
			}

			@Override
			public void focusLost(FocusEvent e) {
				active = false;
				setValue();
			}
		});

		value.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				switch (e.getKeyCode()) {
					case KeyEvent.VK_LEFT:
					case KeyEvent.VK_BACK_SPACE:
						moveLeft();
						break;

					case KeyEvent.VK_RIGHT:
						moveRight();
						break;

					case KeyEvent.VK_UP:
						if (!hexMode) {
							invertBit();
						}
						break;

					case KeyEvent.VK_0:
					case KeyEvent.VK_NUMPAD0:
						setBit(0);
						break;

					case KeyEvent.VK_1:
					case KeyEvent.VK_NUMPAD1:
						setBit(1);
						break;

					case KeyEvent.VK_2:
					case KeyEvent.VK_NUMPAD2:
						if (hexMode) setBit(2); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_3:
					case KeyEvent.VK_NUMPAD3:
						if (hexMode) setBit(3); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_4:
					case KeyEvent.VK_NUMPAD4:
						if (hexMode) setBit(4); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_5:
					case KeyEvent.VK_NUMPAD5:
						if (hexMode) setBit(5); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_6:
					case KeyEvent.VK_NUMPAD6:
						if (hexMode) setBit(6); else cmanager.keyPressed(e);
						break;


					case KeyEvent.VK_7:
					case KeyEvent.VK_NUMPAD7:
						if (hexMode) setBit(7); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_8:
					case KeyEvent.VK_NUMPAD8:
						if (hexMode) setBit(8); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_9:
					case KeyEvent.VK_NUMPAD9:
						if (hexMode) setBit(9); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_A:
						if (hexMode) setBit(0xA); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_B:
						if (hexMode) setBit(0xB); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_C:
						if (hexMode) setBit(0xC); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_D:
						if (hexMode) setBit(0xD); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_E:
						if (hexMode) setBit(0xE); else cmanager.keyPressed(e);
						break;

					case KeyEvent.VK_F:
						if (hexMode) setBit(0xF); else cmanager.keyPressed(e);
						break;

					default:
						cmanager.keyPressed(e);
				}
			}
		});

		if (!hexMode) {
			value.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					if (!value.isFocusOwner())
						reqFocus();

					int clickedBit = Utils.getBitNo(e.getX(), e.getX() > value.getWidth() / 2 ? formattedWidth - 1 : formattedWidth, FONT_COURIER_BOLD_21_WIDTH);

					if (clickedBit < 0)
						return;

					setActiveBit(clickedBit);

					if (e.getClickCount() > 1)
						invertBit();
				}
			});
		}
	}

	private void setActiveBit(int bitno) {
		activeBitView.setValue(this.bitno = bitno);
		setValue();
	}

	private void moveLeft() {
		int max = hexMode ? 4 : regWidth;
		setActiveBit((bitno + 1) % max);
	}

	private void moveRight() {
		int max = hexMode ? 4 : regWidth;
		setActiveBit((bitno == 0 ? max : bitno) - 1);
	}

	private void invertBit() {
		reg.invertBit(bitno);
		setValue();
	}

	private void setBit(int value) {
		if (hexMode) {
			reg.setNibble(value, bitno);
		} else {
			reg.setValue(value, 1, bitno);
		}
		moveRight();
	}

	@Override
	public void setValue() {
		if (hexMode) {
			if (active) {
				String hex16Chars = String.format("%04X", reg.getValue());
				StringBuilder str = new StringBuilder(HTML + hex16Chars + HTML_END);

				int pos = 6 + formattedWidth - Utils.getBinaryWidth(bitno + 1);
				str.insert(pos + 1, COLOR_END);
				str.insert(pos, COLOR_ACTIVE_BIT);
				setValue(str.toString());
			} else {
				String hex16Chars = String.format("%04X", reg.getValue());
				super.setValue(HTML + hex16Chars + HTML_END);
			}
		} else {
			if (active) {
				StringBuilder str = new StringBuilder(HTML + Utils.toBinary((int) reg.getValue(), regWidth) + HTML_END);
				int pos = 6 + formattedWidth - Utils.getBinaryWidth(bitno + 1);
				str.insert(pos + 1, COLOR_END);
				str.insert(pos, COLOR_ACTIVE_BIT);
				setValue(str.toString());
			} else {
				super.setValue();
			}
		}
	}

	public void reqFocus() {
		try {
			value.requestFocus();
		} catch (Exception e) { }
		
		value.requestFocusInWindow();
	}

	public void setActive() {
		reqFocus();
		active = true;
		setActiveBit(bitno);
	}
}
