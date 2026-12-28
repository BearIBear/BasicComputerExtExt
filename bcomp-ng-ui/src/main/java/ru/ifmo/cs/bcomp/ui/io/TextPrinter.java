/*
 * $Id$
 */

package ru.ifmo.cs.bcomp.ui.io;

import ru.ifmo.cs.bcomp.IOCtrl;
import ru.ifmo.cs.components.Messages;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.UnsupportedEncodingException;

import static ru.ifmo.cs.bcomp.ui.components.DisplayStyles.FONT_COURIER_BOLD_21;

/**
 *
 * @author Dmitry Afanasiev <KOT@MATPOCKuH.Ru>
 */
public class TextPrinter extends OutputDevice {
    private JTextArea text = null;
    private String charset = null;

    public TextPrinter(IOCtrl ioctrl) {
        super(ioctrl, "gui.io.printer");
    }

    @Override
    protected Component getContent() {
        JPanel content = new JPanel(new BorderLayout());

        text = new JTextArea(10, 40);
        text.setFont(FONT_COURIER_BOLD_21);
        text.setEditable(false);

        JScrollPane sp = new JScrollPane(text);
        content.add(BorderLayout.CENTER, sp);

        JPanel north = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JComboBox charsetbox = new JComboBox(new String[] {charset = "KOI8-R", "ISO8859-5", "CP866", "CP1251"});
        charsetbox.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JComboBox source = (JComboBox) e.getSource();
                charset = (String)source.getSelectedItem();
            }
        });
        north.add(new JLabel(Messages.get("gui.io.printer.charset")));
        north.add(charsetbox);

        if (ru.ifmo.cs.bcomp.ui.components.DisplayStyles.isHonestMode()) {
            north.add(new JLabel(Messages.get("gui.io.printer.delay")));
        }
        north.add(getSleepSlider());

        north.add(getPowerChkBox());
        if (!ru.ifmo.cs.bcomp.ui.components.DisplayStyles.isHonestMode()) {
            north.add(new JLabel(Messages.get("gui.io.flag.tooltip") + ":"));
        }
        north.add(new FlagIndicator(ioctrl, 30));

        content.add(BorderLayout.NORTH, north);

        return content;
    }

    @Override
    protected void actionPerformed(final long value) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    actionPerformed(value);
                }
            });
            return;
        }
        if (text == null) {
            return;
        }

        if (value == 0) {
            text.setText("");
        } else if (value == 8) {
            String cur = text.getText();
            if (cur != null && cur.length() > 0) {
                text.setText(cur.substring(0, cur.length() - 1));
            }
        } else {
            byte[] array = new byte[] { (byte)value };
            try {
                text.append(new String(array, charset));
            } catch (UnsupportedEncodingException ex) { }
        }
    }

    public String getText() {
        return text != null ? text.getText() : "";
    }
}