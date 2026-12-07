package br.com.ifba.ecociclo.modulos.agendamento.controller;

import br.com.ifba.ecociclo.modulos.agendamento.dto.request.AgendamentoRequestDTO;
import br.com.ifba.ecociclo.modulos.agendamento.dto.request.AceitarColetaRequestDTO;
import br.com.ifba.ecociclo.modulos.agendamento.dto.response.AgendamentoResponseDTO;
import br.com.ifba.ecociclo.modulos.agendamento.dto.response.RotaAgendamentoResponseDTO;
import br.com.ifba.ecociclo.modulos.agendamento.enums.StatusAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.dto.request.RecusarColetaRequestDTO;
import br.com.ifba.ecociclo.modulos.agendamento.service.AgendamentoService;
import br.com.ifba.ecociclo.modulos.agendamento.service.RecusaColetaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/agendamentos")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AgendamentoController {

    private final AgendamentoService agendamentoService;
    private final RecusaColetaService recusaColetaService;

    @PostMapping
    public ResponseEntity<AgendamentoResponseDTO> criar(@Valid @RequestBody AgendamentoRequestDTO dto) {
        AgendamentoResponseDTO response = agendamentoService.criarAgendamento(dto);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/aceitar")
    public ResponseEntity<AgendamentoResponseDTO> aceitar(@PathVariable("id") UUID agendamentoId,
                                                          @Valid @RequestBody AceitarColetaRequestDTO request) {
        AgendamentoResponseDTO response = agendamentoService.aceitarColeta(agendamentoId, request.coletorId());
        return ResponseEntity.ok(response);
    }

    /** A coleta deixa de aparecer em /pendentes só para este coletor; o status continua PENDENTE. */
    @PutMapping("/{id}/recusar")
    public ResponseEntity<Void> recusar(@PathVariable("id") UUID agendamentoId,
                                        @Valid @RequestBody RecusarColetaRequestDTO request) {
        recusaColetaService.recusarColeta(agendamentoId, request.coletorId());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/concluir")
    public ResponseEntity<AgendamentoResponseDTO> concluir(@PathVariable("id") UUID agendamentoId) {
        AgendamentoResponseDTO response = agendamentoService.concluirColeta(agendamentoId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/cancelar")
    public ResponseEntity<Void> cancelar(@PathVariable("id") UUID agendamentoId) {
        agendamentoService.cancelarAgendamento(agendamentoId);
        return ResponseEntity.noContent().build();
    }

    /** Tela "Visualizar Rota": 404 se não existir, 403 se o coletor autenticado não for o responsável. */
    @GetMapping("/{id}/rota")
    public ResponseEntity<RotaAgendamentoResponseDTO> buscarRota(@PathVariable("id") UUID agendamentoId) {
        return ResponseEntity.ok(agendamentoService.buscarRota(agendamentoId));
    }

    @GetMapping("/pendentes")
    public ResponseEntity<List<AgendamentoResponseDTO>> listarPendentes() {
        List<AgendamentoResponseDTO> lista = agendamentoService.listarPendentes();
        return ResponseEntity.ok(lista);
    }

    @GetMapping("/coletor/{coletorId}")
    public ResponseEntity<List<AgendamentoResponseDTO>> listarPorColetor(@PathVariable UUID coletorId) {
        return ResponseEntity.ok(agendamentoService.listarPorColetor(coletorId));
    }

    @GetMapping
    public ResponseEntity<List<AgendamentoResponseDTO>> listarTodos(
            @RequestParam(name = "status", required = false) StatusAgendamento status,
            @RequestParam(name = "coletorId", required = false) UUID coletorId) {
        return ResponseEntity.ok(agendamentoService.listarAgendamentos(status, coletorId));
    }
}
