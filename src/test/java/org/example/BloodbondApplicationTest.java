package org.example;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.mockito.Mockito.mockStatic;

@Tag("mockito")
class BloodbondApplicationTest {

    @Test
    @DisplayName("main uygulamayı başlatır")
    void main_whenCagrilir_uygulamaBaslar() {
        String[] args = {};
        org.junit.jupiter.api.Assertions.assertNotNull(new BloodbondApplication());
        try (MockedStatic<SpringApplication> spring = mockStatic(SpringApplication.class)) {
            BloodbondApplication.main(args);

            spring.verify(() -> SpringApplication.run(BloodbondApplication.class, args));
        }
    }
}
