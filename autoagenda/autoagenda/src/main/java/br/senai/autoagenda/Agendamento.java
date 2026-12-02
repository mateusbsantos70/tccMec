package br.senai.autoagenda;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** A restrição única (horario, box) garante no banco que não existem horários duplicados. */
@Entity
@Table(name = "agendamento", uniqueConstraints = @UniqueConstraint(columnNames = {"horario", "box"}))
public class Agendamento {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String nome, telefone, placa, modelo, servico;
    @Column(length = 1000) public String descricao;
    public LocalDateTime horario;
    public int box;
    public int midias;
    public boolean consentimentoLgpd;
    @Enumerated(EnumType.STRING) public StatusOs status = StatusOs.AGENDADO;
}
