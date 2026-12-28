package simulator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public class GuiSessionTest {
    private static int passed = 0;
    private static int failed = 0;

    private static final String SUM_1_TO_N = String.join("\n",
            "; sum_1_to_n.asm Input N (0 to 100), output 1+2+...+N. If N is negative, output -1",
            " INPUT R0 ; R0 = N",
            " CMP R0, 0",
            " JN BAD ; N < 0",
            " LOAD R1, 0 ; R1 = sum",
            " ADD R3, R0, 0 ; R3 = counter (copy of N)",
            "LOOP: CMP R3, 0",
            " JZ DONE",
            " ADD R1, R1, R3 ; sum += counter",
            " SUB R3, R3, 1 ; counter--",
            " JMP LOOP",
            "DONE: STORE [0], R1 ; MEM[0] = sum",
            " LOADM R4, [0] ; R4 = MEM[0]",
            " OUTPUT R4",
            " HALT",
            "BAD: LOAD R4, -1",
            " OUTPUT R4",
            " HALT");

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
        System.out.println((ok ? "PASS" : "FAIL") + " | " + name + " | expected: " + oneLine(expected)
                + " | actual: " + oneLine(actual));
    }

    private static String oneLine(String text) {
        return text.replace("\n", "\\n");
    }

    private static List<String> lines(String text) {
        return Arrays.asList(text.split("\r?\n", -1));
    }

    private static void runAll(GuiSession s) {
        while (s.step()) {
            if (s.isFinished()) {
                break;
            }
        }
    }

    private static void runAllWithInput(GuiSession s, String... inputs) {
        int next = 0;
        while (!s.isFinished()) {
            if (s.needsInput()) {
                s.provideInput(next < inputs.length ? inputs[next++] : "");
            }
            s.step();
        }
    }

    private static String stdout(GuiSession s) {
        StringBuilder sb = new StringBuilder();
        for (String line : s.outputs()) {
            sb.append(line).append('\n');
        }
        sb.append(s.finalState());
        return sb.toString();
    }

    private static String file(String name) throws IOException {
        return Files.readString(Path.of(name), StandardCharsets.UTF_8).replace("\r", "");
    }

    private static String statusLine(GuiSession s) {
        return s.finalState().split("\n")[1];
    }

    private static void testBaselineExamples() throws IOException {
        section("GuiSession: Baseline 4.3 to 4.5 examples (same text as the command line)");

        GuiSession trace = new GuiSession(lines("LOAD R1, 10\nLOAD R2, 20\nADD R3, R1, R2\nSTORE [5], R3\nOUTPUT R3\nHALT"));
        StringBuilder all = new StringBuilder();
        while (!trace.isFinished()) {
            if (trace.step()) {
                all.append(trace.lastTrace());
            }
        }
        all.append(trace.finalState());
        String expectedTrace = "[Step 1] PC=0 | LOAD R1, 10\n  R1: 0 -> 10\n  PC: 0 -> 1\n"
                + "[Step 2] PC=1 | LOAD R2, 20\n  R2: 0 -> 20\n  PC: 1 -> 2\n"
                + "[Step 3] PC=2 | ADD R3, R1, R2\n  R3: 0 -> 30\n  PC: 2 -> 3\n"
                + "[Step 4] PC=3 | STORE [5], R3\n  MEM[5]: 0 -> 30\n  PC: 3 -> 4\n"
                + "[Step 5] PC=4 | OUTPUT R3\n  OUTPUT: 30\n  PC: 4 -> 5\n"
                + "[Step 6] PC=5 | HALT\n  PC: 5 -> 6\n"
                + "========== FINAL STATE ==========\nStatus : HALTED (steps=6)\nPC : 6\nFLAGS : ZF=0 NF=0\n"
                + "REG : R0=0 R1=10 R2=20 R3=30 R4=0 R5=0\nMEM : 0 0 0 0 0 30 0 0 0 0 0 0 0 0 0 0\n";
        check("trace_demo: Trace and Final State", expectedTrace, all.toString());

        GuiSession cmp = new GuiSession(lines("LOAD R1, 3\nCMP R1, 5\nHALT"));
        cmp.step();
        cmp.step();
        check("CMP step shows the Flags line", "[Step 2] PC=1 | CMP R1, 5\n  FLAGS: ZF=0 NF=0 -> ZF=0 NF=1\n  PC: 1 -> 2\n",
                cmp.lastTrace());

        GuiSession jump = new GuiSession(lines("JMP END\nEND: HALT"));
        jump.step();
        check("LABEL operand is shown with its text", "[Step 1] PC=0 | JMP END\n  PC: 0 -> 1\n", jump.lastTrace());

        for (String name : new String[] {"edge_demo", "and_demo"}) {
            GuiSession s = new GuiSession(lines(file("tests/" + name + ".asm")));
            runAll(s);
            check(name + " (same as tests/" + name + ".expected)", file("tests/" + name + ".expected"), stdout(s));
        }

        GuiSession ov = new GuiSession(lines(file("tests/overflow.asm")));
        runAll(ov);
        check("overflow: Final State", file("tests/overflow.expected"), stdout(ov));
        check("overflow: error text starts like overflow.err", file("tests/overflow.err").trim(),
                GuiSession.errorMessage(ov.error()).split(":")[0]);

        String[][] sums = {
                {"4", "OUTPUT: 10\n========== FINAL STATE ==========\nStatus : HALTED (steps=31)\nPC : 14\nFLAGS : ZF=1 NF=0\nREG : R0=4 R1=10 R2=0 R3=0 R4=10 R5=0\nMEM : 10 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0\n"},
                {"0", "OUTPUT: 0\n========== FINAL STATE ==========\nStatus : HALTED (steps=11)\nPC : 14\nFLAGS : ZF=1 NF=0\nREG : R0=0 R1=0 R2=0 R3=0 R4=0 R5=0\nMEM : 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0\n"},
                {"-1", "OUTPUT: -1\n========== FINAL STATE ==========\nStatus : HALTED (steps=6)\nPC : 17\nFLAGS : ZF=0 NF=1\nREG : R0=-1 R1=0 R2=0 R3=0 R4=-1 R5=0\nMEM : 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0\n"}};
        for (String[] c : sums) {
            GuiSession s = new GuiSession(lines(SUM_1_TO_N));
            runAllWithInput(s, c[0]);
            check("sum_1_to_n with input " + c[0] + " (Baseline 4.2)", c[1], stdout(s));
        }

        GuiSession forever = new GuiSession(lines("LOOP: JMP LOOP"));
        runAll(forever);
        check("loop_forever (Baseline 4.5)",
                "========== FINAL STATE ==========\nStatus : ERROR E09 (steps=1000)\nPC : 0\nFLAGS : ZF=0 NF=0\nREG : R0=0 R1=0 R2=0 R3=0 R4=0 R5=0\nMEM : 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0\n",
                forever.finalState());
    }

    private static void testErrorsAndInput() {
        section("GuiSession: errors, INPUT and stepping");

        GuiSession noHalt = new GuiSession(lines("LOAD R1, 1"));
        runAll(noHalt);
        check("program without HALT: E08 and PC not increased", "Status : ERROR E08 (steps=1)",
                statusLine(noHalt));
        check("E08 message has no line number (Baseline 3.7 example)",
                "ERROR [E08 PC_OUT_OF_RANGE]: PC=1 is outside the program (size 1)",
                GuiSession.errorMessage(noHalt.error()));

        GuiSession bad = new GuiSession(lines("INPUT R1\nOUTPUT R1\nHALT"));
        check("needsInput before INPUT", "true", String.valueOf(bad.needsInput()));
        check("input prompt", "INPUT R1 > ", bad.inputPrompt());
        bad.provideInput(" 12 ");
        check("needsInput is false once the value is given", "false", String.valueOf(bad.needsInput()));
        bad.step();
        check("INPUT trims the text", "R1=12", "R1=" + bad.snapshot().registers()[1]);
        check("INPUT trace line", "[Step 1] PC=0 | INPUT R1\n  R1: 0 -> 12\n  INPUT: R1 <- 12\n  PC: 0 -> 1\n",
                bad.lastTrace());

        String[] wrong = {"abc", "", "40000", "-32769", "1.5", "0x10", "99999999999999999999"};
        for (String text : wrong) {
            GuiSession s = new GuiSession(lines("INPUT R1\nHALT"));
            s.provideInput(text);
            s.step();
            check("INPUT '" + text + "' gives E06 on line 1", "ERROR [E06 INVALID_INPUT] line 1",
                    s.error() == null ? "no error" : GuiSession.errorMessage(s.error()).split(":")[0]);
            check("INPUT '" + text + "' leaves R1 and the step count", "R1=0 steps=0",
                    "R1=" + s.snapshot().registers()[1] + " steps=" + s.stepCount());
        }

        GuiSession edge = new GuiSession(lines("INPUT R1\nINPUT R2\nHALT"));
        edge.provideInput("-32768");
        edge.step();
        edge.provideInput("32767");
        edge.step();
        check("INPUT accepts both limits", "R1=-32768 R2=32767",
                "R1=" + edge.snapshot().registers()[1] + " R2=" + edge.snapshot().registers()[2]);

        GuiSession noValue = new GuiSession(lines("INPUT R1\nHALT"));
        noValue.step();
        check("step() on INPUT without a value gives E06", "E06", noValue.error().getCode().getId());

        GuiSession done = new GuiSession(lines("HALT"));
        done.step();
        boolean again = done.step();
        check("step() after HALT does nothing", "false steps=1 halted=true",
                again + " steps=" + done.stepCount() + " halted=" + done.isHalted());

        GuiSession two = new GuiSession(lines("LOAD R1, 7\nHALT"));
        two.step();
        check("after one step: before and after Snapshots", "R1: 0 -> 7 PC: 0 -> 1",
                "R1: " + two.lastBefore().registers()[1] + " -> " + two.lastAfter().registers()[1]
                        + " PC: " + two.lastBefore().pc() + " -> " + two.lastAfter().pc());
        check("lastInstruction", "LOAD R1, 7", GuiSession.describe(two.lastInstruction()));

        GuiSession runtime = new GuiSession(lines("LOAD R1, 5\nOUTPUT R1\nADD R2, R1, 32767\nHALT"));
        runAll(runtime);
        check("E07 on line 3 keeps the earlier OUTPUT",
                "ERROR [E07 OVERFLOW] line 3 outputs=[OUTPUT: 5] steps=2",
                GuiSession.errorMessage(runtime.error()).split(":")[0] + " outputs=" + runtime.outputs()
                        + " steps=" + runtime.stepCount());

        boolean parseError;
        String parseCode = "";
        try {
            new GuiSession(lines("LOAD R6, 1"));
            parseError = false;
        } catch (SimulatorException e) {
            parseError = true;
            parseCode = GuiSession.errorMessage(e).split(":")[0];
        }
        check("Parse errors come out of the constructor", "true ERROR [E03 INVALID_REGISTER] line 1",
                parseError + " " + parseCode);
    }

    public static void main(String[] args) throws IOException {
        testBaselineExamples();
        testErrorsAndInput();
        System.out.println();
        System.out.println("Result: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
