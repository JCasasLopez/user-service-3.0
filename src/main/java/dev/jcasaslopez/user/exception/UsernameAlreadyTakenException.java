package dev.jcasaslopez.user.exception;

@SuppressWarnings("serial")
public class UsernameAlreadyTakenException extends RuntimeException {
	public UsernameAlreadyTakenException(String message) {
		super(message);
	}
}
