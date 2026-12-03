package GUI;

import common.BuildingConfig;
import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import SoftwareBus.SoftwareBus;
import ControlCenter.FireAlarm;
import SoftwareBus.Message;
import messages.Topics;
import java.util.UUID;

/**
 * Controls the JavaFX elevator simulator interface.
 */
public class ElevatorSimulatorController {
    private final Label[][] cabinCells = new Label[NUM_ELEVATORS][NUM_FLOORS + 1];
    private AnimationTimer animationTimer;
    private static final int NUM_ELEVATORS = 4;
    private static final int NUM_FLOORS = 10;
    private static final double DT = 0.02;
    private static final double MAX_FRAME_TIME = 0.25;
    private final ElevatorRuntime[] elevators = new ElevatorRuntime[NUM_ELEVATORS];
    private final Button[] cabinFloorButtons = new Button[NUM_FLOORS + 1];
    private SoftwareBus bus;
    private BuildingConfig config;
    private FireAlarm fireAlarm;
    private UUID keyPanelID;

    // Used to smoothly interpolate elevator positions between simulation steps.
    private final double[] previousPositions = new double[NUM_ELEVATORS];
    private final double[] currentPositions = new double[NUM_ELEVATORS];
    private double accumulatedTime = 0.0;
    private long lastFrameTime = 0;

    @FXML private ComboBox<String> elevatorSelector;
    @FXML private Label selectedElevatorFloor;
    @FXML private Label selectedElevatorStatus;
    @FXML private Label selectedElevatorDoor;
    @FXML private Label messageLabel;
    @FXML private GridPane floorButtons;
    @FXML private Button fireAlarmButton;
    @FXML private Button manualKeyButton;

    @FXML private Label e1Floor1;
    @FXML private Label e1Floor2;
    @FXML private Label e1Floor3;
    @FXML private Label e1Floor4;
    @FXML private Label e1Floor5;
    @FXML private Label e1Floor6;
    @FXML private Label e1Floor7;
    @FXML private Label e1Floor8;
    @FXML private Label e1Floor9;
    @FXML private Label e1Floor10;

    @FXML private Label e2Floor1;
    @FXML private Label e2Floor2;
    @FXML private Label e2Floor3;
    @FXML private Label e2Floor4;
    @FXML private Label e2Floor5;
    @FXML private Label e2Floor6;
    @FXML private Label e2Floor7;
    @FXML private Label e2Floor8;
    @FXML private Label e2Floor9;
    @FXML private Label e2Floor10;

    @FXML private Label e3Floor1;
    @FXML private Label e3Floor2;
    @FXML private Label e3Floor3;
    @FXML private Label e3Floor4;
    @FXML private Label e3Floor5;
    @FXML private Label e3Floor6;
    @FXML private Label e3Floor7;
    @FXML private Label e3Floor8;
    @FXML private Label e3Floor9;
    @FXML private Label e3Floor10;

    @FXML private Label e4Floor1;
    @FXML private Label e4Floor2;
    @FXML private Label e4Floor3;
    @FXML private Label e4Floor4;
    @FXML private Label e4Floor5;
    @FXML private Label e4Floor6;
    @FXML private Label e4Floor7;
    @FXML private Label e4Floor8;
    @FXML private Label e4Floor9;
    @FXML private Label e4Floor10;


    /**
     * Initialize the GUI and elevators.
     */
    @FXML
    public void initialize() {
        bus = new SoftwareBus();
        fireAlarm = new FireAlarm(bus);
        keyPanelID = bus.register();
        config = new BuildingConfig(3.0, 2.0, 0.2, 0.25, 0.75, 6.0,
                0.05, 0.10, 0.5);

        // Create all four elevators.
        for (int i = 0; i < NUM_ELEVATORS; i++) {
            elevators[i] = new ElevatorRuntime(i + 1, bus, config);

            // Record the initial physical position of each elevator.
            currentPositions[i] = elevators[i].simulator.getPosition();
            previousPositions[i] = currentPositions[i];
        }

        // Connect FXML labels to the building display.
        setupCabinCells();

        // Populate elevator selector.
        for (int i = 1; i <= NUM_ELEVATORS; i++) {
            elevatorSelector.getItems().add("Elevator " + i);
        }
        elevatorSelector.setValue("Elevator 1");

        // Create cabin floor buttons.
        createFloorButtons();

        // Start smooth simulation animation.
        startAnimation();

        refreshGUI(0.0);
    }


