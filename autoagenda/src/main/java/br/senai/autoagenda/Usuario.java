package br.senai.autoagenda;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** CPF e e-mail são únicos no banco. A senha guarda apenas o hash BCrypt. */
@Entity
@Table(name = "usuario", uniqueConstraints = {
        @UniqueConstraint(columnNames = "cpf"),
        @UniqueConstraint(columnNames = "email")
})
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 100) public String nome;
    @Column(nullable = false, length = 100) public String sobrenome;
    @Column(nullable = false, length = 11)  public String cpf;
    @Column(nullable = false, length = 150) public String email;
    @Column(nullable = false, length = 100) public String senha;

    public LocalDateTime criadoEm = LocalDateTime.now();
}