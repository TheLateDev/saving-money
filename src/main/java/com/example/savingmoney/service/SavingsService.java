package com.example.savingmoney.service;

import com.example.savingmoney.dto.AddSavingsRequest;
import com.example.savingmoney.dto.AddSavingsResponse;
import com.example.savingmoney.dto.DeleteSavingsResponse;
import com.example.savingmoney.dto.SavingsEntryResponse;
import com.example.savingmoney.model.SavingsEntry;
import com.example.savingmoney.repository.SavingsRepository;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

@Service
public class SavingsService {

    public static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");

    private static final String BUCKET_1_10 = "1-10";
    private static final String BUCKET_11_20 = "11-20";
    private static final String BUCKET_21_30 = "21-30";
    private static final Set<String> VALID_BUCKETS = Set.of(BUCKET_1_10, BUCKET_11_20, BUCKET_21_30);

    private final SavingsRepository savingsRepository;

    public SavingsService(SavingsRepository savingsRepository) {
        this.savingsRepository = savingsRepository;
    }

    @Transactional
    public AddSavingsResponse addSavings(AddSavingsRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required.");
        }

        Integer amount = request.getAmount();
        if (amount == null || amount < 1 || amount > 30) {
            throw new IllegalArgumentException("Invalid amount. Amount must be an integer between 1 and 30.");
        }

        String rawBucket = request.getBucketLabel();
        if (rawBucket == null || rawBucket.isBlank()) {
            throw new IllegalArgumentException("bucketLabel is required. Allowed values are: 1-10, 11-20, 21-30.");
        }

        String bucketLabel = rawBucket.trim();
        if (!VALID_BUCKETS.contains(bucketLabel)) {
            throw new IllegalArgumentException("Invalid bucketLabel '" + bucketLabel + "'. Allowed values are: 1-10, 11-20, 21-30.");
        }

        String expectedBucket = resolveBucketForAmount(amount);
        if (!expectedBucket.equals(bucketLabel)) {
            throw new IllegalArgumentException(
                    "Bucket label '" + bucketLabel + "' does not match amount " + amount + ". Expected '" + expectedBucket + "'."
            );
        }

        LocalDate todayIndia = LocalDate.now(INDIA_ZONE);
        SavingsEntry entry = new SavingsEntry(amount, bucketLabel, todayIndia);
        savingsRepository.save(entry);

