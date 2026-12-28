package simulator;

import java.util.List;

public class Cpu {

    private final Machine machine;
    private final List<Instruction> program;
    private final Executor executor;
    private final TraceLogger trace;

    private int stepCount;

    public Cpu(Machine machine,
               List<Instruction> program,
               Executor executor,
               TraceLogger trace) {

        this.machine = machine;
        this.program = program;
        this.executor = executor;
        this.trace = trace;
        this.stepCount = 0;
    }

    public int getStepCount() {
        return stepCount;
    }

    public void run() {

        while (!machine.isHalted()) {

            int pc = machine.getPc();

    
            if (pc < 0 || pc >= program.size()) {
                throw new SimulatorException(
                    ErrorCode.PC_OUT_OF_RANGE,
                    "PC=" + pc + " is outside the program (size "
                    + program.size() + ")",
                    0
                );
            }

            
            if (stepCount >= SimConfig.MAX_STEPS) {
                throw new SimulatorException(
                    ErrorCode.MAX_STEPS_EXCEEDED,
                    "Maximum execution steps exceeded",
                    0
                );
            }

    
            Snapshot before = machine.snapshot();

            
            Instruction ins = program.get(pc);

            
            machine.setPc(pc + 1);

            
            executor.execute(ins, machine);

        
            stepCount++;

            
            Snapshot after = machine.snapshot();

            
            String note = machine.takeIoNote();

            
            trace.logStep(
                stepCount,
                ins,
                before,
                after,
                note
            );
        }
    }
}