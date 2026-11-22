package ua.edu.nupp.kpp.server;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PriorityCalculatorTest {

    @Test
    @DisplayName("Розрахунок зваженого індексу пріоритету для стандартних значень")
    void shouldCalculateWeightedPriorityIndexCorrectly() {
        // Arrange
        int urgency = 80;
        int impact = 60;
        int criticality = 100;

        // Act
        double result = PriorityCalculator.calculate(urgency, impact, criticality);

        // Assert: 0.40*80 + 0.35*60 + 0.25*100 = 32 + 21 + 25 = 78.0
        assertEquals(78.0, result, 0.001);
    }

    @Test
    @DisplayName("Розрахунок індексу пріоритету з дробовим результатом")
    void shouldCalculateDecimalPriorityIndexWithRounding() {
        // Arrange
        int urgency = 75;
        int impact = 85;
        int criticality = 90;

        // Act
        double result = PriorityCalculator.calculate(urgency, impact, criticality);

        // Assert: 0.40*75 + 0.35*85 + 0.25*90 = 30.0 + 29.75 + 22.5 = 82.25
        assertEquals(82.25, result, 0.001);
    }

    @Test
    @DisplayName("Граничні значення: мінімум (0, 0, 0) та максимум (100, 100, 100)")
    void shouldCalculateBoundaryZeroAndMaxValues() {
        // Arrange & Act
        double minResult = PriorityCalculator.calculate(0, 0, 0);
        double maxResult = PriorityCalculator.calculate(100, 100, 100);

        // Assert
        assertEquals(0.0, minResult, 0.001);
        assertEquals(100.0, maxResult, 0.001);
    }

    @Test
    @DisplayName("Відхилення від'ємного значення терміновості (urgency < 0)")
    void shouldThrowExceptionWhenUrgencyIsNegative() {
        // Arrange
        int invalidUrgency = -1;

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                PriorityCalculator.calculate(invalidUrgency, 50, 50)
        );
    }

    @Test
    @DisplayName("Відхилення значення впливу більшого за 100 (impact > 100)")
    void shouldThrowExceptionWhenImpactExceedsHundred() {
        // Arrange
        int invalidImpact = 101;

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                PriorityCalculator.calculate(50, invalidImpact, 50)
        );
    }

    @Test
    @DisplayName("Відхилення критичності обладнання поза межами 0..100")
    void shouldThrowExceptionWhenCriticalityIsOutOfRange() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                PriorityCalculator.calculate(50, 50, -5)
        );
        assertThrows(IllegalArgumentException.class, () ->
                PriorityCalculator.calculate(50, 50, 120)
        );
    }
}