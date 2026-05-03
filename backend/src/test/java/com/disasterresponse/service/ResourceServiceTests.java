package com.disasterresponse.service;

import com.disasterresponse.dto.request.ResourceAllocationRequest;
import com.disasterresponse.dto.request.RestockRequest;
import com.disasterresponse.dto.response.ResourceInventoryResponse;
import com.disasterresponse.model.ApprovalRequest;
import com.disasterresponse.model.EmergencyReport;
import com.disasterresponse.model.Resource;
import com.disasterresponse.model.ResourceAllocation;
import com.disasterresponse.model.Warehouse;
import com.disasterresponse.repository.ApprovalRepository;
import com.disasterresponse.repository.EmergencyRepository;
import com.disasterresponse.repository.ResourceAllocationRepository;
import com.disasterresponse.repository.ResourceRepository;
import com.disasterresponse.repository.UserRepository;
import com.disasterresponse.repository.WarehouseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResourceServiceTests {

    @Mock
    private ResourceRepository resourceRepository;

    @Mock
    private ResourceAllocationRepository allocationRepository;

    @Mock
    private WarehouseRepository warehouseRepository;

    @Mock
    private ApprovalRepository approvalRepository;

    @Mock
    private EmergencyRepository emergencyRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private FinanceService financeService;

    @InjectMocks
    private ResourceService resourceService;

    @Test
    void getInventoryResolvesWarehouseNamesAndLowStockFlags() {
        Resource medicine = Resource.builder()
                .resourceId(10L)
                .resourceType("MEDICINE")
                .quantity(4)
                .thresholdLevel(5)
                .warehouseId(1L)
                .build();
        Resource water = Resource.builder()
                .resourceId(11L)
                .resourceType("WATER")
                .quantity(20)
                .thresholdLevel(5)
                .warehouseId(2L)
                .build();

        when(resourceRepository.findAll()).thenReturn(List.of(medicine, water));
        when(resourceRepository.findLowStockResources()).thenReturn(List.of(medicine));
        when(warehouseRepository.findAllById(anyIterable())).thenReturn(List.of(
                Warehouse.builder().warehouseId(1L).name("Central Warehouse").build(),
                Warehouse.builder().warehouseId(2L).name("North Warehouse").build()
        ));

        List<ResourceInventoryResponse> responses = resourceService.getInventory(null, null);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getWarehouseName()).isEqualTo("Central Warehouse");
        assertThat(responses.get(0).isLowStock()).isTrue();
        assertThat(responses.get(1).getWarehouseName()).isEqualTo("North Warehouse");
        assertThat(responses.get(1).isLowStock()).isFalse();
    }

    @Test
    void requestAllocationCreatesPendingAllocationAndApproval() {
        ResourceAllocationRequest request = new ResourceAllocationRequest();
        request.setResourceId(5L);
        request.setReportId(8L);
        request.setQuantity(6);

        when(resourceRepository.findById(5L)).thenReturn(Optional.of(Resource.builder()
                .resourceId(5L)
                .resourceType("MEDICINE")
                .quantity(25)
                .thresholdLevel(5)
                .warehouseId(1L)
                .build()));
        when(emergencyRepository.findById(8L)).thenReturn(Optional.of(EmergencyReport.builder()
                .reportId(8L)
                .status("ACTIVE")
                .location("Test incident")
                .build()));
        when(allocationRepository.save(any(ResourceAllocation.class))).thenAnswer(invocation -> {
            ResourceAllocation allocation = invocation.getArgument(0);
            allocation.setAllocationId(22L);
            return allocation;
        });
        when(approvalRepository.save(any(ApprovalRequest.class))).thenAnswer(invocation -> {
            ApprovalRequest approvalRequest = invocation.getArgument(0);
            approvalRequest.setRequestId(41L);
            return approvalRequest;
        });

        ResourceAllocation allocation = resourceService.requestAllocation(request, 9L);

        assertThat(allocation.getAllocationId()).isEqualTo(22L);
        assertThat(allocation.getStatus()).isEqualTo("PENDING");
        assertThat(allocation.getQuantityDispatched()).isEqualTo(6);

        ArgumentCaptor<ApprovalRequest> approvalCaptor = ArgumentCaptor.forClass(ApprovalRequest.class);
        verify(approvalRepository).save(approvalCaptor.capture());
        assertThat(approvalCaptor.getValue().getRequestType()).isEqualTo("RESOURCE_DISPATCH");
        assertThat(approvalCaptor.getValue().getReferenceId()).isEqualTo(22L);
        verify(auditService).logAction(9L, "REQUEST_ALLOCATION", "ResourceAllocations", 22L);
        verify(notificationService).notifyApprover("RESOURCE_DISPATCH", 41L);
    }

    @Test
    void reviewAllocationApprovesRequestWhenStockRemainsAvailable() {
        ApprovalRequest approvalRequest = ApprovalRequest.builder()
                .requestId(61L)
                .requestType("RESOURCE_DISPATCH")
                .referenceId(33L)
                .requestedBy(5L)
                .status("PENDING")
                .requestedAt(LocalDateTime.of(2026, 5, 1, 9, 0))
                .build();
        ResourceAllocation allocation = ResourceAllocation.builder()
                .allocationId(33L)
                .resourceId(7L)
                .reportId(8L)
                .quantityDispatched(3)
                .status("PENDING")
                .requestedBy(5L)
                .requestedAt(LocalDateTime.of(2026, 5, 1, 9, 0))
                .build();

        when(approvalRepository.findById(61L)).thenReturn(Optional.of(approvalRequest));
        when(allocationRepository.findById(33L)).thenReturn(Optional.of(allocation));
        when(resourceRepository.findById(7L)).thenReturn(Optional.of(Resource.builder()
                .resourceId(7L)
                .quantity(12)
                .thresholdLevel(5)
                .warehouseId(1L)
                .resourceType("FOOD")
                .build()));
        when(allocationRepository.save(any(ResourceAllocation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ResourceAllocation reviewed = resourceService.reviewAllocation(61L, 12L, "APPROVED", "Ready to move");

        assertThat(reviewed.getStatus()).isEqualTo("APPROVED");
        assertThat(reviewed.getApprovedBy()).isEqualTo(12L);
        assertThat(approvalRequest.getStatus()).isEqualTo("APPROVED");
        assertThat(approvalRequest.getReviewedBy()).isEqualTo(12L);
        verify(auditService).logAction(12L, "APPROVE_ALLOCATION", "ApprovalRequests", 61L);
        verify(notificationService).notifyRequester(5L, "APPROVED");
    }

    @Test
    void restockResourceUpdatesInventoryAndRecordsProcurement() {
        RestockRequest request = new RestockRequest();
        request.setQuantity(9);
        request.setTotalCost(new BigDecimal("4500.00"));

        when(resourceRepository.existsById(4L)).thenReturn(true);
        when(resourceRepository.incrementQuantity(4L, 9)).thenReturn(1);
        when(resourceRepository.findById(4L)).thenReturn(Optional.of(Resource.builder()
                .resourceId(4L)
                .resourceType("WATER")
                .quantity(29)
                .thresholdLevel(7)
                .warehouseId(2L)
                .build()));

        Resource resource = resourceService.restockResource(4L, request, 3L);

        assertThat(resource.getQuantity()).isEqualTo(29);
        verify(financeService).recordProcurement(4L, 9, new BigDecimal("4500.00"), 3L);
        verify(auditService).logAction(3L, "RESTOCK", "Resources", 4L);
    }
}
