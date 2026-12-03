package GUI;

import ElevatorController.VirtualCabin;
import SoftwareBus.SoftwareBus;
import common.BuildingConfig;
import motionMechanics.BusAdapter;
import motionMechanics.ElevatorMotion;
import motionMechanics.Simulator;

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

    /**
     * Creates and initializes an elevator runtime.
     *
     * @param id elevator number
     * @param bus shared software bus
     * @param config building configuration
     */
    public ElevatorRuntime(int id, SoftwareBus bus, BuildingConfig config) {
        this.id = id;
        simulator = new Simulator(config, 1);
        motion = new ElevatorMotion(simulator);
        adapter = new BusAdapter(bus, motion, id);
        cabin = new VirtualCabin(bus, id);

        adapter.tick(DT);
        cabin.stopped();
    }
}