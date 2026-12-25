package emi.booking;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class PriceCalculatorTest {
@ParameterizedTest
    @CsvSource({"100,6,600", "100,7,630", "100,8,720"})
    void shouldCalculateTotal(int rate, int nights, int expected) {
        // Arrange
        PriceCalculator calculator = new PriceCalculator();
        // Act
        int result = calculator.total(rate, nights);
        // Assert
        assertEquals(expected, result);
    }

    @ParameterizedTest
    @CsvSource({"101,7,636"})
    void shouldTruncateDiscountedTotal(int rate, int nights, int expected) {
        // Arrange
        PriceCalculator calculator = new PriceCalculator();
        // Act
        int result = calculator.total(rate, nights);
        // Assert
        assertEquals(expected, result);
    }

    @ParameterizedTest
    @CsvSource({"0,3", "-1,3", "100,0", "100,-1"})
    void shouldRejectInvalidInputs(int rate, int nights) {
        // Arrange
        PriceCalculator calculator = new PriceCalculator();
        // Act + Assert
        assertThrows(IllegalArgumentException.class, () -> calculator.total(rate, nights));
    }

    // Règle 5 : durée maximale de 30 nuits (valeurs limites 29, 30 acceptées)
    @ParameterizedTest(name = "{0} x {1} nuits = {2}")
    @CsvSource({"100,29,2610", "100,30,2700"})
    void shouldAcceptStayUpToThirtyNights(int rate, int nights, int expected) {
        // Arrange
        PriceCalculator calculator = new PriceCalculator();
        // Act
        int result = calculator.total(rate, nights);
        // Assert
        assertEquals(expected, result);
    }

    // Règle 5 : au-delà de 30 nuits (31, 32) -> IllegalArgumentException
    @ParameterizedTest(name = "{0} nuits -> Maximum stay exceeded")
    @CsvSource({"31", "32"})
    void shouldRejectStayLongerThanThirtyNights(int nights) {
        // Arrange
        PriceCalculator calculator = new PriceCalculator();
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> calculator.total(100, nights));
        // Assert
        assertEquals("Maximum stay exceeded", ex.getMessage());
    }
}
