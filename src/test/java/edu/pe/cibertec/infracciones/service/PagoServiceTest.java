package edu.pe.cibertec.infracciones.service;

import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.model.Infractor;
import edu.pe.cibertec.infracciones.model.Multa;
import edu.pe.cibertec.infracciones.model.Pago;
import edu.pe.cibertec.infracciones.repository.MultaRepository;
import edu.pe.cibertec.infracciones.repository.PagoRepository;
import edu.pe.cibertec.infracciones.service.impl.PagoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Pregunta 3 — TDD: procesarPago(Long multaId)
 *   - Pago dentro de los primeros 5 días --> descuento del 20 %.
 *
 * Pregunta 4 — TDD avanzado con ArgumentCaptor:
 *   -Multa VENCIDA (fecha vencimiento ya pasó) -->recargo del 15 %.
 *   -Verifica exactamente una llamada a pagoRepository.save() y captura el Pago para validar su contenido.
 */
@ExtendWith(MockitoExtension.class)
class PagoServiceTest {

    @Mock
    private PagoRepository pagoRepository;

    @Mock
    private MultaRepository multaRepository;

    @InjectMocks
    private PagoServiceImpl pagoService;

    private Infractor infractor;

    @BeforeEach
    void setUp() {
        infractor = new Infractor();
        infractor.setId(1L);
        infractor.setNombre("Carlos");
        infractor.setApellido("López");
    }


    @Test
    @DisplayName("Pregunta 3 — Aplica descuento del 20% si el pago es dentro de los primeros 5 días")
    void procesarPago_debeAplicarDescuentoVeintePorciento_dentroDeCincoDias() {
        double montoOriginal = 500.0;
        // Arrange: multa emitida hace 5 días, aún no vencida
        Multa multa = crearMulta(montoOriginal, LocalDate.now(), LocalDate.now().plusDays(30));
        when(multaRepository.findById(1L)).thenReturn(Optional.of(multa));

        pagoService.procesarPago(1L);

        ArgumentCaptor<Pago> pagoCaptor = ArgumentCaptor.forClass(Pago.class);
        verify(pagoRepository, times(1)).save(pagoCaptor.capture());

        Pago pagoCaptado = pagoCaptor.getValue();
        double descuentoEsperado = montoOriginal * 0.20;
        double montoEsperado    = montoOriginal - descuentoEsperado;

        assertEquals(descuentoEsperado, pagoCaptado.getDescuentoAplicado(), 0.001,
                "El descuento aplicado debe ser el 20% del monto original");
        assertEquals(0.0, pagoCaptado.getRecargo(), 0.001,
                "No debe haber recargo si la multa no está vencida");
        assertEquals(montoEsperado, pagoCaptado.getMontoPagado(), 0.001,
                "El monto pagado debe ser monto − descuento");
    }



    @Test
    @DisplayName("Pregunta 4 — Aplica recargo del 15% en multa vencida y verifica save() con ArgumentCaptor")
    void procesarPago_debeAplicarRecargoCincoPorciento_enMultaVencida() {
        // Arrange: multa cuya fecha de vencimiento ya pasó
        //   · Emitida hace 40 días → más de 5 días → NO hay descuento
        //   · Vencida hace 10 días → recargo 15 %
        double montoOriginal = 400.0;
        LocalDate fechaEmision    = LocalDate.now().minusDays(40);
        LocalDate fechaVencimiento = LocalDate.now().minusDays(10); // ya venció

        Multa multa = crearMulta(montoOriginal, fechaEmision, fechaVencimiento);
        multa.setEstado(EstadoMulta.VENCIDA);

        when(multaRepository.findById(2L)).thenReturn(Optional.of(multa));
        pagoService.procesarPago(2L);

        ArgumentCaptor<Pago> pagoCaptor = ArgumentCaptor.forClass(Pago.class);
        verify(pagoRepository, times(1)).save(pagoCaptor.capture());

        Pago pagoCaptado = pagoCaptor.getValue();
        double recargoEsperado = montoOriginal * 0.15;
        double montoEsperado   = montoOriginal + recargoEsperado;

        assertEquals(0.0, pagoCaptado.getDescuentoAplicado(), 0.001,
                "No debe aplicarse descuento cuando han pasado más de 5 días");
        assertEquals(recargoEsperado, pagoCaptado.getRecargo(), 0.001,
                "El recargo debe ser el 15% del monto original");
        assertEquals(montoEsperado, pagoCaptado.getMontoPagado(), 0.001,
                "El monto pagado debe ser monto + recargo");

        assertEquals(EstadoMulta.PAGADA, multa.getEstado(),
                "El estado de la multa debe quedar en PAGADA");
    }

    private Multa crearMulta(double monto, LocalDate fechaEmision, LocalDate fechaVencimiento) {
        Multa m = new Multa();
        m.setId(1L);
        m.setCodigo("MUL-TEST");
        m.setMonto(monto);
        m.setFechaEmision(fechaEmision);
        m.setFechaVencimiento(fechaVencimiento);
        m.setEstado(EstadoMulta.PENDIENTE);
        m.setInfractor(infractor);
        return m;
    }
}
