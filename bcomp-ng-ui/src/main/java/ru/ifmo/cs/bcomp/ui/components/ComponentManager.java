/*
 * $Id$
 */

package ru.ifmo.cs.bcomp.ui.components;

import ru.ifmo.cs.bcomp.*;
import ru.ifmo.cs.bcomp.ui.GUI;
import ru.ifmo.cs.components.DataDestination;
import ru.ifmo.cs.components.Messages;
import ru.ifmo.cs.components.Utils;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.filechooser.FileSystemView;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.LockSupport;

import static ru.ifmo.cs.bcomp.ControlSignal.*;
import static ru.ifmo.cs.bcomp.Reg.IR;
import static ru.ifmo.cs.bcomp.ui.components.DisplayStyles.*;

/**
 *
 * @author Dmitry Afanasiev <KOT@MATPOCKuH.Ru>
 */
public class ComponentManager {
	private class SignalHandler implements DataDestination {
		private final ControlSignal signal;

		public SignalHandler(ControlSignal signal) {
			this.signal = signal;
		}

		public void setValue(long value) {
			openBuses.add(signal);
		}
	}

	private class ButtonProperties {
		final String[] texts;
		public final ActionListener listener;

		public ButtonProperties(String[] texts, ActionListener listener) {
			this.texts = texts;
			this.listener = listener;
		}
	}

	private JRadioButton rbRanStop;
	private JRadioButton rbTact;

	private class ButtonsPanel extends JComponent {

		public ButtonsPanel() {
			boolean honest = DisplayStyles.isHonestMode();
			Dimension paneSize = DisplayStyles.getPaneSize();
			setBounds(0, paneSize.height - BUTTONS_HEIGHT, paneSize.width, BUTTONS_HEIGHT);
			setLayout(new GridBagLayout());
			GridBagConstraints constraints = new GridBagConstraints() {{
				anchor = GridBagConstraints.WEST;
				fill = GridBagConstraints.HORIZONTAL;
				gridx = 0;
				gridy = 0;
				weightx = 1;
				insets = new Insets(1, 1, 1, 1);
			}};
			buttons = new JButton[buttonProperties.length];

			int loadIdx = honest ? -1 : 5;
			int runIdx = BUTTON_RUN;
			int clockIdx = BUTTON_CLOCK;

			for (int i = 0; i < buttons.length - 2; i++) {
				if (honest && i == 5) {
					continue;
				}
				buttons[i] = new JButton(buttonProperties[i].texts[0]);
				DisplayStyles.applyButtonTheme(buttons[i]);
				buttons[i].setFont(FONT_COURIER_PLAIN_12);
				buttons[i].setFocusable(false);
				buttons[i].addActionListener(buttonProperties[i].listener);
				buttons[i].setCursor(new Cursor(Cursor.HAND_CURSOR));
				if (honest) {
					if (i == 0) {
						constraints.gridx = 0;
						constraints.gridy = 0;
						constraints.gridwidth = 2;
					} else if (i == 1) {
						constraints.gridx = 0;
						constraints.gridy = 1;
						constraints.gridwidth = 1;
					} else if (i == 2) {
						constraints.gridx = 1;
						constraints.gridy = 1;
						constraints.gridwidth = 1;
					} else if (i == 3) {
						constraints.gridx = 3;
						constraints.gridy = 1;
						constraints.gridwidth = 1;
					} else if (i == 4) {
						constraints.gridx = 4;
						constraints.gridy = 1;
						constraints.gridwidth = 1;
					}
					add(buttons[i], constraints);
				} else {
					constraints.gridwidth = i == 0 ? 2 : 1;
					if (i > 0) constraints.gridy = 1;
					if (i == 2) constraints.gridx = 0;
					add(buttons[i], constraints);
					if (i == 2) constraints.gridx += 3;
					else constraints.gridx++;
				}
			}
			constraints.gridwidth = 1;
			constraints.gridy = 0;
			constraints.gridx = 3;
			constraints.fill = GridBagConstraints.NONE;
			constraints.anchor = GridBagConstraints.CENTER;
			rbRanStop = new JRadioButton(buttonProperties[runIdx].texts[0]);
			rbRanStop.setFont(FONT_COURIER_PLAIN_12);
			rbRanStop.setBackground(COLOR_BACKGROUND_STYLE);
			rbRanStop.setForeground(COLOR_TEXT);
			rbRanStop.setOpaque(false);
			rbRanStop.setBorderPainted(false);
			rbRanStop.addActionListener(buttonProperties[runIdx].listener);
			rbRanStop.setCursor(new Cursor(Cursor.HAND_CURSOR));
			rbRanStop.setFocusPainted(false);
			rbRanStop.setFocusable(false);
			add(rbRanStop, constraints);
			constraints.gridx++;

			rbTact = new JRadioButton((buttonProperties[clockIdx].texts[0]));
			rbTact.setFont(FONT_COURIER_PLAIN_12);
			rbTact.setBackground(COLOR_BACKGROUND_STYLE);
			rbTact.setForeground(COLOR_TEXT);
			rbTact.setOpaque(false);
			rbTact.setBorderPainted(false);
			rbTact.addActionListener(buttonProperties[clockIdx].listener);
			rbTact.setCursor(new Cursor(Cursor.HAND_CURSOR));
			rbTact.setFocusPainted(false);
			rbTact.setFocusable(false);
			add(rbTact, constraints);

			if (!honest) {
				constraints.gridx++;
				constraints.gridwidth = 2;
				constraints.anchor = GridBagConstraints.CENTER;
				JLabel dl = getDelayLabel();
				dl.setPreferredSize(new Dimension(245, 20));
				add(dl, constraints);
			}

			if (!honest) {
				DisplayStyles.addThemeChangeListener(() -> {
					buttonColors[0] = COLOR_TEXT;
					for (int i = 0; i < buttons.length - 2; i++) {
						if (buttons[i] != null) {
							DisplayStyles.applyButtonTheme(buttons[i]);
						}
					}
					rbRanStop.setBackground(COLOR_BACKGROUND_STYLE);
					rbRanStop.setForeground(COLOR_TEXT);
					rbTact.setBackground(COLOR_BACKGROUND_STYLE);
					rbTact.setForeground(COLOR_TEXT);
					if (delayLabel != null) {
						delayLabel.setForeground(COLOR_TEXT);
					}
					repaint();
				});
			}
		}
	}

