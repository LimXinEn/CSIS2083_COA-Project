package simulator;

import java.util.List;

public class Instruction {

    private final Opcode opcode;
    private final List<Operand> operands;
    private final int sourceLine;

    public Instruction(Opcode opcode,
                       List<Operand> operands,
                       int sourceLine) {

        this.opcode = opcode;
        this.operands = List.copyOf(operands);
        this.sourceLine = sourceLine;
    }

    public Opcode getOpcode() {
        return opcode;
    }

    public List<Operand> getOperands() {
        return operands;
    }

    public Operand getOperand(int i) {
        return operands.get(i);
    }

    public int getSourceLine() {
        return sourceLine;
    }
}