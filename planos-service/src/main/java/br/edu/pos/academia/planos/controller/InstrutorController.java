package br.edu.pos.academia.planos.controller;

import br.edu.pos.academia.planos.dto.InstrutorRequestDTO;
import br.edu.pos.academia.planos.dto.InstrutorResponseDTO;
import br.edu.pos.academia.planos.service.InstrutorService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/instrutores")
@Tag(name = "Instrutores")
public class InstrutorController {

    private final InstrutorService service;

    public InstrutorController(InstrutorService service) {
        this.service = service;
    }

    @GetMapping
    public List<InstrutorResponseDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public InstrutorResponseDTO buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InstrutorResponseDTO criar(@Valid @RequestBody InstrutorRequestDTO dto) {
        return service.criar(dto);
    }

    @PutMapping("/{id}")
    public InstrutorResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody InstrutorRequestDTO dto) {
        return service.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}
