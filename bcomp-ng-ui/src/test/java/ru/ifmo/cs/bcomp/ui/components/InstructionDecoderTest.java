package ru.ifmo.cs.bcomp.ui.components;

import org.junit.Test;
import ru.ifmo.cs.bcomp.assembler.AsmNg;
import ru.ifmo.cs.bcomp.assembler.Instruction;
import ru.ifmo.cs.bcomp.assembler.Program;

import static org.junit.Assert.*;

public class InstructionDecoderTest {

    @Test
    public void testDecodeWithCompiledProgram() {
        String src =
                "ORG 0x10\n" +
                "start: LD #5\n" +
                "ADD val\n" +
                "BEQ start\n" +
                "HLT\n" +
                "val: WORD 7\n";
        AsmNg asm = new AsmNg(src);
        Program prog = asm.compile();
        assertTrue("Unexpected errors: " + asm.getErrors(), asm.getErrors().isEmpty());

        InstructionDecoder decoder = new InstructionDecoder();
        decoder.setProgram(prog);

        int ldWord = prog.content.get(0x10).value;
        int addWord = prog.content.get(0x11).value;
        int beqWord = prog.content.get(0x12).value;
        int hltWord = prog.content.get(0x13).value;

        assertTrue(decoder.decode(ldWord).contains("LD"));
        assertTrue(decoder.decode(ldWord).contains("5"));
        assertTrue(decoder.decode(addWord).contains("ADD"));
        assertTrue(decoder.decode(addWord).contains("val"));
        assertTrue(decoder.decode(beqWord).contains("BEQ"));
        assertTrue(decoder.decode(beqWord).contains("start"));
        assertEquals("HLT", decoder.decode(hltWord));
    }

    @Test
    public void testGenericBitLevelDecode() {
        InstructionDecoder decoder = new InstructionDecoder();
        decoder.clearProgram();

        // NONADDR
        assertEquals("HLT", decoder.decode(Instruction.HLT.opcode));
        assertEquals("INC", decoder.decode(Instruction.INC.opcode));
        assertEquals("NOT", decoder.decode(Instruction.NOT.opcode));

        // IO
        assertEquals("IN 2", decoder.decode(Instruction.IN.opcode | 2));
        assertEquals("INT 1", decoder.decode(Instruction.INT.opcode | 1));

        // BRANCH
        assertEquals("BR +2", decoder.decode(Instruction.BR.opcode | 0x02));
        assertEquals("BVS -2", decoder.decode(Instruction.BVS.opcode | 0xFE));

        // ADDR modes
        assertEquals("LD $0x12", decoder.decode(Instruction.LD.opcode | 0x0012));
        assertEquals("LD (+3)", decoder.decode(Instruction.LD.opcode | 0x0803));
        assertEquals("LD (+4)+", decoder.decode(Instruction.LD.opcode | 0x0A04));
        assertEquals("LD -(+5)", decoder.decode(Instruction.LD.opcode | 0x0B05));
        assertEquals("LD &+2", decoder.decode(Instruction.LD.opcode | 0x0C02));
        assertEquals("LD -1", decoder.decode(Instruction.LD.opcode | 0x0EFF));
        assertEquals("LD #5", decoder.decode(Instruction.LD.opcode | 0x0F05));
    }
}
