package emi.booking;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingServiceTest {

    @Test
    void shouldQuoteExistingRoom() {
        // Arrange
        RoomRepository repository = mock(RoomRepository.class);
        when(repository.findNightlyRate(42L)).thenReturn(Optional.of(100));
        BookingService service = new BookingService(repository, new PriceCalculator());
        // Act
        int result = service.quote(42L, 7);
        // Assert
        assertEquals(630, result);
        verify(repository).findNightlyRate(42L);
    }

    @Test
    void shouldThrowWhenRoomDoesNotExist() {
        // Arrange
        RoomRepository repository = mock(RoomRepository.class);
        when(repository.findNightlyRate(99L)).thenReturn(Optional.empty());
        BookingService service = new BookingService(repository, new PriceCalculator());
        // Act + Assert
        assertThrows(NoSuchElementException.class, () -> service.quote(99L, 3));
        verify(repository).findNightlyRate(99L);
    }

    @Test
    void shouldThrowWhenRepositoryIsUnavailable() {
        // Arrange
        RoomRepository repository = mock(RoomRepository.class);
        when(repository.findNightlyRate(42L))
                .thenThrow(new IllegalStateException("Database unavailable"));
        BookingService service = new BookingService(repository, new PriceCalculator());
        // Act
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.quote(42L, 7));
        // Assert
        assertEquals("Service de réservation indisponible", ex.getMessage());
        verify(repository).findNightlyRate(42L);
    }
}
