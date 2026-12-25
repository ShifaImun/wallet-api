package com.example.wallet;


import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class WalletController {

	private static final long MAX_AMOUNT = 100_000_000; // 1,000,000.00

	private final AccountService accountService;

	private final TransferService transferService;

	WalletController(AccountService accountService, TransferService transferService) {
		this.accountService = accountService;
		this.transferService = transferService;
	}

	@PostMapping("/accounts")
	@ResponseStatus(HttpStatus.CREATED)
	AccountResponse open(@Valid @RequestBody OpenAccountRequest request) {
		return AccountResponse.of(accountService.open(request.ownerName(), request.currency()));
	}

	@GetMapping("/accounts/{id}")
	AccountResponse get(@PathVariable UUID id) {
		return AccountResponse.of(accountService.get(id));
	}

	@PostMapping("/accounts/{id}/deposits")
	AccountResponse deposit(@PathVariable UUID id, @Valid @RequestBody DepositRequest request) {
		return AccountResponse.of(accountService.deposit(id, request.amountMinor()));
	}

	@GetMapping("/accounts/{id}/transactions")
	List<EntryResponse> history(@PathVariable UUID id) {
		return accountService.history(id).stream().map(EntryResponse::of).toList();
	}

	@PostMapping("/transfers")
	TransferResponse transfer(@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String key,
			@Valid @RequestBody TransferRequest request) {
		return TransferResponse
			.of(transferService.transfer(key, request.fromAccountId(), request.toAccountId(), request.amountMinor()));
	}

	record OpenAccountRequest(@NotBlank @Size(max = 100) String ownerName,
			@NotNull @Pattern(regexp = "[A-Z]{3}") String currency) {
	}

	record DepositRequest(@Positive @Max(MAX_AMOUNT) long amountMinor) {
	}

	record TransferRequest(@NotNull UUID fromAccountId, @NotNull UUID toAccountId,
			@Positive @Max(MAX_AMOUNT) long amountMinor) {
	}

	record AccountResponse(UUID id, String ownerName, String currency, long balanceMinor) {
		static AccountResponse of(Account account) {
			return new AccountResponse(account.getId(), account.getOwnerName(), account.getCurrency(),
					account.getBalanceMinor());
		}
	}

	record TransferResponse(UUID id, UUID fromAccountId, UUID toAccountId, long amountMinor, Instant createdAt) {
		static TransferResponse of(Transfer transfer) {
			return new TransferResponse(transfer.getId(), transfer.getFromAccountId(), transfer.getToAccountId(),
					transfer.getAmountMinor(), transfer.getCreatedAt());
		}
	}

	record EntryResponse(long id, UUID transferId, long amountMinor, Instant createdAt) {
		static EntryResponse of(LedgerEntry entry) {
			return new EntryResponse(entry.getId(), entry.getTransferId(), entry.getAmountMinor(),
					entry.getCreatedAt());
		}
	}

}
