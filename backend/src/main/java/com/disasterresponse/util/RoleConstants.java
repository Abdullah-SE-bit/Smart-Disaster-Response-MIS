package com.disasterresponse.util;

/**
 * Centralised role name constants — prevents typo bugs across the codebase.
 * Use these in @PreAuthorize annotations and role checks.
 */
public final class RoleConstants {
    public static final String ADMIN             = "ADMIN";
    public static final String OPERATOR          = "OPERATOR";
    public static final String FIELD_OFFICER     = "FIELD_OFFICER";
    public static final String WAREHOUSE_MANAGER = "WAREHOUSE_MANAGER";
    public static final String FINANCE_OFFICER   = "FINANCE_OFFICER";

    private RoleConstants() {}
}