        Long total = getTotalSavings();
        return new AddSavingsResponse(true, "Savings added successfully", amount, total);
    }

    @Transactional
    public DeleteSavingsResponse deleteSavings(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid savings entry ID.");
        }

        SavingsEntry entry = savingsRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Savings entry with ID " + id + " not found."));

        Integer deletedAmount = entry.getAmount();
        savingsRepository.delete(entry);
        savingsRepository.flush();

        Long total = getTotalSavings();
        return new DeleteSavingsResponse(true, "Savings entry deleted successfully", id, deletedAmount, total);
    }

    @Transactional(readOnly = true)
    public Long getTotalSavings() {
        Long total = savingsRepository.getTotalSavings();
        return total != null ? total : 0L;
    }

    @Transactional(readOnly = true)
    public List<SavingsEntryResponse> getAllHistory() {
        return savingsRepository.findAllByOrderBySavedDateDescCreatedAtDescIdDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SavingsEntryResponse> getHistoryByDateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Both 'from' and 'to' dates must be provided together.");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Invalid date range: 'from' date (" + from + ") cannot be after 'to' date (" + to + ").");
        }
        return savingsRepository.findBySavedDateBetweenOrderBySavedDateDescCreatedAtDescIdDesc(from, to)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] exportSavingsToExcel(LocalDate from, LocalDate to) {
        List<SavingsEntryResponse> entries = (from == null && to == null)
                ? getAllHistory()
                : getHistoryByDateRange(from, to);

        long totalSavings = (from == null && to == null)
                ? getTotalSavings()
                : entries.stream().mapToLong(SavingsEntryResponse::getAmount).sum();

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Savings Log");
            DataFormat dataFormat = workbook.createDataFormat();

            // Bold header style
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setFontHeightInPoints((short) 11);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            // Data cell styles
            CellStyle idStyle = workbook.createCellStyle();
            idStyle.setAlignment(HorizontalAlignment.CENTER);

            CellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(dataFormat.getFormat("yyyy-mm-dd"));
            dateStyle.setAlignment(HorizontalAlignment.CENTER);

            CellStyle bucketStyle = workbook.createCellStyle();
            bucketStyle.setAlignment(HorizontalAlignment.CENTER);

            CellStyle amountStyle = workbook.createCellStyle();
            amountStyle.setDataFormat(dataFormat.getFormat("\"₹\"#,##0"));
            amountStyle.setAlignment(HorizontalAlignment.RIGHT);

            // Bold total row styles
            Font totalFont = workbook.createFont();
            totalFont.setBold(true);
            totalFont.setFontHeightInPoints((short) 11);

            CellStyle totalLabelStyle = workbook.createCellStyle();
            totalLabelStyle.setFont(totalFont);
            totalLabelStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            totalLabelStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            totalLabelStyle.setBorderTop(BorderStyle.THIN);
            totalLabelStyle.setBorderBottom(BorderStyle.DOUBLE);
            totalLabelStyle.setAlignment(HorizontalAlignment.RIGHT);

            CellStyle totalAmountStyle = workbook.createCellStyle();
            totalAmountStyle.setFont(totalFont);
            totalAmountStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            totalAmountStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            totalAmountStyle.setBorderTop(BorderStyle.THIN);
            totalAmountStyle.setBorderBottom(BorderStyle.DOUBLE);
            totalAmountStyle.setDataFormat(dataFormat.getFormat("\"₹\"#,##0"));
            totalAmountStyle.setAlignment(HorizontalAlignment.RIGHT);

            // Header row
            String[] headers = {"ID", "Date", "Bucket", "Amount"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Data rows (newest first)
            int rowIndex = 1;
            for (SavingsEntryResponse entry : entries) {
                Row row = sheet.createRow(rowIndex++);

                Cell idCell = row.createCell(0);
                idCell.setCellValue(entry.getId() != null ? entry.getId() : 0L);
                idCell.setCellStyle(idStyle);

                Cell dateCell = row.createCell(1);
                if (entry.getSavedDate() != null) {
                    dateCell.setCellValue(Date.valueOf(entry.getSavedDate()));
                }
                dateCell.setCellStyle(dateStyle);

                Cell bucketCell = row.createCell(2);
                bucketCell.setCellValue(entry.getBucketLabel() != null ? entry.getBucketLabel() : "");
                bucketCell.setCellStyle(bucketStyle);

                Cell amountCell = row.createCell(3);
                amountCell.setCellValue(entry.getAmount() != null ? entry.getAmount() : 0);
                amountCell.setCellStyle(amountStyle);
            }

            // Total row
            Row totalRow = sheet.createRow(rowIndex);
            for (int i = 0; i < 3; i++) {
                Cell labelCell = totalRow.createCell(i);
                labelCell.setCellStyle(totalLabelStyle);
            }
            totalRow.getCell(0).setCellValue("TOTAL SAVINGS");
            sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex, 0, 2));

            Cell totalAmountCell = totalRow.createCell(3);
            totalAmountCell.setCellValue(totalSavings);
            totalAmountCell.setCellStyle(totalAmountStyle);

            // Proper column widths (safe across headless environments without font metrics)
            sheet.setColumnWidth(0, 12 * 256);
            sheet.setColumnWidth(1, 16 * 256);
            sheet.setColumnWidth(2, 14 * 256);
            sheet.setColumnWidth(3, 16 * 256);

            sheet.createFreezePane(0, 1);

            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to generate Excel workbook.", ex);
        }
    }

    private String resolveBucketForAmount(int amount) {
        if (amount <= 10) {
            return BUCKET_1_10;
        } else if (amount <= 20) {
            return BUCKET_11_20;
        } else {
            return BUCKET_21_30;
        }
    }

    private SavingsEntryResponse toResponse(SavingsEntry entry) {
        return new SavingsEntryResponse(
                entry.getId(),
                entry.getAmount(),
                entry.getBucketLabel(),
                entry.getSavedDate(),
                entry.getCreatedAt()
        );
    }
}
