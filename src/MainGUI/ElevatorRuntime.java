
package MainGUI;

import ElevatorController.VirtualCabin;
import SoftwareBus.SoftwareBus;
import common.BuildingConfig;
import motionMechanics.BusAdapter;
import motionMechanics.ElevatorMotion;
import motionMechanics.Simulator;
import SoftwareBus.Message;
import messages.Topics;

import java.util.UUID;
import java.util.TreeSet;

/**
 * Represents one elevator and its simulation components.
 * Maintains a directional queue of requested destinations.
 */
public class ElevatorRuntime {

    private static final double DT = 0.02;
    private static final double DWELL_SECONDS = 5.0;

    int id;

    Simulator simulator;
    ElevatorMotion motion;
    BusAdapter adapter;
    VirtualCabin cabin;

    private final BuildingConfig config;

    // Stores all requested destinations in sorted order.
    private final TreeSet<Integer> pendingStops = new TreeSet<>();

    // Current direction of travel.
    private boolean travelingUp;

    private double dwellRemaining = 0;

    private Integer pickupFloor = null;
    private boolean pickupTravelUp;

    private boolean doorsOpen = true;

    private final SoftwareBus bus;
    private final UUID keyDeviceId;

    private boolean fireRecall;
    private boolean manualOverride;

    boolean isManualOverride() {
        return manualOverride;
    }

    /**
     * Process manual key messages.
     */
    void pollManualOverride() {

        Message message;

        while ((message = bus.getMsg(
                keyDeviceId, Topics.KEY_STATUS, id)) != null) {

            if (message.body().length == 0) {
                continue;
            }

            boolean enabled = message.body()[0] != 0;

            System.out.println(
                    "Elevator " + id +
                            " manual key: " + (enabled ? "ON" : "OFF")
            );

            if (enabled && !manualOverride && !fireRecall) {

                clearQueuedStops();

                // Finish the current trip before entering manual mode.
                if (!cabin.isTravelComplete()) {
                    pendingStops.add(cabin.destination());
                }
            }

            manualOverride = enabled;
        }
    }

    private void clearQueuedStops() {
        pendingStops.clear();
        pickupFloor = null;
    }

    /**
     * Update fire recall state.
     */
    void setFireRecall(boolean active) {

        if (fireRecall == active) {
            return;
        }

        fireRecall = active;

        clearQueuedStops();

        dwellRemaining = 0;

        // Resume the interrupted destination after fire recall ends.
        if (!active && !cabin.isTravelComplete()) {

            pendingStops.add(cabin.destination());

            travelingUp =
                    cabin.destination() > cabin.currentLocation();
        }
    }

    /**
     * Move elevator toward the first floor during fire recall.
     */
    private void advanceFireRecall() {

        if (!cabin.isTravelComplete()) {
            return;
        }

        if (cabin.currentLocation() == 1) {
            openDoors();
        } else {
            closeDoors();
            cabin.goToFloor(1);
        }
    }

    /**
     * Creates and initializes an elevator runtime.
     */
    public ElevatorRuntime(
            int id,
            SoftwareBus bus,
            BuildingConfig config) {

        this.id = id;
        this.config = config;
        this.bus = bus;

        keyDeviceId = bus.register();

        bus.subscribe(keyDeviceId, Topics.KEY_STATUS, id);

        simulator = new Simulator(config, 1);
        motion = new ElevatorMotion(simulator);
        adapter = new BusAdapter(bus, motion, id);
        cabin = new VirtualCabin(bus, id);

        adapter.tick(DT);
        cabin.stopped();
    }

    /**
     * Check whether elevator is available.
     */
    boolean isAvailable() {

        return cabin.isTravelComplete()
                && pendingStops.isEmpty()
                && dwellRemaining <= 0
                && !manualOverride
                && !fireRecall;
    }

    boolean isWaiting() {

        return cabin.isTravelComplete()
                && dwellRemaining > 0;
    }

    /**
     * Start a new trip.
     */
    void startTrip(int floor) {

        if (fireRecall || manualOverride || !isAvailable()
                || floor < 1
                || floor > Simulator.numFloors
                || floor == cabin.currentLocation()) {

            return;
        }

        travelingUp = floor > cabin.currentLocation();

        pendingStops.add(floor);

        closeDoors();

        cabin.goToFloor(floor);
    }

    /**
     * Start a hall request.
     */
    void startHallTrip(int floor, String direction) {

        if (fireRecall || manualOverride || !isAvailable()
                || floor < 1
                || floor > Simulator.numFloors) {

            return;
        }

        pickupFloor = floor;
        pickupTravelUp = direction.equals("UP");

        // Elevator is already at the requested floor.
        if (floor == cabin.currentLocation()) {

            travelingUp = pickupTravelUp;
            pickupFloor = null;

            dwellRemaining = DWELL_SECONDS;

            return;
        }

        startTrip(floor);
    }

