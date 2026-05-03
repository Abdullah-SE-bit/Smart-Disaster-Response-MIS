package com.disasterresponse.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class EmergencyControllerTests {

    @Test
    void getReportsAllowsFinanceOfficerAccess() throws NoSuchMethodException {
        Method method = EmergencyController.class.getMethod("getReports", String.class, String.class, String.class);

        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);

        assertThat(preAuthorize).isNotNull();
        assertThat(preAuthorize.value()).contains("FINANCE_OFFICER");
    }
}
