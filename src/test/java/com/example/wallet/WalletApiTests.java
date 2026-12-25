package com.example.wallet;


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

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class WalletApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	AccountService accounts;

	@Test
	void opensAnAccountWithZeroBalance() throws Exception {
		mvc.perform(json("/accounts", """
				{"ownerName": "Asha", "currency": "EUR"}"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").exists())
			.andExpect(jsonPath("$.balanceMinor").value(0));
	}

	@Test
	void depositChangesBalanceAndHistory() throws Exception {
		UUID id = accounts.open("Asha", "EUR").getId();

		mvc.perform(json("/accounts/" + id + "/deposits", """
				{"amountMinor": 2500}"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.balanceMinor").value(2500));
		mvc.perform(get("/accounts/{id}/transactions", id))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].amountMinor").value(2500));
	}

	@Test
	void rejectsBadInput() throws Exception {
		UUID id = accounts.open("Asha", "EUR").getId();

		mvc.perform(json("/accounts", """
				{"ownerName": "", "currency": "euro"}""")).andExpect(status().isBadRequest());
		mvc.perform(json("/accounts/" + id + "/deposits", """
				{"amountMinor": -5}""")).andExpect(status().isBadRequest());
		mvc.perform(json("/transfers", """
				{"fromAccountId": "%s", "toAccountId": "%s", "amountMinor": 5}""".formatted(id, UUID.randomUUID())))
			.andExpect(status().isBadRequest()); // no Idempotency-Key header
	}

	@Test
	void unknownAccountGivesAClearError() throws Exception {
		mvc.perform(get("/accounts/{id}", UUID.randomUUID()))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"));
	}

	@Test
	void transferReturnsAClearErrorWhenThereIsNotEnoughMoney() throws Exception {
		UUID from = accounts.open("Asha", "EUR").getId();
		UUID to = accounts.open("Ben", "EUR").getId();

		mvc.perform(json("/transfers", """
				{"fromAccountId": "%s", "toAccountId": "%s", "amountMinor": 5}""".formatted(from, to))
			.header("Idempotency-Key", UUID.randomUUID().toString()))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));
	}

	private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder json(String path,
			String body) {
		return post(path).contentType(MediaType.APPLICATION_JSON).content(body);
	}

}
