package Tests;

import SoftwareBus.Message;
import SoftwareBus.Router;
import SoftwareBus.SoftwareBus;

import java.util.UUID;

/**
 * Test to verify communication between two seperate software bus instances through router
 */
public class Test {
    public static void main(String[] args) throws Exception {
        int port = 17650; // Testing port.
        long deadline = System.currentTimeMillis() + 3000; // 3 seconds for the subscriber to receive message.
        Message received = null;

        // Start the Router using a specified port.
        new Router(port);
        Thread.sleep(200);  // Pause to initialize before connecting.

        // Create the publisher/subscriber software Bus and connect it to the Router.
        SoftwareBus publisherBus = new SoftwareBus("127.0.0.1", port);
        SoftwareBus subscriberBus = new SoftwareBus("127.0.0.1", port);

        // Register buses and receive its UUID.
        UUID publisher = publisherBus.register();
        UUID subscriber = subscriberBus.register();

        // Subscribe to messages with topic 16 (GO_TO) and subtopic 2 (Elevator 2).
        subscriberBus.subscribe(subscriber, 16, 2);

        // Publish a message with topic 16, subtopic 2, and a body containing 7.
        publisherBus.publish(publisher, new Message(16, 2, new int[]{7}));

        // Check the subscriber's message queue until a message arrives or the 3-second deadline is reached.
        while (received == null && System.currentTimeMillis() < deadline) {
            // Check the subscriber's queue for a message matching topic 16 and subtopic 2.
            received = subscriberBus.getMsg(subscriber, 16, 2);

            // Wait 10 milliseconds before checking again.
            Thread.sleep(10);
        }

        // Verify that a message was received and that its first body value is 7.
        if (received == null || received.body()[0] != 7) {

            // If the message was not received correctly, fail the test.
            throw new AssertionError("Message was not delivered correctly");
        }

        // Print a success message showing the value received by the subscriber.
        System.out.println(
                "PASS: routed publish/subscribe delivered body[0]="
                        + received.body()[0]
        );

        // Terminate the program after the successful test.
        System.exit(0);
    }
}