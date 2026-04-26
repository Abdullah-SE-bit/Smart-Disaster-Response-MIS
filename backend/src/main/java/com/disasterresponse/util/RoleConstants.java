package com.disasterresponse.util;

import java.util.Set;

/**
 * Centralized role constants used by backend authorization and validation.
 */
public final class RoleConstants {
    public static final String ADMIN = "ADMIN";
    public static final String OPERATOR = "OPERATOR";
    public static final String FIELD_OFFICER = "FIELD_OFFICER";
    public static final String WAREHOUSE_MANAGER = "WAREHOUSE_MANAGER";
    public static final String FINANCE_OFFICER = "FINANCE_OFFICER";

    public static final Set<String> ALL_ROLES = Set.of(
            ADMIN,
            OPERATOR,
            FIELD_OFFICER,
            WAREHOUSE_MANAGER,
            FINANCE_OFFICER
    );

    public static boolean isValid(String role) {
        return ALL_ROLES.contains(role);
    }

    private RoleConstants() {}
}
