package dev.osama.taskapi.auth;

public class EmailAlreadyUsedException extends RuntimeException {

	public EmailAlreadyUsedException() {
		super("This email is already registered");
	}
}
