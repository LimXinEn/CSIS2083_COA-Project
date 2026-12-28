package simulator;

public class Machine {
    private final int[] registers = new int[SimConfig.REGISTER_COUNT];
    private final int[] memory = new int[SimConfig.MEMORY_SIZE];
    private boolean zero = false;
    private boolean negative = false;
    private int pc = 0;
    private boolean halted = false;
    private String ioNote = null;
    private final IoDevice io;

    public Machine(IoDevice io) {
        this.io = io;
    }

    public int getReg(int index) {
        checkRegister(index);
        return registers[index];
    }

    public void setReg(int index, int value) {
        checkRegister(index);
        checkRange(value);
        registers[index] = value;
    }

    public int readMem(int address) {
        checkAddress(address);
        return memory[address];
    }

    public void writeMem(int address, int value) {
        checkAddress(address);
        checkRange(value);
        memory[address] = value;
    }

    public boolean isZero() {
        return zero;
    }

    public boolean isNegative() {
        return negative;
    }

    public void setFlags(boolean zero, boolean negative) {
        this.zero = zero;
        this.negative = negative;
    }

    public int getPc() {
        return pc;
    }

    public void setPc(int pc) {
        this.pc = pc;
    }

    public boolean isHalted() {
        return halted;
    }

    public void halt() {
        halted = true;
    }

    public IoDevice io() {
        return io;
    }

    public Snapshot snapshot() {
        return new Snapshot(registers, memory, zero, negative, pc);
    }

    public void setIoNote(String note) {
        this.ioNote = note;
    }

    public String takeIoNote() {
        String note = ioNote;
        ioNote = null;
        return note;
    }

    private void checkRegister(int index) {
        if (index < 0 || index >= SimConfig.REGISTER_COUNT) {
            throw new SimulatorException(ErrorCode.INVALID_REGISTER,
                    "R" + index + " is not valid (valid: R0-R" + (SimConfig.REGISTER_COUNT - 1) + ")", 0);
        }
    }

    private void checkAddress(int address) {
        if (address < 0 || address >= SimConfig.MEMORY_SIZE) {
            throw new SimulatorException(ErrorCode.INVALID_MEMORY_ADDRESS,
                    "[" + address + "] is not valid (valid: 0-" + (SimConfig.MEMORY_SIZE - 1) + ")", 0);
        }
    }

    private void checkRange(int value) {
        if (value < SimConfig.VALUE_MIN || value > SimConfig.VALUE_MAX) {
            throw new SimulatorException(ErrorCode.OVERFLOW,
                    "value " + value + " is outside " + SimConfig.VALUE_MIN + " to " + SimConfig.VALUE_MAX, 0);
        }
    }
}
