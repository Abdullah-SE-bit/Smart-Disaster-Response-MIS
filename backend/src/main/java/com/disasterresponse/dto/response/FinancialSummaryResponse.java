package com.disasterresponse.dto.response;

import lombok.Data;
import java.math.BigDecimal;

/** UC-21 — financial dashboard summary */
@Data
public class FinancialSummaryResponse {
    private BigDecimal totalDonations;
    private BigDecimal totalExpenses;
    private BigDecimal totalProcurement;
    private BigDecimal netBalance; // donations - expenses
}
