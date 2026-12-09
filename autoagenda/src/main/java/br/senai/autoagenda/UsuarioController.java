package br.senai.autoagenda;

import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    public record CadastroRequest(String nome, String sobrenome, String cpf, String email, String senha) {}
    public record LoginRequest(String email, String senha) {}
    /** A resposta nunca devolve CPF nem senha. */
    public record UsuarioResponse(Long id, String nome, String sobrenome, String email) {
        static UsuarioResponse de(Usuario u) { return new UsuarioResponse(u.id, u.nome, u.sobrenome, u.email); }
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse cadastrar(@RequestBody CadastroRequest r) {
        return UsuarioResponse.de(service.cadastrar(r.nome(), r.sobrenome(), r.cpf(), r.email(), r.senha()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest r) {
        return service.login(r.email(), r.senha())
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(UsuarioResponse.de(u)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("erro", "E-mail ou senha inválidos.")));
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<Map<String, String>> regra(RegraNegocioException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(Map.of("erro", e.getMessage()));
    }
}