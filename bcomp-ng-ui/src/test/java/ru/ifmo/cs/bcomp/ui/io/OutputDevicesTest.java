package ru.ifmo.cs.bcomp.ui.io;

import org.junit.Test;
import ru.ifmo.cs.bcomp.BasicComp;

import javax.swing.*;
import static org.junit.Assert.*;

public class OutputDevicesTest {

    @Test
    public void testSevenSegmentDisplayOperations() throws Exception {
        BasicComp bcomp = new BasicComp();
        try {
            SevenSegmentDisplay ssd = new SevenSegmentDisplay(bcomp.getIOCtrls()[7]);

            // Test null-safety: calling actionPerformed before getContent() must not throw NPE
            ssd.actionPerformed((1 << 4) | 0x5);
            SwingUtilities.invokeAndWait(() -> {});

            // Initialize UI
            ssd.getContent();

            // Test setting digit 9 at position 2 from non-EDT thread
            Thread t = new Thread(() -> {
                ssd.actionPerformed((2 << 4) | 0x9);
            });
            t.start();
            t.join();

            SwingUtilities.invokeAndWait(() -> {});
            assertEquals(9, ssd.getDigitValue(2));

            // Test setting digit 0xA (minus) at position 0
            ssd.actionPerformed((0 << 4) | 0xA);
            SwingUtilities.invokeAndWait(() -> {});
            assertEquals(0xA, ssd.getDigitValue(0));

            // Test activate and stopDevice
            SwingUtilities.invokeAndWait(() -> {
                ssd.activate();
            });
            ssd.stopDevice();
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }

    @Test
    public void testTickerOperations() throws Exception {
        BasicComp bcomp = new BasicComp();
        try {
            Ticker ticker = new Ticker(bcomp.getIOCtrls()[6]);

            // Test null-safety before getContent()
            ticker.actionPerformed(0x42);
            SwingUtilities.invokeAndWait(() -> {});

            // Initialize UI
            ticker.getContent();

            // Test actionPerformed from non-EDT thread
            int initialPos = ticker.getPosition();
            Thread t = new Thread(() -> {
                ticker.actionPerformed(0xAA);
            });
            t.start();
            t.join();

            SwingUtilities.invokeAndWait(() -> {});
            assertEquals(0xAA, ticker.getElementValue(initialPos));
            assertEquals((initialPos + 1) % 32, ticker.getPosition());

            // Test activate and stopDevice
            SwingUtilities.invokeAndWait(() -> {
                ticker.activate();
            });
            ticker.stopDevice();
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }

    @Test
    public void testTextPrinterNullSafetyAndGetText() throws Exception {
        BasicComp bcomp = new BasicComp();
        try {
            TextPrinter printer = new TextPrinter(bcomp.getIOCtrls()[5]);

            // Null-safety: before getContent()
            printer.actionPerformed((long) 'Z');
            SwingUtilities.invokeAndWait(() -> {});
            assertEquals("", printer.getText());

            // Initialize UI
            printer.getContent();

            printer.actionPerformed((long) 'H');
            printer.actionPerformed((long) 'i');
            SwingUtilities.invokeAndWait(() -> {});
            assertEquals("Hi", printer.getText());

            // Backspace
            printer.actionPerformed(8L);
            SwingUtilities.invokeAndWait(() -> {});
            assertEquals("H", printer.getText());

            // Clear
            printer.actionPerformed(0L);
            SwingUtilities.invokeAndWait(() -> {});
            assertEquals("", printer.getText());

            // Activate and stop
            SwingUtilities.invokeAndWait(() -> {
                printer.activate();
            });
            printer.stopDevice();
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }

    @Test
    public void testKeyboardInitialization() throws Exception {
        BasicComp bcomp = new BasicComp();
        try {
            Keyboard kbd = new Keyboard(bcomp.getIOCtrls()[8]);
            assertNotNull(kbd.title);
            // Verify getContent() initializes components properly
            assertNotNull(kbd.getContent());
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }
}
