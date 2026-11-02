import java.util.LinkedList;

public class Main {
    static void main() throws InterruptedException {
        Router router = new Router(8000);
        LinkedList<SoftwareBus> buses = new LinkedList<>();
        LinkedList<Manager> managers = new LinkedList<>();
        // keep this software bus!
//        SoftwareBus softwareBus1 = new SoftwareBus("localhost", 8000);


//        Manager man1 = new Manager(softwareBus1.register());
//        System.out.println(man1.getUuid());

        // add or remove software bus as needed from here.
//        SoftwareBus softwareBus2 = new SoftwareBus("localhost", 8000);
//        Manager man2 = new Manager(softwareBus2.register());
//        System.out.println(man2.getUuid());

        // subscribe to topics here. example shown below
//        softwareBus1.subscribe(man1.getUuid(), 911, 0);


        while (true) {
            String line = IO.readln();
            String[] split = line.split(" ");
            switch (split[0]) {
                case "makeBus" -> {
                    // makebus
                    buses.add(new SoftwareBus("10.88.191.118", 8000));
                }
                case "register" -> {
                    // register <idx of bus registering on>
                    managers.add(new Manager(buses.get(Integer.parseInt(split[1])).register()));
                }
                case "subscribe" -> {
                    // subscribe <bus #> <mgr #> <topic> <subtopic>
                    buses.get(Integer.parseInt(split[1])).subscribe(managers.get(Integer.parseInt(split[2])).getUuid(), Integer.parseInt(split[3]), Integer.parseInt(split[4]));
                }
                case "publish" -> {
                    // publish <bus #> <mgr #> <topic>_<subtopic>_<body>
                    String[] parts = split[3].split("_");
                    buses.get(Integer.parseInt(split[1])).publish(managers.get(Integer.parseInt(split[2])).getUuid(), new Message(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
                }
                case "getMsg" -> {
                    // getMsg <bus #> <mgr> <topic> <subtopic>
                    System.out.println(buses.get(Integer.parseInt(split[1])).getMsg(managers.get(Integer.parseInt(split[2])).getUuid(),Integer.parseInt(split[3]), Integer.parseInt(split[4])));

                }
            }
        }

//        System.out.println(msg);
    }
}
