package ru.ifmo.cs.bcomp;

import org.junit.Test;
import ru.ifmo.cs.components.Register;

import static org.junit.Assert.*;

public class IOCtrlAdvTest {

    @Test
    public void testCDev4RegistersDataAndInterruptControl() throws Exception {
        BasicComp bcomp = new BasicComp();
        try {
            IOCtrl[] ctrls = bcomp.getIOCtrls();
            assertNotNull(ctrls);
            assertTrue("Expected at least 5 IO controllers", ctrls.length > 4);
            assertTrue("CDev-4 must be an IOCtrlAdv instance", ctrls[4] instanceof IOCtrlAdv);

            IOCtrlAdv dev4 = (IOCtrlAdv) ctrls[4];
            Register[] regs = dev4.getRegisters();
            assertEquals("IOCtrlAdv must expose 4 registers (DR0, DR1, State, Control)", 4, regs.length);

            dev4.setData(0xAB);
            assertEquals(0xAB, dev4.getData());

            assertFalse("CDev-4 must initially be not ready", dev4.isReady());
            dev4.setReady();
            assertTrue("CDev-4 must be ready after setReady()", dev4.isReady());

            // Enable interrupt bit (bit 3) in Control register and update IRQ state
            regs[3].setValue(0x08);
            dev4.updateStateIRQ();
            assertEquals(0x08, regs[3].getValue());
            assertTrue(dev4.isReady());
        } finally {
            bcomp.getCPU().stopCPU();
        }
    }
}
