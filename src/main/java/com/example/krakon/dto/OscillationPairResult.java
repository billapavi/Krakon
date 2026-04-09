package com.example.krakon.dto;

/**
 * Back-and-forth oscillation count between two bucket zones.
 *
 * Example: { pair: "420-430 <-> 430-440", count: 34 }
 * means price moved between those two zones 34 times in the analysis window.
 */
public record OscillationPairResult(
        String pair,   // e.g. "420-430 <-> 430-440"
        int    count   // number of back-and-forth transitions
) {}
