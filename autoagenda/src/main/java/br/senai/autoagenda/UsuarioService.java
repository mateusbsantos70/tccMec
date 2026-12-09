package br.senai.autoagenda;

import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UsuarioService {
    private final UsuarioRepository repo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UsuarioService(UsuarioRepository repo) {
        this.repo = repo;
    }

    public Usuario cadastrar(String nome, String sobrenome, String cpf, String email, String senha) {
        if (isBlank(nome) || isBlank(sobrenome) || isBlank(cpf) || isBlank(email) || isBlank(senha))
            throw new RegraNegocioException("Preencha nome, sobrenome, CPF, e-mail e senha.");

        String cpfLimpo = cpf.replaceAll("\\D", "");   // aceita 123.456.789-09 ou 12345678909
        String emailLimpo = email.trim().toLowerCase();

        if (!cpfValido(cpfLimpo))
            throw new RegraNegocioException("CPF inválido.");
        if (!emailLimpo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new RegraNegocioException("E-mail inválido.");
        if (senha.length() < 8)
            throw new RegraNegocioException("A senha deve ter pelo menos 8 caracteres.");
        if (repo.existsByCpf(cpfLimpo))
            throw new RegraNegocioException("Já existe um cadastro com este CPF.");
        if (repo.existsByEmail(emailLimpo))
            throw new RegraNegocioException("Já existe um cadastro com este e-mail.");

        Usuario u = new Usuario();
        u.nome = nome.trim();
        u.sobrenome = sobrenome.trim();
        u.cpf = cpfLimpo;
        u.email = emailLimpo;
        u.senha = encoder.encode(senha);   // grava o hash, nunca a senha pura

        try {
            return repo.saveAndFlush(u);
        } catch (DataIntegrityViolationException e) {
            // dois cadastros iguais ao mesmo tempo: a restrição UNIQUE do banco decide
            throw new RegraNegocioException("CPF ou e-mail já cadastrado.");
        }
    }

    /** Vazio = e-mail ou senha incorretos (a mensagem é a mesma nos dois casos, de propósito). */
    public Optional<Usuario> login(String email, String senha) {
        if (isBlank(email) || isBlank(senha)) return Optional.empty();
        return repo.findByEmail(email.trim().toLowerCase())
                .filter(u -> encoder.matches(senha, u.senha));
    }

    private static boolean cpfValido(String c) {
        if (c.length() != 11 || c.chars().distinct().count() == 1) return false;
        for (int t = 9; t < 11; t++) {
            int soma = 0;
            for (int i = 0; i < t; i++) soma += (c.charAt(i) - '0') * (t + 1 - i);
            int dv = (soma * 10) % 11 % 10;
            if (dv != c.charAt(t) - '0') return false;
        }
        return true;
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}