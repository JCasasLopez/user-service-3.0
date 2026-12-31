package dev.jcasaslopez.user.utilities;

public class Endpoints {
	
	// Public
	public static final String LOGIN_PATH = "/public/auth/login";
	public static final String LOGOUT_PATH = "/public/auth/logout";
	public static final String REFRESH_TOKEN_PATH = "/public/auth/refresh";
	
	public static final String REGISTRATION_PATH = "/public/users";
	public static final String ACCOUNT_CONFIRMATION_PATH = "/public/auth/account-confirmation";
	
	public static final String PASSWORD_RESET_PATH = "/public/auth/password-reset";
	public static final String PASSWORD_RESET_CONFIRM_PATH = "/public/auth/password-reset/confirm";
	
	// Swagger / OpenAPI
	public static final String SWAGGER_UI_PATH = "/swagger-ui";
	public static final String API_DOCS_PATH = "/v3/api-docs/**";
	
	// Protected
	public static final String CURRENT_USER_PATH = "/users/me";             
	public static final String CHANGE_PASSWORD_PATH = "/users/me/password"; 
	public static final String USER_ROLE_PATH = "/users/{id}/role";         
	public static final String ACCOUNT_STATUS_PATH = "/users/{id}/status";  
}