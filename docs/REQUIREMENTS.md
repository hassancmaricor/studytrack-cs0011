# Requirement and verification map

This map follows the supplied **Guidelines for the Final Project of CS0011.docx**. That document specifies report content; it does not provide a point based grading rubric or require a login, admin dashboard, network backend, presentation deck or video.

| Requirement | Included result |
| --- | --- |
| Centered cover with college and department | Generated report page 1 |
| Final Project and course code | Generated report page 1 |
| Project title | StudyTrack — Offline Student Task Planner |
| Group members | Allen Jacob Corpuz and Hassan Maricor |
| Course adviser | Professor Michelle Constantino |
| Section | TA31 |
| No submission date | No date is added to cover, headings or footer |
| Calibri 11, simple format | All Word paragraph styles and text are Calibri 11; black headings, one inch margins |
| I Project Description | Users, problem, purpose and benefit on page 2 |
| II Main Features | Eight numbered features with explanations and users |
| III Technology Used | Java, Android SDK, SQLite, Gradle, GitHub Actions, testing and documentation tools |
| IV Architecture Design | UI, logic, storage, interactions and database fields |
| IV Sample Data Flow | Five examples using Input, Process and Output |
| V Screenshots | Seven labeled real emulator captures inserted after successful device tests |
| Complete source and installable app | Source ZIP and debug signed APK |
| Browser based build | GitHub Actions, no local Android Studio required |
| Verification evidence | Unit test XML, device test XML, screenshot hashes and APK checksum |

The cover college and department were inferred from the public FEU Tech CS0011 Mobile Programming listing and its current college information because the provided personal details did not identify the institution. `project.json` contains these labels in one place. No school logo or institution name is asserted elsewhere. The given member, section, course and adviser details are used verbatim.

Public institutional references used for that inference:

- https://paraverse.feutech.edu.ph/eventually/event/cs-midterm-review-class-in-cs0011-mobile-programming-1t2627-1794800958
- https://www.feutech.edu.ph/academics/ccsma

## Checks

Nine JVM test methods exercise required fields, limits, strict date validation, priority bounds, overdue boundaries, filters, case insensitive and literal search, deterministic sorting and completion percentages. Eight Android test methods exercise CRUD, persistence, draft restoration, search/filter controls, sample safety and actual screen capture. Run results are collected from XML, not hard-coded as successful.

The default workflow tests API 35. Choose API 26 in the Run workflow input to check the minimum supported version separately. A run verifies only the selected API. Tests do not replace an instructor's assessment, physical device checks or accessibility testing with assistive technology.

PDF creation checks that the report has nine nonblank pages, with the screenshot section on the intended pages. The DOCX gate checks seven embedded images and Calibri 11 styles. Actual screenshots and a passing emulator run are required to generate the final submission; there are no substitute mockups.

## Toolchain references

- Android Gradle Plugin 8.9 compatibility: https://developer.android.com/build/releases/agp-8-9-0-release-notes
- Android SQLite: https://developer.android.com/training/data-storage/sqlite
- Android Emulator Runner: https://github.com/ReactiveCircus/android-emulator-runner
- GitHub workflow artifacts: https://docs.github.com/en/actions/using-workflows/storing-workflow-data-as-artifacts
