package com.example.bajaj_test.runner;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Component
public class StartupRunner implements ApplicationRunner {

    private static final String REGISTER_URL =
            "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";


    @Override
    public void run(ApplicationArguments args) throws Exception {

        RestTemplate rest = new RestTemplate();

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("name", "Nizam Salim Kassim"); 
        requestBody.put("regNo", "22BPS1161");
        requestBody.put("email", "nizam.salim7@gmail.com");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> entity =
                new HttpEntity<>(requestBody, headers);

        System.out.println("\nSending request with user details");
        ResponseEntity<Map> response =
                rest.exchange(REGISTER_URL, HttpMethod.POST, entity, Map.class);

        Map<String, Object> responseMap = response.getBody();

        if (responseMap == null) {
            System.out.println("❌ Registration API returned NULL");
            return;
        }

        String webhookUrl = (String) responseMap.get("webhook");
        String accessToken = (String) responseMap.get("accessToken");

        System.out.println("\nResponse from server:");
        System.out.println("Webhook URL = " + webhookUrl);
        System.out.println("Access Token = " + accessToken);

        String finalQuery = """
                WITH valid_payments AS (
                    SELECT 
                        p.EMP_ID,
                        SUM(p.AMOUNT) AS total_salary
                    FROM PAYMENTS p
                    WHERE EXTRACT(DAY FROM p.PAYMENT_TIME) <> 1
                    GROUP BY p.EMP_ID
                ),
                ranked AS (
                    SELECT 
                        d.DEPARTMENT_NAME,
                        vp.total_salary AS SALARY,
                        CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS EMPLOYEE_NAME,
                        FLOOR(DATEDIFF(CURDATE(), e.DOB) / 365) AS AGE,
                        ROW_NUMBER() OVER (
                            PARTITION BY e.DEPARTMENT
                            ORDER BY vp.total_salary DESC
                        ) AS rn
                    FROM valid_payments vp
                    JOIN EMPLOYEE e ON vp.EMP_ID = e.EMP_ID
                    JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID
                )
                SELECT 
                    DEPARTMENT_NAME,
                    SALARY,
                    EMPLOYEE_NAME,
                    AGE
                FROM ranked
                WHERE rn = 1
                ORDER BY DEPARTMENT_NAME;
                """;
                

     

        HttpHeaders submitHeaders = new HttpHeaders();
        submitHeaders.setContentType(MediaType.APPLICATION_JSON);
        submitHeaders.set("Authorization", accessToken);

        Map<String, Object> submitBody = new HashMap<>();
        submitBody.put("finalQuery", finalQuery);

        HttpEntity<Map<String, Object>> submitEntity =
                new HttpEntity<>(submitBody, submitHeaders);
        System.out.println("\nSending 2nd request");
        ResponseEntity<Map> submitResponse =
                rest.exchange(webhookUrl, HttpMethod.POST, submitEntity, Map.class);

        System.out.println("Submit Response = " + submitResponse.getBody());
    }
}
