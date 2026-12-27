package com.example.savingmoney.controller;

import com.example.savingmoney.dto.AddSavingsRequest;
import com.example.savingmoney.dto.AddSavingsResponse;
import com.example.savingmoney.dto.DeleteSavingsResponse;
import com.example.savingmoney.dto.SavingsEntryResponse;
import com.example.savingmoney.dto.TotalSavingsResponse;
import com.example.savingmoney.service.SavingsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/savings")
public class SavingsController {

    private final SavingsService savingsService;

    public SavingsController(SavingsService savingsService) {
        this.savingsService = savingsService;
    }

    @PostMapping
    public ResponseEntity<AddSavingsResponse> addSavings(@RequestBody AddSavingsRequest request) {
        AddSavingsResponse response = savingsService.addSavings(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/total")
    public ResponseEntity<TotalSavingsResponse> getTotalSavings() {
        Long total = savingsService.getTotalSavings();
        return ResponseEntity.ok(new TotalSavingsResponse(total));
    }

    @GetMapping("/history")
    public ResponseEntity<List<SavingsEntryResponse>> getHistory(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        if (from == null && to == null) {
            return ResponseEntity.ok(savingsService.getAllHistory());
        }
        return ResponseEntity.ok(savingsService.getHistoryByDateRange(from, to));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportSavings(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        byte[] excelBytes = savingsService.exportSavingsToExcel(from, to);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        ));
        headers.setContentDisposition(
                ContentDisposition.attachment().filename("savings_log.xlsx").build()
        );
        headers.setCacheControl(CacheControl.noStore());
        headers.setContentLength(excelBytes.length);

        return new ResponseEntity<>(excelBytes, headers, HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<DeleteSavingsResponse> deleteSavings(@PathVariable Long id) {
        DeleteSavingsResponse response = savingsService.deleteSavings(id);
        return ResponseEntity.ok(response);
    }
}
