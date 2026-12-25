package com.example.wallet;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class TransferServiceTests {

	@Autowired
	AccountService accounts;

	@Autowired
	TransferService transfers;

	@Test
	void movesMoneyAndRecordsBothSides() {
		UUID from = accountWith("EUR", 1000);
		UUID to = accountWith("EUR", 0);

		Transfer transfer = transfers.transfer(key(), from, to, 300);

		assertThat(balance(from)).isEqualTo(700);
		assertThat(balance(to)).isEqualTo(300);
		assertThat(accounts.history(from).get(0).getAmountMinor()).isEqualTo(-300);
		assertThat(accounts.history(to)).singleElement().satisfies((entry) -> {
			assertThat(entry.getAmountMinor()).isEqualTo(300);
			assertThat(entry.getTransferId()).isEqualTo(transfer.getId());
		});
	}

	@Test
	void changesNothingWhenThereIsNotEnoughMoney() {
		UUID from = accountWith("EUR", 100);
		UUID to = accountWith("EUR", 0);

		assertFails(WalletException.Code.INSUFFICIENT_FUNDS, () -> transfers.transfer(key(), from, to, 101));

		assertThat(balance(from)).isEqualTo(100);
		assertThat(balance(to)).isZero();
		assertThat(accounts.history(to)).isEmpty();
	}

	@Test
	void retryWithTheSameKeyMovesMoneyOnce() {
		UUID from = accountWith("EUR", 1000);
		UUID to = accountWith("EUR", 0);
		String key = key();

		Transfer first = transfers.transfer(key, from, to, 400);
		Transfer retry = transfers.transfer(key, from, to, 400);

		assertThat(retry.getId()).isEqualTo(first.getId());
		assertThat(retry.getCreatedAt()).isEqualTo(first.getCreatedAt());
		assertThat(accounts.history(from)).hasSize(2); // deposit and one debit
		assertThat(accounts.history(to)).hasSize(1);
		assertThat(balance(to)).isEqualTo(400);
		assertThat(balance(from)).isEqualTo(600);
	}

	@Test
	void rejectsAKeyReusedForADifferentTransfer() {
		UUID from = accountWith("EUR", 1000);
		UUID to = accountWith("EUR", 0);
		String key = key();
		transfers.transfer(key, from, to, 400);

		assertFails(WalletException.Code.IDEMPOTENCY_KEY_REUSED, () -> transfers.transfer(key, from, to, 500));
		assertThat(balance(from)).isEqualTo(600);
	}

	@Test
	void rejectsSameAccountDifferentCurrencyAndUnknownAccount() {
		UUID euros = accountWith("EUR", 1000);
		UUID dollars = accountWith("USD", 0);

		assertFails(WalletException.Code.SAME_ACCOUNT, () -> transfers.transfer(key(), euros, euros, 10));
		assertFails(WalletException.Code.CURRENCY_MISMATCH, () -> transfers.transfer(key(), euros, dollars, 10));
		assertFails(WalletException.Code.ACCOUNT_NOT_FOUND,
				() -> transfers.transfer(key(), euros, UUID.randomUUID(), 10));
	}

	@Test
	void neverOverspendsWhenManyTransfersRunTogether() throws Exception {
		UUID from = accountWith("EUR", 1000);
		UUID to = accountWith("EUR", 0);

		List<Boolean> results = runTogether(20, (i) -> transfers.transfer(key(), from, to, 100));

		assertThat(results).filteredOn((ok) -> ok).hasSize(10);
		assertThat(balance(from)).isZero();
		assertThat(balance(to)).isEqualTo(1000);
	}

	@Test
	void oppositeTransfersDoNotDeadlock() throws Exception {
		UUID a = accountWith("EUR", 1000);
		UUID b = accountWith("EUR", 1000);

		List<Boolean> results = runTogether(40,
				(i) -> (i % 2 == 0) ? transfers.transfer(key(), a, b, 10) : transfers.transfer(key(), b, a, 10));

		assertThat(results).doesNotContain(false);
		assertThat(balance(a)).isEqualTo(1000);
		assertThat(balance(b)).isEqualTo(1000);
	}

	@Test
	void simultaneousRetriesMoveMoneyOnce() throws Exception {
		UUID from = accountWith("EUR", 1000);
		UUID to = accountWith("EUR", 0);
		String key = key();

		List<Boolean> results = runTogether(10, (i) -> transfers.transfer(key, from, to, 100));

		assertThat(results).doesNotContain(false);
		assertThat(balance(from)).isEqualTo(900);
	}

	private interface Job {

		Transfer run(int index);

	}

	/** Starts every job at the same moment. False means it was refused for lack of money. */
	private static List<Boolean> runTogether(int count, Job job) throws Exception {
		ExecutorService pool = Executors.newFixedThreadPool(count);
		try {
			CountDownLatch start = new CountDownLatch(1);
			List<Future<Boolean>> futures = new ArrayList<>();
			for (int i = 0; i < count; i++) {
				int index = i;
				Callable<Boolean> task = () -> {
					start.await();
					try {
						job.run(index);
						return true;
					}
					catch (WalletException ex) {
						assertThat(ex.getCode()).isEqualTo(WalletException.Code.INSUFFICIENT_FUNDS);
						return false;
					}
				};
				futures.add(pool.submit(task));
			}
			start.countDown();
			List<Boolean> results = new ArrayList<>();
			for (Future<Boolean> future : futures) {
				results.add(future.get(30, TimeUnit.SECONDS));
			}
			return results;
		}
		finally {
			pool.shutdownNow();
		}
	}

	private UUID accountWith(String currency, long amountMinor) {
		UUID id = accounts.open("Test", currency).getId();
		if (amountMinor > 0) {
			accounts.deposit(id, amountMinor);
		}
		return id;
	}

	private long balance(UUID id) {
		return accounts.get(id).getBalanceMinor();
	}

	private static String key() {
		return UUID.randomUUID().toString();
	}

	private static void assertFails(WalletException.Code code, org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
		assertThatThrownBy(call).isInstanceOfSatisfying(WalletException.class,
				(ex) -> assertThat(ex.getCode()).isEqualTo(code));
	}

}
