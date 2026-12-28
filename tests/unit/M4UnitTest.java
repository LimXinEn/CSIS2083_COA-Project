
package simulator;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class M4UnitTest {

    public static void main(String[] args) {

        testInput("85\n", 85, "Valid input");
        testInput("-32768\n", -32768, "Minimum input");
        testInput("32767\n", 32767, "Maximum input");
        testInput(" 10 \n", 10, "Trimmed input");

        testInvalidInput("abc\n", "Invalid input");
        testInvalidInput("\n", "Empty input");
        testInvalidInput("", "End of input");
        testInvalidInput("32768\n", "Out of range");
        testInvalidInput("99999999999999999999\n",
                         "Large number");

        testTrace();
        testQuietMode();
        testFinalState();
        testError();
    }

    private static void check(String name, boolean passed) {
        System.out.println(name + ": "
                + (passed ? "PASS" : "FAIL"));
    }

    private static void testInput(String input,
                                  int expected, String name) {

        System.setIn(new ByteArrayInputStream(
                input.getBytes(StandardCharsets.UTF_8)));

        PrintStream original = System.err;
        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

        System.setErr(new PrintStream(buffer));

        boolean passed;

        try {
            IoDevice io = new IoDevice();
            passed = io.readInt("INPUT R0 > ") == expected;
        } catch (SimulatorException e) {
            passed = false;
        } finally {
            System.setErr(original);
        }

        check(name, passed &&
                buffer.toString().equals("INPUT R0 > \n"));
    }

    private static void testInvalidInput(String input,
                                         String name) {

        System.setIn(new ByteArrayInputStream(
                input.getBytes(StandardCharsets.UTF_8)));

        PrintStream original = System.err;
        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

        System.setErr(new PrintStream(buffer));

        boolean passed = false;

        try {
            IoDevice io = new IoDevice();
            io.readInt("INPUT R0 > ");
        } catch (SimulatorException e) {
            passed = e.getCode() == ErrorCode.INVALID_INPUT
                    && e.getSourceLine() == 0;
        } finally {
            System.setErr(original);
        }

        check(name, passed &&
                buffer.toString().equals("INPUT R0 > \n"));
    }

    private static void testTrace() {

        Snapshot before = new Snapshot(
                new int[6], new int[16],
                false, false, 0);

        int[] registers = new int[6];
        registers[1] = 10;

        Snapshot after = new Snapshot(
                registers, new int[16],
                false, false, 1);

        Instruction ins = new Instruction(
                Opcode.LOAD,
                List.of(
                    new Operand(OperandType.REGISTER, 1, "R1"),
                    new Operand(OperandType.IMMEDIATE, 10, "10")
                ), 1);

        PrintStream original = System.out;
        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

        System.setOut(new PrintStream(buffer));

        try {
            TraceLogger trace = new TraceLogger(false);
            trace.logStep(1, ins, before, after, null);
        } finally {
            System.setOut(original);
        }

        String expected =
                "[Step 1] PC=0 | LOAD R1, 10\n"
                + "  R1: 0 -> 10\n"
                + "  PC: 0 -> 1\n";

        check("Trace format",
                buffer.toString().equals(expected));
    }

    private static void testQuietMode() {

        Snapshot state = new Snapshot(
                new int[6], new int[16],
                false, false, 0);

        Instruction ins = new Instruction(
                Opcode.OUTPUT,
                List.of(new Operand(
                    OperandType.REGISTER, 0, "R0")), 1);

        PrintStream original = System.out;
        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

        System.setOut(new PrintStream(buffer));

        try {
            TraceLogger trace = new TraceLogger(true);
            trace.logStep(1, ins, state, state, "OUTPUT: 0");
        } finally {
            System.setOut(original);
        }

        check("Quiet mode",
                buffer.toString().equals("OUTPUT: 0\n"));
    }

    private static void testFinalState() {

        Snapshot state = new Snapshot(
                new int[6], new int[16],
                false, false, 1);

        PrintStream original = System.out;
        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

        System.setOut(new PrintStream(buffer));

        try {
            TraceLogger trace = new TraceLogger(false);
            trace.logFinalState("HALTED", 1, state);
        } finally {
            System.setOut(original);
        }

        String expected =
                "========== FINAL STATE ==========\n"
                + "Status : HALTED (steps=1)\n"
                + "PC : 1\n"
                + "FLAGS : ZF=0 NF=0\n"
                + "REG : R0=0 R1=0 R2=0 R3=0 R4=0 R5=0\n"
                + "MEM : 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0\n";

        check("Final State format",
                buffer.toString().equals(expected));
    }

    private static void testError() {

        PrintStream original = System.err;
        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

        System.setErr(new PrintStream(buffer));

        try {
            TraceLogger trace = new TraceLogger(false);

            trace.logError(new SimulatorException(
                    ErrorCode.INVALID_INPUT,
                    "Invalid integer input", 1));
        } finally {
            System.setErr(original);
        }

        String expected =
                "ERROR [E06 INVALID_INPUT] line 1: "
                + "Invalid integer input\n";

        check("Error format",
                buffer.toString().equals(expected));
    }
}
