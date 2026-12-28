
package simulator;

import java.util.List;

public class M2Test {

    public static void main(String[] args) {

        testConfig();
        testInstruction();
        testOperands();
        testLabel();
        testLineNumber();

        testError("Unknown Instruction", "ABC R1",
                ErrorCode.UNKNOWN_INSTRUCTION);

        testError("Invalid Register", "LOAD R6, 10",
                ErrorCode.INVALID_REGISTER);

        testError("Invalid Memory", "LOADM R1, [16]",
                ErrorCode.INVALID_MEMORY_ADDRESS);

        testError("Invalid Operand", "LOAD R1",
                ErrorCode.INVALID_OPERAND);

        testError("Undefined Label", "JMP MISSING",
                ErrorCode.LABEL_ERROR);

        testDuplicateLabel();
    }

    static void check(String name, boolean result) {
        if (result) {
            System.out.println(name + ": PASS");
        } else {
            System.out.println(name + ": FAIL");
        }
    }

    static void testConfig() {
        check("Configuration Test",
                SimConfig.REGISTER_COUNT == 6
                && SimConfig.MEMORY_SIZE == 16
                && SimConfig.VALUE_MIN == -32768
                && SimConfig.VALUE_MAX == 32767
                && SimConfig.MAX_STEPS == 1000);
    }

    static void testInstruction() {

        Parser parser = new Parser();

        List<Instruction> program = parser.parse(
                List.of("LOAD R1, 10", "HALT"));

        check("Instruction Test",
                program.size() == 2
                && program.get(0).getOpcode() == Opcode.LOAD
                && program.get(1).getOpcode() == Opcode.HALT);
    }

    static void testOperands() {

        Parser parser = new Parser();

        List<Instruction> program = parser.parse(
                List.of("LOAD R1, 10", "STORE [5], R1"));

        Instruction load = program.get(0);
        Instruction store = program.get(1);

        check("Operand Test",
                load.getOperand(0).getType() == OperandType.REGISTER
                && load.getOperand(0).getValue() == 1
                && load.getOperand(1).getType() == OperandType.IMMEDIATE
                && load.getOperand(1).getValue() == 10
                && store.getOperand(0).getType() == OperandType.MEMORY
                && store.getOperand(0).getValue() == 5);
    }

    static void testLabel() {

        Parser parser = new Parser();

        List<Instruction> program = parser.parse(
                List.of("JMP END", "LOAD R1, 10", "END: HALT"));

        check("Label Test",
                program.get(0).getOperand(0).getType()
                        == OperandType.LABEL
                && program.get(0).getOperand(0).getValue() == 2);
    }

    static void testLineNumber() {

        Parser parser = new Parser();

        List<Instruction> program = parser.parse(
                List.of("", "; Comment", "LOAD R1, 10", "HALT"));

        check("Line Number Test",
                program.get(0).getSourceLine() == 3
                && program.get(1).getSourceLine() == 4);
    }

    static void testError(String name, String source,
                          ErrorCode expected) {

        Parser parser = new Parser();

        try {
            parser.parse(List.of(source));
            check(name, false);

        } catch (SimulatorException e) {
            check(name,
                    e.getCode() == expected
                    && e.getSourceLine() == 1);
        }
    }

    static void testDuplicateLabel() {

        Parser parser = new Parser();

        try {
            parser.parse(List.of(
                    "LOOP: LOAD R1, 10",
                    "LOOP: HALT"));

            check("Duplicate Label", false);

        } catch (SimulatorException e) {
            check("Duplicate Label",
                    e.getCode() == ErrorCode.LABEL_ERROR
                    && e.getSourceLine() == 2);
        }
    }
}
