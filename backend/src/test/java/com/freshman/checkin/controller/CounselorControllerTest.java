package com.freshman.checkin.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.dto.ItemIssueDTO;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.exception.GlobalExceptionHandler;
import com.freshman.checkin.interceptor.JwtInterceptor;
import com.freshman.checkin.service.CounselorBusinessService;
import com.freshman.checkin.service.MaterialFileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CounselorControllerTest {

    private static final Long COUNSELOR_USER_ID = 2001L;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CounselorBusinessService counselorBusinessService = mock(CounselorBusinessService.class);
    private final MaterialFileService materialFileService = mock(MaterialFileService.class);

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        CounselorController controller = new CounselorController(counselorBusinessService, materialFileService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldIssueItemViaStandardRoute() throws Exception {
        ItemIssueDTO dto = buildIssueDto();

        mockMvc.perform(put("/api/counselor/issued-items/{issueRecordId}/issue", 101L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
                        .requestAttr(JwtInterceptor.ATTR_USER_ID, COUNSELOR_USER_ID)
                        .requestAttr(JwtInterceptor.ATTR_USERNAME, "teacher001")
                        .requestAttr(JwtInterceptor.ATTR_ROLE, "COUNSELOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        ArgumentCaptor<ItemIssueDTO> captor = ArgumentCaptor.forClass(ItemIssueDTO.class);
        verify(counselorBusinessService).issueItem(eq(COUNSELOR_USER_ID), eq(101L), captor.capture(),
                eq(COUNSELOR_USER_ID), eq("teacher001"), eq("COUNSELOR"));
        assertThat(captor.getValue().getItemIdentifier()).isEqualTo("PKG-2026-001");
    }

    @Test
    void shouldIssueItemViaLegacyRoute() throws Exception {
        ItemIssueDTO dto = buildIssueDto();

        mockMvc.perform(put("/api/counselor/issued-items/{issueRecordId}", 102L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto))
                        .requestAttr(JwtInterceptor.ATTR_USER_ID, COUNSELOR_USER_ID)
                        .requestAttr(JwtInterceptor.ATTR_USERNAME, "teacher001")
                        .requestAttr(JwtInterceptor.ATTR_ROLE, "COUNSELOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(counselorBusinessService).issueItem(eq(COUNSELOR_USER_ID), eq(102L), any(ItemIssueDTO.class),
                eq(COUNSELOR_USER_ID), eq("teacher001"), eq("COUNSELOR"));
    }

    @Test
    void shouldReturnForbiddenWhenStudentOutOfScope() throws Exception {
        doThrow(new BusinessException(ResultCode.FORBIDDEN, "student out of scope"))
                .when(counselorBusinessService)
                .issueItem(eq(COUNSELOR_USER_ID), eq(103L), any(ItemIssueDTO.class),
                        eq(COUNSELOR_USER_ID), eq("teacher001"), eq("COUNSELOR"));

        mockMvc.perform(put("/api/counselor/issued-items/{issueRecordId}/issue", 103L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildIssueDto()))
                        .requestAttr(JwtInterceptor.ATTR_USER_ID, COUNSELOR_USER_ID)
                        .requestAttr(JwtInterceptor.ATTR_USERNAME, "teacher001")
                        .requestAttr(JwtInterceptor.ATTR_ROLE, "COUNSELOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("student out of scope"));
    }

    @Test
    void shouldReturnNotFoundWhenIssueRecordMissing() throws Exception {
        doThrow(new BusinessException(ResultCode.NOT_FOUND, "issue record not found"))
                .when(counselorBusinessService)
                .issueItem(eq(COUNSELOR_USER_ID), eq(104L), any(ItemIssueDTO.class),
                        eq(COUNSELOR_USER_ID), eq("teacher001"), eq("COUNSELOR"));

        mockMvc.perform(put("/api/counselor/issued-items/{issueRecordId}/issue", 104L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildIssueDto()))
                        .requestAttr(JwtInterceptor.ATTR_USER_ID, COUNSELOR_USER_ID)
                        .requestAttr(JwtInterceptor.ATTR_USERNAME, "teacher001")
                        .requestAttr(JwtInterceptor.ATTR_ROLE, "COUNSELOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("issue record not found"));
    }

    private ItemIssueDTO buildIssueDto() {
        ItemIssueDTO dto = new ItemIssueDTO();
        dto.setItemIdentifier("PKG-2026-001");
        dto.setRemark("classroom demo");
        return dto;
    }
}
