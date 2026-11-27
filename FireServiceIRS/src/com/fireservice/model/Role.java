package com.fireservice.model;

/**
 * What each kind of user is allowed to do.
 * <ul>
 *   <li>ADMIN - everything, including users and units.</li>
 *   <li>DISPATCHER - takes emergency calls, logs incidents and dispatches units.</li>
 *   <li>FIREFIGHTER - officer on the ground: updates progress, adds notes, writes the final report.</li>
 * </ul>
 */
public enum Role {
    ADMIN("Administrator"),
    DISPATCHER("Dispatcher"),
    FIREFIGHTER("Firefighter / Officer");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean canLogIncidents() { return this == ADMIN || this == DISPATCHER; }
    public boolean canDispatch() { return this == ADMIN || this == DISPATCHER; }
    public boolean canCancel() { return this == ADMIN || this == DISPATCHER; }
    public boolean canUpdateProgress() { return true; }
    public boolean canCloseIncidents() { return true; }
    public boolean canManageUnits() { return this == ADMIN; }
    public boolean canChangeUnitAvailability() { return this == ADMIN || this == DISPATCHER; }
    public boolean canManageUsers() { return this == ADMIN; }

    @Override
    public String toString() {
        return label;
    }
}
