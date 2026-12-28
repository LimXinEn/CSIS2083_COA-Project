package simulator;

import java.util.Scanner;
import java.math.BigInteger;

public class IoDevice {

    private final Scanner scanner;

    public IoDevice() {
        scanner = new Scanner(System.in);
    }

    public int readInt(String prompt) {

        System.err.print(prompt);
        System.err.flush();

        String input = scanner.hasNextLine()
                ? scanner.nextLine().trim()
                : "";

        System.err.print("\n");

        if (!input.matches("-?[0-9]+")) {
            throw new SimulatorException(
                ErrorCode.INVALID_INPUT,
                "Invalid integer input",
                0
            );
        }

        BigInteger value = new BigInteger(input);

        if (value.compareTo(BigInteger.valueOf(SimConfig.VALUE_MIN)) < 0
                || value.compareTo(BigInteger.valueOf(SimConfig.VALUE_MAX)) > 0) {

            throw new SimulatorException(
                ErrorCode.INVALID_INPUT,
                "Input is out of range",
                0
            );
        }

        return value.intValue();
    }
}
