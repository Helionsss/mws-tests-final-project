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
}