	private Color[] buttonColors = new Color[]{COLOR_TEXT, COLOR_ACTIVE};
	private ButtonProperties[] buttonProperties = {
			new ButtonProperties(new String[] { Messages.get("gui.btn.setip") }, new ActionListener() {

				public void actionPerformed(ActionEvent e) {
					cmdEnterAddr();
				}
			}),
			new ButtonProperties( new String[] { Messages.get("gui.btn.read") }, new ActionListener() {

				public void actionPerformed(ActionEvent e) {
					cmdRead();
				}
			}),
			new ButtonProperties( new String[] { Messages.get("gui.btn.write") }, new ActionListener() {

				public void actionPerformed(ActionEvent e) {
					cmdWrite();
				}
			}),

			new ButtonProperties( new String[] { Messages.get("gui.btn.start") }, new ActionListener() {

				public void actionPerformed(ActionEvent e) {
					cmdStart();
				}
			}),
			new ButtonProperties( new String[] { Messages.get("gui.btn.continue") }, new ActionListener() {

				public void actionPerformed(ActionEvent e) {
					cmdContinue();
				}
			}),
			new ButtonProperties( new String[] { Messages.get("gui.btn.load_program") }, new ActionListener() {

				public void actionPerformed(ActionEvent e) {
					try {
						cmdLoadProgramm();
					} catch (IOException ex) {
						ex.printStackTrace();
					}
				}
			}),
			new ButtonProperties( new String[] { Messages.get("gui.btn.stop"), Messages.get("gui.btn.run") }, new ActionListener() {

				public void actionPerformed(ActionEvent e) {
					cmdInvertRunState();
				}
			}),
			new ButtonProperties(new String[] { Messages.get("gui.btn.tick") }, new ActionListener() {

				public void actionPerformed(ActionEvent e) {
					cmdInvertClockState();
				}
			})
	};

