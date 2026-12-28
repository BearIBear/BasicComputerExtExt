/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package ru.ifmo.cs.bcomp.assembler;

import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import org.antlr.v4.runtime.tree.TerminalNode;
import ru.ifmo.cs.bcomp.grammar.BCompNGBaseListener;
import ru.ifmo.cs.bcomp.grammar.BCompNGLexer;
import ru.ifmo.cs.bcomp.grammar.BCompNGListener;
import ru.ifmo.cs.bcomp.grammar.BCompNGParser;
import ru.ifmo.cs.bcomp.grammar.BCompNGParser.*;

import java.util.*;

/**
 *
 * @author serge
 */
public class AsmNg {

    /**
     * If you don't have ORG directive assembler starts code generation from
     * base_address
     */
    public static final int BASE_ADDRESS = 0x10;

    public static void main(String[] args) throws Exception {
        AsmNg asmng = new AsmNg(
                "ORG 020h\n"
                        + "IN \n"
                        + "ad: and ad\n"
                        + "ORG 030h\n"
                        + "    OR $ad\n"
                        + "bc:\n"
                        + "    WORD бяка\n"
                        + "    LD #0xFF\n"
                        + "    LD #-0x10\n"
                        + "    LD #0x-10\n"
                        + "    ST &0\n"
                        + "    ВЖУХ бяка\n"
                        + "eb:    WORD 44H,33,49,50\n"
                        + "бяка: WORD 22H\n"
                        + "    BR бяка\n"
                        + "    ПРЫГ (bc)\n"
                        + "    WORD 1 dup(-0x10)\n"
                        + "    WORD 0x12,?,0x13 ; komment\n"
                        + "");
        Program prog = asmng.compile();
        System.out.println("-------warnings--------");
        System.out.println(asmng.getWarnings());
        System.out.println("-------errors--------");
        System.out.println(asmng.getErrors());
        System.out.println("-------words--------");
        System.out.println(prog.toCompiledWords());
        System.out.println("-------binary--------");
        System.out.println(prog.toBinaryRepresentation());
    }

    private CodePointCharStream program;
    private BCompNGLexer lexer;
    private CommonTokenStream tokens;
    private BCompNGParser parser;
    private AssemblerAntlrErrorStrategy errHandler;
    private HashMap<String, Label> labels;
    private TreeMap<Integer, Label> globalLabelsByAddress;
    private HashMap<Integer, MemoryWord> memory;
    private List<String> errors;
    private List<String> warnings;
    private Integer lastOrgAddress = null;
    private int sourceLine = 0; // for generation debug information
    private HashMap<Integer, Integer> lineInfo; // address -> sourceline information

    protected AsmNg(CodePointCharStream program) {
        this.program = program;
        labels = new HashMap<String, Label>();
        memory = new HashMap<Integer, MemoryWord>();
        lineInfo = new HashMap<Integer, Integer>();
        globalLabelsByAddress = new TreeMap<Integer, Label>();
        //
        lexer = new BCompNGLexer(program);
        tokens = new CommonTokenStream(lexer);
        this.parser = new BCompNGParser(tokens);
        errHandler = new AssemblerAntlrErrorStrategy();
        parser.setErrorHandler(errHandler);
        errors = new ArrayList<String>();
        warnings = new ArrayList<String>();
        ANTLRErrorListener lsnr = new AsmNGErrorListener(errors);
        lexer.removeErrorListeners();
        parser.removeErrorListeners();
        lexer.addErrorListener(lsnr);
        parser.addErrorListener(lsnr);
    }

    public AsmNg(String program) {
        this(CharStreams.fromString(program));
    }

    public BCompNGParser getParser() {
        return parser;
    }

