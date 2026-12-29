package br.edu.pos.academia.matriculas.controller;

import br.edu.pos.academia.matriculas.dto.MensalidadeResponseDTO;
import br.edu.pos.academia.matriculas.service.MensalidadeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mensalidades")
@Tag(name = "Mensalidades")
public class MensalidadeController {

    private final MensalidadeService service;

    public MensalidadeController(MensalidadeService service) {
        this.service = service;
    }

    @PatchMapping("/{id}/pagar")
    public MensalidadeResponseDTO pagar(@PathVariable Long id) {
        return service.pagar(id);
    }
}
