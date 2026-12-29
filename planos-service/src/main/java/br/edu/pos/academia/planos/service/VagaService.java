package br.edu.pos.academia.planos.service;

import br.edu.pos.academia.planos.dto.ReservaResponseDTO;
import br.edu.pos.academia.planos.exception.ConflitoException;
import br.edu.pos.academia.planos.exception.RecursoNaoEncontradoException;
import br.edu.pos.academia.planos.exception.RegraNegocioException;
import br.edu.pos.academia.planos.model.Modalidade;
import br.edu.pos.academia.planos.model.ReservaVaga;
import br.edu.pos.academia.planos.repository.ModalidadeRepository;
import br.edu.pos.academia.planos.repository.ReservaVagaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Controle de vagas. Conferir e ocupar acontecem na mesma transação, com a linha da
 * modalidade bloqueada: dois pedidos simultâneos, mesmo em instâncias diferentes,
 * nunca ficam com a mesma última vaga.
 */
@Service
public class VagaService {

    private static final Logger log = LoggerFactory.getLogger(VagaService.class);

    private final ModalidadeRepository modalidades;
    private final ReservaVagaRepository reservas;
    private final InstanciaAtual instancia;

    public VagaService(ModalidadeRepository modalidades, ReservaVagaRepository reservas, InstanciaAtual instancia) {
        this.modalidades = modalidades;
        this.reservas = reservas;
        this.instancia = instancia;
    }

    // READ_COMMITTED: depois de esperar o bloqueio, a contagem enxerga as reservas que
    // os concorrentes acabaram de gravar (o padrão REPEATABLE READ poderia não enxergar)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReservaResponseDTO reservar(Long modalidadeId, String codigo) {
        Modalidade m = modalidades.buscarComBloqueio(modalidadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Modalidade", modalidadeId));

        Optional<ReservaVaga> existente = reservas.findById(codigo);
        if (existente.isPresent()) {
            if (!existente.get().getModalidadeId().equals(modalidadeId)) {
                throw new ConflitoException("O código de reserva já foi usado em outra modalidade.");
            }
            log.info("Reserva {} repetida: nenhuma vaga nova foi ocupada", codigo);
            return new ReservaResponseDTO(codigo, modalidadeId, instancia.nome());
        }
        if (!m.isAtiva()) {
            throw new RegraNegocioException("A modalidade '" + m.getNome() + "' está inativa.");
        }
        if (reservas.countByModalidadeId(modalidadeId) >= m.getVagasTotal()) {
            throw new ConflitoException("Não há vagas livres na modalidade '" + m.getNome() + "'.");
        }
        reservas.save(new ReservaVaga(codigo, modalidadeId));
        log.info("Vaga reservada em '{}' (reserva {})", m.getNome(), codigo);
        return new ReservaResponseDTO(codigo, modalidadeId, instancia.nome());
    }

    /** Liberar uma reserva que não existe também é sucesso, para que o pedido possa ser repetido. */
    @Transactional
    public void liberar(String codigo) {
        reservas.findById(codigo).ifPresent(r -> {
            reservas.delete(r);
            log.info("Vaga liberada (reserva {})", codigo);
        });
    }
}
