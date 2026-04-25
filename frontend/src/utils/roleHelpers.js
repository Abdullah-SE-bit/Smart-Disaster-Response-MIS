/**
 * UC-30: Role-based UI visibility helpers.
 * Used in components to conditionally show/hide buttons and sections.
 */
export const isAdmin           = (role) => role === 'ADMIN';
export const isOperator        = (role) => role === 'OPERATOR' || role === 'ADMIN';
export const isFieldOfficer    = (role) => role === 'FIELD_OFFICER' || role === 'ADMIN';
export const isWarehouseManager= (role) => role === 'WAREHOUSE_MANAGER' || role === 'ADMIN';
export const isFinanceOfficer  = (role) => role === 'FINANCE_OFFICER' || role === 'ADMIN';

export const canApproveResources = (role) => isWarehouseManager(role);
export const canApproveFinancial = (role) => isAdmin(role);
export const canViewAuditLogs    = (role) => isAdmin(role);
