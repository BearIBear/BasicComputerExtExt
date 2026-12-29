/*
 * $Id$
 */

/*
 * $Id: DisplayStyles.java 501 2019-10-11 08:23:26Z MATPOCKuH@mini $
 */

package ru.ifmo.cs.bcomp.ui.components;

import ru.ifmo.cs.components.Utils;

import javax.swing.*;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.io.InputStream;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * @author Dmitry Afanasiev <KOT@MATPOCKuH.Ru>
 */
public class DisplayStyles {
    // Theme palettes
    private static final Color DARK_BG = new Color(30, 39, 46);
    private static final Color DARK_TEXT = Color.WHITE;
    private static final Color DARK_TITLE = new Color(5, 71, 80);
    private static final Color DARK_VALUE = new Color(25, 89, 101);
    private static final Color DARK_GRID = new Color(50, 60, 70);

    private static final Color LIGHT_BG = new Color(200, 221, 242);
    private static final Color LIGHT_TEXT = Color.BLACK;
    private static final Color LIGHT_TITLE = new Color(157, 189, 165);
    private static final Color LIGHT_VALUE = new Color(219, 249, 235);
    private static final Color LIGHT_GRID = new Color(180, 195, 210);

    private static volatile boolean darkTheme = !"light".equalsIgnoreCase(System.getProperty("theme", "dark"));
    private static volatile boolean honestMode = false;
    private static final CopyOnWriteArrayList<Runnable> themeListeners = new CopyOnWriteArrayList<Runnable>();

    public static Color COLOR_BACKGROUND_STYLE = DARK_BG;
    private static final FontRenderContext fr = new FontRenderContext(null, true, true);

    // Fonts
    private static Font fontPlain;
    private static Font fontBold;

