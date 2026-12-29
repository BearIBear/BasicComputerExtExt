package ru.ifmo.cs.bcomp.assembler;

import org.junit.Test;
import static org.junit.Assert.*;

public class AsmNgTest {

    @Test
    public void testAsmNgOutOfBounds() {
        AsmNg asm = new AsmNg("LD #256");
        asm.compile();
        assertFalse(asm.getErrors().isEmpty());
        assertTrue(asm.getErrors().get(0).contains("Second pass: number exceed limits [-128..255]"));

        AsmNg asm2 = new AsmNg("LD #-129");
        asm2.compile();
        assertFalse(asm2.getErrors().isEmpty());
        assertTrue(asm2.getErrors().get(0).contains("Second pass: number exceed limits [-128..255]"));

        AsmNg asm3 = new AsmNg("LD #128");
        asm3.compile();
        assertTrue(asm3.getErrors().isEmpty());
        assertFalse(asm3.getWarnings().isEmpty());
        assertTrue(asm3.getWarnings().get(0).contains("Second pass: number 128 exceeds signed 8-bit limits [-128..127] and will be sign-extended to 16-bit"));

        AsmNg asm4 = new AsmNg("LD #0xFF");
        asm4.compile();
        assertTrue(asm4.getErrors().isEmpty());
        assertFalse(asm4.getWarnings().isEmpty());
        assertTrue(asm4.getWarnings().get(0).contains("Second pass: number 255 exceeds signed 8-bit limits [-128..127] and will be sign-extended to 16-bit"));
    }

    @Test
    public void testAsmNgDisplacementOutOfBounds() {
        AsmNg asm = new AsmNg(
                "ORG 000h\n" +
                "start: NOP\n" +
                "ORG 100h\n" +
                "BR start\n"
        );
        asm.compile();
        assertFalse(asm.getErrors().isEmpty());
        assertTrue(asm.getErrors().get(0).contains("Second pass: label start displacement exceed limits [-128..127]"));
    }

    @Test
    public void testAsmNgMultipleOrg() {
        AsmNg asm = new AsmNg(
                "ORG 0x30\n" +
                "CLA\n" +
                "ORG 0x20\n" +
                "CLA\n" +
                "ORG 0x10\n"
        );
        Program prog = asm.compile();
        assertTrue(asm.getErrors().isEmpty());
        assertEquals(0x10, prog.start_address);

        AsmNg asm2 = new AsmNg(
                "ORG 0x30\n" +
                "CLA\n" +
                "ORG 0x50\n" +
                "CLA\n" +
                "ORG 0x40\n"
        );
        Program prog2 = asm2.compile();
        assertTrue(asm2.getErrors().isEmpty());
        assertEquals(0x40, prog2.start_address);
    }

    @Test
    public void testAsmNgOrgOutOfBounds() {
        AsmNg asm = new AsmNg("ORG 0x800\nCLA");
        asm.compile();
        assertFalse(asm.getErrors().isEmpty());
        assertTrue(asm.getErrors().get(0).contains("First pass: ORG address 0x800 out of range [0..0x7FF]"));

        AsmNg asm2 = new AsmNg("ORG -0x1\nCLA");
        asm2.compile();
        assertFalse(asm2.getErrors().isEmpty());
        assertTrue(asm2.getErrors().get(0).contains("First pass: ORG address 0xffffffff out of range [0..0x7FF]"));
    }

    @Test
    public void testAsmNgDup() {
        AsmNg asm = new AsmNg("ORG 0x10\nLABEL: WORD 5 DUP (42)");
        Program prog = asm.compile();
        assertTrue(asm.getErrors().isEmpty());
        assertEquals(5, prog.content.size());
        assertNotNull(prog.content.get(0x10).label);
        assertEquals("LABEL", prog.content.get(0x10).label.name);
        for (int i = 0x10; i < 0x15; i++) {
            assertEquals(42, (int) prog.content.get(i).value);
        }
    }

    @Test
    public void testAsmNgDupWithLabelReference() {
        AsmNg asm = new AsmNg("ORG 0x10\nTARGET: NOP\nPTRS: WORD 3 DUP ($TARGET)");
        Program prog = asm.compile();
        assertTrue(asm.getErrors().isEmpty());
        assertEquals(4, prog.content.size());
        assertEquals(0x10, (int) prog.content.get(0x11).value);
        assertEquals(0x10, (int) prog.content.get(0x12).value);
        assertEquals(0x10, (int) prog.content.get(0x13).value);
    }

    @Test
    public void testBranchInstructions() {
        AsmNg asm = new AsmNg(
                "ORG 0x10\n" +
                "target: NOP\n" +
                "BVS target\n" +
                "BVC target\n" +
                "BCS target\n" +
                "BCC target\n" +
                "BLO target\n" +
                "BHIS target\n"
        );
        Program prog = asm.compile();
        assertTrue(asm.getErrors().isEmpty());
        assertEquals(Instruction.BVS.opcode | 0xFE, (int) prog.content.get(0x11).value);
        assertEquals(Instruction.BVC.opcode | 0xFD, (int) prog.content.get(0x12).value);
        assertEquals(Instruction.BCS.opcode | 0xFC, (int) prog.content.get(0x13).value);
        assertEquals(Instruction.BCC.opcode | 0xFB, (int) prog.content.get(0x14).value);
        assertEquals(Instruction.BCC.opcode | 0xFA, (int) prog.content.get(0x15).value); // BLO -> BCC (C=0)
        assertEquals(Instruction.BCS.opcode | 0xF9, (int) prog.content.get(0x16).value); // BHIS -> BCS (C=1)
    }

    @Test
    public void testLocalLabelsAndRussianMnemonics() {
        AsmNg ruAsm = new AsmNg(
                "ORG 0x10\n" +
                "main:\n" +
                ".loop: УВЕЛ\n" +
                "УМЕН\n" +
                "НЕТЬ\n" +
                "БЯКА .loop\n" +
                "БОВЕР .loop\n" +
                "БР .loop\n"
        );
        AsmNg enAsm = new AsmNg(
                "ORG 0x10\n" +
                "main:\n" +
                ".loop: INC\n" +
                "DEC\n" +
                "NOT\n" +
                "BEQ .loop\n" +
                "BVS .loop\n" +
                "BR .loop\n"
        );
        Program ruProg = ruAsm.compile();
        Program enProg = enAsm.compile();
        assertTrue("Unexpected Russian asm errors: " + ruAsm.getErrors(), ruAsm.getErrors().isEmpty());
        assertTrue("Unexpected English asm errors: " + enAsm.getErrors(), enAsm.getErrors().isEmpty());
        assertEquals(enProg.content.size(), ruProg.content.size());
        for (int addr = 0x10; addr < 0x10 + enProg.content.size(); addr++) {
            assertEquals("Mismatch at 0x" + Integer.toHexString(addr),
                    enProg.content.get(addr).value, ruProg.content.get(addr).value);
        }
    }
}

