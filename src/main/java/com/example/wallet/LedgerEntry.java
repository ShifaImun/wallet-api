package com.example.wallet;


import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One balance change: positive for money in, negative for money out. */
@Entity
@Table(name = "ledger_entries")
public class LedgerEntry {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private UUID accountId;

	private UUID transferId;

	private long amountMinor;

	private Instant createdAt;

	protected LedgerEntry() {
		// required by JPA
	}

	public LedgerEntry(UUID accountId, UUID transferId, long amountMinor) {
		this.accountId = accountId;
		this.transferId = transferId;
		this.amountMinor = amountMinor;
		this.createdAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public UUID getTransferId() {
		return transferId;
	}

	public long getAmountMinor() {
		return amountMinor;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
