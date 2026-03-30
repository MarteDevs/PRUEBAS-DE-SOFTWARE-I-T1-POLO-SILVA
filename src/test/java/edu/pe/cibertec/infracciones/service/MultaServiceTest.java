package edu.pe.cibertec.infracciones.service;

import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.model.Infractor;
import edu.pe.cibertec.infracciones.model.Multa;
import edu.pe.cibertec.infracciones.repository.MultaRepository;
import edu.pe.cibertec.infracciones.service.impl.MultaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Pregunta 2 — TDD: actualizarEstados()
 *
 * Regla de negocio: las multas con estado PENDIENTE cuya fechaVencimiento
 * sea anterior a hoy deben cambiar a estado VENCIDA y guardarse.
 */
@ExtendWith(MockitoExtension.class)
class MultaServiceTest {

    @Mock
    private MultaRepository multaRepository;

    @Mock
    private edu.pe.cibertec.infracciones.repository.InfractorRepository infractorRepository;
    @Mock
    private edu.pe.cibertec.infracciones.repository.VehiculoRepository vehiculoRepository;
    @Mock
    private edu.pe.cibertec.infracciones.repository.TipoInfraccionRepository tipoInfraccionRepository;

    @InjectMocks
    private MultaServiceImpl multaService;

    private Infractor infractor;

    @BeforeEach
    void setUp() {
        infractor = new Infractor();
        infractor.setId(1L);
        infractor.setNombre("Ana");
        infractor.setApellido("García");
    }

    @Test
    @DisplayName("Multa PENDIENTE con fechaVencimiento pasada cambia a VENCIDA")
    void actualizarEstados_debeMarcarComoVencida_multaPendienteExpirada() {
        // Arrange: multa vencida hace tiempo
        Multa multaVencida = new Multa();
        multaVencida.setId(10L);
        multaVencida.setCodigo("MUL-0001");
        multaVencida.setMonto(250.0);
        multaVencida.setFechaEmision(LocalDate.now().minusDays(60));
        multaVencida.setFechaVencimiento(LocalDate.of(2026, 1, 1)); // ya pasó
        multaVencida.setEstado(EstadoMulta.PENDIENTE);
        multaVencida.setInfractor(infractor);

        when(multaRepository.findByEstadoAndFechaVencimientoBefore(
                eq(EstadoMulta.PENDIENTE), any(LocalDate.class)))
                .thenReturn(List.of(multaVencida));

        multaService.actualizarEstados();

        assertEquals(EstadoMulta.VENCIDA, multaVencida.getEstado(), "La multa expirada debe tener estado VENCIDA");
        verify(multaRepository, times(1)).save(multaVencida);
    }

    @Test
    @DisplayName("Multa PENDIENTE con fechaVencimiento futura NO cambia a VENCIDA")
    void actualizarEstados_noDebeModificar_multaPendienteVigente() {

        when(multaRepository.findByEstadoAndFechaVencimientoBefore(eq(EstadoMulta.PENDIENTE),
                any(LocalDate.class))).thenReturn(List.of());

        Multa multaVigente = new Multa();
        multaVigente.setId(20L);
        multaVigente.setCodigo("MUL-0002");
        multaVigente.setMonto(150.0);

        multaVigente.setFechaVencimiento(LocalDate.now().plusDays(5));
        multaVigente.setEstado(EstadoMulta.PENDIENTE);

        multaService.actualizarEstados();

        assertEquals(EstadoMulta.PENDIENTE, multaVigente.getEstado(), "La multa vigente NO debe cambiar de estado");
        verify(multaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Cuando hay múltiples multas vencidas, todas se actualizan a VENCIDA")
    void actualizarEstados_debeActualizarVariasMultasVencidas() {
        Multa m1 = crearMultaPendienteVencida("MUL-A", LocalDate.now().minusDays(10));
        Multa m2 = crearMultaPendienteVencida("MUL-B", LocalDate.now().minusDays(5));
        Multa m3 = crearMultaPendienteVencida("MUL-C", LocalDate.now().minusDays(1));

        when(multaRepository.findByEstadoAndFechaVencimientoBefore(eq(EstadoMulta.PENDIENTE),
                any(LocalDate.class))).thenReturn(List.of(m1, m2, m3));
        multaService.actualizarEstados();

        assertEquals(EstadoMulta.VENCIDA, m1.getEstado());
        assertEquals(EstadoMulta.VENCIDA, m2.getEstado());
        assertEquals(EstadoMulta.VENCIDA, m3.getEstado());
        verify(multaRepository, times(3)).save(any(Multa.class));
    }


    private Multa crearMultaPendienteVencida(String codigo, LocalDate fechaVencimiento) {
        Multa m = new Multa();
        m.setCodigo(codigo);
        m.setMonto(100.0);
        m.setFechaEmision(fechaVencimiento.minusDays(30));
        m.setFechaVencimiento(fechaVencimiento);
        m.setEstado(EstadoMulta.PENDIENTE);
        m.setInfractor(infractor);
        return m;
    }
}
