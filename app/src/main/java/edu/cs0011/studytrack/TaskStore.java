package edu.cs0011.studytrack;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** All database access lives here. Values and IDs are bound, never concatenated. */
public final class TaskStore extends SQLiteOpenHelper {
    public static final String DATABASE = "studytrack.db";
    public TaskStore(Context context) { super(context.getApplicationContext(), DATABASE, null, 1); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL CHECK(length(trim(title)) BETWEEN 1 AND 80), "
                + "course TEXT NOT NULL CHECK(length(trim(course)) BETWEEN 1 AND 60), "
                + "notes TEXT NOT NULL DEFAULT '' CHECK(length(notes)<=500), "
                + "due_date TEXT NOT NULL, priority INTEGER NOT NULL CHECK(priority BETWEEN 0 AND 2), "
                + "completed INTEGER NOT NULL DEFAULT 0 CHECK(completed IN (0,1)))");
        db.execSQL("CREATE INDEX idx_tasks_due ON tasks(completed, due_date)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // A future schema change must supply a non-destructive migration.
        throw new IllegalStateException("No migration defined from " + oldVersion + " to " + newVersion);
    }
    public List<Task> all() {
        List<Task> result = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("tasks", null, null, null, null, null, "id ASC")) {
            while (c.moveToNext()) result.add(new Task(
                c.getLong(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("title")),
                c.getString(c.getColumnIndexOrThrow("course")),
                c.getString(c.getColumnIndexOrThrow("notes")),
                c.getString(c.getColumnIndexOrThrow("due_date")),
                c.getInt(c.getColumnIndexOrThrow("priority")),
                c.getInt(c.getColumnIndexOrThrow("completed")) == 1));
        }
        return result;
    }
    public Task find(long id) {
        for (Task task : all()) if (task.id == id) return task;
        return null;
    }
    public long save(Task t) {
        TaskRules.validate(t);
        ContentValues values = new ContentValues();
        values.put("title", t.title.trim()); values.put("course", t.course.trim());
        values.put("notes", t.notes.trim()); values.put("due_date", t.dueDate);
        values.put("priority", t.priority); values.put("completed", t.completed ? 1 : 0);
        if (t.id == 0) return getWritableDatabase().insertOrThrow("tasks", null, values);
        if (getWritableDatabase().update("tasks", values, "id=?", new String[]{"" + t.id}) != 1)
            throw new IllegalStateException("The task no longer exists.");
        return t.id;
    }
    public void toggle(Task t) {
        save(new Task(t.id, t.title, t.course, t.notes, t.dueDate, t.priority, !t.completed));
    }
    public void delete(long id) {
        getWritableDatabase().delete("tasks", "id=?", new String[]{"" + id});
    }
    /** Optional, clearly labelled sample records. Never replaces existing work. */
    public boolean loadSamples(LocalDate today) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (!all().isEmpty()) return false;
            save(new Task(0, "Finish mobile project", "CS0011", "Review the screens and prepare the demonstration.",
                    today.plusDays(2).toString(), 2, false));
            save(new Task(0, "Review database notes", "Database Systems", "Practice joins and normalization.",
                    today.minusDays(1).toString(), 1, false));
            save(new Task(0, "Prepare presentation", "CS0011", "Explain the architecture and SQLite data flow.",
                    today.plusDays(4).toString(), 1, false));
            save(new Task(0, "Read programming module", "Programming", "Summarize the key examples.",
                    today.toString(), 0, true));
            db.setTransactionSuccessful();
            return true;
        } finally { db.endTransaction(); }
    }
}
