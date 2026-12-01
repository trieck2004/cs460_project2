package ElevatorController;

import java.util.Optional;

public class ElevatorController {
    private final ControlCenterApi controlCenter;
    private final CabinApi cabin;
    private final DoorApi door;
    private Integer targetFloor = null;
    private boolean serviceRequested = false;
    private boolean travelCommandSent = false;
    private boolean doorOpenCommandSent = false;
    private boolean doorCloseCommandSent = false;

    public ElevatorController(ControlCenterApi controlCenter, CabinApi cabin, DoorApi door) {
        this.controlCenter = controlCenter;
        this.cabin = cabin;
        this.door = door;
    }

    // Process one controller update.
    public void step() {

        // Get a new command if we are not currently handling one.
        if (targetFloor == null) {
            Optional<ElevatorCommand> command = controlCenter.receiveCommand();

            if (command.isEmpty()) return;
            ElevatorCommand received = command.get();

            if (received instanceof ElevatorCommand.GoTo goTo) {
                targetFloor = goTo.floor();
                serviceRequested = false;
            }
            else if (received instanceof ElevatorCommand.Service service) {
                targetFloor = service.floor();
                serviceRequested = true;
            }
        }
        // If servicing and the doors have opened, the command is complete.
        if (serviceRequested
                && doorOpenCommandSent
                && door.isDoorOpen()) {

            clearCommand();
            return;
        }

        // Close doors before beginning another trip.
        if (door.isDoorOpen()) {
            if (!doorCloseCommandSent) {
                door.closeDoor();
                doorCloseCommandSent = true;
            }
            return;
        }

        doorCloseCommandSent = false;

        // Wait for the cabin to stop.
        if (!cabin.stopped()) {
            return;
        }

        // Check whether the cabin reached its destination.
        if (cabin.currentLocation() == targetFloor) {

            if (serviceRequested && !doorOpenCommandSent) {
                door.openDoor();
                doorOpenCommandSent = true;
                return;
            }

            if (!serviceRequested) {
                clearCommand();
            }

            return;
        }

        // Send the movement command once.
        if (!travelCommandSent) {
            cabin.goToFloor(targetFloor);
            travelCommandSent = true;
        }
    }


    private void clearCommand() {
        targetFloor = null;
        serviceRequested = false;
        travelCommandSent = false;
        doorOpenCommandSent = false;
        doorCloseCommandSent = false;
    }
        
}
