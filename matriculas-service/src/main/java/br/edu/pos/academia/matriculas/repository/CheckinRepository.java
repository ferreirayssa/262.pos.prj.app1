package br.edu.pos.academia.matriculas.repository;

import br.edu.pos.academia.matriculas.model.Checkin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface CheckinRepository extends JpaRepository<Checkin, Long> {

    List<Checkin> findByMatriculaIdOrderByDataHoraDesc(Long matriculaId);

    long countByMatriculaIdAndDataHoraGreaterThanEqual(Long matriculaId, LocalDateTime inicio);
}
