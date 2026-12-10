package br.senai.autoagenda;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Rotas públicas (qualquer cliente pode usar). As rotas da oficina estão em PainelController. */
@RestController
@RequestMapping("/api")
public class AgendamentoController {
    private final AgendamentoService service;
    private final MidiaService midias;

    public AgendamentoController(AgendamentoService service, MidiaService midias) {
        this.service = service;
        this.midias = midias;
    }

    @GetMapping("/horarios")
    public List<AgendamentoService.Horario> horarios(@RequestParam LocalDate data) { return service.horarios(data); }

    /** Recebe os dados em JSON (parte "dados") e, se houver, as fotos/vídeos (parte "arquivos"). */
    @PostMapping(value = "/agendamentos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AgendamentoDtos.Confirmacao criar(
            @RequestPart("dados") @Valid AgendamentoDtos.Pedido dados,
            @RequestPart(value = "arquivos", required = false) List<MultipartFile> arquivos) {
        List<MultipartFile> validos = midias.validar(arquivos);   // erro de arquivo? nem chega a agendar
        Agendamento a = service.agendar(dados, validos.size());
        midias.salvar(a.id, validos);
        return new AgendamentoDtos.Confirmacao(a.id, a.horario, a.box, a.placa);
    }

    /** Consulta pública: devolve só modelo, serviço, horário e status (sem dados pessoais). */
    @GetMapping("/agendamentos/placa/{placa}")
    public List<AgendamentoDtos.ConsultaPublica> porPlaca(@PathVariable String placa) {
        return service.consultarPorPlaca(placa);
    }

    @GetMapping("/status")
    public List<Map<String, String>> statusDisponiveis() {
        return Arrays.stream(StatusOs.values())
                .map(s -> Map.of("codigo", s.name(), "rotulo", s.getRotulo())).toList();
    }
}
