package com.fireservice.ui;

import javax.swing.JPanel;

/**
 * The workspace for administrators: system overview, user accounts, fleet management and reports,
 * plus oversight of incidents.
 */
class AdminPortal extends Portal {
    AdminPortal(AppFrame frame) {
        super(frame);
        init();
    }

    @Override protected String portalName() { return "Administration"; }

    @Override
    protected void buildNav(JPanel menu) {
        addNav(menu, DASHBOARD, Icons.Kind.DASHBOARD);
        addNav(menu, USERS, Icons.Kind.USERS);
        addNav(menu, UNITS, Icons.Kind.TRUCK);
        addNav(menu, INCIDENTS, Icons.Kind.LIST);
        addNav(menu, NEW_INCIDENT, Icons.Kind.PLUS);
        addNav(menu, STATISTICS, Icons.Kind.CHART);
        addNav(menu, ACCOUNT, Icons.Kind.USER);
    }

    @Override
    protected void buildPages() {
        addPage(DASHBOARD, new AdminDashboardPanel(this));
        addPage(USERS, new UsersPanel(this));
        addPage(UNITS, new UnitsPanel(this));
        addPage(INCIDENTS, new IncidentsPanel(this));
        addDetailPage();
        addPage(NEW_INCIDENT, new NewIncidentPanel(this));
        addPage(STATISTICS, new StatisticsPanel(this));
        addPage(ACCOUNT, new AccountPanel(this));
    }
}
