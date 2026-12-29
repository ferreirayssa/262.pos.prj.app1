package br.edu.pos.academia.matriculas.controller;

import br.edu.pos.academia.matriculas.dto.*;
import br.edu.pos.academia.matriculas.model.StatusMatricula;
import br.edu.pos.academia.matriculas.service.CheckinService;
import br.edu.pos.academia.matriculas.service.MatriculaService;
import br.edu.pos.academia.matriculas.service.MensalidadeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/matriculas")
@Tag(name = "Matrículas")
public class MatriculaController {

    private final MatriculaService service;
    private final MensalidadeService mensalidades;
    private final CheckinService checkins;

    public MatriculaController(MatriculaService service, MensalidadeService mensalidades, CheckinService checkins) {
        this.service = service;
        this.mensalidades = mensalidades;
        this.checkins = checkins;
    }

    @GetMapping
    public List<MatriculaResponseDTO> listar(@RequestParam(required = false) Long alunoId,
                                             @RequestParam(required = false) StatusMatricula status) {
        return service.listar(alunoId, status);
    }

    @GetMapping("/{id}")
    public MatriculaResponseDTO buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @Operation(summary = "Matricula o aluno: valida o plano, reserva a vaga e gera as mensalidades")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MatriculaResponseDTO matricular(@Valid @RequestBody MatriculaRequestDTO dto) {
        return service.matricular(dto);
    }

    @Operation(summary = "Altera o objetivo e o dia de vencimento das próximas mensalidades")
    @PutMapping("/{id}")
    public MatriculaResponseDTO atualizar(@PathVariable Long id, @Valid @RequestBody MatriculaUpdateDTO dto) {
        return service.atualizar(id, dto);
    }

    @Operation(summary = "Cancela a matrícula e devolve a vaga da modalidade")
    @PostMapping("/{id}/cancelamento")
    public CancelamentoResponseDTO cancelar(@PathVariable Long id) {
        return service.cancelar(id);
    }

    @Operation(summary = "Exclui uma matrícula já cancelada ou encerrada")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }

    @GetMapping("/{id}/mensalidades")
    public List<MensalidadeResponseDTO> listarMensalidades(@PathVariable Long id) {
        return mensalidades.listar(id);
    }

    @GetMapping("/{id}/checkins")
    public List<CheckinResponseDTO> listarCheckins(@PathVariable Long id) {
        return checkins.listar(id);
    }

    @Operation(summary = "Registra a entrada do aluno na academia")
    @PostMapping("/{id}/checkins")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckinResponseDTO registrarCheckin(@PathVariable Long id) {
        return checkins.registrar(id);
    }

    @Operation(summary = "Consulta um plano no planos-service",
            description = "Mostra o balanceamento (instanciaOrigem) e o fallback (CACHE-LOCAL)")
    @GetMapping("/consultar-plano/{planoId}")
    public PlanoDTO consultarPlano(@PathVariable Long planoId) {
        return service.consultarPlano(planoId);
    }
}
