package ru.ifmo.cs.bcomp.ui.io;

import org.junit.Test;
import ru.ifmo.cs.bcomp.BasicComp;

import javax.swing.*;
import static org.junit.Assert.*;

public class TextPrinterTest {

    @Test
    public void testTextPrinterOperations() throws Exception {
        BasicComp bcomp = new BasicComp();
        try {
            TextPrinter printer = new TextPrinter(bcomp.getIOCtrls()[1]);
            printer.getContent(); // Initialize components (JTextArea, charset)

            // Test normal character
            printer.actionPerformed((long) 'A');
            SwingUtilities.invokeAndWait(() -> {});

            // Test backspace on non-empty text
            printer.actionPerformed(8L);
            SwingUtilities.invokeAndWait(() -> {});

            // Test backspace on empty text (must not throw BadLocationException)
            printer.actionPerformed(8L);
            SwingUtilities.invokeAndWait(() -> {});

            // Test clear (0)
            printer.actionPerformed((long) 'X');
            printer.actionPerformed(0L);
            SwingUtilities.invokeAndWait(() -> {});
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }
}
