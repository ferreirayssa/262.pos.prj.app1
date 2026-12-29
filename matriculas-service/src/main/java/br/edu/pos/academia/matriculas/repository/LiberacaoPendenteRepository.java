package br.edu.pos.academia.matriculas.repository;

import br.edu.pos.academia.matriculas.model.LiberacaoPendente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiberacaoPendenteRepository extends JpaRepository<LiberacaoPendente, String> {
}
