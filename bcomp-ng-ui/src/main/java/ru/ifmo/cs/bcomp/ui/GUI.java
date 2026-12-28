/*
 * $Id$
 */

package ru.ifmo.cs.bcomp.ui;

import ru.ifmo.cs.bcomp.BasicComp;
import ru.ifmo.cs.bcomp.CPU;
import ru.ifmo.cs.bcomp.IOCtrl;
import ru.ifmo.cs.bcomp.ui.components.*;
import ru.ifmo.cs.components.Messages;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author Dmitry Afanasiev <KOT@MATPOCKuH.Ru>
 */
public class GUI extends JApplet {
	private ComponentManager cmanager;
	private JTabbedPane tabs;
	private ActivateblePanel activePanel = null;
	private final BasicComp bcomp;
	private final CPU cpu;
	private final boolean axlEnabled;
	private final InstructionDecoder instructionDecoder = new InstructionDecoder();


	public GUI(BasicComp bcomp) {
		this(bcomp, false);
	}

	public GUI(BasicComp bcomp, boolean axlEnabled) {
		this.bcomp = bcomp;
		this.cpu = bcomp.getCPU();
		this.axlEnabled = axlEnabled;
	}

	private ActivateblePanel createFullAssemblerView() {
		try {
			Class<?> cls = Class.forName("ru.ifmo.cs.bcomp.ui.components.AssemblerView");
			return (ActivateblePanel) cls.getConstructor(GUI.class).newInstance(this);
		} catch (Throwable t) {
			return new SimpleAssemblerView(this);
		}
	}

	@Override
	public void init() {
		boolean honest = DisplayStyles.isHonestMode();
		cmanager = new ComponentManager(this);

		final List<ActivateblePanel> panelList = new ArrayList<ActivateblePanel>();
		if (honest) {
			panelList.add(new BasicView(this, false));
			panelList.add(new SimpleAssemblerView(this));
			if (axlEnabled) {
				panelList.add(new AxlView(this));
			}
		} else {
			panelList.add(new BasicView(this, true));
			panelList.add(createFullAssemblerView());
			if (axlEnabled) {
				panelList.add(new AxlView(this));
			}
			panelList.add(new TraceView(this));
			panelList.add(new DebugView(this));
			panelList.add(new MicrocommandsView(this));
			panelList.add(new HelpView(this));
		}
		final ActivateblePanel[] panels = panelList.toArray(new ActivateblePanel[0]);

		if (honest) {
			tabs = new JTabbedPane();
		} else {
			tabs = new JTabbedPane() {
				@Override
				protected void paintComponent(Graphics g) {
					g.setColor(DisplayStyles.COLOR_BACKGROUND_STYLE);
					g.fillRect(0, 0, this.getWidth(), this.getHeight());
					super.paintComponent(g);
				}
			};
			tabs.setForeground(DisplayStyles.COLOR_TEXT);
			DisplayStyles.addThemeChangeListener(() -> {
				tabs.setForeground(DisplayStyles.COLOR_TEXT);
				tabs.setBackground(DisplayStyles.COLOR_BACKGROUND_STYLE);
				tabs.repaint();
			});
		}

		tabs.addKeyListener(cmanager.getKeyListener());

		tabs.addChangeListener(new ChangeListener() {

			public void stateChanged(ChangeEvent e) {
				if (activePanel != null)
					activePanel.panelDeactivate();

				activePanel = (ActivateblePanel)tabs.getSelectedComponent();
				activePanel.panelActivate();
			}
		});


		tabs.addComponentListener(new ComponentAdapter() {
			@Override
			public void componentResized(ComponentEvent componentEvent) {
				super.componentResized(componentEvent);
				for (ActivateblePanel panel : panels) {
					panel.revalidate();
					panel.repaint();
					panel.redrawArrows();
				}
			}
		});
		Dimension paneSize = DisplayStyles.getPaneSize();
		for (ActivateblePanel pane : panels) {
			pane.setPreferredSize(paneSize);

			tabs.addTab(pane.getPanelName(), pane);
		}

		add(tabs);
	}

	@Override
	public void start() {
		cmanager.switchFocus();
	}

	private JMenuBar createThemeMenuBar() {
		JMenuBar bar = new JMenuBar();
		bar.add(Box.createHorizontalGlue());
		JButton themeBtn = new JButton();
		themeBtn.setFont(DisplayStyles.FONT_COURIER_PLAIN_12);
		themeBtn.setFocusable(false);
		Runnable syncBtn = () -> {
			boolean dark = DisplayStyles.isDarkTheme();
			themeBtn.setText(Messages.get(dark ? "gui.theme.to_light" : "gui.theme.to_dark"));
			bar.setBackground(DisplayStyles.COLOR_BACKGROUND_STYLE);
			bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, DisplayStyles.COLOR_GRID));
			DisplayStyles.applyButtonTheme(themeBtn);
			bar.repaint();
		};
		syncBtn.run();
		themeBtn.addActionListener(e -> DisplayStyles.setDarkTheme(!DisplayStyles.isDarkTheme()));
		DisplayStyles.addThemeChangeListener(syncBtn);
		bar.add(themeBtn);
		return bar;
	}

	public void gui() throws Exception {
		boolean honest = DisplayStyles.isHonestMode();
		String title = honest
				? "BCompNG " + bcomp.getVersionBrief()
				: Messages.get("gui.app.basename") + " " + bcomp.getVersionBrief();
		JFrame frame = new JFrame(title);

		frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
		frame.getContentPane().add(this);
		init();
		if (!honest) {
			frame.setJMenuBar(createThemeMenuBar());
		}
		frame.pack();

		frame.setVisible(true);
		frame.setMinimumSize(frame.getSize());
		start();
	}

	public BasicComp getBasicComp() {
		return bcomp;
	}

	public CPU getCPU() {
		return cpu;
	}

	public IOCtrl[] getIOCtrls() {
		return bcomp.getIOCtrls();
	}

	public ComponentManager getComponentManager() {
		return cmanager;
	}

	public InstructionDecoder getInstructionDecoder() {
		return instructionDecoder;
	}

}
