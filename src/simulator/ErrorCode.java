package simulator;

public enum ErrorCode {

    UNKNOWN_INSTRUCTION("E01"),
    INVALID_OPERAND("E02"),
    INVALID_REGISTER("E03"),
    INVALID_MEMORY_ADDRESS("E04"),
    LABEL_ERROR("E05"),
    INVALID_INPUT("E06"),
    OVERFLOW("E07"),
    PC_OUT_OF_RANGE("E08"),
    MAX_STEPS_EXCEEDED("E09"),
    FILE_ERROR("E10"),
    INTERNAL("E99");

    private final String id;

    ErrorCode(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}
