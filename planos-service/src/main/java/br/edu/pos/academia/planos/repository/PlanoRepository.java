package br.edu.pos.academia.planos.repository;

import br.edu.pos.academia.planos.model.Plano;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanoRepository extends JpaRepository<Plano, Long> {
}
