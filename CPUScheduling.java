
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Scanner;

public class CPUScheduling {

    private static Scanner input = new Scanner(System.in);

    // Represents a process
    static class Process {
        int id;
        int arrivalTime;
        int burstTime;
        int remainingTime;
        int completionTime;
        int firstStartTime = -1;

        Process(int id, int arrivalTime, int burstTime) {
            this.id = id;
            this.arrivalTime = arrivalTime;
            this.burstTime = burstTime;
            this.remainingTime = burstTime;
        }

        Process copy() {
            return new Process(id, arrivalTime, burstTime);
        }

        String getName() {
            return "P" + id;
        }
    }

    // Represents one section of the execution timeline
    static class Segment {
        int start;
        int end;
        String processName;

        Segment(int start, int end, String processName) {
            this.start = start;
            this.end = end;
            this.processName = processName;
        }
    }

    // Stores the result of each scheduling algorithm
    static class ScheduleResult {
        String algorithmName;
        List<Process> processes;
        List<Segment> timeline;

        ScheduleResult(String name, List<Process> processes,
                       List<Segment> timeline) {
            this.algorithmName = name;
            this.processes = processes;
            this.timeline = timeline;
        }
    }

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("       CPU SCHEDULING SIMULATOR");
        System.out.println("========================================");

        int n = readPositiveInt("Enter number of processes: ");

        List<Process> originalProcesses = new ArrayList<>();

        // Get process information
        for (int i = 1; i <= n; i++) {

            System.out.println("\nProcess P" + i + ":");

            int arrival = readNonnegativeInt("Arrival time: ");
            int burst = readPositiveInt("Burst time: ");

            originalProcesses.add(new Process(i, arrival, burst));
        }

        int quantum = readPositiveInt(
                "\nEnter Round Robin time quantum: ");

        // Run all algorithms using separate copies
        ScheduleResult fcfs =
                runFCFS(copyProcesses(originalProcesses));

        ScheduleResult sjf =
                runSJF(copyProcesses(originalProcesses));

        ScheduleResult rr =
                runRoundRobin(copyProcesses(originalProcesses), quantum);

