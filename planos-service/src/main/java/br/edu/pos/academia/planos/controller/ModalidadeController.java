package br.edu.pos.academia.planos.controller;

import br.edu.pos.academia.planos.dto.ModalidadeRequestDTO;
import br.edu.pos.academia.planos.dto.ModalidadeResponseDTO;
import br.edu.pos.academia.planos.service.ModalidadeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/modalidades")
@Tag(name = "Modalidades")
public class ModalidadeController {

    private final ModalidadeService service;

    public ModalidadeController(ModalidadeService service) {
        this.service = service;
    }

    @GetMapping
    public List<ModalidadeResponseDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public ModalidadeResponseDTO buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ModalidadeResponseDTO criar(@Valid @RequestBody ModalidadeRequestDTO dto) {
        return service.criar(dto);
    }

    @PutMapping("/{id}")
    public ModalidadeResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody ModalidadeRequestDTO dto) {
        return service.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}
