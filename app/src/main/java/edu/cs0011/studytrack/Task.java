package edu.cs0011.studytrack;

/** Immutable record used by the UI, business rules and SQLite repository. */
public final class Task {
    public final long id;
    public final String title, course, notes, dueDate;
    public final int priority;
    public final boolean completed;

    public Task(long id, String title, String course, String notes, String dueDate,
                int priority, boolean completed) {
        this.id = id;
        this.title = title;
        this.course = course;
        this.notes = notes;
        this.dueDate = dueDate;
        this.priority = priority;
        this.completed = completed;
    }
}
