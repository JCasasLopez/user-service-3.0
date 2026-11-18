package dev.jcasaslopez.user.enums;

public enum AccountStatus {
	
	// Account is fully operational.
	ACTIVE("Active"),

	// Account is blocked due to administrative or security reasons.
	// It may be reactivated later by an admin, but it does not unblock automatically.
	BLOCKED("Blocked"),

	// Account is permanently suspended and cannot be reactivated.
	// This typically results in data removal or deactivation.
	PERMANENTLY_SUSPENDED("Permanently Suspended"),
	
	// Account has been registered but the email address has not been confirmed yet.
	PENDING_CONFIRMATION("Pending Confirmation");

    private final String displayName;

    AccountStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

