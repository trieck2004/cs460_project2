public class Main {
    static void main() throws InterruptedException {
        Router router = new Router(8000);
        SoftwareBus softwareBus1 = new SoftwareBus("localhost", 8000);
        SoftwareBus softwareBus2 = new SoftwareBus("localhost", 8000);


        Manager man1 = new Manager(softwareBus1.register());
        System.out.println(man1.getUuid());

        Manager man2 = new Manager(softwareBus2.register());
        System.out.println(man2.getUuid());

        softwareBus1.subscribe(man1.getUuid(), 911, 0);
//        softwareBus2.publish(man2.getUuid(), new Message(911, 0, 1));
//        Message msg = softwareBus1.getMsg(man1.getUuid(), 911, 0);
        while (true) {
            String line = IO.readln();
            String[] split = line.split(" ");
            String[] parts = split[1].split("_");
            switch (split[0]) {
                case "publish" -> {
                    softwareBus2.publish(man2.getUuid(), new Message(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
                }
                case "getMsg" -> {
                    System.out.println(softwareBus1.getMsg(man1.getUuid(), Integer.parseInt(split[1]), Integer.parseInt(split[2])));
                }
            }
        }

//        System.out.println(msg);
    }
}
