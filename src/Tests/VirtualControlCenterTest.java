package Tests;

import SoftwareBus.Message;
import SoftwareBus.Router;
import common.SoftwareBusWrapper;
import messages.Topics;
import ElevatorController.VirtualControlCenter;
import ElevatorController.ElevatorCommand;

import java.util.Optional;
import java.util.UUID;

/**
 * Tests if the VirtualControlCenter correctly receives and translates Software Bus messages
 * into elevator commands.
 */
public class VirtualControlCenterTest {

    public static void main(String[] args) throws Exception {
        // Start the Router.
        int port = 17652;
        new Router(port);
        Thread.sleep(200);

        // Create the publisher's Software Bus.
        SoftwareBusWrapper publisher = new SoftwareBusWrapper("127.0.0.1", port);
        UUID publisherID = publisher.register();

        // Create the virtual control center for elevator 1.
        SoftwareBusWrapper elevatorBus = new SoftwareBusWrapper("127.0.0.1", port);
        VirtualControlCenter controlCenter = new VirtualControlCenter(elevatorBus, 1);

        // Publish a GoTo command requesting floor 5.
        publisher.publish(publisherID, new Message(Topics.GO_TO, 1, new int[]{5}));

        // Wait for the control center to receive the command.
        Optional<ElevatorCommand> command = Optional.empty();
        long deadline = System.currentTimeMillis() + 3000;

        while (command.isEmpty() && System.currentTimeMillis() < deadline) {
            command = controlCenter.receiveCommand();
            Thread.sleep(10);
        }

        // Verify that the correct GoTo command was received.
        if (command.isEmpty() || !(command.get() instanceof ElevatorCommand.GoTo goTo) || goTo.floor() != 5) {
            throw new AssertionError(
                    "GoTo command was not received correctly"
            );
        }
        else {
            System.out.println("PASS: Elevator 1 received GoTo floor 5");
        }

        // Publish a Service command requesting floor 3.
        publisher.publish(publisherID, new Message(Topics.SERVICE, 1, new int[]{3}));

        // Wait for the Service command.
        command = Optional.empty();
        deadline = System.currentTimeMillis() + 3000;
        while (command.isEmpty() && System.currentTimeMillis() < deadline) {
            command = controlCenter.receiveCommand();
            Thread.sleep(10);
        }

        // Verify that the Service command was received.
        if (command.isEmpty() || !(command.get() instanceof ElevatorCommand.Service)) {
            throw new AssertionError(
                    "Service command was not received correctly"
            );
        }
        else {
            System.out.println("PASS: Elevator 1 received Service command");
        }

        System.exit(0);
    }
}
