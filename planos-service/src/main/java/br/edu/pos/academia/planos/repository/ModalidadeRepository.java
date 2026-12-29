package br.edu.pos.academia.planos.repository;

import br.edu.pos.academia.planos.model.Modalidade;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ModalidadeRepository extends JpaRepository<Modalidade, Long> {

    /** SELECT ... FOR UPDATE: quem disputa a mesma modalidade espera a vez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Modalidade m where m.id = :id")
    Optional<Modalidade> buscarComBloqueio(Long id);
}
