package com.freshman.checkin.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.freshman.checkin.dto.ItemIssueDTO;
import com.freshman.checkin.exception.GlobalExceptionHandler;
import com.freshman.checkin.interceptor.JwtInterceptor;
import com.freshman.checkin.service.AdminBusinessService;
import com.freshman.checkin.service.AdminManagementService;
import com.freshman.checkin.service.MaterialFileService;
import com.freshman.checkin.service.StatisticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminControllerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AdminBusinessService adminBusinessService = mock(AdminBusinessService.class);
    private final AdminManagementService adminManagementService = mock(AdminManagementService.class);
    private final MaterialFileService materialFileService = mock(MaterialFileService.class);
    private final StatisticsService statisticsService = mock(StatisticsService.class);

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AdminController controller = new AdminController(
                adminBusinessService,
                adminManagementService,
                materialFileService,
                statisticsService
        );
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldKeepAdminIssueRouteWorking() throws Exception {
        ItemIssueDTO dto = new ItemIssueDTO();
        dto.setItemIdentifier("ADM-2026-001");
        dto.setRemark("regression");

        mockMvc.perform(put("/api/admin/issued-items/{issueRecordId}/issue", 501L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
                        .requestAttr(JwtInterceptor.ATTR_USER_ID, 1L)
                        .requestAttr(JwtInterceptor.ATTR_USERNAME, "admin")
                        .requestAttr(JwtInterceptor.ATTR_ROLE, "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(adminBusinessService).issueItem(eq(501L), any(ItemIssueDTO.class), eq(1L), eq("admin"), eq("ADMIN"));
    }
}
