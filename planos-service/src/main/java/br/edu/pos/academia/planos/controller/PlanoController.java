package br.edu.pos.academia.planos.controller;

import br.edu.pos.academia.planos.dto.PlanoRequestDTO;
import br.edu.pos.academia.planos.dto.PlanoResponseDTO;
import br.edu.pos.academia.planos.service.PlanoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/planos")
@Tag(name = "Planos")
public class PlanoController {

    private final PlanoService service;

    public PlanoController(PlanoService service) {
        this.service = service;
    }

    @GetMapping
    public List<PlanoResponseDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public PlanoResponseDTO buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlanoResponseDTO criar(@Valid @RequestBody PlanoRequestDTO dto) {
        return service.criar(dto);
    }

    @PutMapping("/{id}")
    public PlanoResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody PlanoRequestDTO dto) {
        return service.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}
