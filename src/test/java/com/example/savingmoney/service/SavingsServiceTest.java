package com.example.savingmoney.service;

import com.example.savingmoney.dto.AddSavingsRequest;
import com.example.savingmoney.dto.AddSavingsResponse;
import com.example.savingmoney.dto.DeleteSavingsResponse;
import com.example.savingmoney.model.SavingsEntry;
import com.example.savingmoney.repository.SavingsRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SavingsServiceTest {

    @Mock
    private SavingsRepository savingsRepository;

    private SavingsService savingsService;

    @BeforeEach
    void setUp() {
        savingsService = new SavingsService(savingsRepository);
    }

    @Test
    void addSavings_validEntry_savesWithIndiaDateAndReturnsTotal() {
        when(savingsRepository.save(any(SavingsEntry.class))).thenAnswer(inv -> inv.getArgument(0));
        when(savingsRepository.getTotalSavings()).thenReturn(17L);

        AddSavingsResponse response = savingsService.addSavings(new AddSavingsRequest(17, "11-20"));

        assertTrue(response.isSuccess());
        assertEquals("Savings added successfully", response.getMessage());
        assertEquals(17, response.getAmount());
        assertEquals(17L, response.getTotal());

        ArgumentCaptor<SavingsEntry> captor = ArgumentCaptor.forClass(SavingsEntry.class);
        verify(savingsRepository).save(captor.capture());
        assertEquals(17, captor.getValue().getAmount());
        assertEquals("11-20", captor.getValue().getBucketLabel());
        assertEquals(LocalDate.now(SavingsService.INDIA_ZONE), captor.getValue().getSavedDate());
    }

    @Test
    void addSavings_boundaryAmounts_matchBuckets() {
        when(savingsRepository.save(any(SavingsEntry.class))).thenAnswer(inv -> inv.getArgument(0));
        when(savingsRepository.getTotalSavings()).thenReturn(100L);

        assertTrue(savingsService.addSavings(new AddSavingsRequest(1, "1-10")).isSuccess());
        assertTrue(savingsService.addSavings(new AddSavingsRequest(10, "1-10")).isSuccess());
        assertTrue(savingsService.addSavings(new AddSavingsRequest(11, "11-20")).isSuccess());
        assertTrue(savingsService.addSavings(new AddSavingsRequest(20, "11-20")).isSuccess());
        assertTrue(savingsService.addSavings(new AddSavingsRequest(21, "21-30")).isSuccess());
        assertTrue(savingsService.addSavings(new AddSavingsRequest(30, "21-30")).isSuccess());
    }

    @Test
    void addSavings_invalidAmounts_throwIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> savingsService.addSavings(new AddSavingsRequest(null, "1-10")));
        assertThrows(IllegalArgumentException.class, () -> savingsService.addSavings(new AddSavingsRequest(0, "1-10")));
        assertThrows(IllegalArgumentException.class, () -> savingsService.addSavings(new AddSavingsRequest(-5, "1-10")));
        assertThrows(IllegalArgumentException.class, () -> savingsService.addSavings(new AddSavingsRequest(31, "21-30")));
    }

    @Test
    void addSavings_invalidOrMismatchedBucket_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> savingsService.addSavings(new AddSavingsRequest(10, null)));
        assertThrows(IllegalArgumentException.class, () -> savingsService.addSavings(new AddSavingsRequest(10, "")));
        assertThrows(IllegalArgumentException.class, () -> savingsService.addSavings(new AddSavingsRequest(10, "10-20")));
        assertThrows(IllegalArgumentException.class, () -> savingsService.addSavings(new AddSavingsRequest(17, "1-10")));
        assertThrows(IllegalArgumentException.class, () -> savingsService.addSavings(new AddSavingsRequest(5, "21-30")));
    }

    @Test
    void getTotalSavings_whenNull_returnsZero() {
        when(savingsRepository.getTotalSavings()).thenReturn(null);
        assertEquals(0L, savingsService.getTotalSavings());
    }

    @Test
    void getHistoryByDateRange_invalidRanges_throwIllegalArgument() {
        LocalDate from = LocalDate.of(2026, 12, 27);
        LocalDate to = LocalDate.of(2026, 12, 1);

        assertThrows(IllegalArgumentException.class, () -> savingsService.getHistoryByDateRange(from, to));
        assertThrows(IllegalArgumentException.class, () -> savingsService.getHistoryByDateRange(from, null));
        assertThrows(IllegalArgumentException.class, () -> savingsService.getHistoryByDateRange(null, to));
    }

    @Test
    void getAllHistory_emptyList_returnsEmptyList() {
        when(savingsRepository.findAllByOrderBySavedDateDescCreatedAtDescIdDesc()).thenReturn(List.of());
        assertTrue(savingsService.getAllHistory().isEmpty());
    }

    @Test
    void exportSavingsToExcel_generatesFormattedWorkbookWithTotal() throws Exception {
        SavingsEntry e1 = new SavingsEntry(27, "21-30", LocalDate.of(2026, 12, 27));
        e1.setId(2L);
        SavingsEntry e2 = new SavingsEntry(16, "11-20", LocalDate.of(2026, 12, 26));
        e2.setId(1L);

        when(savingsRepository.findAllByOrderBySavedDateDescCreatedAtDescIdDesc()).thenReturn(List.of(e1, e2));
        when(savingsRepository.getTotalSavings()).thenReturn(43L);

        byte[] bytes = savingsService.exportSavingsToExcel(null, null);
        assertTrue(bytes.length > 0);

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = wb.getSheet("Savings Log");
            Row header = sheet.getRow(0);
            assertEquals("ID", header.getCell(0).getStringCellValue());
            assertEquals("Date", header.getCell(1).getStringCellValue());
            assertEquals("Bucket", header.getCell(2).getStringCellValue());
            assertEquals("Amount", header.getCell(3).getStringCellValue());
            assertTrue(wb.getFontAt(header.getCell(0).getCellStyle().getFontIndex()).getBold());

            Row row1 = sheet.getRow(1);
            assertEquals(2L, (long) row1.getCell(0).getNumericCellValue());
            assertEquals("21-30", row1.getCell(2).getStringCellValue());
            assertEquals(27.0, row1.getCell(3).getNumericCellValue());

            Row row2 = sheet.getRow(2);
            assertEquals(1L, (long) row2.getCell(0).getNumericCellValue());
            assertEquals("11-20", row2.getCell(2).getStringCellValue());
            assertEquals(16.0, row2.getCell(3).getNumericCellValue());

            Row totalRow = sheet.getRow(3);
            assertEquals("TOTAL SAVINGS", totalRow.getCell(0).getStringCellValue());
            assertEquals(43.0, totalRow.getCell(3).getNumericCellValue());
            assertTrue(wb.getFontAt(totalRow.getCell(3).getCellStyle().getFontIndex()).getBold());
        }
    }

    @Test
    void deleteSavings_existingEntry_deletesAndReturnsUpdatedTotal() {
        SavingsEntry entry = new SavingsEntry(17, "11-20", LocalDate.of(2026, 12, 27));
        entry.setId(5L);

        when(savingsRepository.findById(5L)).thenReturn(Optional.of(entry));
        when(savingsRepository.getTotalSavings()).thenReturn(33L);

        DeleteSavingsResponse response = savingsService.deleteSavings(5L);

        assertTrue(response.isSuccess());
        assertEquals(5L, response.getDeletedId());
        assertEquals(17, response.getDeletedAmount());
        assertEquals(33L, response.getTotal());
        verify(savingsRepository).delete(entry);
        verify(savingsRepository).flush();
    }

    @Test
    void deleteSavings_missingOrInvalidId_throwsAppropriateException() {
        when(savingsRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> savingsService.deleteSavings(null));
        assertThrows(IllegalArgumentException.class, () -> savingsService.deleteSavings(0L));
        assertThrows(IllegalArgumentException.class, () -> savingsService.deleteSavings(-3L));
        assertThrows(NoSuchElementException.class, () -> savingsService.deleteSavings(999L));
    }
}
