package Tests;

import SoftwareBus.Router;
import SoftwareBus.Message;
import common.SoftwareBusWrapper;

import java.util.UUID;

/**
 * Tests the SoftwareBusWrapper class, which provides an interface for elevator devices
 * to communicate with the Software Bus while hiding underlying networking and routing details.
 */
public class SoftwareBusWrapperTest {

    public static void main(String[] args) throws Exception {
        // Start the Router.
        int port = 17651;
        new Router(port);
        Thread.sleep(200);

        // Create two Software Bus wrappers.
        SoftwareBusWrapper publisher = new SoftwareBusWrapper("127.0.0.1", port);
        SoftwareBusWrapper subscriber = new SoftwareBusWrapper("127.0.0.1", port);

        // Register both devices.
        UUID publisherID = publisher.register();
        UUID subscriberID = subscriber.register();

        // Subscribe & publish new message
        subscriber.subscribe(subscriberID, 16, 2);
        publisher.publish(publisherID, new Message(16, 2, new int[]{5}));

        // Wait up to 3 seconds for the message.
        long deadline = System.currentTimeMillis() + 3000;
        Message received = null;
        while (received == null && System.currentTimeMillis() < deadline) {
            received = subscriber.getMsg(subscriberID, 16, 2);
            Thread.sleep(10);
        }

        // Verify the message.
        if (received == null || received.body()[0] != 5) {
            throw new AssertionError("Destination request failed");
        }

        System.out.println("PASS: Elevator destination received: "
                + received.body()[0]);

        System.exit(0);
    }
}
