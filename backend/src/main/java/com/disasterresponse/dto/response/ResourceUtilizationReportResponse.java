package com.disasterresponse.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ResourceUtilizationReportResponse {
    private LocalDateTime generatedAt;
    private Long warehouseId;
    private long totalDispatched;
    private long totalConsumed;
    private long totalSurplus;
    private List<UtilizationItem> utilization;
    private List<ResourceInventoryResponse> lowStockAlerts;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UtilizationItem {
        private String resourceType;
        private long dispatched;
        private long consumed;
        private long surplus;
    }
}