	private final KeyAdapter keyListener = new KeyAdapter() {
		@Override
		public void keyPressed(KeyEvent e) {
			switch (e.getKeyCode()) {
				case KeyEvent.VK_F1:
					if (ioctrls != null && ioctrls.length > 1 && ioctrls[1] != null)
						ioctrls[1].setReady();
					break;

				case KeyEvent.VK_F2:
					if (ioctrls != null && ioctrls.length > 2 && ioctrls[2] != null)
						ioctrls[2].setReady();
					break;

				case KeyEvent.VK_F3:
					if (ioctrls != null && ioctrls.length > 3 && ioctrls[3] != null)
						ioctrls[3].setReady();
					break;

				case KeyEvent.VK_F4:
					cmdEnterAddr();
					break;

				case KeyEvent.VK_F5:
					cmdWrite();
					break;

				case KeyEvent.VK_F6:
					cmdRead();
					break;

				case KeyEvent.VK_F7:
					cmdStart();
					break;

				case KeyEvent.VK_F8:
					cmdContinue();
					break;

				case KeyEvent.VK_F9:
					if (e.isShiftDown())
						cmdInvertClockState();
					else
						cmdInvertRunState();
					break;

				case KeyEvent.VK_F10:
					System.exit(0);
					break;

				case KeyEvent.VK_F11:
				case KeyEvent.VK_OPEN_BRACKET:
					cmdPrevDelay();
					break;

				case KeyEvent.VK_F12:
				case KeyEvent.VK_CLOSE_BRACKET:
					cmdNextDelay();
					break;

				case KeyEvent.VK_MINUS:
					if (DisplayStyles.isMenuShortcutDown(e))
						cmdPrevDelay();
					break;

				case KeyEvent.VK_EQUALS:
					if (DisplayStyles.isMenuShortcutDown(e))
						cmdNextDelay();
					break;

				case KeyEvent.VK_Q:
					if (DisplayStyles.isMenuShortcutDown(e))
						System.exit(0);
					break;
			}
		}
	};

	private static final int BUTTON_RUN = 6;
	private static final int BUTTON_CLOCK = 7;
	private JButton[] buttons;
	private final long[] delayPeriods = {0, 1, 2, 5, 10, 25, 50, 100, 250, 500, 1000};
	private volatile int currentDelay = 4;
	private volatile long delayMs = 10;
	private volatile int savedDelay;
	private volatile long savedDelayMs = 10;
	private final CopyOnWriteArrayList<Runnable> delayListeners = new CopyOnWriteArrayList<Runnable>();
	private ButtonsPanel buttonsPanel = new ButtonsPanel();
	private JPanel microcommandsPlaceholder = null;

	private final GUI gui;
	private final BasicComp bcomp;
	private final CPU cpu;
	private final IOCtrl[] ioctrls;
	private final MemoryView mem;
	private FlagView[] flagViews = new FlagView[4];
	private EnumMap<Reg, RegisterView> regs = new EnumMap<Reg, RegisterView>(Reg.class);
	private InputRegisterView input;
	private ActiveBitView activeBit = new ActiveBitView(ACTIVE_BIT_X, REG_KEY_Y);
	private volatile BCompPanel activePanel;
	private final Object lockActivePanel = new Object();

	private volatile boolean cuswitch = false;
	private final SignalListener[] listeners;
	private final CopyOnWriteArrayList<ControlSignal> openBuses = new CopyOnWriteArrayList<ControlSignal>();
	private JLabel delayLabel;
	private static final ControlSignal[] busSignals = {
			RDDR, RDCR, RDIP, RDAC, RDPS, RDIR, RDBR, RDSP,
			WRDR, WRCR, WRIP, WRAC, WRPS, WRAR, WRBR, WRSP, LOAD, STOR, IO, TYPE
	};

