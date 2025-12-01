# BajajFinservHealth

This Spring Boot application performs the required hiring-task flow on startup:

- Sends a POST to generate a webhook
- Determines which SQL question applies (based on `regNo`)
- Builds a final SQL answer (placeholder) and stores it in an H2 in-memory database
- Submits the final SQL query to the returned webhook URL using the provided accessToken as a Bearer JWT

What I changed / added

- `BajajFinservHealthApplication.java` — added a `RestTemplate` bean
- `model/WebhookRequest.java` — record for generateWebhook request
- `model/GenerateWebhookResponse.java` — DTO for generateWebhook response
- `entity/Solution.java` — JPA entity to store final query
- `repository/SolutionRepository.java` — Spring Data JPA repository
- `service/StartupRunner.java` — CommandLineRunner that executes the full flow on application startup
- `application.properties` — H2 datasource and JPA configuration
- `pom.xml` — added H2 dependency
- `target/BajajFinservHealth-0.0.1-SNAPSHOT.jar` — built JAR (created by `mvnw.cmd package`)

How to build

Windows PowerShell commands (from repo root):

```powershell
# Build with Maven wrapper (produces target/BajajFinservHealth-0.0.1-SNAPSHOT.jar)
.\mvnw.cmd -DskipTests package

# Run the JAR (application will run the startup flow)
java -jar target\BajajFinservHealth-0.0.1-SNAPSHOT.jar
```

Notes and testing

- The startup runner uses the live URL `https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA`. If the environment cannot reach external network, the call will fail and the runner logs the error but the app will continue.
- The `regNo` used is `REG12347` as required by the prompt. The last two digits (47) are odd, so the app selects Question 1's placeholder SQL. You can change `regNo` by editing `StartupRunner` or refactoring to read properties.
- The final SQL answers are placeholders (since the Google Drive PDFs are not fetched). Modify `answerForQuestion1()` / `answerForQuestion2()` in `StartupRunner` with the correct final SQL before submitting to the webhook.

Publishing and submission checklist

1. Push this repository to GitHub: `https://github.com/<your-username>/BajajFinservHealth.git`.
2. Make the generated JAR available (GitHub Releases or store in repo `target/` and enable raw download).
3. Submit the public GitHub repo and the raw downloadable JAR link via the form: https://forms.office.com/r/WFzAwgbNQb

If you want, I can:
- Replace placeholder SQL with the exact final query if you provide the PDF contents or the expected SQL
- Add application properties to configure `name`, `regNo`, `email`, and the two endpoint URLs
- Add a mocked local-mode to test end-to-end without external network


