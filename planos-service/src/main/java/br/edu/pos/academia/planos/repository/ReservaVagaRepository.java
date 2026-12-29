package br.edu.pos.academia.planos.repository;

import br.edu.pos.academia.planos.model.ReservaVaga;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReservaVagaRepository extends JpaRepository<ReservaVaga, String> {

    interface Ocupacao {
        Long getModalidadeId();
        Long getOcupadas();
    }

    long countByModalidadeId(Long modalidadeId);

    @Query("select r.modalidadeId as modalidadeId, count(r) as ocupadas from ReservaVaga r group by r.modalidadeId")
    List<Ocupacao> contarPorModalidade();
}
