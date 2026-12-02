package org.jenkinsci.plugins.JiraTestResultReporter.restclientextensions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.atlassian.jira.rest.client.internal.async.AsynchronousHttpClientFactory;
import com.atlassian.jira.rest.client.internal.async.DisposableHttpClient;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AsynchronousJiraRestClientV3Test {

    @Test
    void createsUsedClientsAndUsesConfiguredApiVersion() throws Exception {
        List<String> paths = new ArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            paths.add(exchange.getRequestURI().getPath());
            byte[] response = "[]".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.getResponseBody().close();
        });
        server.start();
        URI serverUri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        DisposableHttpClient httpClient =
                new AsynchronousHttpClientFactory().createClient(serverUri, builder -> {});

        try {
            AsynchronousJiraRestClientV3 v3Client = new AsynchronousJiraRestClientV3(serverUri, httpClient, "3");
            v3Client.getProjectClient().getAllProjects().claim();

            assertNotNull(v3Client.getIssueClient());
            assertNotNull(v3Client.getSearchClient());
            assertNotNull(v3Client.getMetadataClient());
            assertNotNull(v3Client.getProjectClient());
            assertNotNull(v3Client.getUserClient());
            assertNotNull(v3Client.getSessionClient());
            assertEquals(List.of("/rest/api/3/project"), paths);
            assertThrows(UnsupportedOperationException.class, v3Client::getComponentClient);
            assertThrows(UnsupportedOperationException.class, v3Client::getVersionRestClient);
            assertThrows(UnsupportedOperationException.class, v3Client::getProjectRolesRestClient);
            assertThrows(UnsupportedOperationException.class, v3Client::getAuditRestClient);
            assertThrows(UnsupportedOperationException.class, v3Client::getMyPermissionsRestClient);
            assertThrows(UnsupportedOperationException.class, v3Client::getGroupClient);
            assertThrows(UnsupportedOperationException.class, v3Client::getEmailRestClient);
            v3Client.close();
        } finally {
            httpClient.destroy();
            server.stop(0);
        }
    }
}
