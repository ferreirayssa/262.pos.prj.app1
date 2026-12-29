package br.edu.pos.academia.matriculas.service;

import br.edu.pos.academia.matriculas.client.PlanosClient;
import br.edu.pos.academia.matriculas.exception.ConflitoException;
import br.edu.pos.academia.matriculas.model.LiberacaoPendente;
import br.edu.pos.academia.matriculas.model.StatusMatricula;
import br.edu.pos.academia.matriculas.repository.LiberacaoPendenteRepository;
import br.edu.pos.academia.matriculas.repository.MatriculaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/** Devolve vagas ao planos-service, insistindo até conseguir (consistência eventual). */
@Service
public class LiberacaoService {

    private static final Logger log = LoggerFactory.getLogger(LiberacaoService.class);

    private final PlanosClient planos;
    private final LiberacaoPendenteRepository pendentes;
    private final MatriculaRepository matriculas;
    private final MatriculaRegistro registro;

    public LiberacaoService(PlanosClient planos, LiberacaoPendenteRepository pendentes,
                            MatriculaRepository matriculas, MatriculaRegistro registro) {
        this.planos = planos;
        this.pendentes = pendentes;
        this.matriculas = matriculas;
        this.registro = registro;
    }

    public boolean tentar(String codigoReserva) {
        boolean liberada = planos.liberarVaga(codigoReserva);
        if (liberada) {
            pendentes.deleteById(codigoReserva);
        }
        return liberada;
    }

    @Scheduled(initialDelayString = "${academia.liberacao.intervalo}", fixedDelayString = "${academia.liberacao.intervalo}")
    public void processarPendentes() {
        for (LiberacaoPendente p : pendentes.findAll()) {
            if (!tentar(p.getCodigoReserva())) {
                return; // o serviço continua fora do ar: deixa o resto para a próxima rodada
            }
            log.info("Vaga pendente liberada (reserva {})", p.getCodigoReserva());
        }
    }

    /** Matrículas cujo prazo acabou deixam de ocupar vaga. */
    @Scheduled(initialDelayString = "${academia.liberacao.intervalo}", fixedDelayString = "${academia.encerramento.intervalo}")
    public void encerrarVencidas() {
        for (Long id : matriculas.idsComPrazoEncerrado(StatusMatricula.ATIVA, LocalDate.now())) {
            try {
                registro.encerrar(id, StatusMatricula.ENCERRADA);
                log.info("Matrícula {} encerrada por fim do prazo", id);
            } catch (ConflitoException ex) {
                log.debug("Matrícula {} já havia sido encerrada", id);
            }
        }
    }
}
