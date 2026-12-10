package br.senai.autoagenda;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgendamentoRepository extends JpaRepository<Agendamento, Long> {
    long countByHorarioAndStatusNot(LocalDateTime horario, StatusOs status);
    boolean existsByPlacaAndHorarioAndStatusNot(String placa, LocalDateTime horario, StatusOs status);
    List<Agendamento> findByPlacaOrderByHorarioDesc(String placa);
    List<Agendamento> findAllByOrderByHorarioAsc();
    List<Agendamento> findByHorarioBetween(LocalDateTime ini, LocalDateTime fim);
}
