
package simulator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

public class Parser {

    public List<Instruction> parse(List<String> sourceLines) {

        List<Instruction> program = new ArrayList<>();
        List<String> instructions = new ArrayList<>();
        List<Integer> lineNumbers = new ArrayList<>();
        Map<String, Integer> labels = new HashMap<>();

        for (int i = 0; i < sourceLines.size(); i++) {

            int line = i + 1;

            String text = sourceLines.get(i)
                    .split(";", 2)[0]
                    .trim()
                    .toUpperCase(Locale.ROOT);

            if (text.isEmpty()) {
                continue;
            }

            if (text.contains(":")) {

                String[] parts = text.split(":", 2);
                String label = parts[0].trim();

                if (!label.matches("[A-Z_][A-Z0-9_]*")
                        || labels.containsKey(label)) {

                    throw new SimulatorException(
                            ErrorCode.LABEL_ERROR,
                            "Invalid or duplicate label: " + label,
                            line);
                }

                labels.put(label, instructions.size());
                text = parts[1].trim();
            }

            if (!text.isEmpty()) {
                instructions.add(text);
                lineNumbers.add(line);
            }
        }

        for (int i = 0; i < instructions.size(); i++) {

            String text = instructions.get(i);
            int line = lineNumbers.get(i);

            String[] parts = text.split("\\s+", 2);

            Opcode opcode;

            try {
                opcode = Opcode.valueOf(parts[0]);
            } catch (IllegalArgumentException e) {
                throw new SimulatorException(
                        ErrorCode.UNKNOWN_INSTRUCTION,
                        "Unknown instruction: " + parts[0],
                        line);
            }

            String[] tokens = parts.length == 2
                    ? parts[1].split(",", -1)
                    : new String[0];

            List<Operand> operands = new ArrayList<>();

            switch (opcode) {

                case LOAD:
                    checkCount(tokens, 2, line);
                    operands.add(register(tokens[0], line));
                    operands.add(immediate(tokens[1], line));
                    break;

                case LOADM:
                    checkCount(tokens, 2, line);
                    operands.add(register(tokens[0], line));
                    operands.add(memory(tokens[1], line));
                    break;

                case STORE:
                    checkCount(tokens, 2, line);
                    operands.add(memory(tokens[0], line));
                    operands.add(register(tokens[1], line));
                    break;

                case ADD:
                case SUB:
                case AND:
                    checkCount(tokens, 3, line);
                    operands.add(register(tokens[0], line));
                    operands.add(register(tokens[1], line));
                    operands.add(value(tokens[2], line));
                    break;

                case CMP:
                    checkCount(tokens, 2, line);
                    operands.add(register(tokens[0], line));
                    operands.add(value(tokens[1], line));
                    break;

                case JMP:
                case JZ:
                case JN:
                    checkCount(tokens, 1, line);

                    String label = tokens[0].trim();

                    if (!labels.containsKey(label)) {
                        throw new SimulatorException(
                                ErrorCode.LABEL_ERROR,
                                "Undefined label: " + label,
                                line);
                    }

                    operands.add(new Operand(
                            OperandType.LABEL,
                            labels.get(label),
                            label));
                    break;

                case INPUT:
                case OUTPUT:
                    checkCount(tokens, 1, line);
                    operands.add(register(tokens[0], line));
                    break;

                case HALT:
                    checkCount(tokens, 0, line);
                    break;
            }

            program.add(new Instruction(opcode, operands, line));
        }

        return program;
    }

    private void checkCount(String[] tokens, int expected, int line) {

        if (tokens.length != expected) {
            throw new SimulatorException(
                    ErrorCode.INVALID_OPERAND,
                    "Incorrect number of operands",
                    line);
        }
    }

    private Operand register(String token, int line) {

        token = token.trim();

        if (!token.matches("R[0-9]+")) {
            throw new SimulatorException(
                    ErrorCode.INVALID_OPERAND,
                    "Expected register: " + token,
                    line);
        }

        int index;

        try {
            index = Integer.parseInt(token.substring(1));
        } catch (NumberFormatException e) {
            throw new SimulatorException(
                    ErrorCode.INVALID_REGISTER,
                    "Invalid register: " + token,
                    line);
        }

        if (index < 0 || index >= SimConfig.REGISTER_COUNT) {
            throw new SimulatorException(
                    ErrorCode.INVALID_REGISTER,
                    "Invalid register: " + token,
                    line);
        }

        return new Operand(OperandType.REGISTER, index, token);
    }

    private Operand immediate(String token, int line) {

        token = token.trim();

        int number;

        try {
            number = Integer.parseInt(token);
        } catch (NumberFormatException e) {
            throw new SimulatorException(
                    ErrorCode.INVALID_OPERAND,
                    "Invalid immediate value: " + token,
                    line);
        }

        if (number < SimConfig.VALUE_MIN
                || number > SimConfig.VALUE_MAX) {

            throw new SimulatorException(
                    ErrorCode.INVALID_OPERAND,
                    "Immediate value out of range: " + token,
                    line);
        }

        return new Operand(OperandType.IMMEDIATE, number, token);
    }

    private Operand memory(String token, int line) {

        token = token.trim();

        if (!token.matches("\\[-?[0-9]+\\]")) {
            throw new SimulatorException(
                    ErrorCode.INVALID_OPERAND,
                    "Invalid memory operand: " + token,
                    line);
        }

        int address;

        try {
            address = Integer.parseInt(
                    token.substring(1, token.length() - 1));
        } catch (NumberFormatException e) {
            throw new SimulatorException(
                    ErrorCode.INVALID_MEMORY_ADDRESS,
                    "Invalid memory address: " + token,
                    line);
        }

        if (address < 0 || address >= SimConfig.MEMORY_SIZE) {
            throw new SimulatorException(
                    ErrorCode.INVALID_MEMORY_ADDRESS,
                    "Invalid memory address: " + token,
                    line);
        }

        return new Operand(OperandType.MEMORY, address, token);
    }

    private Operand value(String token, int line) {

        token = token.trim();

        if (token.startsWith("R")) {
            return register(token, line);
        }

        return immediate(token, line);
    }
}
