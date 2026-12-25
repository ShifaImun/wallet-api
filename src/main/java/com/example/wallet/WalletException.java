package com.example.wallet;


import org.springframework.http.HttpStatus;

/** An expected problem that the caller can understand and act on. */
public class WalletException extends RuntimeException {

	public enum Code {

		ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND), //
		SAME_ACCOUNT(HttpStatus.BAD_REQUEST), //
		CURRENCY_MISMATCH(HttpStatus.UNPROCESSABLE_CONTENT), //
		INSUFFICIENT_FUNDS(HttpStatus.UNPROCESSABLE_CONTENT), //
		IDEMPOTENCY_KEY_REUSED(HttpStatus.CONFLICT);

		final HttpStatus status;

		Code(HttpStatus status) {
			this.status = status;
		}

	}

	private final Code code;

	public WalletException(Code code, String message) {
		super(message);
		this.code = code;
	}

	public Code getCode() {
		return code;
	}

}
