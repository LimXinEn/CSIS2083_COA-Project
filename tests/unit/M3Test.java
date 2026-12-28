package simulator;

import java.util.Arrays;
import java.util.List;

public class M3Test {
    private static int passed = 0;
    private static int failed = 0;

    private static void section(String title) {
        System.out.println();
        System.out.println("== " + title + " ==");
    }

    private static void check(String name, String expected, String actual) {
        boolean ok = expected.equals(actual);
        if (ok) {
            passed++;
        } else {
            failed++;
        }
        System.out.println((ok ? "PASS" : "FAIL") + " | " + name + " | expected: " + expected + " | actual: " + actual);
    }

    private static Operand reg(int n) {
        return new Operand(OperandType.REGISTER, n, "R" + n);
    }

    private static Operand imm(int v) {
        return new Operand(OperandType.IMMEDIATE, v, String.valueOf(v));
    }

    private static Operand mem(int n) {
        return new Operand(OperandType.MEMORY, n, "[" + n + "]");
    }

    private static Operand label(int index) {
        return new Operand(OperandType.LABEL, index, "L" + index);
    }

    private static Instruction ins(Opcode op, int line, Operand... operands) {
        return new Instruction(op, Arrays.asList(operands), line);
    }

    private static class FakeIo extends IoDevice {
        private final int[] values;
        private int next = 0;
        private String lastPrompt = null;

        FakeIo(int... values) {
            this.values = values;
        }

        @Override
        public int readInt(String prompt) {
            lastPrompt = prompt;
            if (next >= values.length) {
                throw new SimulatorException(ErrorCode.INVALID_INPUT, "no more input", 0);
            }
            return values[next++];
        }
    }

    private static Machine newMachine() {
        return new Machine(new FakeIo());
    }

    private static String codeOf(Runnable action) {
        try {
            action.run();
            return "no error";
        } catch (SimulatorException e) {
            return e.getCode().getId();
        }
    }

    private static String errorOf(Instruction instruction, Machine machine) {
        try {
            new Executor().execute(instruction, machine);
            return "no error";
        } catch (SimulatorException e) {
            return e.getCode().getId() + " line " + e.getSourceLine();
        }
    }

    private static String r(Machine m, int index) {
        return "R" + index + "=" + m.getReg(index);
    }

    private static String flags(Machine m) {
        return "ZF=" + (m.isZero() ? 1 : 0) + " NF=" + (m.isNegative() ? 1 : 0);
    }

    private static String pc(Machine m) {
        return "PC=" + m.getPc();
    }

    private static void testSnapshot() {
        section("Snapshot");
        int[] regs = {1, 2, 3, 4, 5, 6};
        int[] memory = new int[16];
        memory[5] = 99;
        Snapshot s = new Snapshot(regs, memory, true, false, 7);

        regs[0] = 100;
        memory[5] = -1;
        check("constructor copies the arrays", "R0=1 MEM5=99", "R0=" + s.registers()[0] + " MEM5=" + s.memory()[5]);

        s.registers()[1] = 555;
        s.memory()[5] = 555;
        check("getters return copies", "R1=2 MEM5=99", "R1=" + s.registers()[1] + " MEM5=" + s.memory()[5]);

        check("flags and pc", "ZF=1 NF=0 PC=7",
                "ZF=" + (s.zero() ? 1 : 0) + " NF=" + (s.negative() ? 1 : 0) + " PC=" + s.pc());
    }

