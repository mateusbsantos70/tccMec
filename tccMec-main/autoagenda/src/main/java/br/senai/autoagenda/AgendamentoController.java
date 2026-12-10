package br.senai.autoagenda;

import java.time.LocalDate;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AgendamentoController {
    private final AgendamentoService service;
    private final AgendamentoRepository repo;
    private final NotificacaoService notificacoes;

    public AgendamentoController(AgendamentoService s, AgendamentoRepository r, NotificacaoService n) {
        this.service = s; this.repo = r; this.notificacoes = n;
    }

    @GetMapping("/horarios")
    public List<AgendamentoService.Horario> horarios(@RequestParam LocalDate data) { return service.horarios(data); }

    @PostMapping("/agendamentos")
    @ResponseStatus(HttpStatus.CREATED)
    public Agendamento criar(@RequestBody Agendamento a) { return service.agendar(a); }

    @GetMapping("/agendamentos")
    public List<Agendamento> listar() { return repo.findAllByOrderByHorarioAsc(); }

    @GetMapping("/agendamentos/placa/{placa}")
    public List<Agendamento> porPlaca(@PathVariable String placa) {
        return repo.findByPlacaOrderByHorarioDesc(placa.trim().toUpperCase());
    }

    @PatchMapping("/agendamentos/{id}/status")
    public Agendamento status(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return service.mudarStatus(id, StatusOs.valueOf(body.get("status")));
    }

    @GetMapping("/notificacoes")
    public List<NotificacaoService.Notificacao> notificacoes() { return notificacoes.listar(); }

    @GetMapping("/status")
    public List<Map<String, String>> statusDisponiveis() {
        return Arrays.stream(StatusOs.values())
                .map(s -> Map.of("codigo", s.name(), "rotulo", s.getRotulo())).toList();
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<Map<String, String>> regra(RegraNegocioException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(Map.of("erro", e.getMessage()));
    }
}
