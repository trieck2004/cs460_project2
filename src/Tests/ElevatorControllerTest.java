package Tests;

import ElevatorController.*;

import java.util.ArrayDeque;
import java.util.Optional;
import java.util.Queue;

/**
 * Tests ElevatorController, which is the brain of the individual elevator and receives
 * commands from the ControlCenter
 */
public class ElevatorControllerTest {

    public static void main(String[] args) {
        FakeControlCenter controlCenter = new FakeControlCenter();
        FakeCabin cabin = new FakeCabin();
        FakeDoor door = new FakeDoor();

        ElevatorController controller =
                new ElevatorController(controlCenter, cabin, door);

        // TEST 1: GoTo command
        System.out.println("Testing GoTo...");

        controlCenter.commands.add(new ElevatorCommand.GoTo(5));

        controller.step();
        controller.step();

        if (cabin.currentFloor != 5) {
            throw new AssertionError("GoTo failed!");
        }

        if (door.isDoorOpen()) {
            throw new AssertionError("GoTo should not open doors!");
        }

        System.out.println("GoTo passed.");

        // TEST 2: Service command
        System.out.println("Testing Service...");

        controlCenter.commands.add(new ElevatorCommand.Service(8));

        controller.step(); // Receive command and travel.
        controller.step(); // Arrive and open doors.
        controller.step(); // Confirm doors open and complete command.

        if (cabin.currentFloor != 8) {
            throw new AssertionError("Service failed to reach floor 8!");
        }

        if (!door.isDoorOpen()) {
            throw new AssertionError("Service failed to open doors!");
        }

        System.out.println("Service passed.");

        System.out.println("All tests passed!");
    }

    // Fake Control Center
    static class FakeControlCenter implements ControlCenterApi {
        Queue<ElevatorCommand> commands = new ArrayDeque<>();

        @Override
        public Optional<ElevatorCommand> receiveCommand() {
            return Optional.ofNullable(commands.poll());
        }
    }

    // Fake Cabin
    static class FakeCabin implements CabinApi {
        int currentFloor = 1;
        int requestedFloor = -1;
        boolean stopped = true;

        @Override
        public boolean stopped() {
            return stopped;
        }

        @Override
        public int currentLocation() {
            return currentFloor;
        }

        @Override
        public void goToFloor(int floor) {
            requestedFloor = floor;

            // Simulate the cabin completing its trip.
            currentFloor = floor;
            stopped = true;
        }

        @Override
        public int destination() {
            return requestedFloor == -1
                    ? currentFloor : requestedFloor;
        }
    }

    // Fake Doors
    static class FakeDoor implements DoorApi {
        boolean open = false;
        boolean obstructed = false;
        boolean overloaded = false;

        @Override
        public boolean isDoorOpen() {
            return open;
        }

        @Override
        public boolean isObstructed() {
            return obstructed;
        }

        @Override
        public boolean isOverloaded() {
            return overloaded;
        }

        @Override
        public void openDoor() {
            open = true;
        }

        @Override
        public void closeDoor() {
            open = false;
        }
    }
}