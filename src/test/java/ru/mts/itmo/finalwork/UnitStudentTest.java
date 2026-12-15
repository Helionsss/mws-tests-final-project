package ru.mts.itmo.finalwork;

import static org.mockito.Mockito.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("unit")
class UnitStudentTest {
    @Test
    void UT01_oneItemPrice() {
        assertEquals(1000, OrderService.totalRub(1));
    }

    @Test
    @Tag("smoke")
    void UT02_discountBoundary() {
        assertAll(
            () -> assertEquals(2000, OrderService.totalRub(2)),
            () -> assertEquals(2700, OrderService.totalRub(3)),
            () -> assertEquals(3600, OrderService.totalRub(4)),
            () -> assertEquals(4500, OrderService.totalRub(5))
        );
    }

    @Test
    void UT03_invalidQuantityDoesNotWrite() {
        OrderRepository repository = mock(OrderRepository.class);
        OrderService service = new OrderService(repository);
        assertThrows(IllegalArgumentException.class, () -> service.create("alice", "Книга", 0));
        verifyNoInteractions(repository);
    }
}
