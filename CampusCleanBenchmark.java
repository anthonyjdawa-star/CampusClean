public class CampusCleanBenchmark {

    static double ms(long start) {
        return (System.nanoTime() - start) / 1_000_000.0;
    }

    public static void main(String[] args) {

        int[] sizes = {100, 1000, 10000};

        System.out.println("CAMPUScLEAN PERFORMANCE BENCHMARK");

        for (int n : sizes) {

            CampusClean.UserList users =
                    new CampusClean.UserList();

            CampusClean.ReportQueue reports =
                    new CampusClean.ReportQueue();

            CampusClean.ActivityStack stack =
                    new CampusClean.ActivityStack();

            System.out.println("\nDataset size: " + n);

            long start = System.nanoTime();

            for (int i = 0; i < n; i++) {
                users.add(new CampusClean.User(
                        "Student " + i,
                        "student" + i,
                        "test123", false));
            }

            System.out.printf("User insertion: %.6f ms%n",
                    ms(start));

            String key = "student" + (n - 1);

            start = System.nanoTime();

            CampusClean.User found = users.find(key);

            System.out.printf("Hashtable search: %.6f ms%n",
                    ms(start));

            CampusClean.Report[] samples =
                    new CampusClean.Report[n];

            for (int i = 0; i < n; i++) {
                samples[i] = new CampusClean.Report(
                        i, "Sample issue", "Classroom",
                        "Benchmark record", "student0");
            }

            start = System.nanoTime();

            for (CampusClean.Report report : samples) {
                reports.enqueue(report);
            }

            System.out.printf("Linked queue insertion: %.6f ms%n",
                    ms(start));

            start = System.nanoTime();

            for (int i = 0; i < n; i++) {
                stack.push("Test activity");
            }

            System.out.printf("Activity stack: %.6f ms%n",
                    ms(start));

            start = System.nanoTime();

            CampusClean.Report result = reports.byId(n - 1);

            System.out.printf("Linear search: %.6f ms%n",
                    ms(start));

            start = System.nanoTime();

            CampusClean.Report next = reports.nextUnresolved();

            System.out.printf("Priority queue selection: %.6f ms%n",
                    ms(start));

            System.out.println("Search validation: "
                    + (found != null && result != null));

            System.out.println("Priority validation: "
                    + (next != null && next.id == 0));
            CampusClean.Data rankingData = new CampusClean.Data();

            for (int i = 0; i < n; i++) {
                CampusClean.User user = new CampusClean.User(
                        "Student " + i,
                        "rank" + i,
                        "test123", false);

                user.points = i;
                rankingData.users.add(user);
            }

            start = System.nanoTime();

            CampusClean.User[] sorted =
                    CampusClean.ranked(rankingData, false);

            double sortTime = ms(start);

            boolean correct = sorted.length == n;

            for (int i = 0; i < sorted.length; i++) {
                if (sorted[i].points != n - 1 - i) {
                    correct = false;
                }
            }

            System.out.printf("Bubble Sort: %.6f ms%n", sortTime);
            System.out.println("Sorting validation: " + correct);
            System.out.println("------------------------------");
        }
    }
}