    static {
        try {
            ClassLoader cl = DisplayStyles.class.getClassLoader();
            try (InputStream plainIn = cl.getResourceAsStream("Roboto-Regular.ttf");
                 InputStream boldIn = cl.getResourceAsStream("Roboto-Medium.ttf")) {
                fontPlain = Font.createFont(Font.TRUETYPE_FONT, plainIn);
                fontBold = Font.createFont(Font.TRUETYPE_FONT, boldIn);
            }
            try {
                GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
                ge.registerFont(fontPlain);
                ge.registerFont(fontBold);
            } catch (Throwable ignored) {
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            fontPlain = new Font(Font.MONOSPACED, Font.PLAIN, 24);
            fontBold = new Font(Font.MONOSPACED, Font.BOLD, 24);
        }
    }

    public static Font getUiFont(int style, float size) {
        Font base = (style & Font.BOLD) != 0 ? fontBold : fontPlain;
        return base.deriveFont(style, size);
    }

    public static Font getMonoFont(int style, int size) {
        return new Font(Font.MONOSPACED, style, size);
    }

    //public static final Font FONT_COURIER_PLAIN_12 = new Font("Courier New", Font.PLAIN, 12);
    public static final Font FONT_COURIER_PLAIN_12 = fontPlain.deriveFont(12f);


    //public static final Font FONT_COURIER_PLAIN_16 = new Font("Courier New", Font.PLAIN, 16);
//    public static final Font FONT_COURIER_BOLD_18 = new Font("Courier New", Font.BOLD, 18);
    public static final Font FONT_COURIER_BOLD_18 = fontBold.deriveFont(18f);

    //    public static final Font FONT_COURIER_BOLD_21 = new Font("Courier New", Font.BOLD, 21);
    public static final Font FONT_COURIER_BOLD_21 = fontBold.deriveFont(21f);

    //    public static final Font FONT_COURIER_BOLD_25 = new Font("Courier New", Font.BOLD, 25);
    public static final Font FONT_COURIER_BOLD_25 = fontBold.deriveFont(25f);
    // public static final int FONT_COURIER_BOLD_25_WIDTH =
    //   (int) Math.round(FONT_COURIER_BOLD_25.getStringBounds("0", fr).getWidth());
    public static final int FONT_COURIER_BOLD_21_WIDTH =
            (int) Math.round(FONT_COURIER_BOLD_21.getStringBounds("0", fr).getWidth());
    //    public static final Font FONT_COURIER_BOLD_45 = new Font("Courier New", Font.BOLD, 45);
    public static final Font FONT_COURIER_BOLD_45 = fontBold.deriveFont(45f);

    // Colors (mutable for runtime theme switching)
    public static Color COLOR_TEXT = DARK_TEXT;
    public static final Color COLOR_ACTIVE = Color.RED;
    public static final Color COLOR_BUS = Color.GRAY;
    public static Color COLOR_TITLE = DARK_TITLE;
    public static Color COLOR_VALUE = DARK_VALUE;
    public static Color COLOR_GRID = DARK_GRID;
    public static final Color COLOR_INPUT_TITLE = new Color(157 + 50, 189 + 50, 165 + 50);
    public static final Color COLOR_ACTIVE_INPUT = new Color(192, 0, 0);
    public static Color COLOR_BACKGROUND = DARK_BG;
    public static final String COLOR_ACTIVE_BIT = "<font color=\"#FF0000\">";
    public static final String COLOR_END = "</font>";
    public static final String HTML = "<html>";
    public static final String HTML_END = "</html>";

    static {
        applyPalette(darkTheme);
    }

    private static void applyPalette(boolean dark) {
        if (dark) {
            COLOR_BACKGROUND_STYLE = DARK_BG;
            COLOR_BACKGROUND = DARK_BG;
            COLOR_TEXT = DARK_TEXT;
            COLOR_TITLE = DARK_TITLE;
            COLOR_VALUE = DARK_VALUE;
            COLOR_GRID = DARK_GRID;
        } else {
            COLOR_BACKGROUND_STYLE = LIGHT_BG;
            COLOR_BACKGROUND = LIGHT_BG;
            COLOR_TEXT = LIGHT_TEXT;
            COLOR_TITLE = LIGHT_TITLE;
            COLOR_VALUE = LIGHT_VALUE;
            COLOR_GRID = LIGHT_GRID;
        }
    }

    public static boolean isDarkTheme() {
        return darkTheme;
    }

    public static void setDarkTheme(boolean dark) {
        darkTheme = dark;
        applyPalette(dark);
        Runnable notify = () -> {
            for (Runnable r : themeListeners) {
                try {
                    r.run();
                } catch (Exception ignored) {
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            notify.run();
        } else {
            SwingUtilities.invokeLater(notify);
        }
    }

    public static void addThemeChangeListener(Runnable listener) {
        if (listener != null) {
            themeListeners.add(listener);
        }
    }

    public static void clearThemeChangeListeners() {
        themeListeners.clear();
    }

    public static boolean isHonestMode() {
        return honestMode;
    }

    public static void setHonestMode(boolean honest) {
        honestMode = honest;
        if (honest) {
            darkTheme = false;
            applyPalette(false);
        }
    }

    public static boolean isMac() {
        return System.getProperty("os.name", "").toLowerCase().contains("mac");
    }

    public static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    public static boolean isAquaLaf() {
        LookAndFeel laf = UIManager.getLookAndFeel();
        if (laf == null || laf.getID() == null) {
            return false;
        }
        return laf.getID().toLowerCase().contains("aqua");
    }

    public static boolean isMenuShortcutDown(java.awt.event.KeyEvent e) {
        return e.isControlDown() || (isMac() && e.isMetaDown());
    }

    public static void initLookAndFeel() {
        if (System.getProperty("swing.defaultlaf") != null) {
            return;
        }
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
    }

    public static Dimension getPaneSize() {
        if (honestMode) {
            int w = 5 * REG_11_WIDTH < 900 ? 900 : 5 * REG_11_WIDTH;
            return new Dimension(w, 580);
        }
        return PANE_SIZE;
    }

    // XXX: Need to rename and reorder all consts
    // Coordinates and dimentions

    public static final int PANE_HEIGHT =660;

    // Memory cell height
    public static final int CELL_HEIGHT = 25;
    public static final int REG_HEIGHT =  CELL_HEIGHT + 3;
    // Basic view
    public static final int REG_TITLE_WIDTH = 25;
    private static final int REG_1_WIDTH = 2 * FONT_COURIER_BOLD_21_WIDTH + 2;
    private static final int REG_3_WIDTH = 4 * FONT_COURIER_BOLD_21_WIDTH + 2;
    private static final int REG_4_WIDTH = 5 * FONT_COURIER_BOLD_21_WIDTH + 2;
    private static final int REG_5_WIDTH = 6 * FONT_COURIER_BOLD_21_WIDTH + 2;
    public static final int REG_8_WIDTH = (Utils.getBinaryWidth(8) + 1) * FONT_COURIER_BOLD_21_WIDTH + 2;
    public static final int REG_9_WIDTH = (Utils.getBinaryWidth(9) + 1) * FONT_COURIER_BOLD_21_WIDTH + REG_TITLE_WIDTH + 2;
    public static final int REG_11_WIDTH = (Utils.getBinaryWidth(11) + 1) * FONT_COURIER_BOLD_21_WIDTH + REG_TITLE_WIDTH + 2;
    public static final int REG_16_WIDTH = (Utils.getBinaryWidth(16) + 1) * FONT_COURIER_BOLD_21_WIDTH + REG_TITLE_WIDTH + 2;
    private static final int REG_16_HALF = REG_16_WIDTH / 2;
    private static final int REG_HEIGHT_HALF = CELL_HEIGHT + 1;
    // Bus width
    public static final int BUS_WIDTH = 4;
    public static final int ELEMENT_DELIM = 4 * BUS_WIDTH;
    private static final int ARROW = BUS_WIDTH * 3 + 1;
    // Buttons coordinates
    public static final int BUTTONS_HEIGHT = 50;
    public static final int BUTTONS_SPACE = 2;
    public static final int BUTTONS_Y = PANE_HEIGHT - BUTTONS_HEIGHT;
    // Keyboards register
    public static final int REG_KEY_X = 8;
    public static final int REG_KEY_Y = BUTTONS_Y - REG_HEIGHT - ELEMENT_DELIM;
    public static final int ACTIVE_BIT_X = REG_KEY_X + REG_16_WIDTH + ELEMENT_DELIM;

    // ALU: Left input buses
    public static final int BUS_LEFT_INPUT_X1 = REG_KEY_X + REG_16_HALF;
    public static final int BUS_KEY_ALU = REG_KEY_Y - BUS_WIDTH - 1;
    // Accum
    public static final int REG_C_X_BV = BUS_LEFT_INPUT_X1 + 5 * BUS_WIDTH + 1;
    public static final int REG_ACCUM_X_BV = REG_C_X_BV + REG_1_WIDTH - 1;
    public static final int REG_ACCUM_Y_BV = BUS_KEY_ALU - ELEMENT_DELIM - REG_HEIGHT + 5;
    // From ALU
    public static final int FROM_ALU_X = REG_ACCUM_X_BV + 61;
    public static final int TO_ACCUM_Y = REG_ACCUM_Y_BV - 3 * BUS_WIDTH - 2;
    public static final int FROM_ALU_Y1 = TO_ACCUM_Y - 2 * BUS_WIDTH + 1;
    public static final int FROM_ALU_Y = FROM_ALU_Y1 - 4 * BUS_WIDTH;
    // ALU
    public static final int ALU_WIDTH = 181;
    public static final int ALU_HEIGHT = 80;
    public static final int ALU_Y = FROM_ALU_Y - ALU_HEIGHT - BUS_WIDTH;
    public static final int BUS_LEFT_INPUT_X = BUS_LEFT_INPUT_X1 + ALU_WIDTH / 3 + 1;
    public static final int BUS_LEFT_INPUT_DOWN = ALU_Y - ARROW - 1;
    public static final int BUS_LEFT_INPUT_UP = BUS_LEFT_INPUT_DOWN - 2 * BUS_WIDTH + 1;
    public static final int BUS_FROM_ACCUM_X = REG_C_X_BV - BUS_WIDTH - 1;
    public static final int BUS_FROM_ACCUM_Y = REG_ACCUM_Y_BV + REG_HEIGHT_HALF;
    public static final int REG_IP_X_BV = REG_ACCUM_X_BV + 6 * FONT_COURIER_BOLD_21_WIDTH;
    public static final int REG_IP_Y_BV = BUS_LEFT_INPUT_UP - ELEMENT_DELIM - REG_HEIGHT;
    public static final int BUS_FROM_IP_X = REG_IP_X_BV - BUS_WIDTH - 1;
    public static final int BUS_FROM_IP_Y = REG_IP_Y_BV + REG_HEIGHT_HALF;
    public static final int BUS_RIGHT_X1 = BUS_FROM_IP_X - ELEMENT_DELIM;
    public static final int BUS_RIGHT_X = REG_C_X_BV + ALU_WIDTH - ALU_WIDTH / 4 + 2;
    public static final int REG_DATA_Y_BV = REG_IP_Y_BV - ELEMENT_DELIM - REG_HEIGHT;
    public static final int BUS_FROM_DATA_Y = REG_IP_Y_BV - ELEMENT_DELIM + BUS_WIDTH;
    public static final int BUS_TO_DATA_Y = REG_DATA_Y_BV + REG_HEIGHT_HALF;
    public static final int BUS_RIGHT_TO_X = REG_ACCUM_X_BV + REG_16_WIDTH + ELEMENT_DELIM + BUS_WIDTH;
    public static final int REG_ADDR_Y_BV = REG_DATA_Y_BV - ELEMENT_DELIM - REG_HEIGHT;
    public static final int BUS_TO_ADDR_Y = REG_ADDR_Y_BV + REG_HEIGHT_HALF;
    public static final int BUS_TO_ADDR_X = REG_ACCUM_X_BV + REG_11_WIDTH + ARROW;
    public static final int REG_INSTR_X_BV = BUS_RIGHT_TO_X + BUS_WIDTH + ELEMENT_DELIM + 1;
    public static final int BUS_TO_INSTR_X = REG_INSTR_X_BV - ARROW - 1;
    public static final int BUS_TO_DATA_X = REG_ACCUM_X_BV + REG_16_WIDTH + ARROW;
    public static final int BUS_FROM_INSTR_Y = REG_ADDR_Y_BV + REG_HEIGHT + BUS_WIDTH;
    public static final int BUS_FROM_INSTR_X = REG_INSTR_X_BV + 2 * ELEMENT_DELIM + BUS_WIDTH;
    public static final int MEM_X = 1;
    public static final int MEM_Y = 1;
    public static final int MEM_WIDTH = 9 * FONT_COURIER_BOLD_21_WIDTH + 3;
    public static final int BUS_ADDR_X1 = REG_ACCUM_X_BV - BUS_WIDTH - 1;
    public static final int BUS_ADDR_X2 = MEM_X + MEM_WIDTH + ARROW;
    public static final int BUS_READ_Y = REG_DATA_Y_BV + CELL_HEIGHT / 2 + 1;
    public static final int BUS_WRITE_Y = BUS_READ_Y + REG_HEIGHT_HALF;
    public static final int BUS_READ_X1 = REG_ACCUM_X_BV - ARROW - 1;
    public static final int BUS_READ_X2 = MEM_X + MEM_WIDTH + BUS_WIDTH;
    public static final int CYCLEVIEW_Y = BUS_LEFT_INPUT_UP + BUS_WIDTH + ELEMENT_DELIM + 1;
    public static final int BUS_INSTR_TO_CU_X = REG_INSTR_X_BV + REG_16_HALF;
    public static final int BUS_INSTR_TO_CU_Y = CYCLEVIEW_Y - ARROW - 1;

    // Frame dimentions
    public static final int PANE_WIDTH = 5*REG_11_WIDTH<900?900+200:5*REG_11_WIDTH+200;
    public static final Dimension PANE_SIZE = new Dimension(PANE_WIDTH, PANE_HEIGHT);

    // IO view
    private static final int REGS_RIGHT_X = MEM_X + MEM_WIDTH + REG_8_WIDTH + ELEMENT_DELIM - 1;
    public static final int CU_X_IO = REGS_RIGHT_X - REG_8_WIDTH;
    public static final int REG_ACC_X_IO = CU_X_IO + REG_1_WIDTH - 1;
    public static final int CU_Y_IO = MEM_Y + ELEMENT_DELIM;
    public static final int REG_ADDR_Y_IO = CU_Y_IO + REG_HEIGHT + ELEMENT_DELIM;
    public static final int REG_IP_Y_IO = REG_ADDR_Y_IO + REG_HEIGHT + ELEMENT_DELIM;
    public static final int REG_DATA_Y_IO = REG_IP_Y_IO + REG_HEIGHT + ELEMENT_DELIM;
    public static final int REG_INSTR_Y_IO = REG_DATA_Y_IO + REG_HEIGHT + ELEMENT_DELIM;
    public static final int REG_ACCUM_Y_IO = REG_INSTR_Y_IO + REG_HEIGHT + ELEMENT_DELIM;
    public static final int IO_DELIM = REG_8_WIDTH + ELEMENT_DELIM;
    public static final int IO_X = REG_INSTR_X_BV + REG_16_WIDTH - REG_8_WIDTH - 2 * IO_DELIM;
    public static final int FLAG_WIDTH = 100;
    public static final int FLAG_OFFSET = (REG_8_WIDTH - FLAG_WIDTH) / 2;
    public static final int BUS_INTR_Y = CU_Y_IO + CELL_HEIGHT / 2 + 1;
    public static final int LABEL_INTR_Y = BUS_INTR_Y - ELEMENT_DELIM - 2 * BUS_WIDTH;
    public static final int BUS_INTR_LEFT_X = REGS_RIGHT_X + ARROW;
    public static final int IO1_CENTER = IO_X + REG_8_WIDTH / 2;
    public static final int IO2_CENTER = IO1_CENTER + IO_DELIM;
    public static final int IO3_CENTER = IO2_CENTER + IO_DELIM;
    public static final int BUS_INTR_Y1 = BUS_INTR_Y + ELEMENT_DELIM;
    public static final int FLAG_Y = BUS_INTR_Y1 + BUS_WIDTH + 1;
    public static final int BUS_TSF_X1 = IO_X - ELEMENT_DELIM - BUS_WIDTH - 1 + FLAG_OFFSET;
    public static final int BUS_TSF_Y2 = FLAG_Y + CELL_HEIGHT + BUS_WIDTH;
    public static final int BUS_TSF_Y = BUS_TSF_Y2 + ELEMENT_DELIM;
    public static final int BUS_TSF_Y1 = CU_Y_IO + REG_HEIGHT + ARROW - 1;
    public static final int BUS_TSF_X = CU_X_IO + REG_8_WIDTH - ELEMENT_DELIM - 1;
    public static final int LABEL_TSF_Y = BUS_TSF_Y + 2 * BUS_WIDTH;
    // XXX: Hardcoded const for IO address buses
    public static final int LABEL_ADDR_Y = LABEL_TSF_Y + ELEMENT_DELIM + 4;
    public static final int BUS_IO_ADDR_Y = LABEL_ADDR_Y + ELEMENT_DELIM + BUS_WIDTH + 1;
    public static final int DECODER_Y = BUS_IO_ADDR_Y + ELEMENT_DELIM + BUS_WIDTH + 1;
    public static final int BUS_IO_ADDR_Y1 = DECODER_Y - ARROW - 1;
    public static final int BUS_IO_ADDR_Y2 = REG_DATA_Y_IO + CELL_HEIGHT / 2 + 1;
    public static final int BUS_IO_ADDR_X = CU_X_IO + REG_4_WIDTH + BUS_WIDTH;
    private static final int DECODER_HEIGHT = 3 * CELL_HEIGHT + 2;
    public static final int BUS_IO_REQ_Y = DECODER_Y + DECODER_HEIGHT + ELEMENT_DELIM + BUS_WIDTH;
    public static final int BUS_IO_REQ_Y1 = DECODER_Y + DECODER_HEIGHT + ARROW;
    public static final int LABEL_REQ_Y = BUS_IO_REQ_Y + 2 * BUS_WIDTH;
    public static final int LABEL_IN_Y = LABEL_REQ_Y + ELEMENT_DELIM;
    public static final int BUS_IN_Y = LABEL_IN_Y + ELEMENT_DELIM + BUS_WIDTH + 1;
    public static final int IO_DATA_Y = BUS_IN_Y + BUS_WIDTH + ELEMENT_DELIM;
    public static final int BUS_IN_Y1 = REG_ACCUM_Y_IO + CELL_HEIGHT / 2 + 1;
    public static final int BUS_IN_Y2 = IO_DATA_Y - BUS_WIDTH - 1;
    public static final int BUS_IN_X = REG_ACC_X_IO + REG_4_WIDTH + ARROW;
    public static final int BUS_OUT_Y = BUS_IN_Y1 + REG_HEIGHT_HALF;
    public static final int BUS_OUT_Y2 = IO_DATA_Y + REG_HEIGHT + ARROW;
    public static final int BUS_OUT_X = REG_ACC_X_IO + REG_4_WIDTH + BUS_WIDTH;
    public static final int LABEL_OUT_Y = BUS_OUT_Y + 2 * BUS_WIDTH;

    // MPView
    // XXX: Hardcode
    private static final int MP_REGS_WIDTH = REG_4_WIDTH + ELEMENT_DELIM + REG_5_WIDTH;
    public static final int ALU_X_MP = CU_X_IO + (MP_REGS_WIDTH - ALU_WIDTH) / 2;
    public static final int REG_ACC_Y_MP = REG_IP_Y_IO + ALU_HEIGHT + ELEMENT_DELIM;
    public static final int REG_STATE_Y_MP = REG_ACC_Y_MP + REG_HEIGHT + ELEMENT_DELIM;
    private static final int REG_RIGHT_X_MP = CU_X_IO + MP_REGS_WIDTH;
    public static final int REG_IP_X_MP = REG_RIGHT_X_MP - REG_3_WIDTH;
    public static final int REG_INSTR_X_MP = REG_RIGHT_X_MP - REG_4_WIDTH;
    public static final int REG_BUF_X_MP = REG_RIGHT_X_MP - REG_5_WIDTH;
    public static final int REG_STATE_X = CU_X_IO + (MP_REGS_WIDTH - REG_9_WIDTH) / 2;
    private static final int LEFT_X = IO_X + 3 * IO_DELIM - 1;
    public static final int MICROMEM_X = LEFT_X - MEM_WIDTH;

    // Assembler view
    public static final int TEXTAREA_X = 1;
    public static final int TEXTAREA_Y = 1;
    public static final int TEXTAREA_WIDTH = 600;
    public static final int TEXTAREA_HEIGHT = PANE_HEIGHT - 2;

    // Failed MVC
    public static final int MEME_WIDTH = 124;


    public static void setCustomButtonStyle(javax.swing.AbstractButton button) {
        if (honestMode) {
            if (isAquaLaf()) {
                button.putClientProperty("JButton.buttonType", "square");
            }
            return;
        }
        if (isAquaLaf()) {
            button.setBorderPainted(false);
            button.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
            button.putClientProperty("JButton.buttonType", "square");
        }
        button.setOpaque(true);
    }

    public static void applyButtonTheme(javax.swing.AbstractButton button) {
        if (honestMode) {
            if (isAquaLaf()) {
                button.putClientProperty("JButton.buttonType", "square");
            }
            return;
        }
        if (darkTheme) {
            button.setBackground(COLOR_VALUE);
            button.setForeground(COLOR_TEXT);
            button.setOpaque(true);
        } else {
            button.setBackground(null);
            button.setForeground(COLOR_TEXT);
            button.setOpaque(false);
        }
        if (isAquaLaf()) {
            button.setBorderPainted(false);
            button.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
            button.putClientProperty("JButton.buttonType", "square");
            button.setOpaque(darkTheme);
        }
    }

    public static Color getPanelBackground() {
        return honestMode ? null : (darkTheme ? COLOR_BACKGROUND : null);
    }

    public static void setGraphics(Graphics g, Component parent){
        g.setColor(COLOR_BACKGROUND_STYLE);
        g.fillRect(0, 0, parent.getWidth(), parent.getHeight());
    }
}
