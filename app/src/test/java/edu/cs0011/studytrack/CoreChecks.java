package edu.cs0011.studytrack;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Runs without Android or external dependencies, and is also called by JUnit. */
public final class CoreChecks {
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 26);
    private static Task task(long id, String name, String date, int priority, boolean done) {
        return new Task(id, name, "CS0011", "Review café notes", date, priority, done);
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static void rejects(Task task) {
        try { TaskRules.validate(task); } catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("Invalid task was accepted");
    }
    public static void requiredFields() {
        rejects(task(0, "  ", "2026-11-26", 1, false));
        rejects(task(0, null, "2026-11-26", 1, false));
        rejects(new Task(0, "Task", " ", "", "2026-11-26", 1, false));
        rejects(new Task(0, "Task", null, "", "2026-11-26", 1, false));
    }
    public static void fieldLimits() {
        TaskRules.validate(new Task(0, "x".repeat(80), "c".repeat(60), "n".repeat(500), "2026-11-26", 2, false));
        rejects(task(0, "x".repeat(81), "2026-11-26", 1, false));
        rejects(new Task(0, "Task", "x".repeat(61), "", "2026-11-26", 1, false));
        rejects(new Task(0, "Task", "CS", "x".repeat(501), "2026-11-26", 1, false));
        rejects(new Task(0, "Task", "CS", null, "2026-11-26", 1, false));
    }
    public static void dates() {
        rejects(task(0, "Task", "2026-02-30", 1, false));
        rejects(task(0, "Task", null, 1, false));
        rejects(task(0, "Task", "1999-12-31", 1, false));
        rejects(task(0, "Task", "2101-01-01", 1, false));
        TaskRules.validate(task(0, "Task", "2028-02-29", 1, false));
        TaskRules.validate(task(0, "Task", "2000-01-01", 0, false));
        TaskRules.validate(task(0, "Task", "2100-12-31", 2, false));
    }
    public static void priorities() {
        rejects(task(0, "Task", "2026-11-26", -1, false));
        rejects(task(0, "Task", "2026-11-26", 3, false));
    }
    private static List<Task> samples() {
        return Arrays.asList(task(1, "Zebra", "2026-11-27", 0, false),
                task(2, "Alpha", "2026-11-25", 2, false),
                task(3, "Beta", "2026-11-24", 1, true),
                task(4, "Today", "2026-11-26", 1, false));
    }
    public static void overdueBoundary() {
        check(TaskRules.overdue(samples().get(1), TODAY), "Yesterday is overdue");
        check(!TaskRules.overdue(samples().get(3), TODAY), "Today is not overdue");
        check(!TaskRules.overdue(samples().get(2), TODAY), "Completed tasks are never overdue");
    }
    public static void filters() {
        check(TaskRules.select(samples(), "", 0, 0, TODAY).size() == 4, "All filter");
        check(TaskRules.select(samples(), "", 1, 0, TODAY).size() == 3, "Active filter");
        check(TaskRules.select(samples(), "", 2, 0, TODAY).get(0).id == 3, "Completed filter");
        check(TaskRules.select(samples(), "", 3, 0, TODAY).get(0).id == 2, "Overdue filter");
    }
    public static void search() {
        check(TaskRules.select(samples(), " aLPHa ", 0, 0, TODAY).size() == 1, "Case-insensitive title");
        check(TaskRules.select(samples(), "CS0011", 0, 0, TODAY).size() == 4, "Course search");
        check(TaskRules.select(samples(), "café", 0, 0, TODAY).size() == 4, "Unicode notes search");
        check(TaskRules.select(samples(), "%", 0, 0, TODAY).isEmpty(), "Percent is literal");
        check(TaskRules.select(samples(), "_", 0, 0, TODAY).isEmpty(), "Underscore is literal");
        check(TaskRules.select(samples(), "Alpha", 2, 0, TODAY).isEmpty(), "Search respects filter");
    }
    public static void sorting() {
        check(TaskRules.select(samples(), "", 0, 0, TODAY).get(0).id == 2, "Earliest active date first");
        check(TaskRules.select(samples(), "", 0, 1, TODAY).get(0).id == 2, "High priority first");
        check(TaskRules.select(samples(), "", 0, 2, TODAY).get(1).id == 4, "Alphabetical active titles");
        check(TaskRules.select(samples(), "", 0, 0, TODAY).get(3).id == 3, "Completed tasks last");
        List<Task> tied = Arrays.asList(task(9, "Same", "2026-11-26", 1, false), task(1, "Same", "2026-11-26", 1, false));
        check(TaskRules.select(tied, "", 0, 0, TODAY).get(0).id == 1, "ID breaks ties");
        check(samples().get(0).id == 1, "Source order is unchanged");
    }
    public static void progress() {
        check(TaskRules.percent(Collections.emptyList()) == 0, "Empty progress is zero");
        check(TaskRules.percent(samples()) == 25, "One of four is 25 percent");
        check(TaskRules.percent(Arrays.asList(samples().get(2))) == 100, "All complete");
        check(TaskRules.percent(Arrays.asList(samples().get(0), samples().get(1), samples().get(2))) == 33, "Percentage rounds");
    }
    public static void main(String[] args) {
        requiredFields(); fieldLimits(); dates(); priorities(); overdueBoundary();
        filters(); search(); sorting(); progress();
        System.out.println("PASS: 9 core test groups (validation, boundaries, search, sorting and progress)");
    }
}
