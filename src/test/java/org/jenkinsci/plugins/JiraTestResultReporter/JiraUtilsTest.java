package org.jenkinsci.plugins.JiraTestResultReporter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.atlassian.jira.rest.client.api.RestClientException;
import com.atlassian.jira.rest.client.api.domain.util.ErrorCollection;
import hudson.EnvVars;
import hudson.model.FreeStyleProject;
import hudson.tasks.junit.CaseResult;
import hudson.tasks.junit.SuiteResult;
import hudson.tasks.test.PipelineTestDetails;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class JiraUtilsTest {

    @Test
    void buildsIssueUrlsWithAndWithoutTrailingSlash() {
        assertEquals("https://jira.example/browse/PROJ-123", JiraUtils.getIssueURL("https://jira.example", "PROJ-123"));
        assertEquals(
                "https://jira.example/browse/PROJ-123", JiraUtils.getIssueURL("https://jira.example/", "PROJ-123"));
    }

    @Test
    void escapesSupportedJqlCharactersAndRemovesParameterSuffix() {
        assertEquals(
                "Summary \\'quoted\\' \\\"text\\\" \\+ \\& \\| \\~ \\* \\? test",
                JiraUtils.escapeJQL("Summary 'quoted' \"text\" + & | ~ * ? test"));
        assertEquals("parameterized test", JiraUtils.escapeJQL("parameterized test[one][two]"));
        assertEquals("unchanged", JiraUtils.escapeJQL("unchanged"));
    }

    @Test
    void formatsAllJiraErrorCollections() {
        RestClientException exception = new RestClientException(
                List.of(
                        new ErrorCollection(400, List.of("Invalid summary"), Map.of("summary", "Summary is required")),
                        new ErrorCollection(403, List.of("Forbidden"), Map.of())),
                400);

        assertEquals(
                "Error 400\nInvalid summary\nSummary is required\nError 403\nForbidden",
                JiraUtils.getErrorMessage(exception, "\n"));
    }

    @Test
    void usesCachedMappingsWithoutCallingJira(JenkinsRule jenkins) throws Exception {
        FreeStyleProject project = jenkins.createFreeStyleProject("jira-utils");
        TestToIssueMapping mapping = TestToIssueMapping.getInstance();
        mapping.register(project);
        CaseResult test = caseResult("testCachedMapping");
        mapping.addTestToIssueMapping(project, test.getId(), "PROJ-42");
        JobConfigMapping.getInstance()
                .saveConfig(
                        project,
                        "PROJ",
                        10001L,
                        List.of(),
                        false,
                        false,
                        false,
                        false,
                        false,
                        false);

        assertEquals(Set.of("PROJ-42"), JiraUtils.searchIssueKeys(project, new EnvVars(), test));
        assertNull(JiraUtils.createIssue(project, new EnvVars(), test));
        assertFalse(JiraUtils.cleanJobCacheFile(List.of(), project));
    }

    @Test
    void skipsRemoteSearchWhenManualIssueAddingIsEnabled(JenkinsRule jenkins) throws Exception {
        FreeStyleProject project = jenkins.createFreeStyleProject("manual-only");
        TestToIssueMapping.getInstance().register(project);
        JobConfigMapping.getInstance()
                .saveConfig(
                        project,
                        "PROJ",
                        10001L,
                        List.of(),
                        false,
                        false,
                        false,
                        false,
                        false,
                        true);

        assertEquals(Set.of(), JiraUtils.searchIssueKeys(project, new EnvVars(), caseResult("testManualOnly")));
        assertFalse(JiraUtils.cleanJobCacheFile(List.of(), project));
    }

    private static CaseResult caseResult(String name) {
        SuiteResult suite = new SuiteResult("suite", "", "", new PipelineTestDetails());
        return new CaseResult(suite, name, "org.example.ExampleTest");
    }
}
