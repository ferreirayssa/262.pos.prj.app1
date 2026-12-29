package br.edu.pos.academia.matriculas.service;

import br.edu.pos.academia.matriculas.client.PlanosClient;
import br.edu.pos.academia.matriculas.dto.MatriculaRequestDTO;
import br.edu.pos.academia.matriculas.dto.PlanoDTO;
import br.edu.pos.academia.matriculas.exception.RegraNegocioException;
import br.edu.pos.academia.matriculas.exception.ServicoIndisponivelException;
import br.edu.pos.academia.matriculas.repository.MatriculaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatriculaServiceTest {

    @Mock PlanosClient planos;
    @Mock MatriculaRegistro registro;
    @Mock LiberacaoService liberacao;
    @Mock MatriculaRepository repository;
    @InjectMocks MatriculaService service;

    final MatriculaRequestDTO pedido = new MatriculaRequestDTO(1L, 3L, 1L, 10, null);

    static PlanoDTO plano(boolean ativo) {
        return new PlanoDTO(3L, "Black", new BigDecimal("189.90"), 12, 14, ativo,
                List.of(new PlanoDTO.ModalidadeDTO(1L, "Musculação", true)), "planos-service:8081");
    }

    @Test
    void naoReservaVagaParaPlanoInativo() {
        when(planos.buscarPlano(3L)).thenReturn(plano(false));

        assertThatThrownBy(() -> service.matricular(pedido)).isInstanceOf(RegraNegocioException.class);
        verify(planos, never()).reservarVaga(any(), any());
    }

    @Test
    void naoFechaContratoComDadosDoCache() {
        when(planos.buscarPlano(3L)).thenReturn(plano(true).comoCache());

        assertThatThrownBy(() -> service.matricular(pedido)).isInstanceOf(ServicoIndisponivelException.class);
        verify(planos, never()).reservarVaga(any(), any());
    }

    @Test
    void devolveAVagaSeAGravacaoFalhar() {
        when(planos.buscarPlano(3L)).thenReturn(plano(true));
        when(registro.gravar(any(), any(), any(), anyString())).thenThrow(new IllegalStateException("banco caiu"));

        assertThatThrownBy(() -> service.matricular(pedido)).hasMessage("banco caiu");
        verify(registro).registrarLiberacaoPendente(anyString());
        verify(liberacao).tentar(anyString());
    }

    @Test
    void agendaALiberacaoSeNaoSouberOResultadoDaReserva() {
        when(planos.buscarPlano(3L)).thenReturn(plano(true));
        doThrow(new ServicoIndisponivelException("timeout")).when(planos).reservarVaga(eq(1L), anyString());

        assertThatThrownBy(() -> service.matricular(pedido)).isInstanceOf(ServicoIndisponivelException.class);
        verify(registro).registrarLiberacaoPendente(anyString());
        verify(registro, never()).gravar(any(), any(), any(), any());
    }
}
