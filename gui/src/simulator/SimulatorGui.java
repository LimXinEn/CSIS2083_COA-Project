package simulator;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

public class SimulatorGui extends Application {
    private static final String CELL = "-fx-padding: 3 8 3 8; -fx-border-color: #bbbbbb; -fx-font-family: monospace;";
    private static final String CHANGED = CELL + " -fx-background-color: #ffe08a;";
    private static final String MONO = "-fx-font-family: monospace; -fx-font-size: 12px;";
    private static final String OK_TEXT = "-fx-text-fill: #1b5e20; -fx-font-weight: bold;";
    private static final String ERROR_TEXT = "-fx-text-fill: #b00020; -fx-font-weight: bold;";
    private static final String INFO_TEXT = "-fx-text-fill: #333333;";

    private static final String SAMPLE = String.join("\n",
            "; sum_1_to_n.asm Input N (0 to 100), output 1+2+...+N. If N is negative, output -1",
            " INPUT R0 ; R0 = N",
            " CMP R0, 0",
            " JN BAD ; N < 0",
            " LOAD R1, 0 ; R1 = sum",
            " ADD R3, R0, 0 ; R3 = counter (copy of N)",
            "LOOP: CMP R3, 0",
            " JZ DONE",
            " ADD R1, R1, R3 ; sum += counter",
            " SUB R3, R3, 1 ; counter--",
            " JMP LOOP",
            "DONE: STORE [0], R1 ; MEM[0] = sum",
            " LOADM R4, [0] ; R4 = MEM[0]",
            " OUTPUT R4",
            " HALT",
            "BAD: LOAD R4, -1",
            " OUTPUT R4",
            " HALT",
            "");

    private final Label[] regLabels = new Label[SimConfig.REGISTER_COUNT];
    private final Label[] memLabels = new Label[SimConfig.MEMORY_SIZE];
    private final Label pcLabel = new Label();
    private final Label zfLabel = new Label();
    private final Label nfLabel = new Label();
    private final Label stepsLabel = new Label();
    private final Label statusLabel = new Label();
    private final Label promptLabel = new Label("Input:");
    private final TextArea sourceArea = new TextArea();
    private final TextArea outputArea = new TextArea();
    private final TextArea traceArea = new TextArea();
    private final ListView<String> programList = new ListView<>();
    private final TextField inputField = new TextField();
    private final Button openButton = new Button("Open .asm");
    private final Button loadButton = new Button("Load");
    private final Button stepButton = new Button("Step");
    private final Button runButton = new Button("Run");
    private final Button pauseButton = new Button("Pause");
    private final Button resetButton = new Button("Reset");
    private final Button inputButton = new Button("Submit");
    private final Slider delaySlider = new Slider(50, 1000, 300);

    private GuiSession session = null;
    private Timeline timeline = null;
    private boolean running = false;
    private boolean awaitingInput = false;
    private boolean resumeAfterInput = false;
    private Stage stage;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        sourceArea.setText(SAMPLE);
        sourceArea.setStyle(MONO);
        sourceArea.setPrefWidth(340);
        outputArea.setEditable(false);
        outputArea.setStyle(MONO);
        outputArea.setPrefRowCount(8);
        traceArea.setEditable(false);
        traceArea.setStyle(MONO);
        traceArea.setPrefRowCount(8);
        programList.setStyle(MONO);
        programList.setMouseTransparent(true);
        programList.setFocusTraversable(false);
        programList.setPrefWidth(330);
        delaySlider.setPrefWidth(160);

        openButton.setOnAction(e -> openFile());
        loadButton.setOnAction(e -> load());
        stepButton.setOnAction(e -> stepOnce());
        runButton.setOnAction(e -> startRun());
        pauseButton.setOnAction(e -> pauseRun());
        resetButton.setOnAction(e -> load());
        inputButton.setOnAction(e -> submitInput());
        inputField.setOnAction(e -> submitInput());

        HBox toolbar = new HBox(8, openButton, loadButton, stepButton, runButton, pauseButton, resetButton,
                new Label("Delay (ms)"), delaySlider);
        toolbar.setPadding(new Insets(8));

        VBox left = new VBox(4, new Label("Source (.asm, edit then press Load)"), sourceArea);
        left.setPadding(new Insets(0, 8, 8, 8));
        VBox.setVgrow(sourceArea, Priority.ALWAYS);

        VBox center = new VBox(4, new Label("Program (selected line = next Instruction, PC)"), programList);
        center.setPadding(new Insets(0, 8, 8, 0));
        VBox.setVgrow(programList, Priority.ALWAYS);