    private static void testMachine() {
        section("Machine");
        Machine m = newMachine();
        Snapshot s = m.snapshot();
        check("initial state", "R=0 MEM=0 ZF=0 NF=0 PC=0 halted=false",
                "R=" + Arrays.stream(s.registers()).sum() + " MEM=" + Arrays.stream(s.memory()).sum()
                        + " ZF=" + (s.zero() ? 1 : 0) + " NF=" + (s.negative() ? 1 : 0)
                        + " PC=" + s.pc() + " halted=" + m.isHalted());

        m.setReg(5, 32767);
        m.setReg(0, -32768);
        check("setReg accepts both limits", "R5=32767 R0=-32768", r(m, 5) + " " + r(m, 0));

        check("getReg(-1)", "E03", codeOf(() -> newMachine().getReg(-1)));
        check("getReg(6)", "E03", codeOf(() -> newMachine().getReg(6)));
        check("setReg(6, 1)", "E03", codeOf(() -> newMachine().setReg(6, 1)));

        Machine m2 = newMachine();
        m2.setReg(1, 7);
        check("setReg(1, 32768)", "E07", codeOf(() -> m2.setReg(1, 32768)));
        check("setReg(1, -32769)", "E07", codeOf(() -> m2.setReg(1, -32769)));
        check("Register keeps its old value after E07", "R1=7", r(m2, 1));

        m.writeMem(15, -5);
        check("writeMem / readMem at address 15", "-5", String.valueOf(m.readMem(15)));
        check("readMem(16)", "E04", codeOf(() -> newMachine().readMem(16)));
        check("readMem(-1)", "E04", codeOf(() -> newMachine().readMem(-1)));
        check("writeMem(16, 1)", "E04", codeOf(() -> newMachine().writeMem(16, 1)));

        Machine m3 = newMachine();
        check("writeMem(0, 40000)", "E07", codeOf(() -> m3.writeMem(0, 40000)));
        check("Memory keeps its old value after E07", "0", String.valueOf(m3.readMem(0)));

        m.setFlags(true, true);
        check("setFlags", "ZF=1 NF=1", flags(m));
        m.setPc(9);
        check("setPc / getPc", "PC=9", pc(m));
        m.halt();
        check("halt", "true", String.valueOf(m.isHalted()));

        m.setIoNote("OUTPUT: 5");
        String first = m.takeIoNote();
        String second = m.takeIoNote();
        check("takeIoNote returns the note, then clears it", "OUTPUT: 5 / null", first + " / " + second);

        Snapshot snap = m.snapshot();
        m.setReg(2, 8);
        check("snapshot is not changed by later writes", "R2=0", "R2=" + snap.registers()[2]);

        String lineOfMachineError;
        try {
            newMachine().getReg(9);
            lineOfMachineError = "no error";
        } catch (SimulatorException e) {
            lineOfMachineError = String.valueOf(e.getSourceLine());
        }
        check("errors thrown by Machine have sourceLine 0", "0", lineOfMachineError);
    }

