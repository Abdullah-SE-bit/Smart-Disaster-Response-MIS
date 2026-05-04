export function formatApprovalType(type) {
  if (!type) {
    return 'Unknown';
  }

  return type.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase());
}

export function formatApprovalAge(minutes) {
  if (minutes == null || Number.isNaN(Number(minutes))) {
    return 'N/A';
  }

  const totalMinutes = Number(minutes);
  if (totalMinutes < 60) {
    return `${totalMinutes}m`;
  }

  const hours = Math.floor(totalMinutes / 60);
  const remainingMinutes = totalMinutes % 60;
  return remainingMinutes ? `${hours}h ${remainingMinutes}m` : `${hours}h`;
}

export function formatDateTime(value) {
  if (!value) {
    return 'N/A';
  }

  return new Date(value).toLocaleString();
}

export function getApprovalContext(request) {
  if (!request) {
    return { title: 'Approval request', subtitle: '' };
  }

  if (request.requestType === 'RESOURCE_DISPATCH') {
    return {
      title: `${request.resourceType || 'Resource'} dispatch`,
      subtitle: [request.warehouseName, request.reportLocation].filter(Boolean).join(' -> ')
    };
  }

  if (request.requestType === 'TEAM_DEPLOYMENT') {
    return {
      title: request.teamName || `Team #${request.teamId || request.referenceId}`,
      subtitle: [request.teamType, request.reportLocation].filter(Boolean).join(' -> ')
    };
  }

  if (request.requestType === 'FINANCIAL') {
    const amount = request.transactionAmount == null
      ? ''
      : `PKR ${Number(request.transactionAmount).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
    return {
      title: request.transactionType || 'Financial transaction',
      subtitle: [amount, request.reportLocation].filter(Boolean).join(' -> ')
    };
  }

  return {
    title: `Reference #${request.referenceId}`,
    subtitle: ''
  };
}
