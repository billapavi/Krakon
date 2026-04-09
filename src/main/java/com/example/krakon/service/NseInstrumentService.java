package com.example.krakon.service;

import com.example.krakon.dto.NseInstrumentDto;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.upstox.ApiClient;
import com.upstox.ApiException;
import com.upstox.api.InstrumentData;
import com.upstox.api.SearchInstrumentResponse;
import io.swagger.client.api.InstrumentsApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.lang.reflect.Type;
import java.util.List;

/**
 * Fetches NSE equity instruments from Upstox.
 *
 * Instrument key format: "NSE_EQ|<ISIN>"  e.g. "NSE_EQ|INE669E01016"
 */
@Slf4j
@Service
public class NseInstrumentService {

    private static final String EXCHANGE        = "NSE";
    private static final String INSTRUMENT_TYPE = "EQ";
    private static final int    PAGE_SIZE       = 1;

    private final InstrumentsApi instrumentsApi;
    private final Gson           gson               = new Gson();
    private final Type           instrumentListType = new TypeToken<List<InstrumentData>>() {}.getType();

    public NseInstrumentService(ApiClient upstoxApiClient) {
        this.instrumentsApi = new InstrumentsApi(upstoxApiClient);
    }

    /**
     * Search NSE equity instruments by trading symbol or name, e.g. "IDEA", "RELIANCE".
     * Fetches only the first page (page size = 1) — enough for name resolution.
     */
    public List<NseInstrumentDto> searchNseInstruments(String query) {
        return fetchPage(query, 1).stream()
                .map(NseInstrumentDto::from)
                .toList();
    }

    /**
     * Returns the first page of all NSE equity instruments.
     * Note: full bulk fetch is not supported due to Upstox page-size limit of 1.
     */
    public List<NseInstrumentDto> getAllNseEquityInstruments() {
        return fetchPage(null, 1).stream()
                .map(NseInstrumentDto::from)
                .toList();
    }

    // ── Private ────────────────────────────────────────────────────────────────

    private List<InstrumentData> fetchPage(String query, int pageNumber) {
        try {
            SearchInstrumentResponse response = instrumentsApi.searchInstrument(
                    query, EXCHANGE, null, INSTRUMENT_TYPE,
                    null, null, pageNumber, PAGE_SIZE);

            if (response.getData() == null) return List.of();

            String json = gson.toJson(response.getData());
            List<InstrumentData> instruments = gson.fromJson(json, instrumentListType);
            return instruments != null ? instruments : List.of();

        } catch (ApiException e) {
            log.error("Instrument search page {} failed: HTTP {}", pageNumber, e.getCode());
            if (e.getCode() == 401) {
                throw new RuntimeException(
                    "Upstox token expired (HTTP 401). " +
                    "Update without restarting: PUT /api/v1/token {\"accessToken\":\"<new_token>\"}", e);
            }
            throw new RuntimeException("Upstox API error (HTTP " + e.getCode() + "): " + e.getMessage(), e);
        }
    }
}
