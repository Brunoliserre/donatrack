package ar.edu.utn.frba.dds.donaciones.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.NecesidadRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;

class DemoDataSeederTest {
    private final DonacionRepository donaciones = mock(DonacionRepository.class);
    private final DonanteRepository donantes = mock(DonanteRepository.class);
    private final EntidadBeneficiariaRepository entidades = mock(EntidadBeneficiariaRepository.class);
    private final NecesidadRepository necesidades = mock(NecesidadRepository.class);
    private final PlatformTransactionManager transacciones = mock(PlatformTransactionManager.class);
    private final DemoDataSeeder seeder = new DemoDataSeeder(donaciones, donantes, entidades, necesidades, transacciones);

    @Test
    @DisplayName("si ya hay donaciones no carga nada")
    void noCargaSiYaHayDonaciones() {
        when(donaciones.count()).thenReturn(3L);

        seeder.run();

        verifyNoInteractions(transacciones);
        verify(donantes, never()).guardar(any());
    }

    @Test
    @DisplayName("si ya hay entidades no carga nada")
    void noCargaSiYaHayEntidades() {
        when(entidades.count()).thenReturn(1L);

        seeder.run();

        verifyNoInteractions(transacciones);
    }

    @Test
    @DisplayName("un fallo al sembrar no impide que el servicio arranque")
    void unFalloNoTumbaElArranque() {
        when(transacciones.getTransaction(any(TransactionDefinition.class))).thenThrow(new IllegalStateException("base caída"));

        assertDoesNotThrow(() -> seeder.run());
    }
}
