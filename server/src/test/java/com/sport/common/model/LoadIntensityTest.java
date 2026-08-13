package com.sport.common.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для enum LoadIntensity и расчёта нагрузки.
 */
class LoadIntensityTest {

    @Test
    void coefficients_shouldMatchSpecification() {
        assertEquals(1.0, LoadIntensity.LOW.getCoefficient(), 0.0001);
        assertEquals(1.5, LoadIntensity.MEDIUM.getCoefficient(), 0.0001);
        assertEquals(2.0, LoadIntensity.HIGH.getCoefficient(), 0.0001);
    }

    @Test
    void fromDb_shouldParseValidValues() {
        assertEquals(LoadIntensity.LOW, LoadIntensity.fromDb("low"));
        assertEquals(LoadIntensity.MEDIUM, LoadIntensity.fromDb("medium"));
        assertEquals(LoadIntensity.HIGH, LoadIntensity.fromDb("high"));
    }

    @Test
    void fromDb_shouldBeCaseInsensitive() {
        assertEquals(LoadIntensity.HIGH, LoadIntensity.fromDb("HIGH"));
        assertEquals(LoadIntensity.MEDIUM, LoadIntensity.fromDb("Medium"));
    }

    @Test
    void fromDb_shouldThrowOnInvalidValue() {
        assertThrows(IllegalArgumentException.class, () -> LoadIntensity.fromDb("extreme"));
    }

    @Test
    void load_shouldCalculateValueAsDurationTimesCoefficient() {
        // 60 минут × 1.5 = 90.0
        Load load = new Load(1, 1, 60, LoadIntensity.MEDIUM);
        assertEquals(0, new BigDecimal("90.0").compareTo(load.getLoadValue()));
    }

    @Test
    void load_lowIntensityCalculation() {
        // 90 минут × 1.0 = 90.0
        Load load = new Load(1, 1, 90, LoadIntensity.LOW);
        assertEquals(0, new BigDecimal("90.0").compareTo(load.getLoadValue()));
    }

    @Test
    void load_highIntensityCalculation() {
        // 45 минут × 2.0 = 90.0
        Load load = new Load(1, 1, 45, LoadIntensity.HIGH);
        assertEquals(0, new BigDecimal("90.0").compareTo(load.getLoadValue()));
    }
}
