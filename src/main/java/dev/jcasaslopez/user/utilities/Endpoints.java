package dev.jcasaslopez.user.utilities;

public class Endpoints {
	
	public static final String LOGIN_PATH = "/auth/login";
	public static final String LOGOUT_PATH = "/auth/logout";
	public static final String REFRESH_TOKEN_PATH = "/auth/refresh";
	public static final String REGISTRATION_PATH = "/users";
	public static final String ACCOUNT_CONFIRMATION_PATH = "/auth/account-confirmation";
	public static final String PASSWORD_RESET_PATH = "/auth/password-reset";
	public static final String PASSWORD_RESET_CONFIRM_PATH = "/auth/password-reset/confirm";
	public static final String CURRENT_USER_PATH = "/users/me";
	public static final String USER_ROLE_PATH = "/users/{id}/role";
	public static final String CHANGE_PASSWORD_PATH = "/users/me/password";
	public static final String ACCOUNT_STATUS_PATH = "/users/{id}/status";

}
