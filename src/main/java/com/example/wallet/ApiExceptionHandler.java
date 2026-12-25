package com.example.wallet;


import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler
	ProblemDetail handle(WalletException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(exception.getCode().status, exception.getMessage());
		problem.setProperty("code", exception.getCode().name());
		return problem;
	}

	/** Last line of defence: a database constraint stopped the change. No SQL details leak out. */
	@ExceptionHandler
	ProblemDetail handle(DataIntegrityViolationException exception) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "The request conflicts with existing data");
	}

}
