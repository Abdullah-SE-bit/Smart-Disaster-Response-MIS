package com.disasterresponse.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HospitalCapacityResponse {
    private Long hospitalId;
    private String name;
    private String location;
    private int totalBeds;
    private int availableBeds;
    private int occupiedBeds;
    private double occupancyRate;
    private boolean fullCapacity;
    private boolean lowAvailability;
    private int activeAdmissionsCount;
    private int criticalCaseCount;
}
