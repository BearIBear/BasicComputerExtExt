/*
 * $Id$
 */

package ru.ifmo.cs.bcomp.ui;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.Charset;
import java.util.Locale;
import javax.swing.SwingUtilities;
import ru.ifmo.cs.bcomp.BasicComp;
import ru.ifmo.cs.bcomp.ProgramBinary;
import ru.ifmo.cs.bcomp.assembler.AsmNg;
import ru.ifmo.cs.bcomp.assembler.Program;
import ru.ifmo.cs.bcomp.ui.components.DisplayStyles;
import ru.ifmo.cs.components.Messages;

/**
 *
 * @author Dmitry Afanasiev <KOT@MATPOCKuH.Ru>
 */
public class BCompApp {
	public static void main(String[] args) throws Exception {
		applyLocale();
		BasicComp bcomp = new BasicComp();
		String app;
		System.err.println("BCompNG " + bcomp.getVersionFull());

		try {
			app = System.getProperty("mode", "gui");
		} catch (Exception e) {
			app = "gui";
		}

		try {
			String code = System.getProperty("code", null);
			File file = new File(code);
			FileInputStream fin = null;

			try {
				fin = new FileInputStream(file);
				byte content[] = new byte[(int)file.length()];
				fin.read(content);
				code = new String(content, Charset.forName("UTF-8"));
				AsmNg asm = new AsmNg(code);
				Program pobj = asm.compile();
				if (asm.getErrors().isEmpty()) {
					for (String warn : asm.getWarnings())
						System.out.println(warn);
					ProgramBinary prog = new ProgramBinary(pobj.getBinaryFormat());
					bcomp.loadProgram(prog);
				} else {
					for (String warn : asm.getWarnings())
						System.out.println(warn);
					for (String err : asm.getErrors())
						System.out.println(err);
				}
			} finally {
				if (fin != null)
					fin.close();
			}
		} catch (Exception e) { }

		try {
			String debuglevel = System.getProperty("debuglevel", "0");
			bcomp.getCPU().setDebugLevel(Long.parseLong(debuglevel));
		} catch (Exception e) { }

		if (app.equals("decoder")) {
			MicroCodeDecoder mpdecoder = new MicroCodeDecoder(bcomp);
			mpdecoder.decode();
			return;
		}

		bcomp.startTimer();

		if (app.equals("honest")) {
			DisplayStyles.setHonestMode(true);
			launchGuiOnEdt(bcomp, false);
			return;
		}

		if (app.equals("gui") || app.equals("axl")) {
			launchGuiOnEdt(bcomp, app.equals("axl"));
			return;
		}

		if (app.equals("dual") || app.equals("double")) {
			CLI cli = new CLI(bcomp);
			Thread cliThread = new Thread(() -> cli.cli(), "BComp-CLI");
			cliThread.setDaemon(true);
			cliThread.start();

			launchGuiOnEdt(bcomp, false);
			return;
		}

		if (app.equals("cli")) {
			CLI cli = new CLI(bcomp);
			cli.cli();
			return;
		}

		if (app.equals("nightmare")) {
			SwingUtilities.invokeLater(() -> {
				DisplayStyles.initLookAndFeel();
				new Nightmare(bcomp);
			});
			return;
		}

		System.err.println("Invalid mode selected");
	}

	private static void launchGuiOnEdt(BasicComp bcomp, boolean axlEnabled) {
		SwingUtilities.invokeLater(() -> {
			try {
				DisplayStyles.initLookAndFeel();
				GUI gui = new GUI(bcomp, axlEnabled);
				gui.gui();
			} catch (Exception e) {
				e.printStackTrace();
			}
		});
	}

	private static void applyLocale() {
		String lang = System.getProperty("locale");
		if (lang == null || lang.isEmpty()) {
			return;
		}
		Locale locale = Locale.forLanguageTag(lang.replace('_', '-'));
		Locale.setDefault(locale);
		Messages.setLocale(locale);
	}
}
