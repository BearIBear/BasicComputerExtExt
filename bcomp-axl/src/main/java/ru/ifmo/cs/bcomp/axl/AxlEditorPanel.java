package ru.ifmo.cs.bcomp.axl;

import ru.ifmo.cs.bcomp.assembler.AsmNg;
import ru.ifmo.cs.bcomp.assembler.Program;
import ru.ifmo.cs.components.Messages;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.Element;
import javax.swing.text.JTextComponent;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AxlEditorPanel extends JPanel {

    private static final Set<String> KEYWORDS = new HashSet<String>();
    private static final Set<String> TYPES = new HashSet<String>();

    static {
        String[] kw = {"if", "else", "while", "do", "for", "return", "break", "continue", "goto", "org", "word"};
        for (String s : kw) {
            KEYWORDS.add(s);
        }
        String[] ty = {"int", "uint", "char", "long", "void"};
        for (String s : ty) {
            TYPES.add(s);
        }
    }

    private static final String SAMPLE =
            "int result;\n\n"
            + "int fact(int n) {\n"
            + "    if (n <= 1) return 1;\n"
            + "    return n * fact(n - 1);\n"
            + "}\n\n"
            + "void main() {\n"
            + "    result = fact(5);\n"
            + "    halt();\n"
            + "}\n";

    private final JTextPane editor;
    private final JTextArea output;
    private final JToolBar bar;
    private final JButton compile;
    private final JButton load;
    private final JScrollPane editorScroll;
    private final JScrollPane outputScroll;
    private final LineNumberView lineNumberView;
    private final JSplitPane split;
    private final javax.swing.border.TitledBorder srcBorder;
    private final javax.swing.border.TitledBorder outBorder;
    private final SimpleAttributeSet stDefault = new SimpleAttributeSet();
    private final SimpleAttributeSet stKeyword = new SimpleAttributeSet();
    private final SimpleAttributeSet stType = new SimpleAttributeSet();
    private final SimpleAttributeSet stIntrinsic = new SimpleAttributeSet();
    private final SimpleAttributeSet stNumber = new SimpleAttributeSet();
    private final SimpleAttributeSet stComment = new SimpleAttributeSet();
    private boolean highlighting = false;

    public AxlEditorPanel(final AxlLoadHandler handler) {
        super(new BorderLayout());

        Font mono = new Font(Font.MONOSPACED, Font.PLAIN, 16);

        editor = new JTextPane();
        editor.setFont(mono);
        editor.setText(SAMPLE);
        installAutoIndent(editor);

        output = new JTextArea();
        output.setFont(mono);
        output.setEditable(false);

        bar = new JToolBar();
        bar.setFloatable(false);
        compile = new JButton(Messages.get("gui.axl.btn.compile"));
        load = new JButton(Messages.get("gui.axl.btn.load"));
        compile.setFocusable(false);
        load.setFocusable(false);
        bar.add(compile);
        bar.add(load);

        editorScroll = new JScrollPane(editor);
        lineNumberView = new LineNumberView(editor);
        editorScroll.setRowHeaderView(lineNumberView);
        srcBorder = BorderFactory.createTitledBorder(Messages.get("gui.axl.src.title"));
        editorScroll.setBorder(srcBorder);
        outputScroll = new JScrollPane(output);
        outBorder = BorderFactory.createTitledBorder(Messages.get("gui.axl.out.title"));
        outputScroll.setBorder(outBorder);

        split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, editorScroll, outputScroll);
        split.setResizeWeight(0.6);
        split.setDividerSize(6);

        add(bar, BorderLayout.PAGE_START);
        add(split, BorderLayout.CENTER);

        editor.getStyledDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                scheduleHighlight();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                scheduleHighlight();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });

        compile.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                doCompile(false, handler);
            }
        });
        load.addActionListener(new java.awt.event.ActionListener() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                doCompile(true, handler);
            }
        });

        applyTheme(false);
    }

    public void applyTheme(boolean dark) {
        LookAndFeel laf = UIManager.getLookAndFeel();
        boolean isAqua = laf != null && laf.getID() != null && laf.getID().toLowerCase().contains("aqua");
        if (dark) {
            Color bg = new Color(30, 39, 46);
            Color panelBg = new Color(30, 39, 46);
            Color gutterBg = new Color(38, 50, 56);
            Color gutterFg = new Color(144, 164, 174);
            Color borderLine = new Color(69, 90, 100);
            Color btnBg = new Color(25, 89, 101);
            Color fg = new Color(0xE0E6ED);

            StyleConstants.setForeground(stDefault, fg);
            StyleConstants.setForeground(stKeyword, new Color(0x82AAFF));
            StyleConstants.setBold(stKeyword, true);
            StyleConstants.setForeground(stType, new Color(0x55EFC4));
            StyleConstants.setBold(stType, true);
            StyleConstants.setForeground(stIntrinsic, new Color(0xC792EA));
            StyleConstants.setForeground(stNumber, new Color(0xFFEAA7));
            StyleConstants.setForeground(stComment, new Color(0x7F8C8D));
            StyleConstants.setItalic(stComment, true);

            setBackground(panelBg);
            bar.setBackground(panelBg);
            bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, borderLine));
            split.setBackground(panelBg);
            editor.setBackground(bg);
            editor.setForeground(fg);
            editor.setCaretColor(Color.WHITE);
            output.setBackground(bg);
            output.setForeground(fg);
            output.setCaretColor(Color.WHITE);
            editorScroll.setBackground(panelBg);
            editorScroll.getViewport().setBackground(bg);
            outputScroll.setBackground(panelBg);
            outputScroll.getViewport().setBackground(bg);
            srcBorder.setBorder(BorderFactory.createLineBorder(borderLine));
            srcBorder.setTitleColor(Color.WHITE);
            outBorder.setBorder(BorderFactory.createLineBorder(borderLine));
            outBorder.setTitleColor(Color.WHITE);
            lineNumberView.setColors(gutterBg, gutterFg);

            styleButton(compile, btnBg, Color.WHITE, true, isAqua);
            styleButton(load, btnBg, Color.WHITE, true, isAqua);
        } else {
            StyleConstants.setForeground(stDefault, new Color(0x1A1A1A));
            StyleConstants.setForeground(stKeyword, new Color(0x0033B3));
            StyleConstants.setBold(stKeyword, true);
            StyleConstants.setForeground(stType, new Color(0x008080));
            StyleConstants.setBold(stType, true);
            StyleConstants.setForeground(stIntrinsic, new Color(0x7A3E9D));
            StyleConstants.setForeground(stNumber, new Color(0xB5651D));
            StyleConstants.setForeground(stComment, new Color(0x008000));
            StyleConstants.setItalic(stComment, true);

            setBackground(null);
            bar.setBackground(null);
            bar.setBorder(BorderFactory.createEmptyBorder());
            split.setBackground(null);
            editor.setBackground(Color.WHITE);
            editor.setForeground(new Color(0x1A1A1A));
            editor.setCaretColor(Color.BLACK);
            output.setBackground(Color.WHITE);
            output.setForeground(new Color(0x1A1A1A));
            output.setCaretColor(Color.BLACK);
            editorScroll.setBackground(null);
            editorScroll.getViewport().setBackground(Color.WHITE);
            outputScroll.setBackground(null);
            outputScroll.getViewport().setBackground(Color.WHITE);
            srcBorder.setBorder(BorderFactory.createEtchedBorder());
            srcBorder.setTitleColor(Color.BLACK);
            outBorder.setBorder(BorderFactory.createEtchedBorder());
            outBorder.setTitleColor(Color.BLACK);
            lineNumberView.setColors(new Color(0xF0F0F0), new Color(0x808080));

            styleButton(compile, null, Color.BLACK, false, isAqua);
            styleButton(load, null, Color.BLACK, false, isAqua);
        }
        scheduleHighlight();
        repaint();
    }

    private static void styleButton(JButton b, Color bg, Color fg, boolean dark, boolean isAqua) {
        b.setBackground(bg);
        b.setForeground(fg);
        if (isAqua) {
            b.setBorderPainted(false);
            b.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
            b.putClientProperty("JButton.buttonType", "square");
            b.setOpaque(dark);
        } else {
            b.setOpaque(dark);
        }
    }

    public void focusEditor() {
        editor.requestFocusInWindow();
    }

    private void installAutoIndent(final JTextPane pane) {
        pane.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "axlNewline");
        pane.getActionMap().put("axlNewline", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    int pos = pane.getCaretPosition();
                    Document doc = pane.getDocument();
                    Element root = doc.getDefaultRootElement();
                    int line = root.getElementIndex(pos);
                    int start = root.getElement(line).getStartOffset();
                    String prefix = doc.getText(start, pos - start);
                    StringBuilder indent = new StringBuilder();
                    for (int i = 0; i < prefix.length(); i++) {
                        char c = prefix.charAt(i);
                        if (c == ' ' || c == '\t') {
                            indent.append(c);
                        } else {
                            break;
                        }
                    }
                    String add = "\n" + indent;
                    if (prefix.trim().endsWith("{")) {
                        add += "    ";
                    }
                    pane.replaceSelection(add);
                } catch (BadLocationException ex) {
                    pane.replaceSelection("\n");
                }
            }
        });
    }

    private static final class LineNumberView extends JComponent {

        private final JTextComponent text;
        private Color back = new Color(0xF0F0F0);
        private Color fore = new Color(0x808080);

        void setColors(Color back, Color fore) {
            this.back = back;
            this.fore = fore;
            repaint();
        }

        LineNumberView(JTextComponent text) {
            this.text = text;
            setFont(text.getFont());
            text.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    refresh();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    refresh();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                }
            });
        }

        private void refresh() {
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            int lines = text.getDocument().getDefaultRootElement().getElementCount();
            int digits = Math.max(3, String.valueOf(lines).length());
            FontMetrics fm = getFontMetrics(getFont());
            int w = fm.charWidth('0') * digits + 12;
            return new Dimension(w, Math.max(text.getHeight(), 1));
        }

        @Override
        @SuppressWarnings("deprecation")
        protected void paintComponent(Graphics g) {
            Rectangle clip = g.getClipBounds();
            g.setColor(back);
            g.fillRect(clip.x, clip.y, clip.width, clip.height);
            g.setColor(fore);
            g.setFont(getFont());
            FontMetrics fm = getFontMetrics(getFont());
            Element root = text.getDocument().getDefaultRootElement();
            int n = root.getElementCount();
            int width = getWidth();
            for (int i = 0; i < n; i++) {
                int off = root.getElement(i).getStartOffset();
                try {
                    Rectangle r = text.modelToView(off);
                    if (r == null) {
                        continue;
                    }
                    String num = String.valueOf(i + 1);
                    int x = width - 6 - fm.stringWidth(num);
                    int y = r.y + fm.getAscent();
                    g.drawString(num, x, y);
                } catch (BadLocationException ex) {
                    return;
                }
            }
        }
    }

    private void doCompile(boolean load, AxlLoadHandler handler) {
        String src = editor.getText();
        AxlCompiler cc = new AxlCompiler();
        String asm = cc.compile(src);
        if (asm == null) {
            StringBuilder sb = new StringBuilder();
            appendCommented(sb, Messages.get("gui.axl.err.compiler"));
            for (String err : cc.getErrors()) {
                appendCommented(sb, err);
            }
            output.setText(sb.toString());
            return;
        }
        AsmNg assembler = new AsmNg(asm);
        Program prog = assembler.compile();
        StringBuilder sb = new StringBuilder();
        if (!assembler.getErrors().isEmpty()) {
            appendCommented(sb, Messages.get("gui.axl.err.assembler"));
            for (String err : assembler.getErrors()) {
                appendCommented(sb, err);
            }
            sb.append("\n");
            sb.append(asm);
            output.setText(sb.toString());
            return;
        }
        if (load && prog != null && handler != null) {
            List<Integer> bin = prog.getBinaryFormat();
            handler.loadBinary(bin);
            appendCommented(sb, Messages.format("gui.axl.loaded",
                    Integer.toHexString(prog.start_address), prog.binary.size()));
            sb.append("\n");
        }
        sb.append(asm);
        output.setText(sb.toString());
    }

    // Service messages share the output pane with the generated assembler, so each
    // line is prefixed with the assembler comment marker ';'. That keeps the whole
    // pane valid assembler when copied verbatim into the Assembler tab.
    private static void appendCommented(StringBuilder sb, String text) {
        for (String l : text.split("\n", -1)) {
            sb.append("; ").append(l).append('\n');
        }
    }

    private void scheduleHighlight() {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                highlight();
            }
        });
    }

    private void highlight() {
        if (highlighting) {
            return;
        }
        highlighting = true;
        try {
            StyledDocument doc = editor.getStyledDocument();
            String text;
            try {
                text = doc.getText(0, doc.getLength());
            } catch (BadLocationException ex) {
                return;
            }
            int n = text.length();
            doc.setCharacterAttributes(0, n, stDefault, true);
            int i = 0;
            while (i < n) {
                char c = text.charAt(i);
                if (c == '/' && i + 1 < n && text.charAt(i + 1) == '/') {
                    int j = i + 2;
                    while (j < n && text.charAt(j) != '\n') {
                        j++;
                    }
                    doc.setCharacterAttributes(i, j - i, stComment, true);
                    i = j;
                } else if (c == '/' && i + 1 < n && text.charAt(i + 1) == '*') {
                    int j = i + 2;
                    while (j + 1 < n && !(text.charAt(j) == '*' && text.charAt(j + 1) == '/')) {
                        j++;
                    }
                    j = Math.min(n, j + 2);
                    doc.setCharacterAttributes(i, j - i, stComment, true);
                    i = j;
                } else if (c == '\'') {
                    int j = i + 1;
                    while (j < n && text.charAt(j) != '\'') {
                        if (text.charAt(j) == '\\') {
                            j++;
                        }
                        j++;
                    }
                    j = Math.min(n, j + 1);
                    doc.setCharacterAttributes(i, j - i, stNumber, true);
                    i = j;
                } else if (Character.isDigit(c)) {
                    int j = i + 1;
                    while (j < n && (Character.isLetterOrDigit(text.charAt(j)))) {
                        j++;
                    }
                    doc.setCharacterAttributes(i, j - i, stNumber, true);
                    i = j;
                } else if (Character.isLetter(c) || c == '_') {
                    int j = i + 1;
                    while (j < n && (Character.isLetterOrDigit(text.charAt(j)) || text.charAt(j) == '_')) {
                        j++;
                    }
                    String word = text.substring(i, j);
                    if (TYPES.contains(word)) {
                        doc.setCharacterAttributes(i, j - i, stType, true);
                    } else if (KEYWORDS.contains(word)) {
                        doc.setCharacterAttributes(i, j - i, stKeyword, true);
                    } else if (Intrinsics.isIntrinsic(word)) {
                        doc.setCharacterAttributes(i, j - i, stIntrinsic, true);
                    }
                    i = j;
                } else {
                    i++;
                }
            }
        } finally {
            highlighting = false;
        }
    }
}
