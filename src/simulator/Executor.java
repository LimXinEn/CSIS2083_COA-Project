package simulator;

import java.util.List;

public class Executor {

    public Executor() {
    }

    public void execute(Instruction ins, Machine machine) {
        try {
            run(ins, machine);
        } catch (SimulatorException e) {
            if (e.getSourceLine() == 0) {
                throw e.withSourceLine(ins.getSourceLine());
            }
            throw e;
        }
    }

    private void run(Instruction ins, Machine machine) {
        List<Operand> ops = ins.getOperands();

        switch (ins.getOpcode()) {
            case LOAD: {
                int value = ops.get(1).getValue();
                machine.setReg(ops.get(0).getValue(), value);
                break;
            }
            case LOADM: {
                int value = machine.readMem(ops.get(1).getValue());
                machine.setReg(ops.get(0).getValue(), value);
                break;
            }
            case STORE: {
                int value = machine.getReg(ops.get(1).getValue());
                machine.writeMem(ops.get(0).getValue(), value);
                break;
            }
            case ADD: {
                int a = machine.getReg(ops.get(1).getValue());
                int b = valueOf(ops.get(2), machine);
                machine.setReg(ops.get(0).getValue(), a + b);
                break;
            }
            case SUB: {
                int a = machine.getReg(ops.get(1).getValue());
                int b = valueOf(ops.get(2), machine);
                machine.setReg(ops.get(0).getValue(), a - b);
                break;
            }
            case AND: {
                int a = machine.getReg(ops.get(1).getValue());
                int b = valueOf(ops.get(2), machine);
                machine.setReg(ops.get(0).getValue(), a & b);
                break;
            }
            case CMP: {
                int a = machine.getReg(ops.get(0).getValue());
                int b = valueOf(ops.get(1), machine);
                machine.setFlags(a == b, a < b);
                break;
            }
            case JMP:
                machine.setPc(ops.get(0).getValue());
                break;
            case JZ:
                if (machine.isZero()) {
                    machine.setPc(ops.get(0).getValue());
                }
                break;
            case JN:
                if (machine.isNegative()) {
                    machine.setPc(ops.get(0).getValue());
                }
                break;
            case INPUT: {
                int rd = ops.get(0).getValue();
                machine.getReg(rd);
                String prompt = "INPUT R" + rd + " > ";
                int value = machine.io().readInt(prompt);
                machine.setReg(rd, value);
                machine.setIoNote("INPUT: R" + rd + " <- " + value);
                break;
            }
            case OUTPUT: {
                int value = machine.getReg(ops.get(0).getValue());
                machine.setIoNote("OUTPUT: " + value);
                break;
            }
            case HALT:
                machine.halt();
                break;
            default:
                throw new SimulatorException(ErrorCode.INTERNAL, "unknown opcode " + ins.getOpcode(), 0);
        }
    }

    private int valueOf(Operand operand, Machine machine) {
        if (operand.getType() == OperandType.REGISTER) {
            return machine.getReg(operand.getValue());
        }
        return operand.getValue();
    }
}
