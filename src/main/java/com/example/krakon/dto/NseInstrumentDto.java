package com.example.krakon.dto;

import com.upstox.api.InstrumentData;

public record NseInstrumentDto(
        String instrumentKey,
        String tradingSymbol,
        String name,
        String shortName,
        String isin,
        String exchange,
        String segment,
        String instrumentType,
        Double tickSize,
        Long lotSize
) {
    public static NseInstrumentDto from(InstrumentData d) {
        return new NseInstrumentDto(
                d.getInstrumentKey(),
                d.getTradingSymbol(),
                d.getName(),
                d.getShortName(),
                d.getIsin(),
                d.getExchange(),
                d.getSegment(),
                d.getInstrumentType(),
                d.getTickSize(),
                d.getLotSize()
        );
    }
}