        VBox right = new VBox(10, buildRegisterPanel(), buildMemoryPanel());
        right.setPadding(new Insets(0, 8, 8, 0));

        inputField.setPrefWidth(160);
        HBox inputRow = new HBox(8, promptLabel, inputField, inputButton);
        HBox logs = new HBox(8, labelled("Output", outputArea), labelled("Trace", traceArea));
        HBox.setHgrow(logs.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(logs.getChildren().get(1), Priority.ALWAYS);
        VBox bottom = new VBox(6, statusLabel, inputRow, logs);
        bottom.setPadding(new Insets(0, 8, 8, 8));

        BorderPane root = new BorderPane();
        root.setTop(toolbar);
        root.setLeft(left);
        root.setCenter(center);
        root.setRight(right);
        root.setBottom(bottom);

        stage.setTitle("Simple Computer System Simulator");
        stage.setScene(new Scene(root, 1200, 740));
        stage.show();
        load();
    }

    private VBox labelled(String title, TextArea area) {
        VBox box = new VBox(4, new Label(title), area);
        VBox.setVgrow(area, Priority.ALWAYS);
        return box;
    }

    private VBox buildRegisterPanel() {
        GridPane grid = new GridPane();
        grid.setHgap(6);
        grid.setVgap(4);
        for (int i = 0; i < regLabels.length; i++) {
            regLabels[i] = new Label();
            regLabels[i].setMinWidth(90);
            grid.add(new Label("R" + i), 0, i);
            grid.add(regLabels[i], 1, i);
        }
        int row = regLabels.length;
        grid.add(new Label("PC"), 0, row);
        grid.add(pcLabel, 1, row);
        grid.add(new Label("ZF"), 0, row + 1);
        grid.add(zfLabel, 1, row + 1);
        grid.add(new Label("NF"), 0, row + 2);
        grid.add(nfLabel, 1, row + 2);
        grid.add(new Label("Steps"), 0, row + 3);
        grid.add(stepsLabel, 1, row + 3);
        pcLabel.setMinWidth(90);
        zfLabel.setMinWidth(90);
        nfLabel.setMinWidth(90);
        stepsLabel.setMinWidth(90);
        return new VBox(4, new Label("Registers, PC and Flags (yellow = changed by the last step)"), grid);
    }

    private VBox buildMemoryPanel() {
        GridPane grid = new GridPane();
        grid.setHgap(4);
        grid.setVgap(4);
        for (int i = 0; i < memLabels.length; i++) {
            memLabels[i] = new Label();
            memLabels[i].setMinWidth(88);
            grid.add(memLabels[i], i % 4, i / 4);
        }
        return new VBox(4, new Label("Memory (address: value)"), grid);
    }

