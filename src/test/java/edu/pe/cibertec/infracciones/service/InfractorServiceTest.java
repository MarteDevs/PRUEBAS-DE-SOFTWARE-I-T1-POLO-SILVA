package edu.pe.cibertec.infracciones.service;

import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.model.Infractor;
import edu.pe.cibertec.infracciones.model.Multa;
import edu.pe.cibertec.infracciones.repository.InfractorRepository;
import edu.pe.cibertec.infracciones.repository.MultaRepository;
import edu.pe.cibertec.infracciones.service.impl.InfractorServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Pregunta 1 — TDD: verificarBloqueo()
 * Regla de negocio: si el infractor tiene 3 o más multas con estado VENCIDA,
 * su campo `bloqueado` debe cambiar a true y persistirse.
 */
@ExtendWith(MockitoExtension.class)
class InfractorServiceTest {

    @Mock
    private InfractorRepository infractorRepository;

    @Mock
    private MultaRepository multaRepository;

    @InjectMocks
    private InfractorServiceImpl infractorService;

    private Infractor infractor;

    @BeforeEach
    void setUp() {
        infractor = new Infractor();
        infractor.setId(1L);
        infractor.setDni("12345678");
        infractor.setNombre("Juan");
        infractor.setApellido("Pérez");
        infractor.setEmail("juan@test.com");
        infractor.setBloqueado(false);
    }

    //
    @Test
    @DisplayName("No bloquea al infractor cuando tiene menos de 3 multas VENCIDAS")
    void verificarBloqueo_noDebeBloquear_cuandoTieneMenosDeTresVencidas() {
        Multa v1 = crearMulta(EstadoMulta.VENCIDA);
        Multa v2 = crearMulta(EstadoMulta.VENCIDA);

        when(infractorRepository.findById(1L)).thenReturn(Optional.of(infractor));
        when(multaRepository.findByInfractor_IdAndEstado(1L, EstadoMulta.VENCIDA)).thenReturn(List.of(v1, v2));

        infractorService.verificarBloqueo(1L);

        assertFalse(infractor.isBloqueado(), "El infractor NO debe quedar bloqueado");
        verify(infractorRepository, never()).save(any());
    }

    @Test
    @DisplayName("Bloquea al infractor cuando tiene exactamente 3 multas VENCIDAS")
    void verificarBloqueo_debeBloquear_cuandoTieneTresVencidas() {
        // Arrange: 3 multas VENCIDAS → supera (o alcanza) el umbral
        Multa v1 = crearMulta(EstadoMulta.VENCIDA);
        Multa v2 = crearMulta(EstadoMulta.VENCIDA);
        Multa v3 = crearMulta(EstadoMulta.VENCIDA);

        when(infractorRepository.findById(1L)).thenReturn(Optional.of(infractor));
        when(multaRepository.findByInfractor_IdAndEstado(1L, EstadoMulta.VENCIDA)).thenReturn(List.of(v1, v2, v3));

        infractorService.verificarBloqueo(1L);

        assertTrue(infractor.isBloqueado(), "El infractor DEBE quedar bloqueado");
        verify(infractorRepository, times(1)).save(infractor);
    }

    @Test
    @DisplayName("Bloquea al infractor cuando tiene más de 3 multas VENCIDAS")
    void verificarBloqueo_debeBloquear_cuandoTieneMasDeTresVencidas() {
        List<Multa> vencidas = List.of(
                crearMulta(EstadoMulta.VENCIDA),
                crearMulta(EstadoMulta.VENCIDA),
                crearMulta(EstadoMulta.VENCIDA),
                crearMulta(EstadoMulta.VENCIDA),
                crearMulta(EstadoMulta.VENCIDA)
        );

        when(infractorRepository.findById(1L)).thenReturn(Optional.of(infractor));
        when(multaRepository.findByInfractor_IdAndEstado(1L, EstadoMulta.VENCIDA)).thenReturn(vencidas);

        infractorService.verificarBloqueo(1L);

        assertTrue(infractor.isBloqueado());
        verify(infractorRepository, times(1)).save(infractor);
    }

    private Multa crearMulta(EstadoMulta estado) {
        Multa m = new Multa();
        m.setEstado(estado);
        m.setInfractor(infractor);
        return m;
    }
}