    /**
     * Connect FXML labels to the building display array.
     */
    private void setupCabinCells() {
        cabinCells[0] = new Label[]{null, e1Floor1, e1Floor2, e1Floor3, e1Floor4,
                e1Floor5, e1Floor6, e1Floor7, e1Floor8, e1Floor9, e1Floor10};

        cabinCells[1] = new Label[]{null, e2Floor1, e2Floor2, e2Floor3, e2Floor4,
                e2Floor5, e2Floor6, e2Floor7, e2Floor8, e2Floor9, e2Floor10};

        cabinCells[2] = new Label[]{null, e3Floor1, e3Floor2, e3Floor3, e3Floor4,
                e3Floor5, e3Floor6, e3Floor7, e3Floor8, e3Floor9, e3Floor10};

        cabinCells[3] = new Label[]{null, e4Floor1, e4Floor2, e4Floor3, e4Floor4,
                e4Floor5, e4Floor6, e4Floor7, e4Floor8, e4Floor9, e4Floor10};
    }


    /**
     * Create cabin destination buttons.
     */
    private void createFloorButtons() {
        for (int floor = 1; floor <= NUM_FLOORS; floor++) {
            final int destination = floor;
            Button button = new Button(String.valueOf(floor));
            button.setPrefSize(65, 45);
            button.setOnAction(event -> requestCabinFloor(destination));

            cabinFloorButtons[floor] = button;

            int column = (floor - 1) % 2;
            int row = (floor - 1) / 2;
            floorButtons.add(button, column, row);
        }
    }


    /**
     * Hall call buttons.
     */
    @FXML private void floor1Up() { requestElevator(1, "UP"); }
    @FXML private void floor1Down() { requestElevator(1, "DOWN"); }
    @FXML private void floor2Up() { requestElevator(2, "UP"); }
    @FXML private void floor2Down() { requestElevator(2, "DOWN"); }
    @FXML private void floor3Up() { requestElevator(3, "UP"); }
    @FXML private void floor3Down() { requestElevator(3, "DOWN"); }
    @FXML private void floor4Up() { requestElevator(4, "UP"); }
    @FXML private void floor4Down() { requestElevator(4, "DOWN"); }
    @FXML private void floor5Up() { requestElevator(5, "UP"); }
    @FXML private void floor5Down() { requestElevator(5, "DOWN"); }
    @FXML private void floor6Up() { requestElevator(6, "UP"); }
    @FXML private void floor6Down() { requestElevator(6, "DOWN"); }
    @FXML private void floor7Up() { requestElevator(7, "UP"); }
    @FXML private void floor7Down() { requestElevator(7, "DOWN"); }
    @FXML private void floor8Up() { requestElevator(8, "UP"); }
    @FXML private void floor8Down() { requestElevator(8, "DOWN"); }
    @FXML private void floor9Up() { requestElevator(9, "UP"); }
    @FXML private void floor9Down() { requestElevator(9, "DOWN"); }
    @FXML private void floor10Up() { requestElevator(10, "UP"); }
    @FXML private void floor10Down() { requestElevator(10, "DOWN"); }


    /**
     * Handle hall requests.
     */
    private void requestElevator(int floor, String direction) {
        if(fireAlarm.isFireActive()){
            messageLabel.setText("Hall calls disabled during fire alarm.");
            return;
        }
        ElevatorRuntime selected = findNearestElevator(floor, direction);

        if (selected == null) {
            messageLabel.setText(
                    "No available elevators. Please try again.");
            return;
        }

        if (selected.isAvailable()) {
            selected.startHallTrip(floor, direction);
        } else {
            if (!selected.addHallStop(floor, direction)) {
                messageLabel.setText("Unable to add intermediate stop.");
                return;
            }
        }

        messageLabel.setText("Floor " + floor + " requested an elevator (" + direction + "). Assigned Elevator " + selected.id + ".");
        refreshGUI(0.0);
    }


    /**
     * Handle cabin destination requests.
     */
    private void requestCabinFloor(int floor) {
        if(fireAlarm.isFireActive()) {
            messageLabel.setText("Cabin calls are disabled during a fire alarm.");
            return;
        }
        int selectedIndex = elevatorSelector.getSelectionModel().getSelectedIndex();
        if (selectedIndex < 0) {
            return;
        }

        // Add the requested floor to the elevator's route.
        ElevatorRuntime selected = elevators[selectedIndex];

        if (selected.isManualOverride()) {
            messageLabel.setText("Cabin calls are disabled during manual override.");
            return;
        }

        selected.addCabinStop(floor);

        messageLabel.setText("Elevator " + selected.id + " requested Floor " + floor + ".");
        refreshGUI(0.0);
    }


