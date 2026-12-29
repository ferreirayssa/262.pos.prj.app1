package br.edu.pos.academia.matriculas.repository;

import br.edu.pos.academia.matriculas.model.Mensalidade;
import br.edu.pos.academia.matriculas.model.StatusMensalidade;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MensalidadeRepository extends JpaRepository<Mensalidade, Long> {

    List<Mensalidade> findByMatriculaIdOrderByNumero(Long matriculaId);

    boolean existsByMatriculaIdAndStatusAndVencimentoBefore(Long matriculaId, StatusMensalidade status, LocalDate data);

    List<Mensalidade> findByMatriculaIdAndStatusAndVencimentoGreaterThanEqual(
            Long matriculaId, StatusMensalidade status, LocalDate data);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Mensalidade m where m.id = :id")
    Optional<Mensalidade> buscarComBloqueio(Long id);
}
