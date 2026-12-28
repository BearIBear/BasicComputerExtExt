/*
 * $Id$
 */

package ru.ifmo.cs.bcomp.ui.io;

import ru.ifmo.cs.bcomp.IOCtrl;

import javax.swing.*;
import java.awt.*;
import ru.ifmo.cs.components.Messages;

/**
 *
 * @author Dmitry Afanasiev <KOT@MATPOCKuH.Ru>
 */
public abstract class IODevice {
	protected final IOCtrl ioctrl;
	protected final String title;
	private JFrame frame = null;
	public IODevice(final IOCtrl ioctrl, final String titleKey) {
		this.ioctrl = ioctrl;
		if (ru.ifmo.cs.bcomp.ui.components.DisplayStyles.isHonestMode()) {
			String origKey = titleKey + ".orig";
			String origVal = Messages.get(origKey);
			this.title = origVal.equals(origKey) ? Messages.get(titleKey) : origVal;
		} else {
			this.title = Messages.get(titleKey);
		}
	}

	protected abstract Component getContent();

	public void activate() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::activate);
			return;
		}

		if (frame == null) {
			frame = new JFrame(title);
			frame.add(getContent());
			frame.pack();
			frame.setMinimumSize(new Dimension(560,170));
		}

		frame.setVisible(true);
		frame.requestFocus();
	}

	public JFrame getFrame() {
		return frame;
	}
}