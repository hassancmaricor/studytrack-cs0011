package edu.cs0011.studytrack;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Small native Android UI. Persistent records are owned by TaskStore. */
@SuppressLint("SetTextI18n")
public final class MainActivity extends Activity {
    private static final int GREEN = Color.rgb(23, 107, 85);
    private static final int INK = Color.rgb(28, 46, 40);
    private static final int MUTED = Color.rgb(82, 98, 91);
    private static final int BG = Color.rgb(245, 247, 246);
    private static final int RED = Color.rgb(164, 43, 43);
    private TaskStore store;
    private LinearLayout root, body, navigation, list;
    private int page, filter, sort;
    private String query = "";
    private boolean editing;
    private long editingId;
    private String dueDate;
    private EditText titleInput, courseInput, notesInput;
    private Spinner priorityInput;
    private Button dateButton;
    private AlertDialog details;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        store = new TaskStore(this);
        if (state != null) {
            page = state.getInt("page"); filter = state.getInt("filter");
            sort = state.getInt("sort"); query = state.getString("query", "");
        }
        root = vertical(); root.setBackgroundColor(BG); root.setFitsSystemWindows(true);
        // API 35 draws edge to edge. Apply the system's insets on all supported APIs.
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        body = vertical();
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        navigation = new LinearLayout(this); navigation.setBackgroundColor(Color.WHITE);
        String[] names = {"Home", "Tasks", "Progress", "About"};
        int[] ids = {R.id.nav_home, R.id.nav_tasks, R.id.nav_progress, R.id.nav_about};
        for (int i = 0; i < names.length; i++) {
            final int destination = i;
            Button b = button(names[i], ids[i], false);
            navigation.addView(b, new LinearLayout.LayoutParams(0, dp(56), 1));
            b.setOnClickListener(v -> { page = destination; render(); });
        }
        root.addView(navigation);
        setContentView(root);
        render();
        if (state != null && state.getBoolean("editing")) {
            showEditor(state.getLong("editingId"));
            titleInput.setText(state.getString("draftTitle", ""));
            courseInput.setText(state.getString("draftCourse", ""));
            notesInput.setText(state.getString("draftNotes", ""));
            priorityInput.setSelection(state.getInt("draftPriority", 1));
            dueDate = state.getString("draftDue", LocalDate.now().toString());
            updateDateLabel();
        }
    }
    @Override protected void onResume() {
        super.onResume();
        if (store != null && !editing) render();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putInt("page", page); out.putInt("filter", filter); out.putInt("sort", sort);
        out.putString("query", query); out.putBoolean("editing", editing);
        if (editing) {
            out.putLong("editingId", editingId);
            out.putString("draftTitle", titleInput.getText().toString());
            out.putString("draftCourse", courseInput.getText().toString());
            out.putString("draftNotes", notesInput.getText().toString());
            out.putInt("draftPriority", priorityInput.getSelectedItemPosition());
            out.putString("draftDue", dueDate);
        }
        super.onSaveInstanceState(out);
    }
    @Override public void onBackPressed() {
        if (editing) { cancelEditor(); return; }
        if (page != 0) { page = 0; render(); return; }
        super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (details != null) details.dismiss();
        store.close();
        super.onDestroy();
    }
    private int dp(int n) { return Math.round(getResources().getDisplayMetrics().density * n); }
    private LinearLayout vertical() {
        LinearLayout v = new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL); return v;
    }
    private GradientDrawable background(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius));
        return d;
    }
    private TextView text(String value, int size, boolean bold) {
        TextView v = new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(INK);
        v.setIncludeFontPadding(true);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }
    private void paragraph(LinearLayout parent, String value) {
        TextView v = text(value, 15, false); v.setTextColor(MUTED); v.setLineSpacing(dp(3), 1);
        v.setPadding(0, dp(4), 0, dp(12)); parent.addView(v);
    }
    private void heading(LinearLayout parent, String value) {
        TextView v = text(value, 20, true); v.setPadding(0, dp(14), 0, dp(8)); parent.addView(v);
    }
    private Button button(String label, int id, boolean filled) {
        Button b = new Button(this); b.setId(id); b.setText(label); b.setAllCaps(false);
        b.setTextSize(14); b.setMinHeight(dp(48)); b.setMinimumHeight(dp(48));
        b.setPadding(dp(10), dp(5), dp(10), dp(5));
        b.setTextColor(filled ? Color.WHITE : GREEN);
        b.setBackground(background(filled ? GREEN : Color.WHITE, 10));
        return b;
    }
    private void space(LinearLayout parent, int height) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(height)));
    }
    private LinearLayout screen(String heading, String subtitle) {
        body.removeAllViews();
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        LinearLayout content = vertical(); content.setPadding(dp(20), dp(18), dp(20), dp(22));
        scroll.addView(content); body.addView(scroll, new LinearLayout.LayoutParams(-1, -1));
        TextView brand = text("STUDYTRACK", 12, true); brand.setTextColor(GREEN);
        brand.setLetterSpacing(.12f); content.addView(brand); space(content, 7);
        content.addView(text(heading, 28, true)); paragraph(content, subtitle);
        return content;
    }
    private LinearLayout card(LinearLayout parent) {
        LinearLayout c = vertical(); c.setPadding(dp(16), dp(12), dp(16), dp(12));
        c.setBackground(background(Color.WHITE, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10); parent.addView(c, lp); return c;
    }
    private void render() {
        editing = false; navigation.setVisibility(View.VISIBLE);
        for (int i = 0; i < navigation.getChildCount(); i++) {
            Button b = (Button) navigation.getChildAt(i);
            b.setTextColor(i == page ? GREEN : MUTED);
            b.setTypeface(Typeface.DEFAULT, i == page ? Typeface.BOLD : Typeface.NORMAL);
            b.setBackground(background(i == page ? Color.rgb(227, 240, 233) : Color.WHITE, 8));
        }
        try {
            if (page == 1) showTasks();
            else if (page == 2) showProgress();
            else if (page == 3) showAbout();
            else showHome();
        } catch (RuntimeException e) {
            LinearLayout c = screen("Unable to load tasks", "Your stored records have not been removed.");
            paragraph(c, "Close and reopen StudyTrack to try again.");
        }
    }
    private void addAction(LinearLayout c) {
        Button b = button("+  Add task", R.id.add_task, true); c.addView(b);
        b.setOnClickListener(v -> showEditor(0)); space(c, 8);
    }
    private void showHome() {
        List<Task> tasks = store.all(); LocalDate today = LocalDate.now();
        LinearLayout c = screen("Your study overview", "Keep your next deadline in sight.");
        LinearLayout summary = card(c);
        int complete = TaskRules.completedCount(tasks), overdue = 0;
        for (Task t : tasks) if (TaskRules.overdue(t, today)) overdue++;
        summary.addView(text((tasks.size() - complete) + " active     " + overdue + " overdue     "
                + complete + " done", 17, true));
        paragraph(summary, TaskRules.percent(tasks) + "% of all tasks completed");
        addAction(c); heading(c, "Next deadlines");
        List<Task> active = TaskRules.select(tasks, "", 1, 0, today);
        if (active.isEmpty()) {
            LinearLayout empty = card(c);
            empty.addView(text(tasks.isEmpty() ? "Start with one task" : "You are all caught up", 18, true));
            paragraph(empty, tasks.isEmpty() ? "Tap Add task to plan an assignment. Sample tasks are available in About."
                    : "All your tasks are complete. Add another when you are ready.");
        } else {
            for (int i = 0; i < Math.min(3, active.size()); i++) taskCard(c, active.get(i));
        }
    }
    private Spinner spinner(String[] options, int id, int selected) {
        Spinner s = new Spinner(this); s.setId(id); s.setMinimumHeight(dp(48));
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, options);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); s.setAdapter(a);
        s.setSelection(selected); return s;
    }
    private void showTasks() {
        LinearLayout c = screen("All your tasks", "Search, filter and focus on the work that matters.");
        addAction(c);
        EditText search = new EditText(this); search.setId(R.id.search_tasks);
        search.setSingleLine(true); search.setTextSize(16); search.setHint("Search title, course or notes");
        search.setContentDescription("Search tasks"); search.setMinHeight(dp(48)); search.setText(query);
        c.addView(search);
        TextView filterLabel = text("Show", 13, true); c.addView(filterLabel);
        Spinner filters = spinner(TaskRules.FILTERS, R.id.filter_tasks, filter); c.addView(filters);
        c.addView(text("Sort active tasks by", 13, true));
        Spinner sorts = spinner(TaskRules.SORTS, R.id.sort_tasks, sort); c.addView(sorts);
        list = vertical(); list.setId(R.id.task_list); space(c, 10); c.addView(list);
        AdapterView.OnItemSelectedListener select = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int position, long id) {
                filter = filters.getSelectedItemPosition(); sort = sorts.getSelectedItemPosition(); refreshList();
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        };
        filters.setOnItemSelectedListener(select); sorts.setOnItemSelectedListener(select);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString(); refreshList();
            }
            public void afterTextChanged(Editable e) { }
        });
        refreshList();
    }
    private void refreshList() {
        if (page != 1 || list == null) return;
        list.removeAllViews();
        List<Task> selected = TaskRules.select(store.all(), query, filter, sort, LocalDate.now());
        paragraph(list, selected.size() + (selected.size() == 1 ? " task" : " tasks"));
        for (Task t : selected) taskCard(list, t);
        if (selected.isEmpty()) {
            LinearLayout c = card(list); c.addView(text("No tasks found", 18, true));
            paragraph(c, "Try another search or filter, or add your first task.");
        }
    }
    private String dueLabel(Task t) {
        if (t.completed) return "Completed";
        long days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(t.dueDate));
        if (days < 0) return "Overdue";
        if (days == 0) return "Due today";
        if (days == 1) return "Due tomorrow";
        return "Due " + LocalDate.parse(t.dueDate).format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH));
    }
    private void taskCard(LinearLayout parent, Task t) {
        LinearLayout c = card(parent); c.setTag("task-" + t.id);
        c.setMinimumHeight(dp(90)); c.setFocusable(true); c.setClickable(true);
        c.addView(text(t.title, 17, true));
        paragraph(c, t.course + "  ·  " + TaskRules.PRIORITIES[t.priority] + " priority");
        TextView status = text(dueLabel(t), 13, true);
        status.setTextColor(TaskRules.overdue(t, LocalDate.now()) ? RED : GREEN); c.addView(status);
        c.setContentDescription(t.title + ", " + t.course + ", " + dueLabel(t) + ". Open task details.");
        c.setOnClickListener(v -> showDetails(t.id));
    }
    private void showDetails(long id) {
        Task t = store.find(id); if (t == null) { render(); return; }
        LinearLayout c = vertical(); c.setPadding(dp(20), dp(8), dp(20), dp(12));
        paragraph(c, t.course + "  ·  " + TaskRules.PRIORITIES[t.priority] + " priority");
        paragraph(c, "Due " + LocalDate.parse(t.dueDate).format(DateTimeFormatter.ofPattern("EEE, MMM d, uuuu", Locale.ENGLISH))
                + "\nStatus: " + (t.completed ? "Completed" : dueLabel(t)));
        paragraph(c, t.notes.isEmpty() ? "No notes added." : t.notes);
        Button toggle = button(t.completed ? "Reopen task" : "Mark complete", R.id.detail_toggle, true);
        c.addView(toggle); space(c, 8);
        Button edit = button("Edit task", R.id.detail_edit, false); c.addView(edit);
        Button delete = button("Delete task", R.id.detail_delete, false); delete.setTextColor(RED); c.addView(delete);
        ScrollView scroll = new ScrollView(this); scroll.addView(c);
        details = new AlertDialog.Builder(this).setTitle(t.title).setView(scroll)
                .setNegativeButton("Close", null).create();
        toggle.setOnClickListener(v -> {
            if (mutate(() -> store.toggle(t), t.completed ? "Task reopened" : "Task completed")) {
                details.dismiss(); render();
            }
        });
        edit.setOnClickListener(v -> { details.dismiss(); showEditor(id); });
        delete.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Delete task?")
                .setMessage("Delete “" + t.title + "”? This cannot be undone.")
                .setNegativeButton("Cancel", null).setPositiveButton("Delete", (d, which) -> {
                    if (mutate(() -> store.delete(id), "Task deleted")) { details.dismiss(); render(); }
                }).show());
        details.show();
    }
    private EditText input(LinearLayout c, String label, int id, int limit, boolean multiline) {
        TextView l = text(label, 14, true); c.addView(l);
        EditText e = new EditText(this); e.setId(id); l.setLabelFor(id); e.setTextSize(16);
        e.setInputType(InputType.TYPE_CLASS_TEXT | (multiline
                ? InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                : InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
        e.setSingleLine(!multiline); if (multiline) { e.setMinLines(2); e.setMaxLines(4); }
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        e.setMinHeight(dp(48)); c.addView(e); space(c, 10); return e;
    }
    private void showEditor(long id) {
        Task original = id == 0 ? null : store.find(id);
        editing = true; editingId = id; navigation.setVisibility(View.GONE);
        LinearLayout c = screen(id == 0 ? "Add a task" : "Edit task", "A clear plan starts with a few details.");
        titleInput = input(c, "Task title *", R.id.task_title, 80, false);
        titleInput.setHint("e.g. Finish mobile project");
        courseInput = input(c, "Course *", R.id.task_course, 60, false);
        courseInput.setHint("e.g. CS0011");
        c.addView(text("Due date *", 14, true));
        dueDate = original == null ? LocalDate.now().plusDays(1).toString() : original.dueDate;
        dateButton = button("", R.id.task_due, false); c.addView(dateButton); updateDateLabel();
        dateButton.setOnClickListener(v -> {
            LocalDate d = LocalDate.parse(dueDate);
            DatePickerDialog picker = new DatePickerDialog(this, (view, year, month, day) -> {
                dueDate = LocalDate.of(year, month + 1, day).toString(); updateDateLabel();
            }, d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth());
            picker.getDatePicker().setMinDate(LocalDate.of(2000, 1, 1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            picker.getDatePicker().setMaxDate(LocalDate.of(2100, 12, 31).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            picker.show();
        });
        space(c, 10); c.addView(text("Priority", 14, true));
        priorityInput = spinner(TaskRules.PRIORITIES, R.id.task_priority, original == null ? 1 : original.priority);
        c.addView(priorityInput); space(c, 10);
        notesInput = input(c, "Notes  ·  optional", R.id.task_notes, 500, true);
        notesInput.setHint("What do you need to remember?");
        if (original != null) {
            titleInput.setText(original.title); courseInput.setText(original.course); notesInput.setText(original.notes);
        }
        Button save = button("Save task", R.id.save_task, true); c.addView(save);
        save.setOnClickListener(v -> {
            if (titleInput.getText().toString().trim().isEmpty()) {
                titleInput.setError("Task title is required"); titleInput.requestFocus(); return;
            }
            if (courseInput.getText().toString().trim().isEmpty()) {
                courseInput.setError("Course is required"); courseInput.requestFocus(); return;
            }
            Task task = new Task(editingId, titleInput.getText().toString(), courseInput.getText().toString(),
                    notesInput.getText().toString(), dueDate, priorityInput.getSelectedItemPosition(),
                    original != null && original.completed);
            if (mutate(() -> store.save(task), "Task saved")) { hideKeyboard(); render(); }
        });
        space(c, 8); Button cancel = button("Cancel", R.id.cancel_edit, false); c.addView(cancel);
        cancel.setOnClickListener(v -> cancelEditor());
        c.setFocusableInTouchMode(true); c.requestFocus();
    }
    private void updateDateLabel() {
        dateButton.setText(LocalDate.parse(dueDate).format(DateTimeFormatter.ofPattern("EEE, MMM d, uuuu", Locale.ENGLISH)));
        dateButton.setContentDescription("Choose due date. " + dateButton.getText());
    }
    private void cancelEditor() {
        new AlertDialog.Builder(this).setTitle("Discard changes?")
                .setMessage("Your changes have not been saved.").setNegativeButton("Keep editing", null)
                .setPositiveButton("Discard", (d, w) -> { hideKeyboard(); render(); }).show();
    }
    private void hideKeyboard() {
        InputMethodManager keyboard = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        keyboard.hideSoftInputFromWindow(root.getWindowToken(), 0);
    }
    private boolean mutate(Runnable action, String success) {
        try { action.run(); Toast.makeText(this, success, Toast.LENGTH_SHORT).show(); return true; }
        catch (IllegalArgumentException e) {
            new AlertDialog.Builder(this).setTitle("Check task details").setMessage(e.getMessage())
                    .setPositiveButton("OK", null).show();
        } catch (RuntimeException e) {
            new AlertDialog.Builder(this).setTitle("Unable to save changes")
                    .setMessage("Your changes could not be saved. Please try again.")
                    .setPositiveButton("OK", null).show();
        }
        return false;
    }
    private void showProgress() {
        List<Task> tasks = store.all(); int completed = TaskRules.completedCount(tasks);
        LinearLayout c = screen("See your progress", "Small steps add up across every course.");
        LinearLayout summary = card(c);
        summary.addView(text(TaskRules.percent(tasks) + "% complete", 28, true));
        paragraph(summary, completed + " of " + tasks.size() + " tasks completed");
        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setProgress(TaskRules.percent(tasks)); progress.setMax(100);
        progress.setProgressTintList(ColorStateList.valueOf(GREEN));
        progress.setContentDescription(TaskRules.percent(tasks) + " percent complete"); summary.addView(progress);
        int high = 0, overdue = 0;
        for (Task t : tasks) {
            if (!t.completed && t.priority == 2) high++;
            if (TaskRules.overdue(t, LocalDate.now())) overdue++;
        }
        heading(c, "Needs attention");
        paragraph(c, overdue + " overdue  ·  " + high + " active high priority");
        heading(c, "By course");
        Map<String, int[]> courses = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Task t : tasks) {
            int[] counts = courses.computeIfAbsent(t.course, k -> new int[2]);
            counts[0]++; if (t.completed) counts[1]++;
        }
        for (Map.Entry<String, int[]> e : courses.entrySet()) {
            LinearLayout row = card(c); row.addView(text(e.getKey(), 17, true));
            paragraph(row, e.getValue()[1] + " of " + e.getValue()[0] + " completed");
        }
        if (tasks.isEmpty()) paragraph(c, "Add a task to begin tracking your progress.");
    }
    private void showAbout() {
        LinearLayout c = screen("About StudyTrack", "A simple offline planner for student deadlines.");
        LinearLayout info = card(c);
        info.addView(text("Made for everyday study", 18, true));
        paragraph(info, "Plan assignments, organize priorities and follow your progress. Your tasks are saved on this device with SQLite.");
        paragraph(info, "No account or internet connection is needed. Uninstalling the app or clearing its storage removes your tasks. There is no cloud sync or notification service.");
        heading(c, "Project team");
        paragraph(c, "Allen Jacob Corpuz\nHassan Maricor");
        paragraph(c, "Section TA31\nMobile Programming · CS0011\nProfessor Michelle Constantino");
        heading(c, "Try the app");
        paragraph(c, "You can load four sample tasks while your task list is empty. Existing tasks are never replaced.");
        Button samples = button("Load sample tasks", View.generateViewId(), true); c.addView(samples);
        samples.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Load sample tasks?")
                .setMessage("Four example tasks will be added only if your task list is empty.")
                .setNegativeButton("Cancel", null).setPositiveButton("Load samples", (d, w) -> {
                    boolean[] loaded = {false};
                    if (mutate(() -> loaded[0] = store.loadSamples(LocalDate.now()), "Sample request checked")) {
                        if (loaded[0]) { page = 0; render(); }
                        else new AlertDialog.Builder(this).setTitle("Your tasks are already here")
                                .setMessage("Samples can only be loaded into an empty task list.")
                                .setPositiveButton("OK", null).show();
                    }
                }).show());
        space(c, 14); paragraph(c, "Version 1.0  ·  Android 8.0 or later");
    }
}
