/**
 * Shared Chart.js / recharts configuration defaults.
 * Used by IncidentStatistics, FinancialDashboard, ResourceUtilizationReport, ResponseTimeAnalytics.
 */
export const CHART_COLORS = {
  primary:   '#000000',
  secondary: '#444444',
  light:     '#aaaaaa',
  danger:    '#cc0000',
  success:   '#007700',
  warning:   '#cc8800',
};

export const defaultBarOptions = {
  responsive: true,
  plugins: {
    legend: { position: 'top' },
    title:  { display: true }
  }
};

export const defaultLineOptions = {
  responsive: true,
  plugins: { legend: { position: 'top' } },
  scales: { y: { beginAtZero: true } }
};
