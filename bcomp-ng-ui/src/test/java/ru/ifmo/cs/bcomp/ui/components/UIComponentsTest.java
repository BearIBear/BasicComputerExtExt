package ru.ifmo.cs.bcomp.ui.components;

import org.junit.Test;
import ru.ifmo.cs.components.Memory;
import ru.ifmo.cs.components.Register;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class UIComponentsTest {

    @Test
    public void testRegisterViewCoalescing() throws Exception {
        Register reg = new Register(16);
        RegisterView rv = new RegisterView(reg);
        rv.setProperties(0, 0, true, false);

        reg.setValue(0x1234);
        rv.setValue(0x1234);

        // Flood with rapid setValue calls from background thread
        Thread t = new Thread(() -> {
            for (int i = 0; i < 500; i++) {
                reg.setValue(i);
                rv.setValue(i);
            }
        });
        t.start();
        t.join();

        // Flush EDT
        SwingUtilities.invokeAndWait(() -> {});

        // Final value should be reflected
        SwingUtilities.invokeAndWait(() -> {
            assertEquals("01F3", rv.value.getText());
        });
    }

    @Test
    public void testMemoryViewCoalescedUpdates() throws Exception {
        Register ar = new Register(11);
        Memory mem = new Memory(16, ar);
        mem.setValue(0x10, 0xABCD);

        MemoryView mv = new MemoryView(mem, 0, 0);

        // Rapid write events on page 0x10
        for (int i = 0; i < 50; i++) {
            mem.setValue(0x10 + (i % 16), 0x1000 + i);
            mv.eventWrite();
        }

        // Flush EDT
        SwingUtilities.invokeAndWait(() -> {});

        // Test page change to 0x100
        mem.setValue(0x100, 0x5555);
        mv.eventWrite();

        SwingUtilities.invokeAndWait(() -> {});
        assertEquals(0x100, mv.getLastPage());
        assertEquals("100", mv.getAddrText(0));
        assertEquals("5555", mv.getValueText(0));
    }

    @Test
    public void testFlagViewCoalescing() throws Exception {
        FlagView flag = new FlagView(0, 0, 25, 25);
        flag.setTitle("C");

        // Rapid updates from background thread
        Thread t = new Thread(() -> {
            for (int i = 0; i < 500; i++) {
                flag.setActive(i % 2 == 1);
            }
        });
        t.start();
        t.join();

        // Flush EDT
        SwingUtilities.invokeAndWait(() -> {});

        // Final state was 499 % 2 == 1 -> true
        assertTrue("FlagView must be active after odd final iteration", flag.isActive());
        assertEquals(DisplayStyles.COLOR_TITLE, flag.getBackground());

        // Set to false and verify
        flag.setActive(false);
        SwingUtilities.invokeAndWait(() -> {});
        assertFalse("FlagView must be inactive", flag.isActive());
        assertEquals(DisplayStyles.COLOR_VALUE, flag.getBackground());
    }

    @Test
    public void testRunningCycleViewCoalescing() throws Exception {
        ru.ifmo.cs.bcomp.BasicComp bcomp = new ru.ifmo.cs.bcomp.BasicComp();
        try {
            RunningCycleView rcv = new RunningCycleView(bcomp.getCPU(), 0, 0);

            // Test rapid updates
            Thread t = new Thread(() -> {
                for (int i = 0; i < 200; i++) {
                    rcv.update();
                    rcv.updateProg(i % 2 == 0);
                }
            });
            t.start();
            t.join();

            // Flush EDT
            SwingUtilities.invokeAndWait(() -> {});

            assertNotNull(rcv.getCurrentCycle());
            assertNotNull(rcv.getLabelForeground(0));
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }
}
