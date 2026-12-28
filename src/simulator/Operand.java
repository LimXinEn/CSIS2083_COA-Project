package simulator;

public class Operand {

    private final OperandType type;
    private final int value;
    private final String text;

    public Operand(OperandType type, int value, String text) {
        this.type = type;
        this.value = value;
        this.text = text;
    }

    public OperandType getType() {
        return type;
    }

    public int getValue() {
        return value;
    }

    public String getText() {
        return text;
    }
}