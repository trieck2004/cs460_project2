package ElevatorController;

import SoftwareBus.Message;
import common.Direction;
import common.SoftwareBusApi;
import messages.Topics;
import messages.ArrivalBeepMessage;
import messages.AlignmentMessage;
import messages.CabinArrivalMessage;
import messages.MotionCommandMessage;
import messages.MotorStoppedMessage;

import java.util.UUID;

public class VirtualCabin implements CabinApi {

    private static final int NUM_FLOORS = 10;

    private final SoftwareBusApi bus;
    private final UUID id;
    private final int elevatorNum;

    private int currentFloor = 1;
    private Integer destinationFloor = null;

    private Direction direction = Direction.DOWN;

    private boolean isStopped = true;

    private AlignmentMessage.ActiveSensors currentSensors =
            AlignmentMessage.ActiveSensors.NONE;

    private int alignmentFloor = 0;

    private boolean destinationAlignmentSeen = false;

    private enum MovementState {
        IDLE,
        MOVING,
        STOPPING,
        CORRECTING_ALIGNMENT
    }

    private MovementState movementState = MovementState.IDLE;


    public VirtualCabin(SoftwareBusApi bus, int elevatorNum) {
        this.bus = bus;
        this.elevatorNum = elevatorNum;

        id = bus.register();

        bus.subscribe(id, Topics.STOPPED, elevatorNum);
        bus.subscribe(id, Topics.ALIGNMENT, elevatorNum);
    }


    @Override
    public boolean stopped() {
        updateStopped();
        updateAlignment();
        updateMovementState();

        return isStopped;
    }


    @Override
    public int currentLocation() {
        return currentFloor;
    }


    @Override
    public void goToFloor(int floor) {
        travelToFloor(floor);
    }


    @Override
    public int destination() {
        if (destinationFloor != null) {
            return destinationFloor;
        } else {
            return currentFloor;
        }
    }


    private void updateStopped() {
        Message msg = bus.getMsg(id, Topics.STOPPED, elevatorNum);

        while (msg != null) {
            MotorStoppedMessage motorStopped =
                    new MotorStoppedMessage(false).fromBody(msg.body()[0]);

            isStopped = motorStopped.isStopped();
            msg = bus.getMsg(id, Topics.STOPPED, elevatorNum);
        }
    }


    private void updateAlignment() {
        Message msg = bus.getMsg(
                id, Topics.ALIGNMENT, elevatorNum
        );

        while (msg != null) {
            AlignmentMessage alignment = new AlignmentMessage(1, AlignmentMessage.ActiveSensors.NONE).fromBody(msg.body()[0]);
            currentSensors = alignment.sensors();
            alignmentFloor = alignment.floor();

            if (currentSensors == AlignmentMessage.ActiveSensors.BOTH) {
                currentFloor = alignmentFloor;
                System.out.println(
                        "CABIN DETECTED BOTH: floor=" + alignmentFloor
                                + ", destination=" + destinationFloor
                                + ", state=" + movementState
                );

                if (destinationFloor != null && alignmentFloor == destinationFloor
                        && movementState == MovementState.MOVING) {
                    destinationAlignmentSeen = true;
                    System.out.println("DESTINATION DETECTED! Sending STOP.");
                }
            }
            msg = bus.getMsg(id, Topics.ALIGNMENT, elevatorNum);
        }
    }


    private void updateMovementState() {
        switch (movementState) {
            case IDLE:
                break;

            case MOVING:
                if (destinationAlignmentSeen) {
                    System.out.println("VIRTUAL CABIN: STOP COMMAND SENT");
                    send(MotionCommandMessage.STOP);
                    movementState = MovementState.STOPPING;
                }
                break;

            case STOPPING:
                if (isStopped) {
                    System.out.println("STOPPING: position alignment check");
                    System.out.println("Current sensors: " + currentSensors);
                    System.out.println("Alignment floor: " + alignmentFloor);
                    System.out.println("Destination: " + destinationFloor);

                    if (isAlignedAtDestination()) {
                        finishArrival();
                    } else {
                        System.out.println("NOT ALIGNED - entering correction state");
                        movementState = MovementState.CORRECTING_ALIGNMENT;
                    }
                }
                break;

            case CORRECTING_ALIGNMENT:
                if (isStopped) {
                    System.out.println("CORRECTING: sensors=" + currentSensors
                            + ", alignmentFloor=" + alignmentFloor
                            + ", destination=" + destinationFloor);

                    if (isAlignedAtDestination()) {
                        finishArrival();
                    } else {
                        nudgeTowardDestination();
                    }
                }
                break;
        }
    }


    private boolean isAlignedAtDestination() {
        return destinationFloor != null &&
                currentSensors == AlignmentMessage.ActiveSensors.BOTH
                && alignmentFloor == destinationFloor;
    }


    private void nudgeTowardDestination() {
        System.out.println("CORRECTING ALIGNMENT: nudging toward destination");
        if (direction == Direction.UP) {
            send(MotionCommandMessage.NUDGE_DOWN);
        } else {
            send(MotionCommandMessage.NUDGE_UP);
        }
    }

    public boolean isMoving() {
        return movementState == MovementState.MOVING
                && !destinationAlignmentSeen;
    }

    public boolean retargetFloor(int floor) {
        if (!isMoving() || destinationFloor == null
                || floor < 1 || floor > NUM_FLOORS) {
            return false;
        }

        // New destination must be along the current path.
        if (direction == Direction.UP) {
            if (floor <= currentFloor || floor >= destinationFloor) {
                return false;
            }
        } else {
            if (floor >= currentFloor || floor <= destinationFloor) {
                return false;
            }
        }

        destinationFloor = floor;
        return true;
    }

    public boolean isTravelComplete() {
        return movementState == MovementState.IDLE
                && destinationFloor == null
                && isStopped;
    }


    private void finishArrival() {

        int arrivedFloor = destinationFloor;
        System.out.println("FINISH ARRIVAL: floor=" + destinationFloor);

        notifyArrival(arrivedFloor, true, direction);

        currentFloor = arrivedFloor;
        destinationFloor = null;

        destinationAlignmentSeen = false;
        movementState = MovementState.IDLE;
    }


    private void travelToFloor(int destFloor) {

        if (destFloor < 1 || destFloor > NUM_FLOORS) {
            return;
        }

        if (movementState != MovementState.IDLE) {
            return;
        }

        if (destFloor == currentFloor) {
            return;
        }

        destinationFloor = destFloor;
        destinationAlignmentSeen = false;

        if (destFloor > currentFloor) {
            direction = Direction.UP;
            send(MotionCommandMessage.START_UP);
        } else {
            direction = Direction.DOWN;
            send(MotionCommandMessage.START_DOWN);
        }

        movementState = MovementState.MOVING;
    }


    private void send(MotionCommandMessage cmd) {
        bus.publish(id, cmd.toMsg(elevatorNum));
    }


    private void notifyArrival(
            int floor,
            boolean stopped,
            Direction directionOfTravel) {

        bus.publish(
                id,
                new ArrivalBeepMessage(floor).toMsg(elevatorNum)
        );

        bus.publish(
                id,
                new CabinArrivalMessage(
                        floor,
                        stopped,
                        directionOfTravel
                ).toMsg(elevatorNum)
        );
    }
}
