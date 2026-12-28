package simulator;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

public class GuiSession {
    private static final Pattern INTEGER = Pattern.compile("-?[0-9]+");

    private static class GuiIo extends IoDevice {
        private String pending = null;

        void supply(String text) {
            pending = text;
        }

        boolean hasPending() {
            return pending != null;
        }

        @Override
        public int readInt(String prompt) {
            String text = pending;
            pending = null;
            if (text == null) {
                throw new SimulatorException(ErrorCode.INVALID_INPUT, "no input was given", 0);
            }
            String trimmed = text.trim();
            if (!INTEGER.matcher(trimmed).matches()) {
                throw new SimulatorException(ErrorCode.INVALID_INPUT, "'" + trimmed + "' is not a valid integer", 0);
            }
            BigInteger value = new BigInteger(trimmed);
            if (value.compareTo(BigInteger.valueOf(SimConfig.VALUE_MIN)) < 0
                    || value.compareTo(BigInteger.valueOf(SimConfig.VALUE_MAX)) > 0) {
                throw new SimulatorException(ErrorCode.INVALID_INPUT,
                        "'" + trimmed + "' is outside " + SimConfig.VALUE_MIN + " to " + SimConfig.VALUE_MAX, 0);
            }
            return value.intValue();
        }
    }

    private final List<Instruction> program;
    private final GuiIo io = new GuiIo();
    private final Machine machine = new Machine(io);
    private final Executor executor = new Executor();
    private final List<String> outputs = new ArrayList<>();
    private int steps = 0;
    private SimulatorException error = null;
    private Instruction lastInstruction = null;
    private Snapshot lastBefore = null;
    private Snapshot lastAfter = null;
    private String lastTrace = "";

    public GuiSession(List<String> sourceLines) {
        this.program = new Parser().parse(sourceLines);
    }

    public List<Instruction> program() {
        return program;
    }

    public Snapshot snapshot() {
        return machine.snapshot();
    }

    public int stepCount() {
        return steps;
    }

    public boolean isHalted() {
        return machine.isHalted();
    }

    public SimulatorException error() {
        return error;
    }

    public boolean isFinished() {
        return machine.isHalted() || error != null;
    }

    public Snapshot lastBefore() {
        return lastBefore;
    }

    public Snapshot lastAfter() {
        return lastAfter;
    }

    public Instruction lastInstruction() {
        return lastInstruction;
    }

    public String lastTrace() {
        return lastTrace;
    }

    public List<String> outputs() {
        return Collections.unmodifiableList(outputs);
    }

    public boolean needsInput() {
        if (isFinished() || io.hasPending()) {
            return false;
        }
        int pc = machine.getPc();
        if (pc < 0 || pc >= program.size() || steps >= SimConfig.MAX_STEPS) {
            return false;
        }
        return program.get(pc).getOpcode() == Opcode.INPUT;
    }

    public String inputPrompt() {
        Instruction next = program.get(machine.getPc());
        return "INPUT R" + next.getOperand(0).getValue() + " > ";
    }

    public void provideInput(String text) {
        io.supply(text);
    }

    public boolean step() {
        if (isFinished()) {
            return false;
        }
        try {
            int pc = machine.getPc();
            if (pc < 0 || pc >= program.size()) {
                throw new SimulatorException(ErrorCode.PC_OUT_OF_RANGE,
                        "PC=" + pc + " is outside the program (size " + program.size() + ")", 0);
            }
            if (steps >= SimConfig.MAX_STEPS) {
                throw new SimulatorException(ErrorCode.MAX_STEPS_EXCEEDED,
                        "more than " + SimConfig.MAX_STEPS + " steps", 0);
            }
            Snapshot before = machine.snapshot();
            Instruction ins = program.get(pc);
            machine.setPc(pc + 1);
            executor.execute(ins, machine);
            steps++;
            Snapshot after = machine.snapshot();
            String note = machine.takeIoNote();
            if (note != null && note.startsWith("OUTPUT")) {
                outputs.add(note);
            }
            lastInstruction = ins;
            lastBefore = before;
            lastAfter = after;
            lastTrace = traceStep(steps, ins, before, after, note);
            return true;
        } catch (SimulatorException e) {
            error = e;
            return false;
        } catch (RuntimeException e) {
            error = new SimulatorException(ErrorCode.INTERNAL, String.valueOf(e), 0);
            return false;
        }
    }

