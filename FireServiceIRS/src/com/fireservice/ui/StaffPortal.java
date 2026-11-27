package com.fireservice.ui;

import javax.swing.JPanel;

/**
 * The workspace for dispatchers and firefighters/officers.
 * Everything here is about running incidents: no user management and no fleet editing.
 */
class StaffPortal extends Portal {
    StaffPortal(AppFrame frame) {
        super(frame);
        init();
    }

    @Override protected String portalName() { return "Operations"; }

    @Override
    protected void buildNav(JPanel menu) {
        addNav(menu, DASHBOARD, Icons.Kind.DASHBOARD);
        if (user().getRole().canLogIncidents()) addNav(menu, NEW_INCIDENT, Icons.Kind.PLUS);
        addNav(menu, INCIDENTS, Icons.Kind.LIST);
        addNav(menu, UNITS, Icons.Kind.TRUCK);
        addNav(menu, STATISTICS, Icons.Kind.CHART);
        if (!isGuest()) addNav(menu, ACCOUNT, Icons.Kind.USER);
    }

    @Override
    protected void buildPages() {
        addPage(DASHBOARD, new StaffDashboardPanel(this));
        if (user().getRole().canLogIncidents()) addPage(NEW_INCIDENT, new NewIncidentPanel(this));
        addPage(INCIDENTS, new IncidentsPanel(this));
        addDetailPage();
        addPage(UNITS, new UnitsPanel(this));
        addPage(STATISTICS, new StatisticsPanel(this));
        if (!isGuest()) addPage(ACCOUNT, new AccountPanel(this));
    }
}
