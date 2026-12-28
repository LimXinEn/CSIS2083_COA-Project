package simulator;

public class SimulatorException extends RuntimeException {

    private final ErrorCode code;
    private final String detail;
    private final int sourceLine;

    public SimulatorException(ErrorCode code, String detail, int sourceLine) {
        super(detail);
        this.code = code;
        this.detail = detail;
        this.sourceLine = sourceLine;
    }

    public ErrorCode getCode() {
        return code;
    }

    public String getDetail() {
        return detail;
    }

    public int getSourceLine() {
        return sourceLine;
    }

    public SimulatorException withSourceLine(int line) {
        return new SimulatorException(code, detail, line);
    }
}