	public ComponentManager(GUI gui) {
		this.gui = gui;
		bcomp = gui.getBasicComp();
		cpu = gui.getCPU();
		input = new InputRegisterView(this, cpu.getRegister(IR)){
			@Override
			protected void setValue(String val) {
				super.setValue(val);
				if (DisplayStyles.isHonestMode()) {
					getRegisterView(IR).setValue(Utils.toBinary(cpu.getRegister(IR).getValue(), (int) input.getRegWidth()));
				} else {
					getRegisterView(IR).setValue(String.format("%04X", cpu.getRegister(IR).getValue()));
				}
			}
		};
		ioctrls = gui.getIOCtrls();

		cpu.addTickStartListener(new Runnable() {
			@Override
			public void run() {
				synchronized (lockActivePanel) {
					if (activePanel != null)
						activePanel.stepStart();
				}

				openBuses.clear();
			}
		});

		cpu.addTickFinishListener(new Runnable() {
			@Override
			public void run() {
				synchronized (lockActivePanel) {
					if (activePanel != null)
						activePanel.stepFinish();
				}

				long currentDelayMs = delayMs;
				if (currentDelayMs > 0) {
					preciseDelay(currentDelayMs);
				}
			}
		});

		for (ControlSignal cs : busSignals)
			cpu.addDestination(cs, new SignalHandler(cs));

		for (int i = 0; i < 4; i++) {
			flagViews[i] = new FlagView(0, 0, 25, 25);
			flagViews[i].setPreferredSize(flagViews[i].getSize());
		}
		flagViews[0].setTitle("N");
		flagViews[1].setTitle("Z");
		flagViews[2].setTitle("V");
		flagViews[3].setTitle("C");

		for (Reg reg : Reg.values()) {
			RegisterView rv = new RegisterView(cpu.getRegister(reg));
			if (reg == Reg.CR && !DisplayStyles.isHonestMode()) {
				rv.setInstructionDecoder(gui.getInstructionDecoder());
			}
			regs.put(reg, rv);
		}


		listeners = new SignalListener[]{
				new SignalListener(regs.get(Reg.AR), WRAR),
				new SignalListener(regs.get(Reg.DR), WRDR, LOAD),
				new SignalListener(regs.get(Reg.CR), WRCR, INTS),
				new SignalListener(regs.get(Reg.IP), WRIP),
				new SignalListener(regs.get(Reg.AC), WRAC, IO),
				new SignalListener(regs.get(Reg.PS), RDPS, WRPS, SETC, SETV, STNZ, SET_EI, HALT, SET_PROGRAM, SET_REQUEST_INTERRUPT),
				new SignalListener(regs.get(Reg.SP), WRSP),
				new SignalListener(regs.get(Reg.BR), WRBR)

		};


		mem = new MemoryView(cpu.getMemory(), MEM_X, MEM_Y);

		cpu.addDestination(LOAD, new DataDestination() {

			public void setValue(long value) {
				if (activePanel != null)
					mem.eventRead();
				else
					mem.updateLastAddr();
			}
		});

		cpu.addDestination(SETC, new DataDestination() {
			@Override
			public void setValue(long value) {
				flagViews[3].setActive(cpu.getProgramState(State.C) == 1);
			}
		});

		cpu.addDestination(SETV, new DataDestination() {
			@Override
			public void setValue(long value) {
				flagViews[2].setActive(cpu.getProgramState(State.V) == 1);
			}
		});

		cpu.addDestination(STNZ, new DataDestination() {
			@Override
			public void setValue(long value) {
				flagViews[1].setActive(cpu.getProgramState(State.Z) != 0);//z
				flagViews[0].setActive(cpu.getProgramState(State.N) != 0);//n
			}
		});

		cpu.addDestination(STOR, new DataDestination() {

			public void setValue(long value) {
				if (activePanel != null)
					mem.eventWrite();
				else
					mem.updateLastAddr();
			}
		});
	}

