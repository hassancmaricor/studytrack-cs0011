package edu.cs0011.studytrack;
import org.junit.Test;
public final class TaskRulesTest {
    @Test public void requiredFields() { CoreChecks.requiredFields(); }
    @Test public void fieldLimits() { CoreChecks.fieldLimits(); }
    @Test public void dates() { CoreChecks.dates(); }
    @Test public void priorities() { CoreChecks.priorities(); }
    @Test public void overdueBoundary() { CoreChecks.overdueBoundary(); }
    @Test public void filters() { CoreChecks.filters(); }
    @Test public void search() { CoreChecks.search(); }
    @Test public void sorting() { CoreChecks.sorting(); }
    @Test public void progress() { CoreChecks.progress(); }
}