    private static void testInstructions() {
        section("Executor: each Instruction");
        Machine m = newMachine();
        Executor ex = new Executor();

        ex.execute(ins(Opcode.LOAD, 1, reg(1), imm(10)), m);
        check("LOAD R1, 10", "R1=10", r(m, 1));

        ex.execute(ins(Opcode.LOAD, 1, reg(2), imm(-20)), m);
        check("LOAD R2, -20", "R2=-20", r(m, 2));

        ex.execute(ins(Opcode.STORE, 2, mem(5), reg(1)), m);
        check("STORE [5], R1", "MEM[5]=10", "MEM[5]=" + m.readMem(5));

        ex.execute(ins(Opcode.LOADM, 3, reg(4), mem(5)), m);
        check("LOADM R4, [5]", "R4=10", r(m, 4));

        ex.execute(ins(Opcode.ADD, 4, reg(3), reg(1), reg(2)), m);
        check("ADD R3, R1, R2 (10 + -20)", "R3=-10", r(m, 3));

        ex.execute(ins(Opcode.ADD, 4, reg(3), reg(1), imm(5)), m);
        check("ADD R3, R1, 5", "R3=15", r(m, 3));

        ex.execute(ins(Opcode.SUB, 5, reg(3), reg(1), reg(2)), m);
        check("SUB R3, R1, R2 (10 - -20)", "R3=30", r(m, 3));

        ex.execute(ins(Opcode.SUB, 5, reg(3), reg(1), imm(3)), m);
        check("SUB R3, R1, 3", "R3=7", r(m, 3));

        ex.execute(ins(Opcode.LOAD, 1, reg(1), imm(12)), m);
        ex.execute(ins(Opcode.LOAD, 1, reg(2), imm(10)), m);
        ex.execute(ins(Opcode.AND, 6, reg(3), reg(1), reg(2)), m);
        check("AND R3, R1, R2 (12 AND 10)", "R3=8", r(m, 3));
        ex.execute(ins(Opcode.AND, 6, reg(3), reg(1), imm(5)), m);
        check("AND R3, R1, 5 (12 AND 5)", "R3=4", r(m, 3));
        ex.execute(ins(Opcode.AND, 6, reg(3), reg(1), imm(-1)), m);
        check("AND R3, R1, -1 (12 AND -1)", "R3=12", r(m, 3));

        ex.execute(ins(Opcode.CMP, 7, reg(1), reg(1)), m);
        check("CMP R1, R1 (equal)", "ZF=1 NF=0", flags(m));
        ex.execute(ins(Opcode.CMP, 7, reg(2), reg(1)), m);
        check("CMP R2, R1 (10 < 12)", "ZF=0 NF=1", flags(m));
        ex.execute(ins(Opcode.CMP, 7, reg(1), imm(3)), m);
        check("CMP R1, 3 (12 > 3)", "ZF=0 NF=0", flags(m));

        ex.execute(ins(Opcode.CMP, 7, reg(1), imm(99)), m);
        check("CMP does not change the Register", "R1=12", r(m, 1));

        ex.execute(ins(Opcode.CMP, 7, reg(2), reg(1)), m);
        ex.execute(ins(Opcode.AND, 8, reg(0), reg(1), imm(3)), m);
        check("AND with result 0 leaves the Flags unchanged", "R0=0 ZF=0 NF=1", r(m, 0) + " " + flags(m));
        ex.execute(ins(Opcode.ADD, 8, reg(0), reg(1), imm(0)), m);
        ex.execute(ins(Opcode.SUB, 8, reg(0), reg(1), reg(1)), m);
        check("ADD and SUB leave the Flags unchanged", "R0=0 ZF=0 NF=1", r(m, 0) + " " + flags(m));

        Machine j = newMachine();
        j.setPc(3);
        ex.execute(ins(Opcode.JMP, 1, label(8)), j);
        check("JMP 8", "PC=8", pc(j));

        j.setPc(3);
        j.setFlags(false, false);
        ex.execute(ins(Opcode.JZ, 1, label(8)), j);
        check("JZ 8 with ZF=0 (not taken)", "PC=3", pc(j));
        j.setFlags(true, false);
        ex.execute(ins(Opcode.JZ, 1, label(8)), j);
        check("JZ 8 with ZF=1 (taken)", "PC=8", pc(j));

        j.setPc(3);
        j.setFlags(false, false);
        ex.execute(ins(Opcode.JN, 1, label(9)), j);
        check("JN 9 with NF=0 (not taken)", "PC=3", pc(j));
        j.setFlags(false, true);
        ex.execute(ins(Opcode.JN, 1, label(9)), j);
        check("JN 9 with NF=1 (taken)", "PC=9", pc(j));

        Machine o = newMachine();
        o.setReg(3, -7);
        ex.execute(ins(Opcode.OUTPUT, 1, reg(3)), o);
        check("OUTPUT R3 sets the note", "OUTPUT: -7", o.takeIoNote());

        FakeIo io = new FakeIo(85);
        Machine in = new Machine(io);
        ex.execute(ins(Opcode.INPUT, 1, reg(1)), in);
        check("INPUT R1 reads into the Register", "R1=85", r(in, 1));
        check("INPUT prompt", "INPUT R1 > ", io.lastPrompt);
        check("INPUT sets the note", "INPUT: R1 <- 85", in.takeIoNote());

        Machine h = newMachine();
        ex.execute(ins(Opcode.HALT, 1), h);
        check("HALT stops the machine", "halted=true " + "PC=0", "halted=" + h.isHalted() + " " + pc(h));
        check("Instructions without I/O leave no note", "null", String.valueOf(h.takeIoNote()));
    }

