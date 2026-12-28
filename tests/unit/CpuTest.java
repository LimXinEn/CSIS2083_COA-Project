package simulator;

import java.util.List;

public class CpuTest {

    public static void main(String[] args) {
        testPC();
        testStepCount();
        testE08();
        testE09();
    }

    static void check(String name, boolean result) {
        if (result) {
            System.out.println(name + ": PASS");
        } else {
            System.out.println(name + ": FAIL");
        }
    }

    static void testPC() {
        Machine machine = new Machine(new IoDevice());

        List<Instruction> program = List.of(
            new Instruction(Opcode.HALT, List.of(), 1)
        );

        Cpu cpu = new Cpu(machine, program,
                new Executor(), new TraceLogger(true));

        cpu.run();

        check("PC Test", machine.getPc() == 1
                && machine.isHalted());
    }

    static void testStepCount() {
        Machine machine = new Machine(new IoDevice());

        Operand r1 = new Operand(
                OperandType.REGISTER, 1, "R1");

        Operand value = new Operand(
                OperandType.IMMEDIATE, 10, "10");

        List<Instruction> program = List.of(
            new Instruction(Opcode.LOAD,
                    List.of(r1, value), 1),
            new Instruction(Opcode.HALT,
                    List.of(), 2)
        );

        Cpu cpu = new Cpu(machine, program,
                new Executor(), new TraceLogger(true));

        cpu.run();

        check("Step Count Test", cpu.getStepCount() == 2);
    }

    static void testE08() {
        Machine machine = new Machine(new IoDevice());

        List<Instruction> program = List.of();

        Cpu cpu = new Cpu(machine, program,
                new Executor(), new TraceLogger(true));

        try {
            cpu.run();
            check("E08 Test", false);
        } catch (SimulatorException e) {
            check("E08 Test",
                e.getCode() == ErrorCode.PC_OUT_OF_RANGE
                && cpu.getStepCount() == 0
                && machine.getPc() == 0);
        }
    }

    static void testE09() {
        Machine machine = new Machine(new IoDevice());

        Operand label = new Operand(
                OperandType.LABEL, 0, "L");

        List<Instruction> program = List.of(
            new Instruction(Opcode.JMP,
                    List.of(label), 1)
        );

        Cpu cpu = new Cpu(machine, program,
                new Executor(), new TraceLogger(true));

        try {
            cpu.run();
            check("E09 Test", false);
        } catch (SimulatorException e) {
            check("E09 Test",
                e.getCode() == ErrorCode.MAX_STEPS_EXCEEDED
                && cpu.getStepCount() == 1000
                && machine.getPc() == 0);
        }
    }
}