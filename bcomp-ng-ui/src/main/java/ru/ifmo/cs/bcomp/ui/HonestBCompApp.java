package ru.ifmo.cs.bcomp.ui;

import ru.ifmo.cs.bcomp.ui.components.DisplayStyles;

/**
 * Entry point for the "honest" edition of BCompNG: visually matches the
 * original upstream BCompNG 2.45 while retaining non-cheating improvements
 * (performance/preciseDelay, thread safety, macOS UI support, IO scaling,
 * assembler bugfixes/warnings/ORG checks).
 */
public class HonestBCompApp {
    public static void main(String[] args) throws Exception {
        DisplayStyles.setHonestMode(true);
        BCompApp.main(args);
    }
}
