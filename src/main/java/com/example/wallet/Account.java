package com.example.wallet;


import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account {

	@Id
	private UUID id;

	private String ownerName;

	private String currency;

	private long balanceMinor;

	private Instant createdAt;

	protected Account() {
		// required by JPA
	}

	public Account(String ownerName, String currency) {
		this.id = UUID.randomUUID();
		this.ownerName = ownerName;
		this.currency = currency;
		this.createdAt = Instant.now();
	}

	public void credit(long amountMinor) {
		requirePositive(amountMinor);
		balanceMinor = Math.addExact(balanceMinor, amountMinor);
	}

	public void debit(long amountMinor) {
		requirePositive(amountMinor);
		if (amountMinor > balanceMinor) {
			throw new WalletException(WalletException.Code.INSUFFICIENT_FUNDS, "Not enough money in the account");
		}
		balanceMinor -= amountMinor;
	}

	private static void requirePositive(long amountMinor) {
		if (amountMinor <= 0) {
			throw new IllegalArgumentException("Amount must be positive");
		}
	}

	public UUID getId() {
		return id;
	}

	public String getOwnerName() {
		return ownerName;
	}

	public String getCurrency() {
		return currency;
	}

	public long getBalanceMinor() {
		return balanceMinor;
	}

}
