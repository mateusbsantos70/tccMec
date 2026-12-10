package br.senai.autoagenda;

import jakarta.validation.Valid;
import java.nio.file.Path;
import java.util.List;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Rotas da oficina. Tudo em /api/painel exige login (veja SecurityConfig). */
@RestController
@RequestMapping("/api/painel")
public class PainelController {
    private final AgendamentoService service;
    private final NotificacaoService notificacoes;
    private final MidiaService midias;

    public PainelController(AgendamentoService service, NotificacaoService notificacoes, MidiaService midias) {
        this.service = service;
        this.notificacoes = notificacoes;
        this.midias = midias;
    }

    @GetMapping("/agendamentos")
    public List<AgendamentoDtos.Detalhe> listar() {
        return service.listarTodos().stream().map(this::detalhe).toList();
    }

    @PatchMapping("/agendamentos/{id}/status")
    public AgendamentoDtos.Detalhe status(@PathVariable Long id, @Valid @RequestBody AgendamentoDtos.MudarStatus corpo) {
        return detalhe(service.mudarStatus(id, corpo.status()));
    }

    @GetMapping("/notificacoes")
    public List<NotificacaoService.Notificacao> notificacoes() { return notificacoes.listar(); }

    @GetMapping("/agendamentos/{id}/midias/{nome:.+}")
    public ResponseEntity<Resource> midia(@PathVariable Long id, @PathVariable String nome) {
        Path arquivo = midias.arquivo(id, nome);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(midias.tipoDe(nome)))
                .body(new FileSystemResource(arquivo));
    }

    private AgendamentoDtos.Detalhe detalhe(Agendamento a) {
        return AgendamentoDtos.Detalhe.de(a, a.midias > 0 ? midias.listar(a.id) : List.of());
    }
}
