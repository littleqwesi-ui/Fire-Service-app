package com.fireservice.model;

/** A staff member who can sign in. The password is only ever stored as a hash. */
public class User {
    private String username;
    private String fullName;
    private Role role;
    private String passwordHash;
    private boolean active;
    private boolean mustChangePassword;

    public User(String username, String fullName, Role role, String passwordHash,
                boolean active, boolean mustChangePassword) {
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.passwordHash = passwordHash;
        this.active = active;
        this.mustChangePassword = mustChangePassword;
    }

    /** e.g. "Ama Owusu (dispatcher)" - used in incident logs. */
    public String signature() {
        return fullName + " (" + username + ")";
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean value) { this.mustChangePassword = value; }
}
