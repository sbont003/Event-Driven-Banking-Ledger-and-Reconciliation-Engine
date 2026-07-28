package com.ledgerbank;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:ledger_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class LedgerApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private String login() throws Exception {
        MvcResult res = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "ops@ledger.local")
                        .param("password", "ops123"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = mapper.readTree(res.getResponse().getContentAsString());
        return body.get("access_token").asText();
    }

    @Test
    void healthAndTransferIdempotent() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        String token = login();
        String idem = UUID.randomUUID().toString();
        String payload = """
                {"sourceAccountId":"ACC-1001","destinationAccountId":"ACC-2008","amount":"25.00","currency":"USD","reference":"test"}
                """;
        MvcResult first = mvc.perform(post("/api/v1/transactions/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", idem)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId", not(emptyString())))
                .andExpect(jsonPath("$.status", anyOf(is("RECONCILIATION_PENDING"), is("POSTED"), is("RECONCILED"))))
                .andReturn();

        String txnId = mapper.readTree(first.getResponse().getContentAsString()).get("transactionId").asText();

        mvc.perform(post("/api/v1/transactions/transfers")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", idem)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId", is(txnId)));

        mvc.perform(get("/api/v1/ledger/trial-balance")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balanced", is(true)));
    }
}