    private static void testReadBeforeWriteAndErrors() {
        section("Executor: read before write and errors");
        Executor ex = new Executor();

        Machine m = newMachine();
        m.setReg(1, 10);
        ex.execute(ins(Opcode.ADD, 1, reg(1), reg(1), reg(1)), m);
        check("ADD R1, R1, R1 with R1=10", "R1=20", r(m, 1));

        m.setReg(1, 10);
        ex.execute(ins(Opcode.SUB, 1, reg(1), reg(1), reg(1)), m);
        check("SUB R1, R1, R1 with R1=10", "R1=0", r(m, 1));

        m.setReg(1, 12);
        ex.execute(ins(Opcode.AND, 1, reg(1), reg(1), reg(1)), m);
        check("AND R1, R1, R1 with R1=12", "R1=12", r(m, 1));

        Machine o = newMachine();
        o.setReg(1, 32767);
        o.setReg(2, 1);
        o.setReg(3, 55);
        check("ADD R3, R1, R2 with 32767 + 1 (line 3)", "E07 line 3", errorOf(ins(Opcode.ADD, 3, reg(3), reg(1), reg(2)), o));
        check("Rd keeps its old value after E07", "R3=55", r(o, 3));

        o.setReg(1, -32768);
        check("SUB R3, R1, 1 with -32768 - 1 (line 4)", "E07 line 4", errorOf(ins(Opcode.SUB, 4, reg(3), reg(1), imm(1)), o));
        check("Rd keeps its old value after E07 (SUB)", "R3=55", r(o, 3));

        o.setReg(1, 32767);
        check("ADD R1, R1, 1 with R1=32767 (line 5)", "E07 line 5", errorOf(ins(Opcode.ADD, 5, reg(1), reg(1), imm(1)), o));
        check("Rd that is also a source keeps its old value", "R1=32767", r(o, 1));

        Machine e = newMachine();
        check("LOAD R9, 1 (line 6)", "E03 line 6", errorOf(ins(Opcode.LOAD, 6, reg(9), imm(1)), e));
        check("ADD R1, R2, R7 (line 7)", "E03 line 7", errorOf(ins(Opcode.ADD, 7, reg(1), reg(2), reg(7)), e));
        check("OUTPUT R6 (line 8)", "E03 line 8", errorOf(ins(Opcode.OUTPUT, 8, reg(6)), e));
        check("STORE [16], R1 (line 9)", "E04 line 9", errorOf(ins(Opcode.STORE, 9, mem(16), reg(1)), e));
        check("LOADM R1, [-1] (line 10)", "E04 line 10", errorOf(ins(Opcode.LOADM, 10, reg(1), mem(-1)), e));

        Machine w = newMachine();
        w.setReg(1, 5);
        w.writeMem(2, 8);
        errorOf(ins(Opcode.STORE, 1, mem(99), reg(1)), w);
        errorOf(ins(Opcode.LOADM, 1, reg(1), mem(99)), w);
        check("failed Instructions change nothing", "R1=5 MEM[2]=8", r(w, 1) + " MEM[2]=" + w.readMem(2));

        Machine in = new Machine(new FakeIo());
        in.setReg(1, 4);
        check("INPUT with no input (line 12)", "E06 line 12", errorOf(ins(Opcode.INPUT, 12, reg(1)), in));
        check("failed INPUT: Register and note", "R1=4 note=null", r(in, 1) + " note=" + in.takeIoNote());

        Machine keep = new Machine(new IoDevice() {
            @Override
            public int readInt(String prompt) {
                throw new SimulatorException(ErrorCode.INVALID_INPUT, "preset line", 99);
            }
        });
        check("an error that already has a source line keeps it", "E06 line 99", errorOf(ins(Opcode.INPUT, 5, reg(1)), keep));

        Machine wide = new Machine(new FakeIo(40000));
        check("INPUT value outside the range is not stored", "E07 line 2 R1=0",
                errorOf(ins(Opcode.INPUT, 2, reg(1)), wide) + " " + r(wide, 1));
    }

