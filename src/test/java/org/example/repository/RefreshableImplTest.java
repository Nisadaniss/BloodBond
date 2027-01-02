package org.example.repository;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@Tag("mockito")
@ExtendWith(MockitoExtension.class)
class RefreshableImplTest {
    @Mock EntityManager entityManager;
    @InjectMocks RefreshableImpl<Object> repository;

    @Test
    @DisplayName("Yenileme isteği EntityManager'a iletilir")
    void refresh_whenCagrilir_entityManagerYeniler() {
        Object entity = new Object();

        repository.refresh(entity);

        verify(entityManager).refresh(entity);
    }
}
