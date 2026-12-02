package org.jenkinsci.plugins.JiraTestResultReporter.restclientextensions;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.atlassian.jira.rest.client.internal.async.AsynchronousHttpClientFactory;
import com.atlassian.jira.rest.client.internal.async.DisposableHttpClient;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;

class JiraRestClientExtensionTest {

    @Test
    void requestsStatusesAndDeletesIssueThroughConfiguredApiVersion() throws Exception {
        List<String> requests = new ArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath());
            byte[] response = "[]".getBytes(StandardCharsets.UTF_8);
            if ("GET".equals(exchange.getRequestMethod())) {
                response = ("[{\"self\":\"http://localhost/status/1\",\"id\":\"1\",\"name\":\"Done\","
                                + "\"description\":\"Completed\",\"iconUrl\":\"http://localhost/icon.png\","
                                + "\"statusCategory\":{\"self\":\"http://localhost/category/3\","
                                + "\"id\":3,\"key\":\"done\",\"name\":\"Done\",\"colorName\":\"green\"}}]")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length);
            } else {
                exchange.sendResponseHeaders(204, -1);
            }
            exchange.getResponseBody().write(response);
            exchange.getResponseBody().close();
        });
        server.start();
        URI serverUri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        DisposableHttpClient httpClient =
                new AsynchronousHttpClientFactory().createClient(serverUri, builder -> {});

        try {
            JiraRestClientExtension client = new JiraRestClientExtension(serverUri, httpClient, "latest");

            List<FullStatus> statuses =
                    StreamSupport.stream(client.getStatuses().claim().spliterator(), false).toList();
            client.deleteIssue("PROJ-123").claim();

            assertEquals(1, statuses.size());
            assertEquals("Done", statuses.get(0).getName());
            assertEquals(
                    List.of(
                            "GET /rest/api/latest/status",
                            "DELETE /rest/api/latest/issue/PROJ-123"),
                    requests);
        } finally {
            httpClient.destroy();
            server.stop(0);
        }
    }
}