    public List<String> getErrors() {
        return errors;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public Program compile() {
        Program prog = null;
        try {
            //decode commands and collect all labels
            //System.out.println("first pass");
            firstPass();
            //debug output
            //System.out.println(labels);
            //System.out.println("second pass");
            prog = secondPass();
        } catch (AssemblerException e) {
            reportAndRecoverFromError(e);
        }
        return prog;
    }

    protected void firstPass() {
        lastOrgAddress = null;
        RuleContext tree = getParser().prog();
        ParseTreeWalker walker = new ParseTreeWalker();
        BCompNGListener fp = new BCompNGBaseListener() {
            private Integer address = BASE_ADDRESS;
            private Label curLbl = null;

            @Override
            public void enterLine(LineContext ctx) {
                sourceLine++;
                // make sure that we do not omit empty line
                if (ctx != null && ctx.start != null) {
                    sourceLine = ctx.start.getLine();
                }
                //verbose output for debug only
                //System.out.println("sourceline = "+ctx.getText());
            }

            @Override
            public void exitInstructionLine(InstructionLineContext ctx) {
                LblContext LCtx = ctx.lbl();
                Label label = null;
                if (LCtx != null) {
                    String labelname = LCtx.label().getText();
                    if (labelname.startsWith(".") && curLbl != null)
                        labelname = curLbl.name + labelname;
                    label = labels.get(labelname);
                }
                InstructionContext ICtx = ctx.instruction();
                if (ICtx != null) {
                    TerminalNode t = getTerminalNode(ICtx);
                    if (t == null) {
                        reportAndRecoverFromError(new AssemblerException(formatError("First pass", "internal error: TerminalNode occasionally is null"), parser, ICtx));
                        return;
                    }
                    InstructionWord i = new InstructionWord();
                    Instruction instr = instructionByParserType(t.getSymbol().getType());
                    if (instr == null) {
                        //parser has instruction description but ASM NG has not
                        //add new instruction to method instructionByParserType and Instruction
                        reportAndRecoverFromError(new AssemblerException(formatError("First pass", "parser has instruction but assembler hasn't"), parser, ICtx));
                        return;
                    }
                    i.instruction = instr;
                    i.address = address;
                    if (label != null) {
                        i.label = label;  //labels can also be null by default
                    }
                    OperandContext OCtx = ICtx.operand();
                    if (OCtx != null) {
                        AddressingMode am = addressingModeByParserContext(OCtx);
                        i.operand = am;
                    }
                    //process branches. Label in InstructionContext for now can only
                    //be in branches
                    if (instr.type == Instruction.Type.BRANCH && ICtx.label() != null) {
                        //make fake AddressingMode with references set up
                        AddressingMode am = new AddressingMode();
                        i.operand = am;
                        //make String copy. Do not remove new String(..)
                        String ref = new String(ICtx.label().getText());
                        if (ref.startsWith(".") && curLbl != null)
                            ref = curLbl.name + ref;
                        i.operand.reference = ref;
                    }
                    if (instr.type == Instruction.Type.IO) {
                        AssemblerException ae = new AssemblerException(formatError("First pass", "device or vector shall be valid number"), parser, ICtx);
                        if (ICtx.dev() == null) {
                            reportAndRecoverFromError(ae);return;
                        }
                        NumberContext nc = ICtx.dev().number();
                        if (nc == null) {
                            reportAndRecoverFromError(ae);return;
                        }
                        Integer devnum = parseIntFromNumberContext(nc, parser);
                        if (devnum == null) {
                            reportAndRecoverFromError(ae);return;
                        }
                        i.device = devnum;
                    }
                    memory.put(i.address, i);
                    lineInfo.put(i.address, sourceLine);
                    address++;
                }
            }

            @Override
            public void exitWordArgument(WordArgumentContext ctx) {
                if (ctx.getParent() instanceof DupArgumentContext) {
                    return;
                }
                MemoryWord m = new MemoryWord();
                m.address = address;
                //parse direct numbers
                NumberContext nc = ctx.number();
                if (nc != null) {
                    Integer i = parseIntFromNumberContext(nc, parser);
                    m.value = i;
                }
                //undefined number will assume to 0
                if ("?".equals(ctx.getText())) {
                    m.value = 0;
                }
                LabelContext lc = ctx.label();
                if (lc != null) {
                    String labelname = new String(lc.getText());
                    if (labelname.startsWith(".") && curLbl != null)
                        labelname = curLbl.name + labelname;
                    m.value_addr_reference = labelname;
                }
                //find out label if one and set it up to the first WORD
                if (ctx.getParent().getParent() instanceof WordDirectiveContext) {
                    WordDirectiveContext wdctx = (WordDirectiveContext) ctx.getParent().getParent();
                    //if label exsist in line
                    if (wdctx.lbl() != null) {
                        //look for this label address
                        String labelname = wdctx.lbl().label().getText();
                        if (labelname.startsWith(".") && curLbl != null)
                            labelname = curLbl.name + labelname;
                        Label l = labels.get(labelname);
                        if (l != null) {
                            // if label points to this first word instruction
                            if (l.address == address) {
                                m.label = l;
                            }
                        }
                    }
                }
                DupArgumentContext dactx = ctx.dupArgument();
                if (dactx != null) {
                    Integer count = parseIntFromNumberContext(dactx.count().number(), parser);
                    if (count <= 1) {
                        //throw new RuntimeException("Internal error: count should be greater than 1");
                        reportError(new AssemblerException(formatError("First pass", "DUP count should be greater than 1"), parser, dactx));
                        return;
                    }
                    WordArgumentContext what = dactx.wordArgument();
                    int whatnum = 0;
                    String ref = null;
                    if (what.number() != null) {
                        whatnum = parseIntFromNumberContext(what.number(), parser);
                    } else if (what.label() != null) {
                        ref = new String(what.label().getText());
                        if (ref.startsWith(".") && curLbl != null)
                            ref = curLbl.name + ref;
                    }
                    m.value = whatnum;
                    m.value_addr_reference = ref;
                    memory.put(m.address, m);
                    lineInfo.put(m.address, sourceLine);
                    address++;
                    for (int mm = 1; mm < count; mm++) {
                        MemoryWord dupm = new MemoryWord();
                        dupm.address = address++;
                        dupm.value = whatnum;
                        dupm.value_addr_reference = ref;
                        memory.put(dupm.address, dupm);
                        lineInfo.put(dupm.address, sourceLine);
                    }
                    return;
                }

                memory.put(m.address, m);
                lineInfo.put(m.address, sourceLine);

                //System.out.println("WORD value = "+i);
                address++;
            }

            @Override
            public void exitLbl(LblContext ctx) {
                Label lab = new Label();
                //make String copy. Do not remove new String(..)
                lab.name = new String(ctx.label().getText().trim());

                if (lab.name.startsWith(".")) {
                    if (curLbl == null) {
                        reportAndRecoverFromError(
                                new AssemblerException(formatError("First pass", "defining local label " + lab.name + " without global label"),
                                        parser, ctx));
                        return;
                    }
                    lab.parent = curLbl;
                }

                lab.address = address;
                if (labels.containsKey(lab.getFullName())) {
                    reportAndRecoverFromError(new AssemblerException(formatError("First pass", "already defined label " + lab.getFullName()), parser, ctx));
                    return;
                }

                if (!lab.name.startsWith(".")) {
                    curLbl = lab;
                    globalLabelsByAddress.put(address, curLbl);
                }

                if ("START".equalsIgnoreCase(lab.name) || "НАЧАЛО".equalsIgnoreCase(lab.name) || "ЕДУ".equalsIgnoreCase(lab.name)) {
                    labels.put(lab.name, lab);
                    lab.name = "START";
                }
                labels.put(lab.getFullName(), lab);
                //System.out.println(lab);
            }

            @Override
            public void exitOrgAddress(OrgAddressContext ctx) {
                if (ctx.address() == null || ctx.address().number() == null) {
                    reportAndRecoverFromError(new AssemblerException(formatError("First pass", "ORG address is empty or invalid"), parser, ctx));
                    return;
                }
                NumberContext n = ctx.address().number();
                Integer i = parseIntFromNumberContext(n, parser);
                if (i == null) {
                    reportAndRecoverFromError(new AssemblerException(formatError("First pass", "ORG address is empty or invalid"), parser, ctx));
                    return;
                }
                if (i < 0 || i > MemoryWord.MAX_ADDRESS) {
                    reportAndRecoverFromError(new AssemblerException(formatError("First pass", "ORG address 0x" + Integer.toHexString(i) + " out of range [0..0x7FF]"), parser, ctx));
                    return;
                }
                address = i;
                lastOrgAddress = i;
                //System.out.println("ORG to address "+i);
            }

        };
        walker.walk(fp, tree);
    }

    protected Program secondPass() {
        if (memory.keySet().isEmpty()) {
            //we need to stop compiling. Cant compile nothing
            AssemblerException ae = new AssemblerException(formatError("Second pass", "no instruction was compiled on first pass"), parser);
            reportError(ae);
            return null;
        }
        LinkedList<Integer> addresses = new LinkedList<Integer>(memory.keySet());
        LinkedList<Integer> binary = new LinkedList<Integer>();
        Program prog = new Program();
        //
        Collections.sort(addresses);
        prog.load_address = addresses.getFirst();
        prog.start_address = (lastOrgAddress != null) ? lastOrgAddress : prog.load_address;
        if (labels.containsKey("START")) {
            prog.start_address = labels.get("START").address;
        }
        int prev = addresses.getFirst();
        for (Integer addr : addresses) {
            MemoryWord w = memory.get(addr);
            if (w instanceof InstructionWord) {
                InstructionWord iw = (InstructionWord) w;
                iw.value = iw.instruction.opcode;
                switch (iw.instruction.type) {
                    case NONADDR:
                        break;
                    case ADDR:
                        compileOperand(iw);
                        break;
                    case BRANCH:
                        iw.value = iw.instruction.opcode | convertReferenceToDisplacement(iw);
                        break;
                    case IO:
                        if (iw.instruction.opcode == Instruction.INT.opcode) {
                            if (iw.device < 0 || iw.device > 7) {
                                reportError(new AssemblerException(formatError("Second pass", "vector exceed limits [0..7]"),parser));
                            }
                            iw.value = iw.instruction.opcode | iw.device;
                            break;
                        }
                        if (iw.device < 0 || iw.device > 255) {
                            reportError(new AssemblerException(formatError("Second pass", "device number exceed limits [0..0xff]"),parser));
                        }
                        iw.value = iw.instruction.opcode | iw.device;
                        break;
                }
            }
            if (w.value_addr_reference != null) {
                if (!labels.containsKey(w.value_addr_reference)) {
                    reportError(new AssemblerException(formatError("Second pass", "label " + w.value_addr_reference + " not found"), parser));
                } else {
                    Label l = labels.get(w.value_addr_reference);
                    w.value = l.address;
                }
            }
            while (w.address - prev > 1) {
                //generate zeroes when hole found
                binary.add(0);
                prev++;
            }
            binary.add(w.value);
            prev = w.address; //to be sure
            //System.out.println(w);
        }
        prog.binary = binary;
        prog.labels = labels;
        prog.content = memory;
        prog.lineInfo = lineInfo;
        return prog;
    }

    private static Integer parseIntFromNumberContext(NumberContext nc, Parser parser) {
        Integer number = null;
        String text = null;
        if (nc.DECIMAL() != null) {
            text = nc.DECIMAL().getText();
            text = text.replaceAll("0[dD]", "");
            //System.out.println(text);
            number = Integer.parseInt(text);
            return number;
        }
        if (nc.HEX() != null) {
            text = nc.HEX().getText();
            //System.out.println(text);
            text = text.replaceAll("(0[xX])|[hH]", "");
            //System.out.println(text);
            number = Integer.parseInt(text, 16);
            return number;
        }
        throw new AssemblerException("Could not recognize valid number while parsing " + nc.getText() + " operand", parser);
    }

    private static TerminalNode getTerminalNode(ParseTree p) {
        TerminalNode t = null;
        for (int i = 0; i < p.getChildCount(); i++) {
            ParseTree internal = p.getChild(i);
            if (internal instanceof TerminalNode) {
                t = (TerminalNode) internal;
                break;
            } else {
                t = getTerminalNode(internal);
                if (t != null) {
                    break;
                }
            }
        }
        return t;
    }

    public final Instruction instructionByParserType(int parserType) {
        Instruction i = null;
        switch (parserType) {
            //address commands
            case BCompNGParser.AND:
                i = Instruction.AND;
                break;
            case BCompNGParser.OR:
                i = Instruction.OR;
                break;
            case BCompNGParser.ADD:
                i = Instruction.ADD;
                break;
            case BCompNGParser.ADC:
                i = Instruction.ADC;
                break;
            case BCompNGParser.SUB:
                i = Instruction.SUB;
                break;
            case BCompNGParser.CMP:
                i = Instruction.CMP;
                break;
            case BCompNGParser.LOOP:
                i = Instruction.LOOP;
                break;
            case BCompNGParser.LD:
                i = Instruction.LD;
                break;
            case BCompNGParser.SWAM:
                i = Instruction.SWAM;
                break;
            case BCompNGParser.JUMP:
                i = Instruction.JUMP;
                break;
            case BCompNGParser.CALL:
                i = Instruction.CALL;
                break;
            case BCompNGParser.ST:
                i = Instruction.ST;
                break;
            //Addressless
            case BCompNGParser.NOP:
                i = Instruction.NOP;
                break;
            case BCompNGParser.HLT:
                i = Instruction.HLT;
                break;
            case BCompNGParser.CLA:
                i = Instruction.CLA;
                break;
            case BCompNGParser.NOT:
                i = Instruction.NOT;
                break;
            case BCompNGParser.CLC:
                i = Instruction.CLC;
                break;
            case BCompNGParser.CMC:
                i = Instruction.CMC;
                break;
            case BCompNGParser.ROL:
                i = Instruction.ROL;
                break;
            case BCompNGParser.ROR:
                i = Instruction.ROR;
                break;
            case BCompNGParser.ASL:
                i = Instruction.ASL;
                break;
            case BCompNGParser.ASR:
                i = Instruction.ASR;
                break;
            case BCompNGParser.SXTB:
                i = Instruction.SXTB;
                break;
            case BCompNGParser.SWAB:
                i = Instruction.SWAB;
                break;
            case BCompNGParser.INC:
                i = Instruction.INC;
                break;
            case BCompNGParser.DEC:
                i = Instruction.DEC;
                break;
            case BCompNGParser.NEG:
                i = Instruction.NEG;
                break;
            case BCompNGParser.POP:
                i = Instruction.POP;
                break;
            case BCompNGParser.POPF:
                i = Instruction.POPF;
                break;
            case BCompNGParser.RET:
                i = Instruction.RET;
                break;
            case BCompNGParser.IRET:
                i = Instruction.IRET;
                break;
            case BCompNGParser.PUSH:
                i = Instruction.PUSH;
                break;
            case BCompNGParser.PUSHF:
                i = Instruction.PUSHF;
                break;
            case BCompNGParser.SWAP:
                i = Instruction.SWAP;
                break;
            //branch
            case BCompNGParser.BEQ:
                i = Instruction.BEQ;
                break;
            case BCompNGParser.BNE:
                i = Instruction.BNE;
                break;
            case BCompNGParser.BMI:
                i = Instruction.BMI;
                break;
            case BCompNGParser.BPL:
                i = Instruction.BPL;
                break;
            case BCompNGParser.BCS:
                i = Instruction.BCS;
                break;
            case BCompNGParser.BCC:
                i = Instruction.BCC;
                break;
            case BCompNGParser.BVS:
                i = Instruction.BVS;
                break;
            case BCompNGParser.BVC:
                i = Instruction.BVC;
                break;
            case BCompNGParser.BLT:
                i = Instruction.BLT;
                break;
            case BCompNGParser.BGE:
                i = Instruction.BGE;
                break;
            case BCompNGParser.BR:
                i = Instruction.BR;
                break;
            case BCompNGParser.EI:
                i = Instruction.EI;
                break;
            case BCompNGParser.DI:
                i = Instruction.DI;
                break;
            case BCompNGParser.IN:
                i = Instruction.IN;
                break;
            case BCompNGParser.OUT:
                i = Instruction.OUT;
                break;
            case BCompNGParser.INT:
                i = Instruction.INT;
                break;

            default:
        }
        return i;
    }

    private AddressingMode addressingModeByParserContext(OperandContext octx) {
        AddressingMode am = new AddressingMode();
        ParseTree pt = octx.getChild(0);
        if (pt == null | !(pt instanceof RuleContext)) {
            throw new AssemblerException(formatError("Internal error", "after parser addressing mode can't be null and should be RuleContext"), parser);
        }
        //System.out.println("!!!"+((RuleContext)pt).getRuleIndex());
        switch (((RuleContext) pt).getRuleIndex()) {
            case BCompNGParser.RULE_directAbsolute:
                am.addressation = AddressingMode.AddressingType.DIRECT_ABSOLUTE;
                DirectAbsoluteContext dactx = octx.directAbsolute();
                if (dactx.address() != null) {
                    am.number = parseIntFromNumberContext(dactx.address().number(), parser);
                }
                if (dactx.label() != null) {
                    am.reference = referenceByLabelContext(dactx.label());
                }
                break;
            case BCompNGParser.RULE_indirect:
                am.addressation = AddressingMode.AddressingType.INDIRECT;
                am.reference = referenceByLabelContext(octx.indirect().label());
                break;
            case BCompNGParser.RULE_postIncrement:
                am.addressation = AddressingMode.AddressingType.POST_INCREMENT;
                am.reference = referenceByLabelContext(octx.postIncrement().label());
                break;
            case BCompNGParser.RULE_preDecrement:
                am.addressation = AddressingMode.AddressingType.PRE_DECREMENT;
                am.reference = referenceByLabelContext(octx.preDecrement().label());
                break;
            case BCompNGParser.RULE_displacementSP:
                am.addressation = AddressingMode.AddressingType.DISPLACEMENT_SP;
                am.number = parseIntFromNumberContext(octx.displacementSP().number(), parser);
                break;
            case BCompNGParser.RULE_directRelative:
                am.addressation = AddressingMode.AddressingType.DIRECT_RELATIVE;
                am.reference = referenceByLabelContext(octx.directRelative().label());
                break;
            case BCompNGParser.RULE_directLoad:
                am.addressation = AddressingMode.AddressingType.DIRECT_LOAD;
                am.number = parseIntFromNumberContext(octx.directLoad().number(), parser);
                break;
            default:
                throw new AssemblerException(formatError("Internal error", "wrong OperandContext while parsing addressing mode"),parser);
        }
        return am;
    }

    private String referenceByLabelContext(LabelContext lctx) {
        if (lctx == null) {
            AssemblerException ae =  new AssemblerException(formatError("Internal error", "LabelContext can't be null here"),parser);
            reportError(ae);
        }
        //make String copy. Do not remove new String(..)
        return new String(lctx.getText());
    }

    private void compileOperand(InstructionWord iw) {
        if (iw.operand == null) {
            return;
        }
        int num = MemoryWord.UNDEFINED;
        switch (iw.operand.addressation) {
            case DIRECT_ABSOLUTE:
                if (iw.operand.number != MemoryWord.UNDEFINED) {
                    num = iw.operand.number;
                }
                if (iw.operand.reference != null) {
                    Label l = null;
                    if (iw.operand.reference.startsWith(".")) {
                        Integer key = globalLabelsByAddress.floorKey(iw.address);
                        if (key != null) {
                            Label globalLabel = globalLabelsByAddress.get(key);
                            l = labels.get(globalLabel.name + iw.operand.reference);
                        }
                    } else {
                        l = labels.get(iw.operand.reference);
                    }
                    if (l == null) {
                        reportError(new AssemblerException(formatError("Second pass", "label reference "+iw.operand.reference+" not found"),parser));
                    } else {
                        num = l.address;
                    }
                }
                if ((num > MemoryWord.MAX_ADDRESS) || (num < 0)) {
                    reportError(new AssemblerException(formatError("Second pass", "memory address 0x"+Integer.toHexString(num)+" out of range [0..0x7FF]"),parser));
                }
                iw.value = iw.instruction.opcode | (num & MemoryWord.MAX_ADDRESS);
                break;
            case INDIRECT:
                iw.value = iw.instruction.opcode | 0x0800 | convertReferenceToDisplacement(iw);
                break;
            case POST_INCREMENT:
                iw.value = iw.instruction.opcode | 0x0A00 | convertReferenceToDisplacement(iw);
                break;
            case PRE_DECREMENT:
                iw.value = iw.instruction.opcode | 0x0B00 | convertReferenceToDisplacement(iw);
                break;
            case DISPLACEMENT_SP:
                if (iw.operand.number != MemoryWord.UNDEFINED) {
                    num = iw.operand.number;
                } else {
                    reportError(new AssemblerException(formatError("Second pass", "number should present in command"),parser));
                }
                if (num > 127 || num < -128) {
                    reportError(new AssemblerException(formatError("Second pass", "number exceed limits [-128..127]"),parser));
                }
                iw.value = iw.instruction.opcode | 0x0C00 | (num & 0xFF);
                break;
            case DIRECT_RELATIVE:
                iw.value = iw.instruction.opcode | 0x0E00 | convertReferenceToDisplacement(iw);
                break;
            case DIRECT_LOAD:
                if (iw.operand.number != MemoryWord.UNDEFINED) {
                    num = iw.operand.number;
                } else {
                    reportError(new AssemblerException(formatError("Second pass", "number should present in command"),parser));
                }
                if (num > 255 || num < -128) {
                    reportError(new AssemblerException(formatError("Second pass", "number exceed limits [-128..255]"), parser));
                } else if (num > 127) {
                    warnings.add("Second pass: number " + num + " exceeds signed 8-bit limits [-128..127] and will be sign-extended to 16-bit");
                }
                iw.value = iw.instruction.opcode | 0x0F00 | (num & 0xFF);
                break;
            default:
                reportError(new AssemblerException(formatError("Second pass", "addressing mode is not properly defined"),parser));
        }
    }

    private int convertReferenceToDisplacement(InstructionWord iw) {
        int num = MemoryWord.UNDEFINED;
        String reference = null;
        //address instructions
        if (iw.operand.reference != null) {
            reference = iw.operand.reference;
        }
        if (reference != null && reference.startsWith(".")) {
            Integer key = globalLabelsByAddress.floorKey(iw.address);
            if (key != null) {
                Label global = globalLabelsByAddress.get(key);
                reference = global.name + reference;
            }
        }
        Label l = labels.get(reference);
        if (l == null) {
            AssemblerException ae = new AssemblerException(formatError("Second pass", "label reference "+reference+" not found"),parser);
            reportError(ae);
            return 0;
        }
        l.referenced = true;
        num = l.address - iw.address - 1; //-1 to fix impact of fetch cycle
        if (num > 127 || num < -128) {
            AssemblerException ae = new AssemblerException(formatError("Second pass", "label "+reference+" displacement exceed limits [-128..127]"),parser);
            reportError(ae);
            num = 0;
        }
        return num & 0xFF;
    }

    private static String formatError(String phase, String message) {
        return phase + ": " + message;
    }

    private void reportError(AssemblerException ae) {
        errHandler.reportError(parser, ae);
    }

    private void reportAndRecoverFromError(AssemblerException ae) {
        errHandler.reportError(parser, ae);
        errHandler.recover(parser, ae);
    }

}

class AsmNGErrorListener extends BaseErrorListener {

    public List<String> errors;

    AsmNGErrorListener(List<String> errors) {
        this.errors = errors;
    }

    @Override
    public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line, int charPositionInLine, String msg, RecognitionException e) {
        StringBuilder sb = new StringBuilder();
        String symbol = "none";
        if (offendingSymbol != null) {
            symbol = offendingSymbol.toString();
        }
        if (offendingSymbol instanceof org.antlr.v4.runtime.Token) {
            symbol = ((org.antlr.v4.runtime.Token) offendingSymbol).getText();
        }
        sb.append("at ").append(line).append(":").append(charPositionInLine);
        if (!("<EOF>".equalsIgnoreCase(symbol))) {
            sb.append(" near ").append(escapeWSAndQuote(symbol));
        }
        sb.append(" - ").append(msg);
        errors.add(sb.toString());
        //System.out.println("MY ERROR "+sb.toString());
    }

    protected String escapeWSAndQuote(String s) {
        if (s == null) {
            return s;
        }
        s = s.replace("\n", "\\n");
        s = s.replace("\r", "\\r");
        s = s.replace("\t", "\\t");
        return "'" + s + "'";
    }
};