package com.example.wallet;


import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

	private final AccountRepository accounts;

	private final LedgerEntryRepository ledger;

	AccountService(AccountRepository accounts, LedgerEntryRepository ledger) {
		this.accounts = accounts;
		this.ledger = ledger;
	}

	@Transactional
	public Account open(String ownerName, String currency) {
		return accounts.save(new Account(ownerName, currency));
	}

	@Transactional(readOnly = true)
	public Account get(UUID id) {
		return accounts.findById(id).orElseThrow(() -> notFound(id));
	}

	@Transactional
	public Account deposit(UUID id, long amountMinor) {
		Account account = accounts.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
		account.credit(amountMinor);
		ledger.save(new LedgerEntry(id, null, amountMinor));
		return account;
	}

	@Transactional(readOnly = true)
	public List<LedgerEntry> history(UUID id) {
		get(id);
		return ledger.findTop50ByAccountIdOrderByIdDesc(id);
	}

	static WalletException notFound(UUID id) {
		return new WalletException(WalletException.Code.ACCOUNT_NOT_FOUND, "Account " + id + " does not exist");
	}

}
