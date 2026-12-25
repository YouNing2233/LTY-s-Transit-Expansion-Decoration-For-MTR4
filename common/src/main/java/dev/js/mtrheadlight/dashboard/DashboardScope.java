package dev.js.mtrheadlight.dashboard;

public enum DashboardScope {

    PSL("psl"),

    ESB("esb"),

    EDIT("edit");

    private final String id;

    DashboardScope(final String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }
}
