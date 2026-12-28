package simulator;

public class Snapshot {
    private final int[] registers;
    private final int[] memory;
    private final boolean zero;
    private final boolean negative;
    private final int pc;

    public Snapshot(int[] registers, int[] memory, boolean zero, boolean negative, int pc) {
        this.registers = registers.clone();
        this.memory = memory.clone();
        this.zero = zero;
        this.negative = negative;
        this.pc = pc;
    }

    public int[] registers() {
        return registers.clone();
    }

    public int[] memory() {
        return memory.clone();
    }

    public boolean zero() {
        return zero;
    }

    public boolean negative() {
        return negative;
    }

    public int pc() {
        return pc;
    }
}