    /**
     * Find the nearest available elevator.
     */

    private ElevatorRuntime findNearestElevator(
            int requestedFloor, String direction) {

        ElevatorRuntime best = null;
        int bestDistance = Integer.MAX_VALUE;

        // First, look for moving elevators already on the same path.
        for (ElevatorRuntime elevator : elevators) {

            if (elevator.isManualOverride() || !elevator.canPickUp(requestedFloor, direction)){
                continue;
            }

            int distance = Math.abs(
                    elevator.cabin.currentLocation() - requestedFloor);

            if (distance < bestDistance) {
                bestDistance = distance;
                best = elevator;
            }
        }

        if (best != null) {
            return best;
        }

        // Otherwise, look for an idle elevator.
        for (ElevatorRuntime elevator : elevators) {

            if (elevator.isManualOverride() || !elevator.isAvailable()) {
                continue;
            }

            int distance = Math.abs(elevator.cabin.currentLocation() - requestedFloor);

            if (distance < bestDistance) {
                bestDistance = distance;
                best = elevator;
            }
        }

        return best;
    }

    @FXML
    private void toggleFireAlarm(){
        if(fireAlarm.isFireActive()){
            fireAlarm.resetFire();
            messageLabel.setText("Fire alarm rest.");
        } else {
            fireAlarm.activateFire();
            messageLabel.setText("Fire alarm active. Recalling elevators to Floor 1.");
        }
        syncEmergencyModes();
        refreshCabinPanel();
    }

    @FXML
    private void toggleManualKey(){
        int index = elevatorSelector.getSelectionModel().getSelectedIndex();
        if(index < 0 || fireAlarm.isFireActive()) return;
        ElevatorRuntime selected = elevators[index];
        boolean enabled = !selected.isManualOverride();

        bus.publish(keyPanelID, new Message(
                Topics.KEY_STATUS,
                selected.id,
                new int[]{enabled ? 1 : 0}));
        syncEmergencyModes();

        messageLabel.setText("Elevator " + selected.id + " manual key: " + (enabled ? "ON" : "OFF"));
        refreshCabinPanel();
    }

    private void syncEmergencyModes(){
        fireAlarm.pollFireStatus();

        for(ElevatorRuntime elevator : elevators){
            elevator.setFireRecall(fireAlarm.isFireActive());
            elevator.pollManualOverride();
        }
    }


    /**
     * Start the JavaFX animation timer.
     *
     * The simulator continues running at fixed time steps, while the GUI
     * interpolates between those steps for smooth movement.
     */
    private void startAnimation() {
        animationTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastFrameTime == 0) {
                    lastFrameTime = now;
                    refreshGUI(0.0);
                    return;
                }

                double elapsedTime = (now - lastFrameTime) / 1_000_000_000.0;
                lastFrameTime = now;

                // Prevent a large time jump if the application pauses.
                elapsedTime = Math.min(elapsedTime, MAX_FRAME_TIME);
                accumulatedTime += elapsedTime;

                // Run the simulation using fixed time steps.
                while (accumulatedTime >= DT) {
                    updateSimulation();
                    accumulatedTime -= DT;
                }

