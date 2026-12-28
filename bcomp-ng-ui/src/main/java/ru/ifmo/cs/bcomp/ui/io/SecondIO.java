package ru.ifmo.cs.bcomp.ui.io;

import ru.ifmo.cs.bcomp.IOCtrl;
import ru.ifmo.cs.bcomp.ui.components.ComponentManager;
import ru.ifmo.cs.bcomp.ui.components.DisplayStyles;
import ru.ifmo.cs.bcomp.ui.components.InputRegisterView;
import ru.ifmo.cs.bcomp.ui.components.InputRegisterViewByte;
import ru.ifmo.cs.bcomp.ui.components.RegisterView;
import ru.ifmo.cs.components.Messages;

import javax.swing.*;
import java.awt.*;

import static ru.ifmo.cs.bcomp.ui.components.DisplayStyles.COLOR_BACKGROUND;

public class SecondIO extends IODevice {
    private ComponentManager componentManager;
    private RegisterView input;

    public SecondIO(IOCtrl ioCtrl, ComponentManager componentManager) {
        super(ioCtrl, "gui.dev.input");
        this.componentManager = componentManager;
    }

    @Override
    protected Component getContent() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setPreferredSize(new Dimension(500, 150));
        panel.setBackground(COLOR_BACKGROUND);
        if (DisplayStyles.isHonestMode()) {
            InputRegisterView iv = new InputRegisterView(componentManager, ioctrl.getRegisters()[0], false);
            iv.setProperties(0, 0, false, false);
            input = iv;
        } else {
            InputRegisterViewByte iv = new InputRegisterViewByte(componentManager, ioctrl.getRegisters()[0]);
            iv.setProperties(0, 0, false, false);
            input = iv;
        }
        DisplayStyles.addThemeChangeListener(() -> {
            panel.setBackground(COLOR_BACKGROUND);
            panel.repaint();
        });
        input.setPreferredSize(input.getSize());
        input.setMinimumSize(input.getSize());
        input.setTitle("DR");
        ButtonReady button = new ButtonReady(ioctrl, Messages.get("gui.dev.ready"));
        ioctrl.addDestination(1,button);
        GridBagConstraints constraints = new GridBagConstraints() {{
            gridy = 0;
            gridx = 3;
            gridwidth = GridBagConstraints.REMAINDER;
        }};
        panel.add(input, constraints);
        constraints.gridy++;
        constraints.insets.top += 30;
        panel.add(button, constraints);
        return panel;
    }

    @Override
    public void activate() {
        super.activate();
        if (input instanceof InputRegisterView) {
            ((InputRegisterView) input).setActive();
        } else if (input instanceof InputRegisterViewByte) {
            ((InputRegisterViewByte) input).setActive();
        }
    }
}