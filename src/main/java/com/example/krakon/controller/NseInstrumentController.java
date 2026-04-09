package com.example.krakon.controller;

import com.example.krakon.dto.NseInstrumentDto;
import com.example.krakon.service.NseInstrumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/upstox/instruments")
@RequiredArgsConstructor
public class NseInstrumentController {

    private final NseInstrumentService nseInstrumentService;

    /**
     * Get all NSE equity instruments with their instrument keys.
     * GET /api/v1/upstox/instruments/nse
     */
    @GetMapping("/nse")
    public ResponseEntity<List<NseInstrumentDto>> getAllNseInstruments() {
        return ResponseEntity.ok(nseInstrumentService.getAllNseEquityInstruments());
    }

    /**
     * Search NSE equity instruments by name or symbol.
     * GET /api/v1/upstox/instruments/nse/search?query=RELIANCE
     */
    @GetMapping("/nse/search")
    public ResponseEntity<List<NseInstrumentDto>> searchNseInstruments(
            @RequestParam String query) {
        return ResponseEntity.ok(nseInstrumentService.searchNseInstruments(query));
    }
}