                // Interpolate between simulation steps for smooth movement.
                double alpha = accumulatedTime / DT;
                refreshGUI(alpha);
            }
        };

        animationTimer.start();
    }


    /**
     * Advance all four elevator simulations.
     */
    private void updateSimulation() {
        syncEmergencyModes();

        for (int i = 0; i < NUM_ELEVATORS; i++) {
            ElevatorRuntime elevator = elevators[i];

            // Save the previous physical position.
            previousPositions[i] = currentPositions[i];

            // Advance physical movement.
            elevator.simulator.step(DT);

            // Process movement commands and sensor events.
            elevator.adapter.tick(DT);

            // Process cabin alignment and arrival logic.
            elevator.cabin.stopped();

            // Process remaining destinations.
            elevator.advanceRoute(DT);

            // Save the new physical position.
            currentPositions[i] = elevator.simulator.getPosition();
        }
    }


    /**
     * Refresh building display.
     */
    private void refreshGUI(double alpha) {
        for (int i = 0; i < NUM_ELEVATORS; i++) {
            double interpolatedPosition = previousPositions[i] + (currentPositions[i] - previousPositions[i]) * alpha;
            updateElevatorDisplay(i, interpolatedPosition);
        }

        refreshCabinPanel();
    }


    /**
     * Display an elevator at its interpolated physical position.
     */
    private void updateElevatorDisplay(int elevatorIndex, double position) {

        // Keep the displayed position within the building.
        double floorPosition = position / config.floorToFloorHeight() + 1.0;
        floorPosition = Math.max(1.0, Math.min(NUM_FLOORS, floorPosition));

        // Choose the closest floor label to display the elevator in.
        int lowerFloor = (int) Math.floor(floorPosition);
        int upperFloor = Math.min(lowerFloor + 1, NUM_FLOORS);
        double fraction = floorPosition - lowerFloor;
        int displayFloor;

        if (fraction >= 0.5) {
            displayFloor = upperFloor;
        } else {
            displayFloor = lowerFloor;
        }

        Label lowerCell = cabinCells[elevatorIndex][lowerFloor];
        Label upperCell = cabinCells[elevatorIndex][upperFloor];
        Label displayCell = cabinCells[elevatorIndex][displayFloor];

        // Reset all labels for this elevator.
        for (int floor = 1; floor <= NUM_FLOORS; floor++) {
            Label cell = cabinCells[elevatorIndex][floor];

            cell.setText(" ");
            cell.setTranslateY(0);
            cell.setStyle("-fx-background-color: #eeeeee;" + "-fx-border-color: gray;");
        }

        // Calculate the physical center between the two floor labels.
        if (lowerCell.getHeight() > 0 && upperCell.getHeight() > 0) {
            double lowerCenter = lowerCell.getLayoutY() + lowerCell.getHeight() / 2.0;
            double upperCenter = upperCell.getLayoutY() + upperCell.getHeight() / 2.0;
            double desiredCenter = lowerCenter + (upperCenter - lowerCenter) * fraction;
            double displayCenter = displayCell.getLayoutY() + displayCell.getHeight() / 2.0;

            // Move the elevator label between floors.
            displayCell.setTranslateY(desiredCenter - displayCenter);
        }

        displayCell.setText(" E" + (elevatorIndex + 1) + " ");
        displayCell.setStyle("-fx-background-color: lightblue;"  + "-fx-border-color: black;" + "-fx-font-weight: bold;");
    }


    /**
     * Refresh selected elevator information.
     */
    @FXML
    private void refreshCabinPanel() {
        if (elevatorSelector == null) {
            return;
        }

        int selectedIndex = elevatorSelector.getSelectionModel().getSelectedIndex();
        if (selectedIndex < 0) {
            return;
        }

        ElevatorRuntime selected = elevators[selectedIndex];
        selectedElevatorFloor.setText("Current Floor: " + selected.cabin.currentLocation());

        boolean fire = fireAlarm.isFireActive();
        fireAlarmButton.setText(fire ? "Reset Fire Alarm" : "Activate Fire Alarm");

        manualKeyButton.setText("Manual Key: " + (selected.isManualOverride() ? "ON" : "OFF"));

        manualKeyButton.setDisable(fire);

        // Disable cabin buttons while their floors are waiting to be serviced.
        for (int floor = 1; floor <= NUM_FLOORS; floor++) {
            Button button = cabinFloorButtons[floor];

            if (button != null) {
                boolean requested = selected.hasPendingStop(floor);
                button.setDisable(fire || selected.isManualOverride() || requested);
            }
        }

        if (selected.isAvailable()) {
            selectedElevatorStatus.setText("Status: Idle");
        } else if (selected.isWaiting()) {
            selectedElevatorStatus.setText("Status: Picking up passengers");
        } else {
            selectedElevatorStatus.setText("Status: Moving");
        }
        if (fire){
            selectedElevatorStatus.setText("Status: Fire alarm - " + (selected.cabin.isTravelComplete() &&
                    selected.cabin.currentLocation() == 1 ? "Recalled" : "Recalling"));
        } else if (selected.isManualOverride()){
            selectedElevatorStatus.setText(selectedElevatorStatus.getText() + " (Manual)");

        }
        selectedElevatorDoor.setText(selected.isDoorOpen() ? "Doors: Open" : "Doors: Closed");
    }
}