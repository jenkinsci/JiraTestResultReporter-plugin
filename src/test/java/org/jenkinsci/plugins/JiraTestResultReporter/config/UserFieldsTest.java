package org.jenkinsci.plugins.JiraTestResultReporter.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.atlassian.jira.rest.client.api.domain.input.ComplexIssueInputFieldValue;
import com.atlassian.jira.rest.client.api.domain.input.FieldInput;
import com.sun.net.httpserver.HttpServer;
import hudson.EnvVars;
import hudson.util.FormValidation;
import hudson.util.Secret;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import jenkins.model.Jenkins;
import org.codehaus.jettison.json.JSONArray;
import org.codehaus.jettison.json.JSONObject;
import org.jenkinsci.plugins.JiraTestResultReporter.JiraTestDataPublisher;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class UserFieldsTest {

    @Test
    void loadsUserAndCreatesJiraUserFieldInput(JenkinsRule jenkins) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        JSONObject jiraUser = new JSONObject()
                .put("self", "http://localhost/rest/api/3/user?username=jsmith")
                .put("name", "jsmith")
                .put("displayName", "John Smith")
                .put("emailAddress", "jsmith@example.com")
                .put("active", true)
                .put("timeZone", "UTC")
                .put("avatarUrls", new JSONObject().put("48x48", "http://localhost/avatar/48.png"))
                .put("groups", new JSONObject().put("size", 0).put("items", new JSONArray()));
        byte[] missingUserResponse = new JSONObject()
                .put("errorMessages", new JSONArray().put("User not found"))
                .put("errors", new JSONObject())
                .toString()
                .getBytes(StandardCharsets.UTF_8);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            byte[] response = "[]".getBytes(StandardCharsets.UTF_8);
            int status = 200;
            if (path.endsWith("/user")) {
                if (exchange.getRequestURI().getQuery().contains("username=missing")) {
                    status = 404;
                    response = missingUserResponse;
                } else {
                    response = jiraUser.toString().getBytes(StandardCharsets.UTF_8);
                }
            }
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, response.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();

        try {
            JiraTestDataPublisher.JiraTestDataPublisherDescriptor descriptor =
                    (JiraTestDataPublisher.JiraTestDataPublisherDescriptor)
                            Jenkins.get().getDescriptor(JiraTestDataPublisher.class);
            descriptor.setJiraUrl("http://127.0.0.1:" + server.getAddress().getPort());
            descriptor.setUsername("admin");
            descriptor.setPassword(Secret.fromString("password"));

            UserFields field = new UserFields("assignee", "jsmith");
            FieldInput fieldInput = field.getFieldInput(null, new EnvVars());

            assertEquals("assignee", fieldInput.getId());
            assertEquals(
                    "jsmith",
                    ((ComplexIssueInputFieldValue) fieldInput.getValue())
                            .getValuesMap()
                            .get("name"));
            assertEquals("assignee", field.getFieldKey());
            assertEquals("jsmith", field.getValue());
            assertSame(field, field.readResolve());
            assertEquals(fieldInput, field.getFieldInput(null, new EnvVars()));
            assertEquals(FormValidation.Kind.OK, new UserFields.UserFieldsDescriptor().doCheckValue("jsmith").kind);
            assertEquals(FormValidation.Kind.ERROR, new UserFields.UserFieldsDescriptor().doCheckValue("missing").kind);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void descriptorValidatesUserFieldConfiguration(JenkinsRule jenkins) {
        UserFields.UserFieldsDescriptor descriptor = new UserFields.UserFieldsDescriptor();

        assertEquals("User Field", descriptor.getDisplayName());
        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckValue("").kind);
        assertTrue(descriptor.doFillFieldKeyItems(null, null).isEmpty());
    }
}
