# StudyTrack demonstration and defense guide

**Project:** StudyTrack — Offline Student Task Planner  
**Members:** Allen Jacob Corpuz and Hassan Maricor  
**Course:** Mobile Programming CS0011, Section TA31  
**Adviser:** Professor Michelle Constantino

## Suggested demonstration

This is a suggested division of presentation sections, not a claim about who implemented each file. Both members should understand the entire project.

1. **Allen — Problem and overview.** “StudyTrack helps students keep assignments and deadlines in one place. It works offline and stores tasks on the device.” Show Home. For an empty app, load the optional examples from About.
2. **Allen — Task entry.** Add “Review mobile programming” for CS0011. Choose a due date and High priority. Try saving with a blank title first to demonstrate validation, then save the completed entry.
3. **Hassan — Organizing work.** Open Tasks, search for “mobile,” change the filter and sort order, and open a task. Explain that overdue means an incomplete task with a due date before today.
4. **Hassan — Updates.** Edit a task, mark it complete, filter Completed and reopen it. Open Delete task, cancel once, then confirm on a disposable example.
5. **Both — Persistence and architecture.** Reopen the app and show that saved tasks remain. Show Progress. Explain MainActivity → TaskRules and TaskStore → SQLite. Open the supplied XML test results or evidence.json to explain the automated verification.

Suggested duration is five to seven minutes. The screenshot set is useful supporting evidence, but a live demonstration requires an Android device or access to an emulator. The GitHub workflow itself runs an emulator automatically and does not provide an interactive remote phone session.

## Likely questions

| Question | Explanation |
| --- | --- |
| Why choose this project? | Students manage deadlines across several courses. A personal offline planner solves a clear need with a manageable scope. |
| Why Java? | Java works directly with the Android SDK, and the validation and sorting classes can run in JVM tests. |
| Why SQLite? | Tasks are structured records. SQLite offers persistent local storage without a server or account setup. |
| What happens when Save is pressed? | The UI checks required fields, TaskRules validates the record, TaskStore inserts or updates SQLite, and the UI reloads summaries. |
| Why is there no login? | The app serves one student on one device. It stores no remote accounts or role permissions. |
| How is progress calculated? | Completed divided by total tasks, multiplied by 100 and rounded. With no tasks it returns zero. |
| What is overdue? | An incomplete task with a due date earlier than the current local calendar date. Due today is not overdue. |
| What protects existing tasks from sample loading? | TaskStore checks for an empty database inside a transaction. It never clears existing work. |
| What prevents SQL injection? | Database values use ContentValues and ID conditions use bound arguments. Search filters Java strings and does not construct SQL. |
| Does rotation lose an unsaved form? | MainActivity saves the form values, editor ID, current tab, search, filter and sort in the instance state bundle. |
| Why is the APK debug signed? | It is an installable classroom demonstration build. Store publication requires a separately managed release signing process. |
| What are the limits? | One local user, no sync, no notifications and no export. Removing app data removes tasks. |
| How can it be improved? | Add backup and restore, scheduled notifications and larger-list database queries after the core behavior is assessed. These are future features, not implemented claims. |

## Before presenting

Open the final report and check the names and section. Have the APK, report, source ZIP and evidence available. Review TaskRules.java and TaskStore.java together so either member can explain the implementation. Confirm with course instructions which files must be submitted; the attached guideline specifies the report sections but gives no submission portal or live presentation rules.
