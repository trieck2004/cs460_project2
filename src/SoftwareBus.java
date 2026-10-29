import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentHashMap.KeySetView;
import java.util.concurrent.CopyOnWriteArrayList;

public class SoftwareBus {
    // Class for the software bus for project 2
    //TODO: Probably need to make these thread safe because multiple devices will be connected.
    //TODO: Add functionality of multiple buses connected over routers.

    private final Map<UUID, List<Message>> idAndMsg =  new ConcurrentHashMap<>();
    private final Map<Identifier, Set<UUID>> topicAndSubscribers = new ConcurrentHashMap<>();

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
    public UUID register(){
        UUID unique_id = UUID.randomUUID();
        idAndMsg.put(unique_id, new CopyOnWriteArrayList<>());
        return unique_id;
    }

    /**
     * Subscribe to a given topic and subtopic. When a subsystem publishes with that given topic
     * and subtopic a message will be added to the corresponding queue of the given id.
     * @param id int - id of who is subscribing
     * @param topic String - topic you are subscribing to
     * @param subtopic int - subtopic you are subscribing to
     */
    public void subscribe(UUID id, int topic, int subtopic){
        Identifier ident = new Identifier(topic, subtopic);
        /*
        if the ident (topic and subtopic) is not already in the set, make a new set and add it to the hashmap with ident
        as the key, finally return the set mapped to ident. Else just return the set mapped to ident. Then add
        id(subscriber) to the set.
        Written this way to make it thread safe.
         */

        topicAndSubscribers.computeIfAbsent(ident, key -> ConcurrentHashMap.newKeySet()).add(id);
    }

    /**
     * Publish a given message from a given id
     * @param id int - id of publisher
     * @param message - message being sent to subscribers
     */
    public void publish(UUID id, Message message){
        if(!idAndMsg.containsKey(id)){
            System.out.println("Id: " + id + " not registered");
            return;
        }
        Identifier ident = new Identifier(message.topic(),  message.subtopic());
        if(topicAndSubscribers.containsKey(ident)){
            Set<UUID> set = topicAndSubscribers.get(ident);
            for(UUID i : set){
                idAndMsg.get(i).add(message);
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
    public Message getMsg(UUID id, int topic, int subtopic){
        List<Message> list = idAndMsg.get(id);
        for(Message s : list){
            if(s.topic() == (topic) && s.subtopic() == subtopic){
                list.remove(s);
                return s;
            }
        }
        return null;
    }

    private record Identifier(int topic, int subtopic){}
}
