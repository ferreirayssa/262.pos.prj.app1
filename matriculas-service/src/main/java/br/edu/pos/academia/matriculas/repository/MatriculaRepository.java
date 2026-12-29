package br.edu.pos.academia.matriculas.repository;

import br.edu.pos.academia.matriculas.model.Matricula;
import br.edu.pos.academia.matriculas.model.StatusMatricula;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MatriculaRepository extends JpaRepository<Matricula, Long> {

    boolean existsByAlunoIdAndStatus(Long alunoId, StatusMatricula status);

    /** Filtros nulos são ignorados. */
    @Query("""
            select m from Matricula m join fetch m.aluno
            where (:alunoId is null or m.aluno.id = :alunoId)
              and (:status is null or m.status = :status)
            order by m.id""")
    List<Matricula> filtrar(Long alunoId, StatusMatricula status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Matricula m where m.id = :id")
    Optional<Matricula> buscarComBloqueio(Long id);

    @Query("select m.id from Matricula m where m.status = :status and m.dataFim < :data")
    List<Long> idsComPrazoEncerrado(StatusMatricula status, LocalDate data);
}
