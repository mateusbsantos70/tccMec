package br.senai.autoagenda;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Proteção do painel da oficina: a página /painel.html e tudo em /api/painel pedem usuário e senha.
 * O restante do site (agendar e acompanhar pela placa) continua público.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);
    private static final String SENHA_PADRAO = "oficina123";

    @Bean
    public SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        http
            // Sem sessão por formulário: o navegador guarda o login (HTTP Basic) enquanto estiver aberto.
            // CSRF desligado porque a API é usada só por esta página; veja "Limitações" no README.
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/painel.html", "/api/painel/**").hasRole("OFICINA")
                .anyRequest().permitAll())
            .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService usuarios(@Value("${autoagenda.painel.usuario}") String usuario,
                                       @Value("${autoagenda.painel.senha}") String senha,
                                       PasswordEncoder encoder) {
        if (SENHA_PADRAO.equals(senha)) {
            log.warn("O painel está usando a senha padrão. Defina a variável PAINEL_SENHA (ou autoagenda.painel.senha).");
        }
        return new InMemoryUserDetailsManager(
                User.withUsername(usuario).password(encoder.encode(senha)).roles("OFICINA").build());
    }
}