	public void panelActivate(BCompPanel component) {
		synchronized (lockActivePanel) {
			activePanel = component;
			bcomp.addDestination(listeners);
			if (activePanel.getSignalListeners() != null)
				bcomp.addDestination(activePanel.getSignalListeners());
		}
		buttonsPanel.setPreferredSize(buttonsPanel.getSize());

		if (microcommandsPlaceholder != null) {
			buttonsPanel.remove(microcommandsPlaceholder);
			microcommandsPlaceholder = null;
		}

		GridBagConstraints constraints = new GridBagConstraints();
		constraints.anchor = GridBagConstraints.CENTER;
		constraints.fill = GridBagConstraints.NONE;
		constraints.gridx = 2;
		constraints.gridy = 0;
		constraints.gridheight = 2;
		constraints.insets = new Insets(0, 0, 0, 30);

		input.setProperties(0, 0, false, true);
		input.setTitle("IR");
		input.setPreferredSize(input.getSize());
		input.setMinimumSize(input.getSize());
		buttonsPanel.add(input, constraints);


		constraints.anchor = GridBagConstraints.CENTER;
		constraints.insets = new Insets(0, REG_16_WIDTH + 26, 0, 20);//помещаем бит рядом с кл регистром
		activeBit.setPreferredSize(activeBit.getSize());
		activeBit.setMinimumSize(activeBit.getSize());
		buttonsPanel.add(activeBit, constraints);
		mem.setPreferredSize(mem.getSize());

		boolean isMicrocommands = component instanceof MicrocommandsView;
		if (buttons != null) {
			if (buttons.length > 0 && buttons[0] != null) buttons[0].setVisible(!isMicrocommands);
			if (buttons.length > 1 && buttons[1] != null) buttons[1].setVisible(!isMicrocommands);
			if (buttons.length > 2 && buttons[2] != null) buttons[2].setVisible(!isMicrocommands);
			if (buttons.length > 5 && buttons[5] != null) buttons[5].setVisible(!isMicrocommands);
		}
		if (input != null) input.setVisible(!isMicrocommands);
		if (activeBit != null) activeBit.setVisible(!isMicrocommands);

		if (isMicrocommands) {
			GridBagConstraints placeholderConstraints = new GridBagConstraints();
			placeholderConstraints.gridx = 0;
			placeholderConstraints.gridy = 0;
			placeholderConstraints.gridwidth = 3;
			placeholderConstraints.gridheight = 2;
			placeholderConstraints.weightx = 2.0;
			placeholderConstraints.fill = GridBagConstraints.BOTH;
			microcommandsPlaceholder = new JPanel();
			microcommandsPlaceholder.setOpaque(false);
			buttonsPanel.add(microcommandsPlaceholder, placeholderConstraints);
		}

		component.add(buttonsPanel, BorderLayout.SOUTH);

		mem.updateMemory();
		cuswitch = false;

		switchFocus();
	}

	public void panelDeactivate() {
		synchronized (lockActivePanel) {
			bcomp.removeDestination(listeners);
			if (activePanel != null && activePanel.getSignalListeners() != null)
				bcomp.removeDestination(activePanel.getSignalListeners());
			activePanel = null;
		}
	}

	public void keyPressed(KeyEvent e) {
		keyListener.keyPressed(e);
	}

	public void switchFocus() {
		if (activePanel instanceof MicrocommandsView) {
			// Do not activate/focus input register
		} else {
			input.setActive();
		}
	}

	public RegisterView getRegisterView(Reg reg) {
		return regs.get(reg);
	}

	public FlagView getFlagView(int i) {
		return flagViews[i];
	}

	public void cmdContinue() {
		cpu.startContinue();
	}

	public void cmdEnterAddr() {

		cpu.startSetAddr();
	}

	public void cmdWrite() {

		cpu.startWrite();
	}

	public void cmdRead() {

		cpu.startRead();
	}

	public void cmdStart() {

		cpu.startStart();

	}

	public void cmdInvertRunState() {
		cpu.invertRunState();
		long state = cpu.getProgramState(State.W);
		rbRanStop.setSelected(state == 1);
		rbRanStop.setText(buttonProperties[BUTTON_RUN].texts[(int) state]);
		regs.get(Reg.PS).setValue();
	}

	public void cmdInvertClockState() {
		boolean state = cpu.invertClockState();
		rbTact.setSelected(!state);
	}

	public void cmdNextDelay() {
		currentDelay = currentDelay < delayPeriods.length - 1 ? currentDelay + 1 : 0;
		delayMs = delayPeriods[currentDelay];
		updateDelayLabel();
		triggerDelayListeners();
	}

	public void cmdPrevDelay() {
		currentDelay = (currentDelay > 0 ? currentDelay : delayPeriods.length) - 1;
		delayMs = delayPeriods[currentDelay];
		updateDelayLabel();
		triggerDelayListeners();
	}

	public void addDelayListener(Runnable listener) {
		delayListeners.add(listener);
	}

	private void triggerDelayListeners() {
		for (Runnable r : delayListeners) {
			try {
				r.run();
			} catch (Exception e) {
				// ignore
			}
		}
	}

	public long getDelay() {
		return delayMs;
	}

	public void setDelay(long newDelayMs) {
		if (newDelayMs < 0) newDelayMs = 0;
		this.delayMs = newDelayMs;
		// Find closest index in delayPeriods
		int closestIndex = 0;
		long minDiff = Long.MAX_VALUE;
		for (int i = 0; i < delayPeriods.length; i++) {
			long diff = Math.abs(delayPeriods[i] - newDelayMs);
			if (diff < minDiff) {
				minDiff = diff;
				closestIndex = i;
			}
		}
		this.currentDelay = closestIndex;
		updateDelayLabel();
		triggerDelayListeners();
	}

