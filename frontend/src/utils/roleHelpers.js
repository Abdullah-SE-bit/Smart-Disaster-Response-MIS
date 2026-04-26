export const ROLES = [
  'ADMIN',
  'OPERATOR',
  'FIELD_OFFICER',
  'WAREHOUSE_MANAGER',
  'FINANCE_OFFICER'
];

export const ROLE_LABELS = {
  ADMIN: 'Administrator',
  OPERATOR: 'Operator',
  FIELD_OFFICER: 'Field Officer',
  WAREHOUSE_MANAGER: 'Warehouse Manager',
  FINANCE_OFFICER: 'Finance Officer'
};

export const getDefaultRouteForRole = (role) => {
  switch (role) {
    case 'ADMIN':
      return '/admin';
    case 'OPERATOR':
      return '/operator';
    case 'FIELD_OFFICER':
      return '/field';
    case 'WAREHOUSE_MANAGER':
      return '/warehouse';
    case 'FINANCE_OFFICER':
      return '/finance';
    default:
      return '/login';
  }
};

export const isAdmin = (role) => role === 'ADMIN';
export const isOperator = (role) => role === 'OPERATOR' || role === 'ADMIN';
export const isFieldOfficer = (role) => role === 'FIELD_OFFICER' || role === 'ADMIN';
export const isWarehouseManager = (role) => role === 'WAREHOUSE_MANAGER' || role === 'ADMIN';
export const isFinanceOfficer = (role) => role === 'FINANCE_OFFICER' || role === 'ADMIN';

export const canApproveResources = (role) => isWarehouseManager(role);
export const canApproveFinancial = (role) => isAdmin(role);
export const canViewAuditLogs = (role) => isAdmin(role);
