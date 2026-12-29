package ru.ifmo.cs.bcomp.ui;

import org.junit.After;
import org.junit.Test;
import ru.ifmo.cs.bcomp.BasicComp;
import ru.ifmo.cs.bcomp.ui.components.BasicView;
import ru.ifmo.cs.bcomp.ui.components.ComponentManager;
import ru.ifmo.cs.bcomp.ui.components.DisplayStyles;
import ru.ifmo.cs.bcomp.ui.io.ThirdIO;
import ru.ifmo.cs.components.Messages;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;

import static org.junit.Assert.*;

public class CrossPlatformSupportTest {

    @After
    public void cleanup() {
        DisplayStyles.clearThemeChangeListeners();
        DisplayStyles.setHonestMode(false);
        DisplayStyles.setDarkTheme(true);
    }

    @Test
    public void testGuiIsJPanelNotApplet() throws Exception {
        BasicComp bcomp = new BasicComp();
        try {
            GUI gui = new GUI(bcomp, false);
            assertTrue(gui instanceof JPanel);
            assertFalse("GUI must not extend JApplet", JApplet.class.isAssignableFrom(GUI.class));
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }

    @Test
    public void testThemeBarPlacementByMode() throws Exception {
        BasicComp fullComp = new BasicComp();
        try {
            DisplayStyles.setHonestMode(false);
            GUI fullGui = new GUI(fullComp, false);
            fullGui.init();
            BorderLayout layout = (BorderLayout) fullGui.getLayout();
            assertTrue("Full mode should have top theme bar inside GUI",
                    layout.getLayoutComponent(BorderLayout.NORTH) instanceof JPanel);
            assertTrue(layout.getLayoutComponent(BorderLayout.CENTER) instanceof JTabbedPane);
        } finally {
            fullComp.getCPU().stopCPU();
        }

        BasicComp honestComp = new BasicComp();
        try {
            DisplayStyles.setHonestMode(true);
            GUI honestGui = new GUI(honestComp, false);
            honestGui.init();
            BorderLayout layout = (BorderLayout) honestGui.getLayout();
            assertNull("Honest mode must not have theme bar",
                    layout.getLayoutComponent(BorderLayout.NORTH));
            assertTrue(layout.getLayoutComponent(BorderLayout.CENTER) instanceof JTabbedPane);
        } finally {
            honestComp.getCPU().stopCPU();
        }
    }

    @Test
    public void testInitLookAndFeelSelectsCrossPlatformMetal() {
        String prev = System.getProperty("swing.defaultlaf");
        try {
            System.clearProperty("swing.defaultlaf");
            DisplayStyles.initLookAndFeel();
            LookAndFeel laf = UIManager.getLookAndFeel();
            assertNotNull(laf);
            assertEquals(UIManager.getCrossPlatformLookAndFeelClassName(), laf.getClass().getName());
        } finally {
            if (prev != null) {
                System.setProperty("swing.defaultlaf", prev);
            }
        }
    }

    @Test
    public void testCrossPlatformFontHelpers() {
        Font uiPlain = DisplayStyles.getUiFont(Font.PLAIN, 14f);
        Font uiBold = DisplayStyles.getUiFont(Font.BOLD, 16f);
        Font mono = DisplayStyles.getMonoFont(Font.PLAIN, 12);

        assertNotNull(uiPlain);
        assertNotNull(uiBold);
        assertNotNull(mono);
        assertEquals(14f, uiPlain.getSize2D(), 0.01f);
        assertEquals(16f, uiBold.getSize2D(), 0.01f);
        assertEquals(12, mono.getSize());
        assertEquals(Font.MONOSPACED, mono.getFamily());
    }

    @Test
    public void testAlternativeDelayHotkeysWithoutFunctionRow() throws Exception {
        BasicComp bcomp = new BasicComp();
        try {
            DisplayStyles.setHonestMode(false);
            GUI gui = new GUI(bcomp, false);
            gui.init();
            ComponentManager cm = gui.getComponentManager();
            cm.setDelay(10);

            JPanel dummy = new JPanel();
            long initial = cm.getDelay();

            cm.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                    0, KeyEvent.VK_OPEN_BRACKET, '['));
            long afterBracketPrev = cm.getDelay();
            assertTrue("Expected '[' to decrease delay from " + initial + ", got " + afterBracketPrev,
                    afterBracketPrev < initial);

            cm.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                    0, KeyEvent.VK_CLOSE_BRACKET, ']'));
            assertEquals("Expected ']' to restore delay", initial, cm.getDelay());

            cm.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                    KeyEvent.CTRL_DOWN_MASK, KeyEvent.VK_MINUS, '-'));
            assertTrue("Expected Ctrl+- to decrease delay", cm.getDelay() < initial);

            cm.keyPressed(new KeyEvent(dummy, KeyEvent.KEY_PRESSED, System.currentTimeMillis(),
                    KeyEvent.CTRL_DOWN_MASK, KeyEvent.VK_EQUALS, '='));
            assertEquals("Expected Ctrl+= to restore delay", initial, cm.getDelay());
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }

    @Test
    public void testHonestModeKeepsButtonBorders() {
        DisplayStyles.setHonestMode(true);
        JButton button = new JButton("Test");
        assertTrue(button.isBorderPainted());
        DisplayStyles.applyButtonTheme(button);
        assertTrue("Honest mode must not strip button borders", button.isBorderPainted());
        DisplayStyles.setCustomButtonStyle(button);
        assertTrue("Honest mode must not strip button borders in setCustomButtonStyle", button.isBorderPainted());
    }

    @Test
    public void testCDev4AvailableInFullAndHonestModes() throws Exception {
        String expectedLabel = Messages.get("gui.dev.label.4");
        for (boolean honest : new boolean[] { false, true }) {
            BasicComp bcomp = new BasicComp();
            try {
                DisplayStyles.setHonestMode(honest);
                GUI gui = new GUI(bcomp, false);
                gui.init();

                JTabbedPane tabs = findFirst(gui, JTabbedPane.class);
                assertNotNull(tabs);
                assertTrue(tabs.getComponentAt(0) instanceof BasicView);

                JToggleButton dev4Btn = findToggleButtonByText((Container) tabs.getComponentAt(0), expectedLabel);
                assertNotNull("Expected CDev-4 button '" + expectedLabel + "' in honest=" + honest, dev4Btn);
                assertTrue("CDev-4 button must have an ItemListener in honest=" + honest,
                        dev4Btn.getItemListeners().length > 0);

                // Ensure ThirdIO wrapper around CDev-4 constructs cleanly
                ThirdIO io4 = new ThirdIO(bcomp.getIOCtrls()[4], "gui.dev.io4");
                assertNotNull(io4);
            } finally {
                bcomp.getCPU().stopCPU();
            }
        }
    }

    private static <T extends Component> T findFirst(Container root, Class<T> type) {
        for (Component c : root.getComponents()) {
            if (type.isInstance(c)) {
                return type.cast(c);
            }
            if (c instanceof Container) {
                T found = findFirst((Container) c, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static JToggleButton findToggleButtonByText(Container root, String text) {
        for (Component c : root.getComponents()) {
            if (c instanceof JToggleButton && text.equals(((JToggleButton) c).getText())) {
                return (JToggleButton) c;
            }
            if (c instanceof Container) {
                JToggleButton found = findToggleButtonByText((Container) c, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
