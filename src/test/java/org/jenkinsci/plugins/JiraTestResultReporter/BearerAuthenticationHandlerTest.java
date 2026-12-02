package org.jenkinsci.plugins.JiraTestResultReporter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.atlassian.httpclient.api.Request;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BearerAuthenticationHandlerTest {

    @Test
    void addsBearerAuthorizationHeader() {
        Map<String, String> headers = new HashMap<>();
        Request.Builder builder = (Request.Builder) Proxy.newProxyInstance(
                Request.Builder.class.getClassLoader(),
                new Class<?>[] {Request.Builder.class},
                (proxy, method, args) -> {
                    if ("setHeader".equals(method.getName())) {
                        headers.put((String) args[0], (String) args[1]);
                    }
                    return proxy;
                });

        new BearerAuthenticationHandler("secret-token").configure(builder);

        assertEquals(Map.of("Authorization", "Bearer secret-token"), headers);
    }
}
