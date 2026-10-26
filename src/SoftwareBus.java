import java.util.*;

public class SoftwareBus {
    // Class for the software bus for project 2
    //TODO: Probably need to make these thread safe because multiple devices will be connected.
    //TODO: Add functionality of multiple buses connected over routers.

    private int nextId = 0;
    private final Map<Integer, LinkedList<Message>> idAndMsg =  new HashMap<Integer, LinkedList<Message>>();
    private final Map<Record, LinkedList<Integer>> topicAndSubscribers = new HashMap<>();

    /**
     * Creates a stand alone SoftwareBus not connected to any routers
     */
    public SoftwareBus(){}

    /**
     * Creates a SoftwareBus that is connected to a router. This bus will communicate with other
     * buses over this connected router.
     */
    public SoftwareBus(String routerIp, int routerPort){
        // Connect to router to talk to other software buses
    }

    /**
     * Register as a subsystem connected to this software bus. Returns your corresponding id.
     * @return int id
     */
    public int register(){
        idAndMsg.put(nextId, new LinkedList<>());
        return nextId++;
    }

    /**
     * Subscribe to a given topic and subtopic. When a subsytem publishes with that given topic
     * and subtopic a message will be added to the corrosponging queue of the given id.
     * @param id int - id of who is subscribing
     * @param topic String - topic you are subscribing to
     * @param subtopic int - subtopic you are subscribing to
     */
    public void subscribe(int id, String topic, int subtopic){
        Identifier ident = new Identifier(topic, subtopic);
        if (topicAndSubscribers.containsKey(ident)) {
            topicAndSubscribers.get(ident).add(id);
        } else {
            LinkedList<Integer> list = new  LinkedList<>();
            list.add(id);
            topicAndSubscribers.put(ident, list);
        }
    }

    /**
     * Publish a given message from a given id
     * @param id int - id of publisher
     * @param message - message being sent to subscribers
     */
    public void publish(int id, Message message){
        Identifier ident = new Identifier(message.topic(),  message.subtopic());
        if(topicAndSubscribers.containsKey(ident)){
            LinkedList<Integer> list = topicAndSubscribers.get(ident);
            for(Integer i : list){
                if(i!=id){
                    idAndMsg.get(i).add(message);
                }
            }
        }
    }

    /**
     * Gets the oldest message in queue of the given id that have the given topic and
     * subtopic. Removes and returns this message if found. Returns null otherwise.
     * @param id int - your id to get message
     * @param topic String - topic of message to get
     * @param subtopic int - subtopic of message to get
     * @return Message of found.
     */
    public Message getMsg(int id, String topic, int subtopic){
        LinkedList<Message> list = idAndMsg.get(id);
        for(Message s : list){
            if(s.topic().equals(topic) && s.subtopic() == subtopic){
                list.remove(s);
                return s;
            }
        }
        return null;
    }

    private record Identifier(String topic, int subtopic){}
}