	/**
	 * Precise delay using System.nanoTime() instead of Thread.sleep().
	 * Thread.sleep() has ~15ms granularity on Windows, making small delays
	 * unpredictable. This method uses busy-wait for short delays and
	 * sleep+spinwait for longer ones, providing stable timing across all OS.
	 */
	private static void preciseDelay(long millis) {
		if (millis <= 0) {
			return;
		}
		long deadlineNanos = System.nanoTime() + millis * 1_000_000L;
		if (DisplayStyles.isWindows()) {
			if (millis > 20) {
				try {
					Thread.sleep(millis - 15);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					return;
				}
			}
			while (System.nanoTime() < deadlineNanos) {
				if (Thread.interrupted()) {
					Thread.currentThread().interrupt();
					return;
				}
				Thread.yield();
			}
		} else {
			long remaining;
			while ((remaining = deadlineNanos - System.nanoTime()) > 1_500_000L) {
				LockSupport.parkNanos(remaining - 1_000_000L);
				if (Thread.interrupted()) {
					Thread.currentThread().interrupt();
					return;
				}
			}
			while (System.nanoTime() < deadlineNanos) {
				if (Thread.interrupted()) {
					Thread.currentThread().interrupt();
					return;
				}
				Thread.yield();
			}
		}
	}

	private void updateDelayLabel() {
		if (delayLabel != null) {
			long delay = delayMs;
			String text = delay == 0 ? Messages.get("gui.delay.max") : Messages.format("gui.delay.ms", delay);
			SwingUtilities.invokeLater(() -> delayLabel.setText(text));
		}
	}

	public JLabel getDelayLabel() {
		if (delayLabel == null) {
			delayLabel = new JLabel();
			delayLabel.setFont(FONT_COURIER_PLAIN_12);
			delayLabel.setForeground(COLOR_TEXT);
			updateDelayLabel();
		}
		return delayLabel;
	}

	public void cmdLoadProgramm() throws IOException {
		JFileChooser jfc = new JFileChooser(FileSystemView.getFileSystemView().getHomeDirectory());
		jfc.setAcceptAllFileFilterUsed(false);
		FileNameExtensionFilter filter = new FileNameExtensionFilter("TXT file programm", "txt");
		jfc.addChoosableFileFilter(filter);

		int returnValue = jfc.showOpenDialog(null);
		if (returnValue == JFileChooser.APPROVE_OPTION) {
			try (Scanner file = new Scanner(jfc.getSelectedFile(), StandardCharsets.UTF_8.name())) {
				while (file.hasNext()) {
					String line = file.nextLine().trim();
					if (line.contains(";")) {
						line = line.split(";", 2)[0].trim();
					}
					if (!line.isEmpty()) {
						if (line.matches("(?i)^[0-9a-f]{1,3}a$")) {
							String addr = line.substring(0, line.length() - 1);
							Integer value = Integer.parseInt(addr, 16);
							cpu.getRegister(Reg.IR).setValue(value);
							cpu.executeSetAddr();
						} else {
							Integer value = Integer.parseInt(line, 16);
							cpu.getRegister(Reg.IR).setValue(value);
							cpu.executeWrite();
						}
					}
				}
			}
		}
	}

	public void saveDelay() {
		savedDelay = currentDelay;
		savedDelayMs = delayMs;
		currentDelay = 0;
		delayMs = 0;
		updateDelayLabel();
		triggerDelayListeners();
	}

	public void restoreDelay() {
		currentDelay = savedDelay;
		delayMs = savedDelayMs;
		updateDelayLabel();
		triggerDelayListeners();
	}

//	public void cmdAbout() {
//		JOptionPane.showMessageDialog(gui,
//			"Эмулятор Базовой ЭВМ. Версия r" + GUI.class.getPackage().getImplementationVersion() +
//			"\n\nЗагружена " + gui.getMicroProgramName() + " микропрограмма",
//			"О программе", JOptionPane.INFORMATION_MESSAGE);
//	}

	public ActiveBitView getActiveBit() {
		return activeBit;
	}

	public KeyListener getKeyListener() {
		return keyListener;
	}

	public List<ControlSignal> getActiveSignals() {
		return openBuses;
	}

	public void clearActiveSignals() {
		openBuses.clear();
	}

	public MemoryView getMem() {
		return mem;
	}
}