package com.example.wallet;


import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "transfers")
public class Transfer {

	@Id
	private UUID id;

	private String idempotencyKey;

	private UUID fromAccountId;

	private UUID toAccountId;

	private long amountMinor;

	private Instant createdAt;

	protected Transfer() {
		// required by JPA
	}

	public Transfer(String idempotencyKey, UUID fromAccountId, UUID toAccountId, long amountMinor) {
		this.id = UUID.randomUUID();
		this.idempotencyKey = idempotencyKey;
		this.fromAccountId = fromAccountId;
		this.toAccountId = toAccountId;
		this.amountMinor = amountMinor;
		// Match PostgreSQL precision so retries return the original timestamp.
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	/** True when a retry asks for exactly the same transfer. */
	public boolean matches(UUID from, UUID to, long amount) {
		return fromAccountId.equals(from) && toAccountId.equals(to) && amountMinor == amount;
	}

	public UUID getId() {
		return id;
	}

	public UUID getFromAccountId() {
		return fromAccountId;
	}

	public UUID getToAccountId() {
		return toAccountId;
	}

	public long getAmountMinor() {
		return amountMinor;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
