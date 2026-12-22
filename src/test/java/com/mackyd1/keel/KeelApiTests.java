package com.mackyd1.keel;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "spring.docker.compose.enabled=false")
@AutoConfigureMockMvc
class KeelApiTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void rejectsAnonymousAccountReads() throws Exception {
		mockMvc.perform(get("/api/v1/accounts"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void fundsAndTransfersIdempotently() throws Exception {
		String alice = register("alice-" + UUID.randomUUID() + "@example.com");
		String bob = register("bob-" + UUID.randomUUID() + "@example.com");

		String aliceAccount = createAccount(alice, "Operating");
		String bobAccount = createAccount(bob, "Operating");

		mockMvc.perform(post("/api/v1/accounts/{id}/deposits", aliceAccount)
						.header("Authorization", bearer(alice))
						.header("Idempotency-Key", "dep-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"amountCents\": 5000}"))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/v1/transfers")
						.header("Authorization", bearer(alice))
						.header("Idempotency-Key", "pay-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(transferJson(aliceAccount, bobAccount, 1250)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.amountCents").value(1250));

		mockMvc.perform(post("/api/v1/transfers")
						.header("Authorization", bearer(alice))
						.header("Idempotency-Key", "pay-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(transferJson(aliceAccount, bobAccount, 1250)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.amountCents").value(1250));

		mockMvc.perform(get("/api/v1/accounts/{id}", aliceAccount)
						.header("Authorization", bearer(alice)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.balanceCents").value(3750));

		mockMvc.perform(get("/api/v1/accounts/{id}", bobAccount)
						.header("Authorization", bearer(bob)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.balanceCents").value(1250));

		mockMvc.perform(get("/api/v1/accounts/{id}/entries", aliceAccount)
						.header("Authorization", bearer(alice)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)));
	}

	@Test
	void rejectsInsufficientFundsAndIdempotencyConflicts() throws Exception {
		String token = register("carol-" + UUID.randomUUID() + "@example.com");
		String from = createAccount(token, "Cash");
		String to = createAccount(token, "Savings");

		mockMvc.perform(post("/api/v1/accounts/{id}/deposits", from)
						.header("Authorization", bearer(token))
						.header("Idempotency-Key", "dep-carol")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"amountCents\": 800}"))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/v1/transfers")
						.header("Authorization", bearer(token))
						.header("Idempotency-Key", "too-much")
						.contentType(MediaType.APPLICATION_JSON)
						.content(transferJson(from, to, 801)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("insufficient_funds"));

		mockMvc.perform(post("/api/v1/transfers")
						.header("Authorization", bearer(token))
						.header("Idempotency-Key", "move-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(transferJson(from, to, 200)))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/v1/transfers")
						.header("Authorization", bearer(token))
						.header("Idempotency-Key", "move-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content(transferJson(from, to, 201)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("idempotency_conflict"));
	}

	private String register(String email) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"correct-horse\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
	}

	private String createAccount(String token, String name) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/accounts")
						.header("Authorization", bearer(token))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"" + name + "\",\"currency\":\"CAD\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
	}

	private static String transferJson(String from, String to, long amountCents) {
		return "{\"fromAccountId\":\"" + from + "\",\"toAccountId\":\"" + to
				+ "\",\"amountCents\":" + amountCents + ",\"currency\":\"CAD\"}";
	}

	private static String bearer(String token) {
		return "Bearer " + token;
	}
}
