package br.edu.pos.academia.planos.service;

import br.edu.pos.academia.planos.exception.ConflitoException;
import br.edu.pos.academia.planos.exception.RegraNegocioException;
import br.edu.pos.academia.planos.model.Modalidade;
import br.edu.pos.academia.planos.model.ReservaVaga;
import br.edu.pos.academia.planos.repository.ModalidadeRepository;
import br.edu.pos.academia.planos.repository.ReservaVagaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.env.MockEnvironment;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VagaServiceTest {

    @Mock ModalidadeRepository modalidades;
    @Mock ReservaVagaRepository reservas;
    VagaService service;
    Modalidade pilates;

    @BeforeEach
    void preparar() {
        service = new VagaService(modalidades, reservas, new InstanciaAtual(new MockEnvironment()));
        pilates = new Modalidade();
        pilates.setId(2L);
        pilates.setNome("Pilates");
        pilates.setVagasTotal(2);
        pilates.setAtiva(true);
    }

    @Test
    void ocupaUmaVagaLivre() {
        when(modalidades.buscarComBloqueio(2L)).thenReturn(Optional.of(pilates));
        when(reservas.findById("r1")).thenReturn(Optional.empty());
        when(reservas.countByModalidadeId(2L)).thenReturn(1L);

        assertThat(service.reservar(2L, "r1").codigo()).isEqualTo("r1");
        verify(reservas).save(any(ReservaVaga.class));
    }

    @Test
    void recusaQuandoEstaLotada() {
        when(modalidades.buscarComBloqueio(2L)).thenReturn(Optional.of(pilates));
        when(reservas.findById("r1")).thenReturn(Optional.empty());
        when(reservas.countByModalidadeId(2L)).thenReturn(2L);

        assertThatThrownBy(() -> service.reservar(2L, "r1")).isInstanceOf(ConflitoException.class);
        verify(reservas, never()).save(any());
    }

    @Test
    void repetirAReservaNaoOcupaOutraVaga() {
        when(modalidades.buscarComBloqueio(2L)).thenReturn(Optional.of(pilates));
        when(reservas.findById("r1")).thenReturn(Optional.of(new ReservaVaga("r1", 2L)));

        assertThat(service.reservar(2L, "r1").codigo()).isEqualTo("r1");
        verify(reservas, never()).save(any());
    }

    @Test
    void recusaModalidadeInativa() {
        pilates.setAtiva(false);
        when(modalidades.buscarComBloqueio(2L)).thenReturn(Optional.of(pilates));
        when(reservas.findById("r1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reservar(2L, "r1")).isInstanceOf(RegraNegocioException.class);
    }
}
