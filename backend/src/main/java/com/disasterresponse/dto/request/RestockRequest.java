package com.disasterresponse.dto.request;

import jakarta.validation.constraints.Positive;
import lombok.Data;

/** UC-14: Restock a resource in the warehouse */
@Data
public class RestockRequest {
    @Positive private int quantity;
}
