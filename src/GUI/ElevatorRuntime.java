package GUI;

import ElevatorController.VirtualCabin;
import SoftwareBus.SoftwareBus;
import common.BuildingConfig;
import motionMechanics.BusAdapter;
import motionMechanics.ElevatorMotion;
import motionMechanics.Simulator;
import ElevatorController.VirtualDoors;
import SoftwareBus.Message;
import messages.DoorStateMessage;
import messages.MoveDoorMessage;
import messages.Topics;
import java.util.UUID;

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
    final VirtualDoors doors;
    private final SoftwareBus bus;
    private final UUID doorDeviceId;
    private boolean openOnArrival;

    /**
     * Creates and initializes an elevator runtime.
     *
     * @param id elevator number
     * @param bus shared software bus
     * @param config building configuration
     */
    public ElevatorRuntime(int id, SoftwareBus bus, BuildingConfig config) {
        this.id = id;
        this.bus = bus;
        simulator = new Simulator(config, 1);
        motion = new ElevatorMotion(simulator);
        adapter = new BusAdapter(bus, motion, id);
        cabin = new VirtualCabin(bus, id);
        doors = new VirtualDoors(bus, id);
        doorDeviceId = bus.register();
        bus.subscribe(doorDeviceId, Topics.MOVE_DOOR, id);

        adapter.tick(DT);
        cabin.stopped();

        doors.openDoor();
        processDoorMessages();
        doors.isDoorOpen();
    }
    void requestFloor(int floor) {
        if (!cabin.isTravelComplete()) {
            return;
        }
        if (floor == cabin.currentLocation()) {
            doors.openDoor();
            processDoorMessages();
            return;
        }
        doors.closeDoor();
        processDoorMessages();
        if (doors.isDoorOpen()) {
            return;
        }
        cabin.goToFloor(floor);
        openOnArrival = !cabin.isTravelComplete();
    }

    void updateDoors() {
        if (!cabin.isTravelComplete()) {
            openOnArrival = true;

            if (doors.isDoorOpen()) {
                doors.closeDoor();
            }
        } else if (openOnArrival) {
            doors.openDoor();
            openOnArrival = false;
        }
        processDoorMessages();
        doors.isDoorOpen();
    }

    private void processDoorMessages() {
        Message message;

        while ((message = bus.getMsg(
                doorDeviceId, Topics.MOVE_DOOR, id)) != null) {

            MoveDoorMessage command =
                    new MoveDoorMessage(MoveDoorMessage.DOOR_CMD.CLOSE)
                            .fromBody(message.body()[0]);

            boolean isOpen =
                    command.cmd() == MoveDoorMessage.DOOR_CMD.OPEN && cabin.isTravelComplete();

            bus.publish(doorDeviceId,
                    new DoorStateMessage(isOpen).toMsg(id));
        }
    }
}