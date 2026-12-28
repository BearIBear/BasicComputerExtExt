package ru.ifmo.cs.bcomp.ui;

import org.junit.After;
import org.junit.Test;
import ru.ifmo.cs.bcomp.BasicComp;
import ru.ifmo.cs.bcomp.Reg;
import ru.ifmo.cs.bcomp.ui.components.AxlView;
import ru.ifmo.cs.bcomp.ui.components.DisplayStyles;
import ru.ifmo.cs.bcomp.ui.components.SimpleAssemblerView;

import javax.swing.*;
import java.awt.*;

import static org.junit.Assert.*;

public class ThemeAndHonestModeTest {

    @After
    public void cleanup() {
        DisplayStyles.clearThemeChangeListeners();
        DisplayStyles.setHonestMode(false);
        DisplayStyles.setDarkTheme(true);
    }

    @Test
    public void testFullModeThemeSwitchWithAxl() throws Exception {
        DisplayStyles.setHonestMode(false);
        DisplayStyles.setDarkTheme(true);
        BasicComp bcomp = new BasicComp();
        try {
            GUI gui = new GUI(bcomp, true);
            gui.init();

            JTabbedPane tabs = findTabbedPane(gui);
            assertNotNull(tabs);
            assertEquals(7, tabs.getTabCount());
            assertTrue(tabs.getComponentAt(2) instanceof AxlView);

            // Switch to light and back to dark without exceptions
            DisplayStyles.setDarkTheme(false);
            assertFalse(DisplayStyles.isDarkTheme());
            assertEquals(Color.BLACK, DisplayStyles.COLOR_TEXT);

            DisplayStyles.setDarkTheme(true);
            assertTrue(DisplayStyles.isDarkTheme());
            assertEquals(Color.WHITE, DisplayStyles.COLOR_TEXT);
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }

    @Test
    public void testHonestModeMatchesOriginal() throws Exception {
        DisplayStyles.setHonestMode(true);
        BasicComp bcomp = new BasicComp();
        try {
            GUI gui = new GUI(bcomp, false);
            gui.init();

            assertFalse(DisplayStyles.isDarkTheme());
            assertTrue(DisplayStyles.isHonestMode());

            JTabbedPane tabs = findTabbedPane(gui);
            assertNotNull(tabs);
            assertEquals(2, tabs.getTabCount());
            assertTrue(tabs.getComponentAt(1) instanceof SimpleAssemblerView);

            // No decoded instruction label above CR in honest mode
            assertNull(gui.getComponentManager().getRegisterView(Reg.CR).getDecodedLabel());
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }

    private static JTabbedPane findTabbedPane(Container c) {
        for (Component comp : c.getComponents()) {
            if (comp instanceof JTabbedPane) {
                return (JTabbedPane) comp;
            }
            if (comp instanceof Container) {
                JTabbedPane found = findTabbedPane((Container) comp);
                if (found != null) return found;
            }
        }
        return null;
    }
}
