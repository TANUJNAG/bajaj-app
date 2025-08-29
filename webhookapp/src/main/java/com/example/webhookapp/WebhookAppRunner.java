package com.example.webhookapp;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import java.util.HashMap;
import java.util.Map;

@Component
public class WebhookAppRunner implements CommandLineRunner {

    private final RestTemplate restTemplate = new RestTemplate();

    // 🔹 Update carefully with your official details
    private static final String NAME = "V TANUJ NAG";   // try without the dot
    private static final String REG_NO = "22BCE5040";
    private static final String EMAIL = "tanujnag1894@gmail.com";

    @Override
    public void run(String... args) {
        try {
            // 1. Generate Webhook
            String generateUrl = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, String> details = new HashMap<>();
            details.put("name", NAME);
            details.put("regNo", REG_NO);
            details.put("email", EMAIL);

            HttpEntity<Map<String, String>> request = new HttpEntity<>(details, headers);

            // 🔎 Get raw response as String
            String rawResponse = restTemplate.postForObject(generateUrl, request, String.class);
            System.out.println("RAW RESPONSE: " + rawResponse);

            // Parse into object
            ObjectMapper mapper = new ObjectMapper();
            WebhookResponse webhookResponse = mapper.readValue(rawResponse, WebhookResponse.class);

            if (webhookResponse == null) {
                System.out.println("❌ Failed to parse webhook response.");
                return;
            }

            String webhookUrl = webhookResponse.getWebhook();
            String accessToken = webhookResponse.getAccessToken();

            System.out.println("✅ Webhook URL: " + webhookUrl);
            System.out.println("✅ Access Token: " + accessToken);

            // 2. Choose SQL query
            String sqlQuery;
            int lastTwoDigits = Integer.parseInt(REG_NO.replaceAll("\\D+", "")) % 100;

            if (lastTwoDigits % 2 == 0) {
                // EVEN → Question 2: Count younger employees in same department
                sqlQuery = "SELECT e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME, "
                        + "COUNT(e2.EMP_ID) AS YOUNGER_EMPLOYEES_COUNT "
                        + "FROM EMPLOYEE e1 "
                        + "JOIN DEPARTMENT d ON e1.DEPARTMENT = d.DEPARTMENT_ID "
                        + "LEFT JOIN EMPLOYEE e2 ON e1.DEPARTMENT = e2.DEPARTMENT "
                        + "AND e2.DOB > e1.DOB "
                        + "GROUP BY e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME "
                        + "ORDER BY e1.EMP_ID DESC;";
            } else {
                // ODD → Question 1: Count younger employees in same department (same query)
                sqlQuery = "SELECT e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME, "
                        + "COUNT(e2.EMP_ID) AS YOUNGER_EMPLOYEES_COUNT "
                        + "FROM EMPLOYEE e1 "
                        + "JOIN DEPARTMENT d ON e1.DEPARTMENT = d.DEPARTMENT_ID "
                        + "LEFT JOIN EMPLOYEE e2 ON e1.DEPARTMENT = e2.DEPARTMENT "
                        + "AND e2.DOB > e1.DOB "
                        + "GROUP BY e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME "
                        + "ORDER BY e1.EMP_ID DESC;";
            }

            // 3. Submit Final SQL Query
            HttpHeaders postHeaders = new HttpHeaders();
            postHeaders.setContentType(MediaType.APPLICATION_JSON);
            postHeaders.setBearerAuth(accessToken);

            Map<String, String> payload = new HashMap<>();
            payload.put("finalQuery", sqlQuery);

            HttpEntity<Map<String, String>> postRequest = new HttpEntity<>(payload, postHeaders);

            ResponseEntity<String> postResponse = restTemplate.exchange(
                    webhookUrl,   // ✅ should be dynamic
                    HttpMethod.POST,
                    postRequest,
                    String.class
            );

            System.out.println("📤 Submission Response: " + postResponse.getBody());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ✅ Flat structure because webhook/accessToken are top-level
    @JsonIgnoreProperties(ignoreUnknown = true)
    static class WebhookResponse {
        @JsonProperty("webhook")
        private String webhook;

        @JsonProperty("accessToken")
        private String accessToken;

        public String getWebhook() {
            return webhook;
        }

        public String getAccessToken() {
            return accessToken;
        }
    }
}
