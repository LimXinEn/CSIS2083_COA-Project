
package simulator;

import java.util.StringJoiner;

public class TraceLogger {

    private final boolean quiet;

    public TraceLogger(boolean quiet) {
        this.quiet = quiet;
    }

    public void logStep(int step, Instruction ins,
                        Snapshot before, Snapshot after,
                        String ioNote) {

        if (quiet) {
            if (ioNote != null && ioNote.startsWith("OUTPUT:")) {
                System.out.print(ioNote + "\n");
            }
            return;
        }

        System.out.print(
            "[Step " + step + "] PC=" + before.pc()
            + " | " + formatInstruction(ins) + "\n"
        );

        int[] oldReg = before.registers();
        int[] newReg = after.registers();

        for (int i = 0; i < oldReg.length; i++) {
            if (oldReg[i] != newReg[i]) {
                System.out.print(
                    "  R" + i + ": "
                    + oldReg[i] + " -> " + newReg[i] + "\n"
                );
            }
        }

        int[] oldMem = before.memory();
        int[] newMem = after.memory();

        for (int i = 0; i < oldMem.length; i++) {
            if (oldMem[i] != newMem[i]) {
                System.out.print(
                    "  MEM[" + i + "]: "
                    + oldMem[i] + " -> " + newMem[i] + "\n"
                );
            }
        }

        if (before.zero() != after.zero()
                || before.negative() != after.negative()) {

            System.out.print(
                "  FLAGS: " + formatFlags(before)
                + " -> " + formatFlags(after) + "\n"
            );
        }

        if (ioNote != null) {
            System.out.print("  " + ioNote + "\n");
        }

        System.out.print(
            "  PC: " + before.pc()
            + " -> " + after.pc() + "\n"
        );
    }

    private String formatInstruction(Instruction ins) {

        StringJoiner operands = new StringJoiner(", ");

        for (Operand operand : ins.getOperands()) {

            switch (operand.getType()) {

                case REGISTER:
                    operands.add("R" + operand.getValue());
                    break;

                case IMMEDIATE:
                    operands.add(String.valueOf(operand.getValue()));
                    break;

                case MEMORY:
                    operands.add("[" + operand.getValue() + "]");
                    break;

                case LABEL:
                    operands.add(operand.getText());
                    break;
            }
        }

        if (ins.getOperands().isEmpty()) {
            return ins.getOpcode().name();
        }

        return ins.getOpcode().name() + " " + operands;
    }

    private String formatFlags(Snapshot state) {

        return "ZF=" + (state.zero() ? 1 : 0)
                + " NF=" + (state.negative() ? 1 : 0);
    }

    public void logError(SimulatorException e) {

        String message = "ERROR [" + e.getCode().getId()
                + " " + e.getCode().name() + "]";

        if (e.getSourceLine() > 0) {
            message += " line " + e.getSourceLine();
        }

        message += ": " + e.getDetail();

        System.err.print(message + "\n");
    }

    public void logFinalState(String status, int steps,
                              Snapshot finalState) {

        System.out.print(
            "========== FINAL STATE ==========\n"
        );

        System.out.print(
            "Status : " + status + " (steps=" + steps + ")\n"
        );

        System.out.print(
            "PC : " + finalState.pc() + "\n"
        );

        System.out.print(
            "FLAGS : " + formatFlags(finalState) + "\n"
        );

        int[] registers = finalState.registers();
        StringJoiner reg = new StringJoiner(" ");

        for (int i = 0; i < registers.length; i++) {
            reg.add("R" + i + "=" + registers[i]);
        }

        System.out.print("REG : " + reg + "\n");

        StringJoiner mem = new StringJoiner(" ");

        for (int value : finalState.memory()) {
            mem.add(String.valueOf(value));
        }

        System.out.print("MEM : " + mem + "\n");
    }

    public void logUsage(String message) {
        System.err.print(message + "\n");
    }
}