    private static String run(List<Instruction> program, int... inputs) {
        Machine m = new Machine(new FakeIo(inputs));
        Executor ex = new Executor();
        StringBuilder out = new StringBuilder();
        int steps = 0;
        String status = "HALTED";
        try {
            while (!m.isHalted()) {
                int pc = m.getPc();
                if (pc < 0 || pc >= program.size()) {
                    throw new SimulatorException(ErrorCode.PC_OUT_OF_RANGE, "PC out of range", 0);
                }
                if (steps == SimConfig.MAX_STEPS) {
                    throw new SimulatorException(ErrorCode.MAX_STEPS_EXCEEDED, "too many steps", 0);
                }
                Instruction i = program.get(pc);
                m.setPc(pc + 1);
                ex.execute(i, m);
                steps++;
                String note = m.takeIoNote();
                if (note != null && note.startsWith("OUTPUT")) {
                    out.append(note).append(" / ");
                }
            }
        } catch (SimulatorException e) {
            status = "ERROR " + e.getCode().getId();
        }
        Snapshot s = m.snapshot();
        out.append("Status: ").append(status).append(" (steps=").append(steps).append(") / ");
        out.append("PC: ").append(s.pc()).append(" / ");
        out.append("FLAGS: ZF=").append(s.zero() ? 1 : 0).append(" NF=").append(s.negative() ? 1 : 0).append(" / ");
        StringBuilder regs = new StringBuilder("REG:");
        for (int i = 0; i < s.registers().length; i++) {
            regs.append(" R").append(i).append('=').append(s.registers()[i]);
        }
        out.append(regs).append(" / ");
        StringBuilder cells = new StringBuilder("MEM:");
        for (int v : s.memory()) {
            cells.append(' ').append(v);
        }
        out.append(cells);
        return out.toString();
    }

