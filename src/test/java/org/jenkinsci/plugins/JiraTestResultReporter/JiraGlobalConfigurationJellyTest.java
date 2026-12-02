package org.jenkinsci.plugins.JiraTestResultReporter;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

class JiraGlobalConfigurationJellyTest {

    @Test
    @WithJenkins
    void globalConfigurationPageContainsExpectedJiraFields(JenkinsRule jenkinsRule) throws Exception {
        HtmlPage page = jenkinsRule.createWebClient().goTo("configure");
        String content = page.asNormalizedText();

        assertContains(content, "JiraTestResultReporter");
        assertContains(content, "Jira API URL");
        assertContains(content, "Jira Browsable URL (Optional. If empty will use Jira API URL)");
        assertContains(content, "Username");
        assertContains(content, "Password");
    }

    @Test
    @WithJenkins
    void globalConfigurationPageContainsExpectedActionsAndAdvancedFields(JenkinsRule jenkinsRule) throws Exception {
        HtmlPage page = jenkinsRule.createWebClient().goTo("configure");
        String content = page.asNormalizedText();
        String htmlSource = page.getWebResponse().getContentAsString();

        assertContains(content, "Validate settings");
        assertContains(content, "Use Bearer authentication instead of Basic authentication");
        assertContains(content, "Use latest Rest API instead of v3");
        assertContains(htmlSource, "Default Summary");
        assertContains(htmlSource, "Default Description");
    }

    private static void assertContains(String content, String expectedText) {
        assertTrue(
                content.contains(expectedText),
                "Expected to find text in global config page: " + expectedText + " and content: " + content);
    }
}
