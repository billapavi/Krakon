package com.example.krakon.dto;

/**
 * Result for a single grid level in a grid strategy backtest.
 *
 * @param levelIndex    zero-based index of this grid level
 * @param lowerBound    lower price boundary of this grid level
 * @param upperBound    upper price boundary of this grid level
 * @param entryCount    number of times price entered this level (oscillation count)
 * @param candlesInLevel number of candles whose close price fell within this level
 */
public record GridLevelResult(
        int levelIndex,
        double lowerBound,
        double upperBound,
        int entryCount,
        int candlesInLevel
) {}
