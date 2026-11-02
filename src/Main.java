import java.util.Scanner;

public class Main {
    static void main() throws InterruptedException {
        Router router = new Router(8000);
        SoftwareBus softwareBus1 = new SoftwareBus("localhost", 8000);
//        SoftwareBus softwareBus2 = new SoftwareBus("localhost", 8000);


        Manager man1 = new Manager(softwareBus1.register());
        System.out.println(man1.getUuid());

//        Manager man2 = new Manager(softwareBus2.register());
//        System.out.println(man2.getUuid());

        softwareBus1.subscribe(man1.getUuid(), 911, 0);
//        softwareBus2.publish(man2.getUuid(), new Message(911, 0, 1));
//        Message msg = softwareBus1.getMsg(man1.getUuid(), 911, 0);

//        System.out.println(msg);

        while (true) {
            String line = IO.readln();
            String[] split = line.split(" ");
            switch (split[0]) {
                case "getMsg" -> {
                    System.out.println(softwareBus1.getMsg(man1.getUuid(), Integer.parseInt(split[1]), Integer.parseInt(split[2])));
                }
            }
        }
    }
}
