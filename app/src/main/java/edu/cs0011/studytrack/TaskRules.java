package edu.cs0011.studytrack;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Android-independent validation, filtering, sorting and progress calculations. */
public final class TaskRules {
    private TaskRules() { }
    public static final String[] PRIORITIES = {"Low", "Normal", "High"};
    public static final String[] FILTERS = {"All tasks", "Active", "Completed", "Overdue"};
    public static final String[] SORTS = {"Due date", "Priority", "Title"};

    public static void validate(Task t) {
        if (t.title == null || t.title.trim().isEmpty() || t.title.trim().length() > 80)
            throw new IllegalArgumentException("Enter a title of 1 to 80 characters.");
        if (t.course == null || t.course.trim().isEmpty() || t.course.trim().length() > 60)
            throw new IllegalArgumentException("Enter a course of 1 to 60 characters.");
        if (t.notes == null || t.notes.length() > 500)
            throw new IllegalArgumentException("Notes must be 500 characters or fewer.");
        if (t.priority < 0 || t.priority > 2)
            throw new IllegalArgumentException("Choose Low, Normal or High priority.");
        try {
            LocalDate date = LocalDate.parse(t.dueDate == null ? "" : t.dueDate);
            if (date.getYear() < 2000 || date.getYear() > 2100)
                throw new IllegalArgumentException("Choose a due date from 2000 to 2100.");
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Choose a valid due date.", e);
        }
    }

    public static boolean overdue(Task t, LocalDate today) {
        return !t.completed && LocalDate.parse(t.dueDate).isBefore(today);
    }

    public static List<Task> select(List<Task> source, String query, int filter,
                                    int sort, LocalDate today) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Task> result = new ArrayList<>();
        for (Task t : source) {
            if (filter == 1 && t.completed || filter == 2 && !t.completed
                    || filter == 3 && !overdue(t, today)) continue;
            String text = (t.title + " " + t.course + " " + t.notes).toLowerCase(Locale.ROOT);
            if (text.contains(q)) result.add(t);
        }
        Comparator<Task> due = Comparator.comparing((Task t) -> t.dueDate)
                .thenComparing(Comparator.comparingInt((Task t) -> t.priority).reversed());
        Comparator<Task> order = sort == 1
                ? Comparator.comparingInt((Task t) -> t.priority).reversed()
                    .thenComparing(t -> t.dueDate)
                : sort == 2 ? Comparator.comparing(t -> t.title.toLowerCase(Locale.ROOT)) : due;
        // Active work comes first for every sort; stable IDs break remaining ties.
        result.sort(Comparator.comparing((Task t) -> t.completed).thenComparing(order)
                .thenComparingLong(t -> t.id));
        return result;
    }

    public static int completedCount(List<Task> tasks) {
        int count = 0;
        for (Task t : tasks) if (t.completed) count++;
        return count;
    }
    public static int percent(List<Task> tasks) {
        return tasks.isEmpty() ? 0 : (int) Math.round(100.0 * completedCount(tasks) / tasks.size());
    }
}
