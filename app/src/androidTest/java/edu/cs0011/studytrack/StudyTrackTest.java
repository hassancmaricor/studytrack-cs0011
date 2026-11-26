package edu.cs0011.studytrack;

import android.content.Context;
import android.os.ParcelFileDescriptor;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDate;
import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class StudyTrackTest {
    private Context context;
    @Before public void reset() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue(!context.getDatabasePath(TaskStore.DATABASE).exists() || context.deleteDatabase(TaskStore.DATABASE));
    }
    private void seed() {
        try (TaskStore db = new TaskStore(context)) { assertTrue(db.loadSamples(LocalDate.now())); }
    }
    private void enterTask() {
        onView(withId(R.id.add_task)).perform(scrollTo(), click());
        onView(withId(R.id.task_title)).perform(replaceText("Build the project"), closeSoftKeyboard());
        onView(withId(R.id.task_course)).perform(replaceText("CS0011"), closeSoftKeyboard());
        onView(withId(R.id.save_task)).perform(scrollTo(), click());
    }
    @Test public void createPersistsAcrossRecreationAndRelaunch() {
        try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
            onView(withText("Start with one task")).check(matches(isDisplayed()));
            enterTask(); activity.recreate();
            onView(withText("Build the project")).check(matches(isDisplayed()));
        }
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            onView(withText("Build the project")).check(matches(isDisplayed()));
        }
        try (TaskStore db = new TaskStore(context)) { assertEquals(1, db.all().size()); }
    }
    @Test public void blankTitleAndCourseAreBlocked() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.add_task)).perform(click());
            onView(withId(R.id.save_task)).perform(scrollTo(), click());
            onView(withId(R.id.task_title)).check(matches(hasErrorText("Task title is required")));
            onView(withId(R.id.task_title)).perform(scrollTo(), replaceText("Title"), closeSoftKeyboard());
            onView(withId(R.id.save_task)).perform(scrollTo(), click());
            onView(withId(R.id.task_course)).check(matches(hasErrorText("Course is required")));
        }
        try (TaskStore db = new TaskStore(context)) { assertTrue(db.all().isEmpty()); }
    }
    @Test public void completeAndReopen() {
        seed();
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            onView(withText("Finish mobile project")).perform(scrollTo(), click());
            onView(withId(R.id.detail_toggle)).perform(scrollTo(), click());
            try (TaskStore db = new TaskStore(context)) { assertTrue(db.find(1).completed); }
            onView(withId(R.id.nav_tasks)).perform(click());
            onView(withId(R.id.search_tasks)).perform(replaceText("Finish mobile"), closeSoftKeyboard());
            onView(withText("Finish mobile project")).perform(scrollTo(), click());
            onView(withId(R.id.detail_toggle)).perform(scrollTo(), click());
            try (TaskStore db = new TaskStore(context)) { assertFalse(db.find(1).completed); }
        }
    }
    @Test public void editAndCancelDeleteThenConfirmDelete() {
        seed();
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            onView(withText("Finish mobile project")).perform(scrollTo(), click());
            onView(withId(R.id.detail_edit)).perform(scrollTo(), click());
            onView(withId(R.id.task_title)).perform(replaceText("Updated project"), closeSoftKeyboard());
            onView(withId(R.id.save_task)).perform(scrollTo(), click());
            onView(withText("Updated project")).perform(scrollTo(), click());
            onView(withId(R.id.detail_delete)).perform(scrollTo(), click());
            onView(withText("Cancel")).perform(click());
            try (TaskStore db = new TaskStore(context)) { assertEquals("Updated project", db.find(1).title); }
            onView(withId(R.id.detail_delete)).perform(scrollTo(), click());
            onView(withText("Delete")).perform(click());
            try (TaskStore db = new TaskStore(context)) { assertNull(db.find(1)); assertEquals(3, db.all().size()); }
        }
    }
    @Test public void draftSurvivesRotation() {
        try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.add_task)).perform(click());
            onView(withId(R.id.task_title)).perform(replaceText("Unsaved draft"), closeSoftKeyboard());
            onView(withId(R.id.task_course)).perform(replaceText("CS0011"), closeSoftKeyboard());
            activity.recreate();
            onView(withId(R.id.task_title)).check(matches(withText("Unsaved draft")));
            onView(withId(R.id.save_task)).perform(scrollTo(), click());
            try (TaskStore db = new TaskStore(context)) { assertEquals("Unsaved draft", db.all().get(0).title); }
        }
    }
    @Test public void searchAndFilterUI() {
        seed();
        try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.nav_tasks)).perform(click());
            onView(withId(R.id.search_tasks)).perform(replaceText("NO MATCH"), closeSoftKeyboard());
            onView(withText("No tasks found")).check(matches(isDisplayed()));
            onView(withId(R.id.search_tasks)).perform(replaceText("programming"), closeSoftKeyboard());
            onView(withId(R.id.filter_tasks)).perform(click());
            onData(org.hamcrest.Matchers.is("Completed")).perform(click());
            onView(withText("Read programming module")).perform(scrollTo()).check(matches(isDisplayed()));
            activity.recreate();
            onView(withId(R.id.search_tasks)).check(matches(withText("programming")));
        }
    }
    @Test public void sampleLoadingNeverOverwritesExistingWorkAndSQLiteKeepsLiteralText() {
        try (TaskStore db = new TaskStore(context)) {
            String title = "O'Brien's café 100% _ task";
            long id = db.save(new Task(0, title, "CS0011", "Unicode ✓", LocalDate.now().toString(), 2, false));
            assertFalse(db.loadSamples(LocalDate.now()));
            assertEquals(1, db.all().size()); assertEquals(title, db.find(id).title);
            db.toggle(db.find(id)); assertTrue(db.find(id).completed);
        }
        try (TaskStore db = new TaskStore(context)) { assertEquals(1, db.all().size()); assertTrue(db.all().get(0).completed); }
    }
    @Test public void captureActualAppScreens() throws Exception {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) { shot("07-empty"); }
        seed();
        try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
            shot("01-home");
            onView(withText("Finish mobile project")).perform(scrollTo(), click()); shot("04-details");
            onView(withId(R.id.detail_edit)).perform(scrollTo(), click()); shot("03-editor");
            onView(withId(R.id.cancel_edit)).perform(scrollTo(), click());
            onView(withText("Discard")).perform(click());
            onView(withId(R.id.nav_tasks)).perform(click()); shot("02-tasks");
            onView(withId(R.id.nav_progress)).perform(click()); shot("05-progress");
            onView(withId(R.id.nav_about)).perform(click()); shot("06-about");
            activity.recreate(); onView(withText("About StudyTrack")).check(matches(isDisplayed()));
        }
    }
    private void shot(String name) throws Exception {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        // Allow native window transitions and ripples to finish before capture.
        Thread.sleep(700);
        // Shell-owned emulator output survives AGP uninstalling the tested app.
        shell("mkdir -p /data/local/tmp/studytrack-screenshots");
        shell("screencap -p /data/local/tmp/studytrack-screenshots/" + name + ".png");
    }
    private void shell(String command) throws Exception {
        ParcelFileDescriptor fd = InstrumentationRegistry.getInstrumentation()
                .getUiAutomation().executeShellCommand(command);
        try (InputStream input = new ParcelFileDescriptor.AutoCloseInputStream(fd);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096]; int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            assertEquals("Screenshot command failed", "", output.toString("UTF-8").trim());
        }
    }
}
