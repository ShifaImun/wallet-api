package com.example.wallet;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferService {

	private final AccountRepository accounts;

	private final TransferRepository transfers;

	private final LedgerEntryRepository ledger;

	TransferService(AccountRepository accounts, TransferRepository transfers, LedgerEntryRepository ledger) {
		this.accounts = accounts;
		this.transfers = transfers;
		this.ledger = ledger;
	}

	/**
	 * Moves money between two accounts, all or nothing. Calling it again with the same key returns the
	 * first transfer instead of moving the money twice.
	 */
	@Transactional
	public Transfer transfer(String idempotencyKey, UUID fromId, UUID toId, long amountMinor) {
		if (fromId.equals(toId)) {
			throw new WalletException(WalletException.Code.SAME_ACCOUNT, "Choose two different accounts");
		}

		// Opposite transfers must acquire the same locks in the same order to avoid deadlocks.
		Account from;
		Account to;
		if (fromId.compareTo(toId) < 0) {
			from = lockAccount(fromId);
			to = lockAccount(toId);
		}
		else {
			to = lockAccount(toId);
			from = lockAccount(fromId);
		}

		// A concurrent retry waits for the first transfer to commit before checking its key.
		var existing = transfers.findByIdempotencyKey(idempotencyKey);
		if (existing.isPresent()) {
			Transfer previous = existing.get();
			if (!previous.matches(fromId, toId, amountMinor)) {
				throw new WalletException(WalletException.Code.IDEMPOTENCY_KEY_REUSED,
						"This key was already used for a different transfer");
			}
			return previous;
		}

		if (!from.getCurrency().equals(to.getCurrency())) {
			throw new WalletException(WalletException.Code.CURRENCY_MISMATCH, "Both accounts must use the same currency");
		}

		from.debit(amountMinor);
		to.credit(amountMinor);

		Transfer transfer = transfers.save(new Transfer(idempotencyKey, fromId, toId, amountMinor));
		ledger.save(new LedgerEntry(fromId, transfer.getId(), -amountMinor));
		ledger.save(new LedgerEntry(toId, transfer.getId(), amountMinor));
		return transfer;
	}

	private Account lockAccount(UUID id) {
		return accounts.findByIdForUpdate(id).orElseThrow(() -> AccountService.notFound(id));
	}

}