    public String finalState() {
        Snapshot s = machine.snapshot();
        String status;
        if (error != null) {
            status = "ERROR " + error.getCode().getId();
        } else if (machine.isHalted()) {
            status = "HALTED";
        } else {
            status = "RUNNING";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("========== FINAL STATE ==========\n");
        sb.append("Status : ").append(status).append(" (steps=").append(steps).append(")\n");
        sb.append("PC : ").append(s.pc()).append('\n');
        sb.append("FLAGS : ").append(flagText(s.zero(), s.negative())).append('\n');
        sb.append("REG :");
        int[] regs = s.registers();
        for (int i = 0; i < regs.length; i++) {
            sb.append(" R").append(i).append('=').append(regs[i]);
        }
        sb.append('\n');
        sb.append("MEM :");
        for (int v : s.memory()) {
            sb.append(' ').append(v);
        }
        sb.append('\n');
        return sb.toString();
    }

    public static String errorMessage(SimulatorException e) {
        String line = e.getSourceLine() > 0 ? " line " + e.getSourceLine() : "";
        return "ERROR [" + e.getCode().getId() + " " + e.getCode().name() + "]" + line + ": " + e.getDetail();
    }

    public static String describe(Instruction ins) {
        StringBuilder sb = new StringBuilder(ins.getOpcode().name());
        List<Operand> ops = ins.getOperands();
        for (int i = 0; i < ops.size(); i++) {
            sb.append(i == 0 ? " " : ", ").append(operandText(ops.get(i)));
        }
        return sb.toString();
    }

    public static String traceStep(int step, Instruction ins, Snapshot before, Snapshot after, String note) {
        StringBuilder sb = new StringBuilder();
        sb.append("[Step ").append(step).append("] PC=").append(before.pc()).append(" | ")
                .append(describe(ins)).append('\n');
        int[] rb = before.registers();
        int[] ra = after.registers();
        for (int i = 0; i < rb.length; i++) {
            if (rb[i] != ra[i]) {
                sb.append("  R").append(i).append(": ").append(rb[i]).append(" -> ").append(ra[i]).append('\n');
            }
        }
        int[] mb = before.memory();
        int[] ma = after.memory();
        for (int i = 0; i < mb.length; i++) {
            if (mb[i] != ma[i]) {
                sb.append("  MEM[").append(i).append("]: ").append(mb[i]).append(" -> ").append(ma[i]).append('\n');
            }
        }
        if (before.zero() != after.zero() || before.negative() != after.negative()) {
            sb.append("  FLAGS: ").append(flagText(before.zero(), before.negative()))
                    .append(" -> ").append(flagText(after.zero(), after.negative())).append('\n');
        }
        if (note != null) {
            sb.append("  ").append(note).append('\n');
        }
        sb.append("  PC: ").append(before.pc()).append(" -> ").append(after.pc()).append('\n');
        return sb.toString();
    }

    private static String flagText(boolean zero, boolean negative) {
        return "ZF=" + (zero ? 1 : 0) + " NF=" + (negative ? 1 : 0);
    }

    private static String operandText(Operand operand) {
        switch (operand.getType()) {
            case REGISTER:
                return "R" + operand.getValue();
            case IMMEDIATE:
                return String.valueOf(operand.getValue());
            case MEMORY:
                return "[" + operand.getValue() + "]";
            default:
                return operand.getText();
        }
    }
}