    private static void testPrograms() {
        section("Whole programs (hand-built Instructions, Cpu step imitated in run())");

        List<Instruction> edge = List.of(
                ins(Opcode.LOAD, 1, reg(1), imm(32767)),
                ins(Opcode.LOAD, 2, reg(2), imm(-32768)),
                ins(Opcode.OUTPUT, 3, reg(1)),
                ins(Opcode.OUTPUT, 4, reg(2)),
                ins(Opcode.ADD, 5, reg(3), reg(1), reg(2)),
                ins(Opcode.OUTPUT, 6, reg(3)),
                ins(Opcode.ADD, 7, reg(3), reg(3), reg(3)),
                ins(Opcode.OUTPUT, 8, reg(3)),
                ins(Opcode.STORE, 9, mem(15), reg(3)),
                ins(Opcode.LOADM, 10, reg(4), mem(15)),
                ins(Opcode.OUTPUT, 11, reg(4)),
                ins(Opcode.HALT, 12));
        check("edge_demo (Baseline 4.4)",
                "OUTPUT: 32767 / OUTPUT: -32768 / OUTPUT: -1 / OUTPUT: -2 / OUTPUT: -2 / "
                        + "Status: HALTED (steps=12) / PC: 12 / FLAGS: ZF=0 NF=0 / "
                        + "REG: R0=0 R1=32767 R2=-32768 R3=-2 R4=-2 R5=0 / "
                        + "MEM: 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 -2",
                run(edge));

        List<Instruction> and = List.of(
                ins(Opcode.LOAD, 1, reg(1), imm(12)),
                ins(Opcode.LOAD, 2, reg(2), imm(10)),
                ins(Opcode.CMP, 3, reg(2), reg(1)),
                ins(Opcode.AND, 4, reg(3), reg(1), reg(2)),
                ins(Opcode.OUTPUT, 5, reg(3)),
                ins(Opcode.AND, 6, reg(4), reg(1), imm(5)),
                ins(Opcode.OUTPUT, 7, reg(4)),
                ins(Opcode.AND, 8, reg(5), reg(1), imm(-1)),
                ins(Opcode.OUTPUT, 9, reg(5)),
                ins(Opcode.AND, 10, reg(0), reg(1), imm(3)),
                ins(Opcode.OUTPUT, 11, reg(0)),
                ins(Opcode.HALT, 12));
        check("and_demo (Baseline 4.4)",
                "OUTPUT: 8 / OUTPUT: 4 / OUTPUT: 12 / OUTPUT: 0 / "
                        + "Status: HALTED (steps=12) / PC: 12 / FLAGS: ZF=0 NF=1 / "
                        + "REG: R0=0 R1=12 R2=10 R3=8 R4=4 R5=12 / "
                        + "MEM: 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0",
                run(and));

        List<Instruction> overflow = List.of(
                ins(Opcode.LOAD, 1, reg(1), imm(32767)),
                ins(Opcode.LOAD, 2, reg(2), imm(1)),
                ins(Opcode.ADD, 3, reg(3), reg(1), reg(2)));
        check("overflow (Baseline 4.5)",
                "Status: ERROR E07 (steps=2) / PC: 3 / FLAGS: ZF=0 NF=0 / "
                        + "REG: R0=0 R1=32767 R2=1 R3=0 R4=0 R5=0 / "
                        + "MEM: 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0",
                run(overflow));

        List<Instruction> sum = List.of(
                ins(Opcode.INPUT, 2, reg(0)),
                ins(Opcode.CMP, 3, reg(0), imm(0)),
                ins(Opcode.JN, 4, label(14)),
                ins(Opcode.LOAD, 5, reg(1), imm(0)),
                ins(Opcode.ADD, 6, reg(3), reg(0), imm(0)),
                ins(Opcode.CMP, 7, reg(3), imm(0)),
                ins(Opcode.JZ, 8, label(10)),
                ins(Opcode.ADD, 9, reg(1), reg(1), reg(3)),
                ins(Opcode.SUB, 10, reg(3), reg(3), imm(1)),
                ins(Opcode.JMP, 11, label(5)),
                ins(Opcode.STORE, 12, mem(0), reg(1)),
                ins(Opcode.LOADM, 13, reg(4), mem(0)),
                ins(Opcode.OUTPUT, 14, reg(4)),
                ins(Opcode.HALT, 15),
                ins(Opcode.LOAD, 16, reg(4), imm(-1)),
                ins(Opcode.OUTPUT, 17, reg(4)),
                ins(Opcode.HALT, 18));
        check("sum_1_to_n with input 4 (Baseline 4.2)",
                "OUTPUT: 10 / Status: HALTED (steps=31) / PC: 14 / FLAGS: ZF=1 NF=0 / "
                        + "REG: R0=4 R1=10 R2=0 R3=0 R4=10 R5=0 / "
                        + "MEM: 10 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0",
                run(sum, 4));
        check("sum_1_to_n with input 0 (Baseline 4.2)",
                "OUTPUT: 0 / Status: HALTED (steps=11) / PC: 14 / FLAGS: ZF=1 NF=0 / "
                        + "REG: R0=0 R1=0 R2=0 R3=0 R4=0 R5=0 / "
                        + "MEM: 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0",
                run(sum, 0));
        check("sum_1_to_n with input -1 (Baseline 4.2)",
                "OUTPUT: -1 / Status: HALTED (steps=6) / PC: 17 / FLAGS: ZF=0 NF=1 / "
                        + "REG: R0=-1 R1=0 R2=0 R3=0 R4=-1 R5=0 / "
                        + "MEM: 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0",
                run(sum, -1));
    }

    public static void main(String[] args) {
        testSnapshot();
        testMachine();
        testInstructions();
        testReadBeforeWriteAndErrors();
        testPrograms();
        System.out.println();
        System.out.println("Result: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
