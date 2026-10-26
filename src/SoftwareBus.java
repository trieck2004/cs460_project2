import java.util.*;

public class SoftwareBus {
    // Class for the software bus for project 2

    private int nextId = 0;
    private final Map<Integer, Queue<String>> idAndMsg =  new HashMap<Integer, Queue<String>>();
    private final Map<Record, List<Integer>> topicAndSubscribers = new HashMap<>();

    public SoftwareBus(){}

    public SoftwareBus(String routerIp, int routerPort){
        // Connect to router to talk to other software buses
    }

    public int register(){
        idAndMsg.put(nextId, new LinkedList<>());
        return nextId++;
    }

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

    public void publish(int id, Message message){

    }

    public Message getMsg(int id, String topic, int subtopic){
        return null;
    }

    private record Identifier(String topic, int subtopic){}
}
