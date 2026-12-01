//import java.util.UUID;
//
//// no longer used.
//// was initially implemented for testing on single machine
//
//public class TestHarness {
//    private static int passed = 0;
//    private static int failed = 0;
//
//    public static void main(String[] args) {
//        SoftwareBus bus = new SoftwareBus();
//        UUID elevator1 = bus.register();
//        UUID elevator2 = bus.register();
//        UUID buildingController = bus.register();
//
//        testRegistration(elevator1, elevator2, buildingController);
//        testSubscribedMessages(bus, elevator1, elevator2, buildingController);
//        testFilteringTopics(bus, elevator1, buildingController);
//        testFilteringSubtopics(bus, elevator1, buildingController);
//
//        // Display results
//        System.out.println("\n=== Test Results ===");
//        System.out.println("Passed: " + passed);
//        System.out.println("Failed: " + failed);
//        System.out.println("Total:  " + (passed + failed));
//    }
//
//    /**
//     * Function is responsible for testing two elevators and ensuring that each UUID registered is unique.
//     *
//     * @param elevator1 - First elevator being registered
//     * @param elevator2 - Second elevator being registered
//     * @param buildingController - Building controller being registered
//     */
//    private static void testRegistration(UUID elevator1, UUID elevator2, UUID buildingController) {
//        System.out.println("************ Testing Registration ************");
//
//        // Confirm UUID's are not equal
//        test("Registration creates unique IDs", (buildingController != null) && (elevator1 != null)
//                && (elevator2 != null) && (!buildingController.equals(elevator1)) && (!elevator1.equals(elevator2)) &&
//                (!buildingController.equals(elevator2)));
//    }
//
//
//    /**
//     * Function is responsible for subscribing two UUIDs to a 'fire' topic and checking to see if it was received
//     *
//     * @param bus
//     * @param elevator1
//     * @param elevator2
//     * @param buildingController
//     */
//    private static void testSubscribedMessages(SoftwareBus bus, UUID elevator1, UUID elevator2, UUID buildingController) {
//        // Subscribe elevator1 and elevator2 to fire topic
//        System.out.println("************ Testing Turning Fire 'on' ************");
//        bus.subscribe(elevator1, 911, 0);
//        bus.subscribe(elevator2, 911, 0);
//
//        // Publish message to fire topic and get message using elevator UUID's
//        bus.publish(buildingController, new Message(911, 0, 1));
//        Message fire1 = bus.getMsg(elevator1, 911, 0);
//        Message fire2 = bus.getMsg(elevator2, 911, 0);
//
//        // Confirm first message was received
////        test("Fire message reaches Elevator 1", fire1 != null && fire1.body() == 1);
////        test("Fire message reaches Elevator 2", fire2 != null && fire2.body() == 1);
//
//
//        // Publish new message to fire topic to reset, and get message again
//        System.out.println("************ Testing Turning Fire 'reset' ************");
//        bus.publish(buildingController, new Message(911, 0, 0));
//        Message elevator1Reset = bus.getMsg(elevator1, 911, 0);
//        Message elevator2Reset = bus.getMsg(elevator2, 911, 0);
//
//        // Confirm 'on' messages were deleted and it is now 'reset'.
//        test("Elevator 1 retrieves its own queued message",
//                elevator1Reset != null && elevator1Reset.body() == 0);
//        test("Elevator 2 independently retrieves its own queued message",
//                elevator2Reset != null && elevator2Reset.body() == 0);
//
//        // Test Empty queue (should return null)
//        System.out.println("************ Testing Empty Queue ************");
//        test("Empty queue returns null", bus.getMsg(elevator1, 911, 0) == null);
//    }
//
//
//    /**
//     * Function is responsible for testing software buses ability to filter between topics to get the correct message.
//     * It will subscribe to 'elevator_status' but then send a message to the 'fire' queue. It will then check to ensure
//     * 'elevator_status' still null and 'fire' has a message.
//     *
//     * @param bus - Software bus UUID's are registered with
//     * @param elevator1 - Elevator subscribing and receiving messages
//     * @param buildingController - Building controller we are sending messages to
//     */
//    private static void testFilteringTopics(SoftwareBus bus, UUID elevator1, UUID buildingController) {
//        System.out.println("************ Testing filtering between topics ************");
//        // Subscribe elevator1 to a topic (elevator_status), then publish message to another topic (fire)
//        bus.subscribe(elevator1, 411, 0); // topic 411 = elevator status
//        bus.publish(buildingController, new Message(911, 0, 1));
//
//        // Get message from elevator_status to confirm no messages have been placed yet
//        Message wrongTopic = bus.getMsg(elevator1, 411, 0);
//        test("Retrieving a different topic returns null", wrongTopic == null);
//
//        // Get message from 'fire' to confirm message was placed in correct topic.
//        Message fireAgain = bus.getMsg(elevator1, 911, 0);
//        test("Different-topic retrieval preserves fire message", fireAgain != null &&
//                fireAgain.body() == 1);
//    }
//
//    /**
//     * Function is responsible for testing software buses ability to filter between subtopics to get the correct message.
//     * It will subscribe to 'fire' topic and '1' subtopic. It will then send a message to another subtopic and check to
//     * confirm the message was not received (since it was unsubscribed).
//     *
//     * @param bus - Software bus UUID's are registered with
//     * @param elevator1 - Elevator subscribing and receiving messages
//     * @param buildingController - Building controller we are sending messages to
//     */
//    private static void testFilteringSubtopics(SoftwareBus bus, UUID elevator1, UUID buildingController) {
//        // Subscribe elevator1 to 'fire', subtopic 1
//        System.out.println("************ Testing filtering between subtopics ************");
//        bus.subscribe(elevator1, 911, 1);
//        bus.publish(buildingController, new Message(911, 1, 1)); // test mode = on = 1
//        test("Subtopics are filtered separately", bus.getMsg(elevator1, 911,
//                2) == null && bus.getMsg(elevator1, 911, 1) != null);
//    }
//
//
//    private static void test(String description, boolean condition) {
//        if (condition) {
//            passed++;
//            System.out.println("[PASS] " + description);
//        } else {
//            failed++;
//            System.out.println("[FAIL] " + description);
//        }
//    }
//}
