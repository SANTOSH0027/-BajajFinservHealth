package org.example.bajajfinservhealth.service;

import org.example.bajajfinservhealth.entity.Solution;
import org.example.bajajfinservhealth.model.GenerateWebhookResponse;
import org.example.bajajfinservhealth.model.SubmissionRequest;
import org.example.bajajfinservhealth.model.WebhookRequest;
import org.example.bajajfinservhealth.repository.SolutionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class StartupRunner implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupRunner.class);
    private final RestTemplate restTemplate;
    private final SolutionRepository solutionRepository;

    public StartupRunner(RestTemplate restTemplate, SolutionRepository solutionRepository) {
        this.restTemplate = restTemplate;
        this.solutionRepository = solutionRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("StartupRunner started");

        // Build request
        WebhookRequest req = new WebhookRequest("John Doe", "REG12347", "john@example.com");

        String url = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<WebhookRequest> entity = new HttpEntity<>(req, headers);

            ResponseEntity<GenerateWebhookResponse> resp = restTemplate.exchange(url, HttpMethod.POST, entity, GenerateWebhookResponse.class);

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                GenerateWebhookResponse body = resp.getBody();
                String webhook = body.getWebhook();
                String accessToken = body.getAccessToken();

                log.info("Received webhook: {}", webhook);
                log.info("Received accessToken: {}", accessToken != null ? "<present>" : "<null>");

                String finalQuery = solveForReg(req.regNo());

                // store
                Solution s = new Solution(req.regNo(), finalQuery);
                solutionRepository.save(s);
                log.info("Saved solution with id {}", s.getId());

                // Submit final query
                submitFinalQuery(webhook, accessToken, finalQuery);
            } else {
                log.error("Failed to generate webhook: status={} body={}", resp.getStatusCode(), resp.getBody());
            }
        } catch (Exception e) {
            log.error("Error calling generateWebhook", e);
        }

    }

    private String solveForReg(String regNo) {
        // Determine last two digits
        if (regNo == null || regNo.length() < 2) return "";
        String lastTwo = regNo.substring(Math.max(0, regNo.length() - 2));
        int val = 0;
        try {
            // Extract digits
            String digits = lastTwo.replaceAll("\\D", "");
            if (digits.isEmpty()) {
                // fallback: take numeric chars from entire string
                digits = regNo.replaceAll("\\D", "");
                if (digits.length() >= 2) digits = digits.substring(digits.length()-2);
            }
            val = Integer.parseInt(digits);
        } catch (Exception e) {
            log.warn("Could not parse numeric value from regNo={}", regNo);
        }

        boolean odd = (val % 2) == 1;
        log.info("Determined regNo={} -> lastTwoDigits={} odd={} ", regNo, val, odd);

        if (odd) {
            return answerForQuestion1();
        } else {
            return answerForQuestion2();
        }
    }

    private String answerForQuestion1() {
        // Placeholder final SQL for question 1
        return "SELECT employee_id, first_name, last_name FROM employees WHERE salary > (SELECT AVG(salary) FROM employees);";
    }

    private String answerForQuestion2() {
        // Placeholder final SQL for question 2
        return "SELECT department_id, COUNT(*) as emp_count FROM employees GROUP BY department_id HAVING COUNT(*) > 5;";
    }

    private void submitFinalQuery(String webhook, String accessToken, String finalQuery) {
        if (webhook == null || accessToken == null) {
            log.error("Cannot submit final query: webhook or accessToken is null");
            return;
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(accessToken);

            SubmissionRequest body = new SubmissionRequest(finalQuery);

            HttpEntity<SubmissionRequest> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> resp = restTemplate.postForEntity(webhook, entity, String.class);

            if (resp.getStatusCode().is2xxSuccessful()) {
                log.info("Successfully submitted final query. response={} ", resp.getBody());
            } else {
                log.error("Failed to submit final query: status={} body={}", resp.getStatusCode(), resp.getBody());
            }
        } catch (Exception e) {
            log.error("Error submitting final query", e);
        }
    }
}
