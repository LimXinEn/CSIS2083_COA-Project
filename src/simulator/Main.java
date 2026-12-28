package simulator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.InvalidPathException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class Main {

    public static void main(String[] args) {

        
        if (args.length < 1 || args.length > 2
                || args[0].isBlank()
                || args[0].startsWith("-")
                || (args.length == 2
                    && !args[1].equals("--quiet"))) {

            TraceLogger trace = new TraceLogger(false);

            trace.logUsage(
                "Usage: java -cp out simulator.Main "
                + "<file.asm> [--quiet]"
            );

            System.exit(2);
            return;
        }

        String fileName = args[0];
        boolean quiet = args.length == 2;

        IoDevice io = new IoDevice();
        TraceLogger trace = new TraceLogger(quiet);

        Machine machine = null;
        Cpu cpu = null;

        try {

            
            List<String> sourceLines;

            try {
                sourceLines = Files.readAllLines(
                    Path.of(fileName),
                    StandardCharsets.UTF_8
                );

            } catch (IOException | InvalidPathException e) {

                throw new SimulatorException(
                    ErrorCode.FILE_ERROR,
                    "Cannot read file: " + fileName,
                    0
                );
            }

            
            Parser parser = new Parser();

            List<Instruction> program =
                parser.parse(sourceLines);

    
            machine = new Machine(io);
            Executor executor = new Executor();

    
            cpu = new Cpu(
                machine,
                program,
                executor,
                trace
            );


            cpu.run();

            trace.logFinalState(
                "HALTED",
                cpu.getStepCount(),
                machine.snapshot()
            );

            System.exit(0);

        } catch (SimulatorException e) {

            
            trace.logError(e);

            if (machine != null) {

                int steps = cpu == null
                    ? 0 : cpu.getStepCount();

                trace.logFinalState(
                    "ERROR " + e.getCode().getId(),
                    steps,
                    machine.snapshot()
                );
            }

            System.exit(1);

        } catch (Exception e) {

            SimulatorException error =
                new SimulatorException(
                    ErrorCode.INTERNAL,
                    "Unexpected error: " + e.getMessage(),
                    0
                );

            trace.logError(error);

            if (machine != null) {

                int steps = cpu == null
                    ? 0 : cpu.getStepCount();

                trace.logFinalState(
                    "ERROR " + error.getCode().getId(),
                    steps,
                    machine.snapshot()
                );
            }

            System.exit(1);
        }
    }
}
