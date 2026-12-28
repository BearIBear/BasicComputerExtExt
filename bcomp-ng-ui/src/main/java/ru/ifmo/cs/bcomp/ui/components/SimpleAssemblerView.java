/*
 * $Id$
 */

package ru.ifmo.cs.bcomp.ui.components;

import ru.ifmo.cs.bcomp.CPU;
import ru.ifmo.cs.bcomp.ProgramBinary;
import ru.ifmo.cs.bcomp.assembler.AsmNg;
import ru.ifmo.cs.bcomp.assembler.Program;
import ru.ifmo.cs.bcomp.ui.GUI;
import ru.ifmo.cs.components.Messages;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Date;

import static ru.ifmo.cs.bcomp.ui.components.DisplayStyles.*;

/**
 * Plain Swing assembler tab matching original BCompNG appearance (no RSyntaxTextArea),
 * while keeping warning reporting and safe exception handling.
 */
public class SimpleAssemblerView extends BCompPanel implements ActionListener {
    private final GUI gui;
    private final CPU cpu;
    private final ComponentManager cmanager;
    private final JTextArea text;
    private final JTextArea errorarea;

    public SimpleAssemblerView(final GUI gui) {
        super(gui.getComponentManager(), null, null);
        this.gui = gui;
        this.cpu = gui.getCPU();
        this.cmanager = gui.getComponentManager();

        JPanel pane = new JPanel(new BorderLayout());

        text = new JTextArea();
        text.setFont(FONT_COURIER_BOLD_21);
        JScrollPane scroll = new JScrollPane(text);
        pane.add(scroll, BorderLayout.CENTER);

        JButton button = new JButton(Messages.get("gui.app.compile"));
        DisplayStyles.applyButtonTheme(button);
        button.setFont(FONT_COURIER_PLAIN_12);
        button.setFocusable(false);
        button.addActionListener(this);
        JPanel buttonpane = new JPanel();
        buttonpane.add(button);
        pane.add(buttonpane, BorderLayout.PAGE_START);

        errorarea = new JTextArea();
        errorarea.setEditable(false);
        JScrollPane errscroll = new JScrollPane(errorarea);

        JSplitPane splitpane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, pane, errscroll);
        splitpane.setDividerSize(4);
        splitpane.setResizeWeight(0.8);
        splitpane.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                splitpane.setDividerLocation(0.8);
            }
        });
        add(splitpane);
    }

    @Override
    public void panelActivate() {
        text.requestFocus();
    }

    @Override
    public void panelDeactivate() {
    }

    @Override
    public String getPanelName() {
        return Messages.get("gui.app.assembler");
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(gui, msg, Messages.get("gui.app.error"), JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void redrawArrows() {
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (cpu.isLocked()) {
            showError(Messages.get("gui.app.stop_running"));
            return;
        }

        cmanager.saveDelay();
        boolean clock = cpu.getClockState();
        cpu.setClockState(true);
        long starttime = System.currentTimeMillis();
        AsmNg asm = new AsmNg(text.getText());
        Program pobj = null;
        try {
            pobj = asm.compile();
        } catch (Exception ex) {
            asm.getErrors().add("Internal compiler error: " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
        long finishtime = System.currentTimeMillis();
        StringBuilder out = new StringBuilder();
        out.append("Start compilation at ").append(new Date(starttime)).append('\n');
        for (String warn : asm.getWarnings()) {
            out.append("WARNING: ").append(warn).append('\n');
        }
        for (String err : asm.getErrors()) {
            out.append(err).append('\n');
        }
        out.append("Finish compilation at ").append(new Date(finishtime)).append('\n');
        if (asm.getErrors().isEmpty() && pobj != null) {
            try {
                gui.getBasicComp().loadProgram(new ProgramBinary(pobj.getBinaryFormat()));
            } catch (Exception ex) {
                out.append("Load error: ").append(ex.getMessage()).append('\n');
            }
        }
        errorarea.setText(out.toString());
        cpu.setClockState(clock);
        cmanager.clearActiveSignals();
        cmanager.restoreDelay();
    }
}
