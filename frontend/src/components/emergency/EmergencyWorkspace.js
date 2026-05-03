import React, { useCallback, useEffect, useState } from 'react';
import IncidentsDashboard from './IncidentsDashboard';
import ReportDetail from './ReportDetail';
import ReportForm from './ReportForm';

function EmergencyWorkspace({ eyebrow, title, description, showForm = false, allowStatusUpdates = true, onSelectionChange }) {
  const [selectedReport, setSelectedReport] = useState(null);
  const [selectedReportId, setSelectedReportId] = useState(null);
  const [refreshToken, setRefreshToken] = useState(0);

  useEffect(() => {
    onSelectionChange?.(selectedReport);
  }, [selectedReport, onSelectionChange]);

  const handleSubmitted = (report) => {
    setSelectedReport(report);
    setSelectedReportId(report.reportId);
    setRefreshToken((current) => current + 1);
  };

  const handleSelectReport = (report) => {
    setSelectedReport(report);
    setSelectedReportId(report?.reportId ?? null);
  };

  const handleStatusUpdated = (report) => {
    setSelectedReport(report);
    setSelectedReportId(report?.reportId ?? null);
    setRefreshToken((current) => current + 1);
  };

  const handleReportsLoaded = useCallback((reports) => {
    if (!reports.length) {
      setSelectedReport(null);
      setSelectedReportId(null);
      return;
    }

    const matchingReport = selectedReportId
      ? reports.find((report) => report.reportId === selectedReportId)
      : null;

    const nextSelectedReport = matchingReport || reports[0];
    setSelectedReport(nextSelectedReport);
    setSelectedReportId(nextSelectedReport.reportId);
  }, [selectedReportId]);

  return (
    <section>
      <section style={heroStyle}>
        <div style={eyebrowStyle}>{eyebrow}</div>
        <h2 style={{ margin: '10px 0 12px', fontSize: 34, color: '#0f172a' }}>{title}</h2>
        <p style={{ margin: 0, maxWidth: 760, color: '#475569', lineHeight: 1.7 }}>{description}</p>
      </section>

      {showForm ? (
        <>
          <div style={topGridStyle}>
            <ReportForm onSubmitted={handleSubmitted} />
            <ReportDetail report={selectedReport} onStatusUpdated={handleStatusUpdated} allowStatusUpdates={allowStatusUpdates} />
          </div>

          <div style={{ marginTop: 24 }}>
            <IncidentsDashboard
              selectedReportId={selectedReportId}
              onSelectReport={handleSelectReport}
              onReportsLoaded={handleReportsLoaded}
              refreshToken={refreshToken}
            />
          </div>
        </>
      ) : (
        <div style={workspaceGridStyle}>
          <IncidentsDashboard
            selectedReportId={selectedReportId}
            onSelectReport={handleSelectReport}
            onReportsLoaded={handleReportsLoaded}
            refreshToken={refreshToken}
          />
          <ReportDetail report={selectedReport} onStatusUpdated={handleStatusUpdated} allowStatusUpdates={allowStatusUpdates} />
        </div>
      )}
    </section>
  );
}

const heroStyle = {
  background: '#ffffff',
  borderRadius: 24,
  padding: 28,
  boxShadow: '0 16px 40px rgba(15, 23, 42, 0.08)',
  marginBottom: 24
};

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: '#1d4ed8'
};

const topGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
  gap: 24,
  alignItems: 'start'
};

const workspaceGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
  gap: 24,
  alignItems: 'start'
};

export default EmergencyWorkspace;
