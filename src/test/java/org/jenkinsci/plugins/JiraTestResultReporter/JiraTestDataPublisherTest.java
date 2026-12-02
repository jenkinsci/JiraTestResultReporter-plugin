package org.jenkinsci.plugins.JiraTestResultReporter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.FilePath;
import hudson.Launcher;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.TaskListener;
import hudson.tasks.junit.TestResult;
import hudson.tasks.junit.TestResultAction;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import jenkins.model.Jenkins;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class JiraTestDataPublisherTest {

    @Test
    void handlesInvalidIssueTypeAndNullConfiguration(JenkinsRule jenkins) {
        JiraTestDataPublisher publisher =
                new JiraTestDataPublisher(null, null, "not-a-number", false, false, false, false, false);

        assertEquals("1", publisher.getIssueType());
        assertFalse(publisher.getAdditionalAttachments());
        publisher.setAdditionalAttachments(true);
        assertTrue(publisher.getAdditionalAttachments());
        assertNull(publisher.getProjectKey());
        assertNull(publisher.getConfigs());
        assertFalse(publisher.getAutoRaiseIssue());
        assertFalse(publisher.getAutoResolveIssue());
        assertFalse(publisher.getAutoUnlinkIssue());
        assertFalse(publisher.getOverrideResolvedIssues());
        assertFalse(publisher.getManualAddIssue());
    }

    @Test
    void returnsAttachmentsOnlyForKnownClassAndTest(JenkinsRule jenkins) throws Exception {
        JiraTestDataPublisher publisher = publisher();
        Field attachments = JiraTestDataPublisher.class.getDeclaredField("attachments");
        attachments.setAccessible(true);
        attachments.set(
                publisher, Map.of("org.example.ExampleTest", Map.of("testExample", List.of("report.png"))));

        assertEquals(List.of("report.png"), publisher.getAttachments("org.example.ExampleTest", "testExample"));
        assertEquals(List.of(), publisher.getAttachments("org.example.OtherTest", "testExample"));
        assertEquals(List.of(), publisher.getAttachments("org.example.ExampleTest", "testOther"));
    }

    @Test
    void exposesDescriptorUrls(JenkinsRule jenkins) {
        JiraTestDataPublisher.JiraTestDataPublisherDescriptor descriptor =
                (JiraTestDataPublisher.JiraTestDataPublisherDescriptor)
                        Jenkins.get().getDescriptor(JiraTestDataPublisher.class);
        descriptor.setJiraUrl("https://jira.example");
        descriptor.setJiraBrowsableUrl("https://browse.example");

        JiraTestDataPublisher publisher = publisher();
        assertSame(descriptor, publisher.getDescriptor());
        assertEquals("https://jira.example", publisher.getJiraUrl());
        assertEquals("https://browse.example", publisher.getJiraBrowsableUrl());
    }

    @Test
    void contributesPipelineDataOnlyOncePerBuild(JenkinsRule jenkins) throws Exception {
        FreeStyleProject project = jenkins.createFreeStyleProject("pipeline-data");
        FreeStyleBuild build = jenkins.buildAndAssertSuccess(project);
        FilePath workspace = jenkins.jenkins.getWorkspaceFor(project);
        Launcher launcher = jenkins.createLocalLauncher();
        JiraTestDataPublisher publisher = new JiraTestDataPublisher(
                new ArrayList<>(), "PROJ", "10001", false, false, false, false, true);

        TestResultAction.Data first = publisher.contributeTestData(
                build, workspace, launcher, TaskListener.NULL, new TestResult());
        TestResultAction.Data duplicate = publisher.contributeTestData(
                build, workspace, launcher, TaskListener.NULL, new TestResult());

        assertNotNull(first);
        assertNull(duplicate);
        assertEquals("PROJ", JobConfigMapping.getInstance().getProjectKey(project));
        assertEquals(10001L, JobConfigMapping.getInstance().getIssueType(project));
    }

    private static JiraTestDataPublisher publisher() {
        return new JiraTestDataPublisher(new ArrayList<>(), "PROJ", "10001", false, false, false, false, false);
    }
}
