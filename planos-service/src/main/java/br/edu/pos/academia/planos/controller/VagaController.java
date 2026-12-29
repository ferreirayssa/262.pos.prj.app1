package br.edu.pos.academia.planos.controller;

import br.edu.pos.academia.planos.dto.ReservaResponseDTO;
import br.edu.pos.academia.planos.service.VagaService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Uso exclusivo do matriculas-service. O gateway não tem rota para /interno, então
 * ninguém ocupa uma vaga sem passar pelas regras da matrícula.
 */
@Hidden
@RestController
@RequestMapping("/interno")
public class VagaController {

    private final VagaService service;

    public VagaController(VagaService service) {
        this.service = service;
    }

    @PutMapping("/modalidades/{modalidadeId}/reservas/{codigo}")
    public ReservaResponseDTO reservar(@PathVariable Long modalidadeId, @PathVariable UUID codigo) {
        return service.reservar(modalidadeId, codigo.toString());
    }

    @DeleteMapping("/reservas/{codigo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void liberar(@PathVariable UUID codigo) {
        service.liberar(codigo.toString());
    }
}
