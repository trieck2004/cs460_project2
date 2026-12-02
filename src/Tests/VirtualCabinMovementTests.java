
package Tests;

import ElevatorController.VirtualCabin;
import SoftwareBus.Message;
import common.SoftwareBusApi;
import common.BuildingConfig;
import motionMechanics.*;

import java.util.*;

public class VirtualCabinMovementTests {

    private static final double DT = 0.02;
    private static final int MAX_STEPS = 20000;

    public static void main(String[] args) {

        runTest("Downward travel: 5 -> 2", 5, 2);

        runTest("Upward travel: 2 -> 8", 2, 8);

        runOvershootTest("Overshoot correction: 1 -> 3", 1, 3);
    }

    private static void runTest(
            String testName, int startFloor, int destinationFloor) {

        System.out.println("\n========== " + testName + " ==========");

        TestSetup setup = createSetup(startFloor);
        VirtualCabin cabin = setup.cabin;

        System.out.println("Starting floor: " + cabin.currentLocation());
        System.out.println("Destination: " + destinationFloor);

        cabin.goToFloor(destinationFloor);

        boolean arrived = runSimulation(setup, cabin, destinationFloor);

        if (arrived) {
            System.out.println("TEST PASSED");
        } else {
            System.out.println("TEST FAILED");
            printFailure(cabin, destinationFloor);
        }
    }

    private static void runOvershootTest(
            String testName, int startFloor, int destinationFloor) {

        System.out.println("\n========== " + testName + " ==========");

        TestSetup setup = createSetup(startFloor);
        VirtualCabin cabin = setup.cabin;

        System.out.println("Starting floor: " + cabin.currentLocation());
        System.out.println("Destination: " + destinationFloor);

        cabin.goToFloor(destinationFloor);

        boolean arrived = runSimulation(setup, cabin, destinationFloor);

        if (arrived) {
            System.out.println(
                    "TEST PASSED - elevator arrived at the destination.");
        } else {
            System.out.println("TEST FAILED");
            printFailure(cabin, destinationFloor);
        }
    }

    private static boolean runSimulation(
            TestSetup setup, VirtualCabin cabin, int destinationFloor) {

        for (int i = 0; i < MAX_STEPS; i++) {

            setup.simulator.step(DT);
            setup.adapter.tick(DT);

            // Process incoming messages and update cabin state.
            cabin.stopped();

            // Wait until the cabin has completely finished its trip,
            // including any alignment correction.
            if (cabin.isTravelComplete()) {

                System.out.println("\nElevator arrived!");
                System.out.println("Final floor: " + cabin.currentLocation());
                System.out.println("Motor stopped: " + cabin.stopped());
                System.out.println("Simulation time: "
                        + String.format("%.2f", (i + 1) * DT)
                        + " seconds");

                return cabin.currentLocation() == destinationFloor;
            }
        }

        return false;
    }

    private static TestSetup createSetup(int startingFloor) {

        FakeSoftwareBus bus = new FakeSoftwareBus();

        BuildingConfig config = new BuildingConfig(
                3.0, 2.0, 0.2, 0.25, 0.75, 1.0, 0.05, 0.10, 0.5
        );

        Simulator simulator = new Simulator(config, startingFloor);

        ElevatorMotion motion = new ElevatorMotion(simulator);

        BusAdapter adapter = new BusAdapter(bus, motion, 1);

        VirtualCabin cabin = new VirtualCabin(bus, 1);

        // Publish initial alignment and stopped events.
        adapter.tick(DT);

        // Let the cabin receive its initial floor information.
        cabin.stopped();

        return new TestSetup(bus, simulator, adapter, cabin);
    }

    private static void printFailure(
            VirtualCabin cabin, int destinationFloor) {

        System.out.println("Current floor: " + cabin.currentLocation());
        System.out.println("Expected floor: " + destinationFloor);
        System.out.println("Cabin destination: " + cabin.destination());
        System.out.println("Travel complete: " + cabin.isTravelComplete());
        System.out.println("Motor stopped: " + cabin.stopped());
    }

    private static class TestSetup {

        FakeSoftwareBus bus;
        Simulator simulator;
        BusAdapter adapter;
        VirtualCabin cabin;

        TestSetup(FakeSoftwareBus bus, Simulator simulator,
                  BusAdapter adapter, VirtualCabin cabin) {

            this.bus = bus;
            this.simulator = simulator;
            this.adapter = adapter;
            this.cabin = cabin;
        }
    }

    // Simple in-memory software bus for testing.
    private static class FakeSoftwareBus implements SoftwareBusApi {

        private final Map<UUID, Map<String, Queue<Message>>> messages =
                new HashMap<>();

        private final Map<UUID, Set<String>> subscriptions =
                new HashMap<>();

        @Override
        public UUID register() {
            UUID id = UUID.randomUUID();
            messages.put(id, new HashMap<>());
            subscriptions.put(id, new HashSet<>());
            return id;
        }

        @Override
        public void subscribe(UUID id, int topic, int subtopic) {
            subscriptions.get(id).add(topic + ":" + subtopic);
            messages.get(id).put(topic + ":" + subtopic, new LinkedList<>());
        }

        @Override
        public void publish(UUID id, Message message) {
            String key = message.topic() + ":" + message.subtopic();

            for (UUID subscriber : subscriptions.keySet()) {
                if (subscriptions.get(subscriber).contains(key)) {
                    messages.get(subscriber).get(key).add(message);
                }
            }
        }

        @Override
        public Message getMsg(UUID id, int topic, int subtopic) {
            String key = topic + ":" + subtopic;
            Queue<Message> queue = messages.get(id).get(key);

            if (queue == null || queue.isEmpty()) {
                return null;
            }

            return queue.poll();
        }
    }
}
