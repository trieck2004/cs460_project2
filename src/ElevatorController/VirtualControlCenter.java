package ElevatorController;

import SoftwareBus.Message;
import common.SoftwareBusApi;
import messages.GoToMessage;
import messages.ServiceMessage;

import java.util.Optional;
import java.util.Queue;
import java.util.UUID;

public class VirtualControlCenter implements ControlCenterApi {
    private final UUID id;
    private final int elevatorNum;
    private SoftwareBusApi bus;

    Queue<ElevatorCommand> commandQueue;
    public VirtualControlCenter(SoftwareBusApi bus, int elevatorNum){
        this.bus = bus;
        this.elevatorNum = elevatorNum;
        id = bus.register();
        var goToMsg = new GoToMessage(1);
        bus.subscribe(id, goToMsg.topic(), elevatorNum);
        var serviceMsg = new ServiceMessage(1);
        bus.subscribe(id,serviceMsg.topic(),elevatorNum);

    }
    @Override
    public Optional<ElevatorCommand> receiveCommand() {
        // Check for a GoTo command first.
        var goToMsg = new GoToMessage(1);

        Message cmd = bus.getMsg(id, goToMsg.topic(), elevatorNum);

        // If a GoTo command was received, return it.
        if (cmd != null) {
            ElevatorCommand e =  new ElevatorCommand.GoTo(cmd.body()[0]);
            return Optional.of(e);
        }

        // If no GoTo command exists, check for a Service command.
        var serviceMsg = new ServiceMessage(1);
        cmd = bus.getMsg(id, serviceMsg.topic(), elevatorNum);

        // If a Service command was received, return it.
        if (cmd != null) {
            ElevatorCommand e = new ElevatorCommand.Service(cmd.body()[0]);
            return Optional.of(e);
        }

        // No commands are currently available.
        return Optional.empty();
    }
}