        // Display results
        printResults(fcfs);
        printResults(sjf);
        printResults(rr);
    }

    // Read a positive integer
    private static int readPositiveInt(String message) {

        while (true) {

            System.out.print(message);

            if (input.hasNextInt()) {

                int value = input.nextInt();

                if (value > 0) {
                    return value;
                }

                System.out.println("Enter a positive integer.");
            } else {

                System.out.println("Invalid input. Enter an integer.");
                input.next();
            }
        }
    }

    // Read a nonnegative integer
    private static int readNonnegativeInt(String message) {

        while (true) {

            System.out.print(message);

            if (input.hasNextInt()) {

                int value = input.nextInt();

                if (value >= 0) {
                    return value;
                }

                System.out.println(
                        "Arrival time cannot be negative.");
            } else {

                System.out.println("Invalid input. Enter an integer.");
                input.next();
            }
        }
    }

    // Make independent copies of the processes
    private static List<Process> copyProcesses(
            List<Process> original) {

        List<Process> copy = new ArrayList<>();

        for (Process p : original) {
            copy.add(p.copy());
        }

        return copy;
    }

    // Add a segment to the execution timeline
    private static void addSegment(
            List<Segment> timeline,
            int start,
            int end,
            String name) {

        if (start == end) {
            return;
        }

        if (!timeline.isEmpty()) {

            Segment previous =
                    timeline.get(timeline.size() - 1);

            if (previous.processName.equals(name)
                    && previous.end == start) {

                timeline.set(
                        timeline.size() - 1,
                        new Segment(previous.start, end, name));

                return;
            }
        }

        timeline.add(new Segment(start, end, name));
    }

    // =========================================
    // 1. FIRST-COME, FIRST-SERVED (FCFS)
    // =========================================

    private static ScheduleResult runFCFS(
            List<Process> processes) {

        processes.sort(
                Comparator.comparingInt((Process p) -> p.arrivalTime)
                        .thenComparingInt(p -> p.id));

        List<Segment> timeline = new ArrayList<>();

        int time = 0;

        for (Process p : processes) {

            // CPU idle period
            if (time < p.arrivalTime) {

                addSegment(
                        timeline, time, p.arrivalTime, "IDLE");

                time = p.arrivalTime;
            }

            p.firstStartTime = time;

            int start = time;

            time += p.burstTime;

            p.remainingTime = 0;
            p.completionTime = time;

            addSegment(timeline, start, time, p.getName());
        }

        return new ScheduleResult(
                "FCFS", processes, timeline);
    }

    // =========================================
    // 2. SHORTEST JOB FIRST (NON-PREEMPTIVE)
    // =========================================

    private static ScheduleResult runSJF(
            List<Process> processes) {

        List<Segment> timeline = new ArrayList<>();

        int time = 0;
        int completed = 0;
        int n = processes.size();

        while (completed < n) {

            Process selected = null;

            // Find the shortest arrived unfinished process
            for (Process p : processes) {

                if (p.remainingTime > 0
                        && p.arrivalTime <= time) {

                    if (selected == null
                            || p.burstTime < selected.burstTime
                            || (p.burstTime == selected.burstTime
                            && p.id < selected.id)) {

                        selected = p;
                    }
                }
            }

            // No process is ready
            if (selected == null) {

                int nextArrival = Integer.MAX_VALUE;

                for (Process p : processes) {

                    if (p.remainingTime > 0
                            && p.arrivalTime < nextArrival) {

                        nextArrival = p.arrivalTime;
                    }
                }

                addSegment(
                        timeline, time, nextArrival, "IDLE");

                time = nextArrival;

                continue;
            }

            // Execute selected process until completion
            selected.firstStartTime = time;

            int start = time;

            time += selected.burstTime;

            selected.remainingTime = 0;
            selected.completionTime = time;

            completed++;

            addSegment(
                    timeline, start, time, selected.getName());
        }

        return new ScheduleResult(
                "SJF (Non-Preemptive)", processes, timeline);
    }

    // =========================================
    // 3. ROUND ROBIN (PREEMPTIVE)
    // =========================================

    private static ScheduleResult runRoundRobin(
            List<Process> processes, int quantum) {

        processes.sort(
                Comparator.comparingInt((Process p) -> p.arrivalTime)
                        .thenComparingInt(p -> p.id));

        List<Segment> timeline = new ArrayList<>();

        Deque<Process> readyQueue = new ArrayDeque<>();

        int time = 0;
        int nextProcess = 0;
        int completed = 0;

        while (completed < processes.size()) {

            // If ready queue is empty, move to next arrival
            if (readyQueue.isEmpty()
                    && nextProcess < processes.size()
                    && time < processes.get(nextProcess).arrivalTime) {

                int nextArrival =
                        processes.get(nextProcess).arrivalTime;

                addSegment(
                        timeline, time, nextArrival, "IDLE");

                time = nextArrival;
            }

            // Add all newly arrived processes
            while (nextProcess < processes.size()
                    && processes.get(nextProcess).arrivalTime <= time) {

                readyQueue.addLast(
                        processes.get(nextProcess));

                nextProcess++;
            }

            if (readyQueue.isEmpty()) {
                continue;
            }

            // Get the first process in the queue
            Process current = readyQueue.removeFirst();

            if (current.firstStartTime == -1) {
                current.firstStartTime = time;
            }

            // Run for one quantum or until completion
            int runTime = Math.min(
                    quantum, current.remainingTime);

            int start = time;

            time += runTime;

            current.remainingTime -= runTime;

            addSegment(
                    timeline, start, time, current.getName());

            // Add new arrivals before requeuing current process
            while (nextProcess < processes.size()
                    && processes.get(nextProcess).arrivalTime <= time) {

                readyQueue.addLast(
                        processes.get(nextProcess));

                nextProcess++;
            }

            // Requeue if process still has work
            if (current.remainingTime > 0) {

                readyQueue.addLast(current);

            } else {

                current.completionTime = time;
                completed++;
            }
        }

        return new ScheduleResult(
                "Round Robin (q=" + quantum + ")",
                processes, timeline);
    }

    // =========================================
    // DISPLAY RESULTS AND PERFORMANCE METRICS
    // =========================================

    private static void printResults(ScheduleResult result) {

        System.out.println("\n========================================");
        System.out.println("           " + result.algorithmName);
        System.out.println("========================================");

        // Print execution timeline
        System.out.println("\nExecution Timeline:");

        for (Segment s : result.timeline) {

            System.out.print(
                    "[" + s.start + "-" + s.end
                            + ": " + s.processName + "] ");
        }

        System.out.println("\n");

        // Table heading
        System.out.printf(
                "%-9s %-9s %-7s %-9s %-11s %-9s %-8s%n",
                "Process",
                "Arrival",
                "Burst",
                "Start",
                "Completion",
                "Turn",
                "Wait");

        double totalTurnaround = 0;
        double totalWaiting = 0;

        int totalBurst = 0;
        int finalCompletion = 0;

        // Display processes in original ID order
        List<Process> displayOrder =
                new ArrayList<>(result.processes);

        displayOrder.sort(
                Comparator.comparingInt(p -> p.id));

        for (Process p : displayOrder) {

            int turnaround =
                    p.completionTime - p.arrivalTime;

            int waiting =
                    turnaround - p.burstTime;

            totalTurnaround += turnaround;
            totalWaiting += waiting;

            totalBurst += p.burstTime;

            finalCompletion = Math.max(
                    finalCompletion, p.completionTime);

            System.out.printf(
                    "%-9s %-9d %-7d %-9d %-11d %-9d %-8d%n",
                    p.getName(),
                    p.arrivalTime,
                    p.burstTime,
                    p.firstStartTime,
                    p.completionTime,
                    turnaround,
                    waiting);
        }

        // Calculate average metrics
        double averageTurnaround =
                totalTurnaround / result.processes.size();

        double averageWaiting =
                totalWaiting / result.processes.size();

        double cpuUtilization =
                (double) totalBurst / finalCompletion * 100;

        double throughput =
                (double) result.processes.size() / finalCompletion;

        // Display aggregate results
        System.out.printf(
                "\nAverage Turnaround Time: %.2f%n",
                averageTurnaround);

        System.out.printf(
                "Average Waiting Time: %.2f%n",
                averageWaiting);

        System.out.printf(
                "CPU Utilization: %.2f%%%n",
                cpuUtilization);

        System.out.printf(
                "Throughput: %.4f processes/time unit%n",
                throughput);
    }
}
