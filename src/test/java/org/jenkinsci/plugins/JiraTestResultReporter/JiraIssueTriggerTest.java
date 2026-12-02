package org.jenkinsci.plugins.JiraTestResultReporter;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class JiraIssueTriggerTest {

    @Test
    void exposesJobAndUiTriggers() {
        assertArrayEquals(
                new JiraIssueTrigger[] {JiraIssueTrigger.JOB, JiraIssueTrigger.UI}, JiraIssueTrigger.values());
        assertEquals(JiraIssueTrigger.JOB, JiraIssueTrigger.valueOf("JOB"));
        assertEquals(JiraIssueTrigger.UI, JiraIssueTrigger.valueOf("UI"));
    }
}
