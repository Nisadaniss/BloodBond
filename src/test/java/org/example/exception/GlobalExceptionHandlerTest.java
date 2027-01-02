package org.example.exception;

import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class GlobalExceptionHandlerTest {

    @Test
    @DisplayName("Hata mesajı yanıt gövdesi olur")
    void handle_whenHataGeldi_mesajDoner() {
        assertEquals("Stok yetersiz",
                new GlobalExceptionHandler().handle(new IllegalArgumentException("Stok yetersiz")));
    }
}
