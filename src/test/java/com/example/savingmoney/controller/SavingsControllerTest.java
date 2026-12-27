package com.example.savingmoney.controller;

import com.example.savingmoney.dto.AddSavingsResponse;
import com.example.savingmoney.dto.DeleteSavingsResponse;
import com.example.savingmoney.dto.SavingsEntryResponse;
import com.example.savingmoney.service.SavingsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({SavingsController.class, GlobalExceptionHandler.class})
class SavingsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SavingsService savingsService;

    @Test
    void addSavings_validRequest_returns201AndExpectedJson() throws Exception {
        when(savingsService.addSavings(any()))
                .thenReturn(new AddSavingsResponse(true, "Savings added successfully", 17, 17L));

        mockMvc.perform(post("/api/savings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 17,
                                  "bucketLabel": "11-20"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Savings added successfully"))
                .andExpect(jsonPath("$.amount").value(17))
                .andExpect(jsonPath("$.total").value(17));
    }

    @Test
    void addSavings_invalidRequest_returns400JsonError() throws Exception {
        when(savingsService.addSavings(any()))
                .thenThrow(new IllegalArgumentException("Invalid amount. Amount must be an integer between 1 and 30."));

        mockMvc.perform(post("/api/savings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 50,
                                  "bucketLabel": "21-30"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid amount. Amount must be an integer between 1 and 30."));
    }

    @Test
    void addSavings_malformedJson_returns400JsonError() throws Exception {
        mockMvc.perform(post("/api/savings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"amount\": \"abc\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getTotal_returnsTotalJson() throws Exception {
        when(savingsService.getTotalSavings()).thenReturn(0L);

        mockMvc.perform(get("/api/savings/total"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void getHistory_withoutFilter_returnsListNewestFirst() throws Exception {
        SavingsEntryResponse entry = new SavingsEntryResponse(
                1L, 17, "11-20", LocalDate.of(2026, 12, 27), LocalDateTime.of(2026, 12, 27, 11, 45)
        );
        when(savingsService.getAllHistory()).thenReturn(List.of(entry));

        mockMvc.perform(get("/api/savings/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].amount").value(17))
                .andExpect(jsonPath("$[0].bucketLabel").value("11-20"))
                .andExpect(jsonPath("$[0].savedDate").value("2026-12-27"));
    }

    @Test
    void getHistory_withDateFilter_returnsFilteredList() throws Exception {
        when(savingsService.getHistoryByDateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 27)))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/savings/history")
                        .param("from", "2026-12-01")
                        .param("to", "2026-12-27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getHistory_invalidDateFormat_returns400JsonError() throws Exception {
        mockMvc.perform(get("/api/savings/history")
                        .param("from", "invalid-date")
                        .param("to", "2026-12-27"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getTotal_databaseError_returns500JsonError() throws Exception {
        when(savingsService.getTotalSavings()).thenThrow(new DataRetrievalFailureException("DB down"));

        mockMvc.perform(get("/api/savings/total"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Database Error"));
    }

    @Test
    void exportSavings_returnsXlsxWithAttachmentHeader() throws Exception {
        byte[] sampleBytes = new byte[]{80, 75, 3, 4};
        when(savingsService.exportSavingsToExcel(null, null)).thenReturn(sampleBytes);

        mockMvc.perform(get("/api/savings/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"savings_log.xlsx\""))
                .andExpect(content().bytes(sampleBytes));
    }

    @Test
    void deleteSavings_existingId_returns200AndUpdatedTotal() throws Exception {
        when(savingsService.deleteSavings(5L))
                .thenReturn(new DeleteSavingsResponse(true, "Savings entry deleted successfully", 5L, 17, 33L));

        mockMvc.perform(delete("/api/savings/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.deletedId").value(5))
                .andExpect(jsonPath("$.deletedAmount").value(17))
                .andExpect(jsonPath("$.total").value(33));
    }

    @Test
    void deleteSavings_missingId_returns404JsonError() throws Exception {
        when(savingsService.deleteSavings(999L))
                .thenThrow(new NoSuchElementException("Savings entry with ID 999 not found."));

        mockMvc.perform(delete("/api/savings/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }
}
