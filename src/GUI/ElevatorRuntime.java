package GUI;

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
 */
public class ElevatorRuntime {
    private static final double DT = 0.02;
    int id;
    Simulator simulator;
    ElevatorMotion motion;
    BusAdapter adapter;
    VirtualCabin cabin;

    private final BuildingConfig config;
    private final TreeSet<Integer> pendingStops = new TreeSet<>();
    private boolean travelingUp;

    private double dwellRemaining = 0;
    private static final double DWELL_SECONDS = 5.0;

    private Integer pickupFloor = null;
    private boolean pickupTravelUp;

    private boolean doorsOpen = true;
    private final SoftwareBus bus;
    private final UUID keyDeviceId;
    private boolean fireRecall;
    private boolean manualOverride;


    boolean isManualOverride(){
        return manualOverride;
    }
    void pollManualOverride() {
        Message message;
        while ((message = bus.getMsg(
                keyDeviceId, Topics.KEY_STATUS, id)) != null) {
            if (message.body().length == 0) continue;
            boolean enabled = message.body()[0] != 0;
            if (enabled && !manualOverride && !fireRecall) {
                clearQueuedStops();
                if (!cabin.isTravelComplete()) {
                    pendingStops.add(cabin.destination());
                }
            }
            manualOverride = enabled;
        }
    }

    private void clearQueuedStops(){
        pendingStops.clear();
        pickupFloor = null;
    }

    void setFireRecall(boolean active){
        if(fireRecall == active) return;
        fireRecall = active;
        clearQueuedStops();
        dwellRemaining = 0;

        if(!active && !cabin.isTravelComplete()){
            pendingStops.add(cabin.destination());
            travelingUp = cabin.destination() > cabin.currentLocation();
        }
    }

    private void advanceFireRecall(){
        if(!cabin.isTravelComplete()) return;
        if(cabin.currentLocation() == 1){
            openDoors();
        } else {
            closeDoors();
            cabin.goToFloor(1);
        }
    }
    /**
     * Creates and initializes an elevator runtime.
     *
     * @param id elevator number
     * @param bus shared software bus
     * @param config building configuration
     */
    public ElevatorRuntime(int id, SoftwareBus bus, BuildingConfig config) {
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
    boolean isAvailable() {
        return cabin.isTravelComplete()
                && pendingStops.isEmpty()
                && dwellRemaining <= 0;
    }

    boolean isWaiting() {
        return cabin.isTravelComplete()
                && dwellRemaining > 0;
    }

    void startTrip(int floor) {
        if (fireRecall || !isAvailable()
                || floor < 1
                || floor > Simulator.numFloors
                || floor == cabin.currentLocation()) {
            return;
        }

        travelingUp = floor > cabin.currentLocation();

        pendingStops.add(floor);

        // Close the doors before traveling.
        closeDoors();

        cabin.goToFloor(floor);
    }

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

    boolean canPickUp(int floor, String direction) {

        // Do not collect conflicting passengers while repositioning
        // for a hall request in the opposite direction.
        if (pickupFloor != null && pickupTravelUp != travelingUp) {
            return false;
        }

        // Elevator must be traveling in the requested direction.
        if (!cabin.isMoving()
                || pendingStops.isEmpty()
                || !(travelingUp ? "UP" : "DOWN").equals(direction)
                || floor < 1
                || floor > Simulator.numFloors) {
            return false;
        }

        // Request must be within the elevator's planned route.
        int finalStop = travelingUp
                ? pendingStops.last()
                : pendingStops.first();

        if (travelingUp ? floor > finalStop : floor < finalStop) {
            return false;
        }

        // Determine whether the requested floor is physically ahead.
        double floorPos = (floor - 1) * config.floorToFloorHeight();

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

        // Stops beyond the immediate destination can be queued.
        if (!beforeActive) {
            return true;
        }

        // Require sufficient distance for a new immediate destination.
        double speed = config.elevatorMaxSpeed();

        double clearance = config.sensorTolerance()
                + 2 * DT * speed
                + speed * speed / (2 * config.elevatorAcceleration());

        return distance > clearance;
    }

    boolean addHallStop(int floor, String direction) {

        if (fireRecall || manualOverride || !canPickUp(floor, direction)) {
            return false;
        }

        int active = cabin.destination();

        boolean beforeActive = travelingUp
                ? floor < active
                : floor > active;

        // Update the immediate destination if necessary.
        if (beforeActive && !cabin.retargetFloor(floor)) {
            return false;
        }

        // Retain all existing destinations.
        pendingStops.add(floor);

        return true;
    }

    void addCabinStop(int floor) {

        // Validate the requested floor.
        if (fireRecall || floor < 1 || floor > Simulator.numFloors) {
            return;
        }

        // If the elevator is idle, begin a new trip.
        if (isAvailable()) {
            startTrip(floor);
            return;
        }

        // Ignore the current floor if the elevator is already stopped there.
        if (cabin.isTravelComplete()
                && floor == cabin.currentLocation()) {
            return;
        }

        // Store the requested floor and prevent duplicates.
        if (!pendingStops.add(floor)) {
            return;
        }

        // Check whether we can update the immediate destination.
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

    void advanceRoute(double dt) {

        if(fireRecall){
            advanceFireRecall();
            return;
        }

        // Wait until movement and alignment correction are complete.
        if (!cabin.isTravelComplete()) {
            return;
        }

        int current = cabin.currentLocation();

        // Remove the floor we just serviced.
        if (pendingStops.remove(current)) {

            // Adopt the passenger's requested direction after pickup.
            if (pickupFloor != null && pickupFloor == current) {
                travelingUp = pickupTravelUp;
                pickupFloor = null;
            }

            // NEW: Open the doors upon arrival.
            openDoors();

            // Wait for passengers.
            dwellRemaining = DWELL_SECONDS;
            return;
        }

        // Allow passengers to enter, exit, and select floors.
        if (dwellRemaining > 0) {
            dwellRemaining = Math.max(0, dwellRemaining - dt);
            return;
        }

        // No remaining destinations.
        // Doors remain open while the elevator is idle.
        if (pendingStops.isEmpty()) {
            return;
        }

        Integer next;

        if (travelingUp) {

            next = pendingStops.higher(current);

            if (next == null) {
                travelingUp = false;
                next = pendingStops.lower(current);
            }

        } else {

            next = pendingStops.lower(current);

            if (next == null) {
                travelingUp = true;
                next = pendingStops.higher(current);
            }
        }

        // Travel to the next requested floor.
        if (next != null) {

            // NEW: Close the doors before departing.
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