    private void openFile() {
        pauseRun();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Open assembly file");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Assembly (*.asm)", "*.asm"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("All files", "*.*"));
        File file = chooser.showOpenDialog(stage);
        if (file == null) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            sourceArea.setText(String.join("\n", lines) + "\n");
            load();
        } catch (IOException e) {
            showMessage("ERROR [E10 FILE_ERROR]: cannot read " + file.getName(), true);
        }
    }

    private void load() {
        stopTimeline();
        awaitingInput = false;
        resumeAfterInput = false;
        outputArea.clear();
        traceArea.clear();
        inputField.clear();
        List<String> lines = Arrays.asList(sourceArea.getText().split("\r?\n", -1));
        try {
            session = new GuiSession(lines);
        } catch (SimulatorException e) {
            session = null;
            programList.getItems().clear();
            showMessage(GuiSession.errorMessage(e), true);
            refresh(false);
            return;
        } catch (RuntimeException e) {
            session = null;
            programList.getItems().clear();
            showMessage("ERROR [E99 INTERNAL]: " + e, true);
            refresh(false);
            return;
        }
        programList.getItems().clear();
        List<Instruction> program = session.program();
        for (int i = 0; i < program.size(); i++) {
            Instruction ins = program.get(i);
            programList.getItems().add(String.format("%2d | line %-3d | %s", i, ins.getSourceLine(),
                    GuiSession.describe(ins)));
        }
        showMessage("Loaded " + program.size() + " Instructions. Press Step or Run.", false);
        refresh(false);
        checkInputNeeded();
    }

    private void stepOnce() {
        if (session == null || session.isFinished() || running || awaitingInput) {
            return;
        }
        if (session.needsInput()) {
            resumeAfterInput = false;
            waitForInput();
            return;
        }
        doStep();
    }

    private void doStep() {
        boolean ok = session.step();
        if (ok) {
            traceArea.appendText(session.lastTrace());
            outputArea.clear();
            for (String line : session.outputs()) {
                outputArea.appendText(line + "\n");
            }
        }
        refresh(ok);
        if (session.isFinished()) {
            stopTimeline();
            finish();
        } else if (!running) {
            checkInputNeeded();
        }
    }

    private void finish() {
        traceArea.appendText(session.finalState());
        if (session.error() != null) {
            showMessage(GuiSession.errorMessage(session.error()), true);
        } else {
            showMessage("HALTED (steps=" + session.stepCount() + ")", false);
        }
        updateButtons();
    }

    private void startRun() {
        if (session == null || session.isFinished() || awaitingInput) {
            return;
        }
        stopTimeline();
        timeline = new Timeline(new KeyFrame(Duration.millis(delaySlider.getValue()), e -> tick()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        running = true;
        showMessage("Running...", false);
        updateButtons();
        timeline.play();
    }

    private void tick() {
        if (session == null || session.isFinished()) {
            stopTimeline();
            updateButtons();
            return;
        }
        if (session.needsInput()) {
            stopTimeline();
            resumeAfterInput = true;
            waitForInput();
            return;
        }
        doStep();
    }

    private void pauseRun() {
        if (running) {
            stopTimeline();
            showMessage("Paused", false);
        }
    }

    private void stopTimeline() {
        if (timeline != null) {
            timeline.stop();
        }
        running = false;
        updateButtons();
    }

    private void checkInputNeeded() {
        if (session != null && !session.isFinished() && session.needsInput()) {
            waitForInput();
        }
    }

    private void waitForInput() {
        awaitingInput = true;
        promptLabel.setText(session.inputPrompt());
        showMessage("Waiting for input: type an integer and press Enter", false);
        updateButtons();
        inputField.requestFocus();
    }

    private void submitInput() {
        if (!awaitingInput || session == null) {
            return;
        }
        session.provideInput(inputField.getText());
        inputField.clear();
        awaitingInput = false;
        promptLabel.setText("Input:");
        doStep();
        if (session.isFinished()) {
            resumeAfterInput = false;
        } else if (resumeAfterInput && !awaitingInput) {
            resumeAfterInput = false;
            startRun();
        }
        updateButtons();
    }

    private void showMessage(String text, boolean error) {
        statusLabel.setText(text);
        statusLabel.setStyle(error ? ERROR_TEXT : (text.startsWith("HALTED") ? OK_TEXT : INFO_TEXT));
    }

    private void updateButtons() {
        boolean ready = session != null && !session.isFinished();
        stepButton.setDisable(!ready || running || awaitingInput);
        runButton.setDisable(!ready || running || awaitingInput);
        pauseButton.setDisable(!running);
        resetButton.setDisable(false);
        inputField.setDisable(!awaitingInput);
        inputButton.setDisable(!awaitingInput);
    }

    private void refresh(boolean highlight) {
        Snapshot now = session == null ? new Snapshot(new int[SimConfig.REGISTER_COUNT],
                new int[SimConfig.MEMORY_SIZE], false, false, 0) : session.snapshot();
        Snapshot before = highlight ? session.lastBefore() : null;
        int[] regs = now.registers();
        int[] mem = now.memory();
        int[] regsBefore = before == null ? null : before.registers();
        int[] memBefore = before == null ? null : before.memory();
        for (int i = 0; i < regs.length; i++) {
            regLabels[i].setText(String.valueOf(regs[i]));
            regLabels[i].setStyle(regsBefore != null && regsBefore[i] != regs[i] ? CHANGED : CELL);
        }
        for (int i = 0; i < mem.length; i++) {
            memLabels[i].setText(String.format("%2d: %d", i, mem[i]));
            memLabels[i].setStyle(memBefore != null && memBefore[i] != mem[i] ? CHANGED : CELL);
        }
        pcLabel.setText(String.valueOf(now.pc()));
        pcLabel.setStyle(before != null && before.pc() != now.pc() ? CHANGED : CELL);
        zfLabel.setText(now.zero() ? "1" : "0");
        zfLabel.setStyle(before != null && before.zero() != now.zero() ? CHANGED : CELL);
        nfLabel.setText(now.negative() ? "1" : "0");
        nfLabel.setStyle(before != null && before.negative() != now.negative() ? CHANGED : CELL);
        stepsLabel.setText(String.valueOf(session == null ? 0 : session.stepCount()));
        stepsLabel.setStyle(CELL);
        int size = programList.getItems().size();
        if (session != null && now.pc() >= 0 && now.pc() < size) {
            programList.getSelectionModel().select(now.pc());
            programList.scrollTo(now.pc());
        } else {
            programList.getSelectionModel().clearSelection();
        }
        updateButtons();
    }
}