    /**
     * Determine whether an elevator can pick up a hall request.
     */
    boolean canPickUp(int floor, String direction) {

        if (pickupFloor != null &&
                pickupTravelUp != travelingUp) {

            return false;
        }

        if (!cabin.isMoving()
                || pendingStops.isEmpty()
                || !(travelingUp ? "UP" : "DOWN").equals(direction)
                || floor < 1
                || floor > Simulator.numFloors) {

            return false;
        }

        // Determine the furthest planned stop in current direction.
        int finalStop = travelingUp
                ? pendingStops.last()
                : pendingStops.first();

        if (travelingUp ? floor > finalStop : floor < finalStop) {
            return false;
        }

        double floorPos =
                (floor - 1) * config.floorToFloorHeight();

        double distance = travelingUp
                ? floorPos - simulator.getPosition()
                : simulator.getPosition() - floorPos;

        if (distance <= 0) {
            return false;
        }

        int active = cabin.destination();

        boolean beforeActive = travelingUp
                ? floor < active
                : floor > active;

        if (!beforeActive) {
            return true;
        }

        double speed = config.elevatorMaxSpeed();

        double clearance = config.sensorTolerance()
                + 2 * DT * speed
                + speed * speed /
                (2 * config.elevatorAcceleration());

        return distance > clearance;
    }

    /**
     * Add a hall request to the directional queue.
     */
    boolean addHallStop(int floor, String direction) {

        if (fireRecall || manualOverride ||
                !canPickUp(floor, direction)) {

            return false;
        }

        int active = cabin.destination();

        boolean beforeActive = travelingUp
                ? floor < active
                : floor > active;

        // Retarget the active destination if the new stop
        // occurs before the current destination.
        if (beforeActive && !cabin.retargetFloor(floor)) {
            return false;
        }

        pendingStops.add(floor);

        return true;
    }

    boolean hasPendingStop(int floor) {
        return pendingStops.contains(floor);
    }

    /**
     * Add a cabin destination to the directional queue.
     */
    void addCabinStop(int floor) {

        if (fireRecall || manualOverride
                || floor < 1
                || floor > Simulator.numFloors) {

            return;
        }

        if (cabin.isTravelComplete()
                && floor == cabin.currentLocation()) {

            return;
        }

        // Prevent duplicate requests.
        if (!pendingStops.add(floor)) {
            return;
        }

        // Start a trip if the elevator is idle.
        if (cabin.isTravelComplete()
                && dwellRemaining <= 0) {

            advanceRoute(DT);

            return;
        }

        // Check whether the new request should become
        // the immediate destination.
        if (cabin.isMoving()) {

            int active = cabin.destination();

            boolean beforeActive = travelingUp
                    ? floor < active
                    : floor > active;

            String direction = travelingUp ? "UP" : "DOWN";

            if (beforeActive && canPickUp(floor, direction)) {
                cabin.retargetFloor(floor);
            }
        }
    }

    /**
     * Process the directional destination queue.
     */
    void advanceRoute(double dt) {

        if (fireRecall) {
            advanceFireRecall();
            return;
        }

        // Wait until current movement and alignment finish.
        if (!cabin.isTravelComplete()) {
            return;
        }

        int current = cabin.currentLocation();

        // Service the current destination.
        if (pendingStops.remove(current)) {

            // Adopt the requested direction after pickup.
            if (pickupFloor != null && pickupFloor == current) {

                travelingUp = pickupTravelUp;
                pickupFloor = null;
            }

            openDoors();

            dwellRemaining = DWELL_SECONDS;

            return;
        }

        // Allow passengers time to enter and exit.
        if (dwellRemaining > 0) {

            dwellRemaining = Math.max(
                    0, dwellRemaining - dt);

            return;
        }

        // No remaining destinations.
        if (pendingStops.isEmpty()) {
            return;
        }

        Integer next;

        if (travelingUp) {

            // Continue upward while destinations remain above.
            next = pendingStops.higher(current);

            if (next == null) {

                // No more upward destinations.
                // Reverse direction.
                travelingUp = false;

                next = pendingStops.lower(current);
            }

        } else {

            // Continue downward while destinations remain below.
            next = pendingStops.lower(current);

            if (next == null) {

                // No more downward destinations.
                // Reverse direction.
                travelingUp = true;

                next = pendingStops.higher(current);
            }
        }

        // Travel to the next destination.
        if (next != null) {

            closeDoors();

            cabin.goToFloor(next);
        }
    }

    public boolean isDoorOpen() {
        return doorsOpen;
    }

    private void openDoors() {
        doorsOpen = true;
    }

    private void closeDoors() {
        doorsOpen = false;
    }
}
