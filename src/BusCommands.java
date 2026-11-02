import java.util.LinkedList;

public class BusCommands {
    static void main() throws InterruptedException {
        Router router;
        LinkedList<SoftwareBus> buses = new LinkedList<>();
        LinkedList<Manager> managers = new LinkedList<>();

        while (true) {
            String line = IO.readln();
            String[] split = line.split(" ");
            try {
                switch (split[0]) {
                    case "start" -> {
                        router = new Router(8000);
                    }
                    case "makeBus" -> {
                        buses.add(new SoftwareBus("10.88.191.118", 8000));
                        System.out.println("Made bus " + (buses.size() - 1));
                    }
                    case "register" -> {
                        managers.add(new Manager(buses.get(Integer.parseInt(split[1])).register()));
                        System.out.println("Made manager " + (managers.size() - 1) + " on bus " + split[1]);
                    }
                    case "subscribe" -> {
                        buses.get(Integer.parseInt(split[1])).subscribe(managers.get(Integer.parseInt(split[2])).getUuid(), Integer.parseInt(split[3]), Integer.parseInt(split[4]));
                        System.out.println("Subscribed on bus " + split[1] + " with manager " + split[2] + " for topic " + split[3] + " and subtopic " + split[4]);
                    }
                    case "publish" -> {
                        buses.get(Integer.parseInt(split[1])).publish(managers.get(Integer.parseInt(split[2])).getUuid(),
                                new Message(Integer.parseInt(split[3]), Integer.parseInt(split[4]), Integer.parseInt(split[5])));
                        System.out.println("published on bus " + split[1] + " from manager " + split[2] + " for topic " +
                                split[3] + " and subtopic " + split[4] + " body " + split[5]);
                    }
                    case "getMsg" -> {
                        System.out.println("Got Message " + buses.get(Integer.parseInt(split[1])).getMsg(managers.get(Integer.parseInt(split[2])).getUuid(),
                                Integer.parseInt(split[3]), Integer.parseInt(split[4])));

                    }
                    default -> {
                        System.out.println("Invalid Command. Options Below:\n" +
                                " start \n" +
                                " makeBus \n" +
                                " register <bus #>\n" +
                                " subscribe <bus #> <mgr #> <topic> <subtopic>\n" +
                                " publish <bus #> <mgr #> <topic> <subtopic> <body>\n" +
                                " getMsg <bus #> <mgr> <topic> <subtopic>\n");
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

//        System.out.println(msg);
    }
}
