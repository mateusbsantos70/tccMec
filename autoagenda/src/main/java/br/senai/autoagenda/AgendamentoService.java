package br.senai.autoagenda;

import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class AgendamentoService {
    public static final int BOXES = 2;
    public static final int ANTECEDENCIA_HORAS = 2;
    public static final int HORA_INICIO = 8, HORA_FIM = 17;

    private final AgendamentoRepository repo;
    private final NotificacaoService notificacoes;

    public AgendamentoService(AgendamentoRepository repo, NotificacaoService notificacoes) {
        this.repo = repo;
        this.notificacoes = notificacoes;
    }

    public record Horario(String hora, boolean disponivel) {}

    public List<Horario> horarios(LocalDate data) {
        List<Horario> lista = new ArrayList<>();
        for (int h = HORA_INICIO; h <= HORA_FIM; h++) {
            LocalDateTime t = data.atTime(h, 0);
            boolean ok = respeitaAntecedencia(t) && repo.countByHorarioAndStatusNot(t, StatusOs.CANCELADO) < BOXES;
            lista.add(new Horario(String.format("%02d:00", h), ok));
        }
        return lista;
    }

    private boolean respeitaAntecedencia(LocalDateTime t) {
        return !t.isBefore(LocalDateTime.now().plusHours(ANTECEDENCIA_HORAS));
    }

    /** Sem @Transactional de propósito: cada tentativa de save é uma transação própria, e a restrição única decide a corrida. */
    public Agendamento agendar(Agendamento a) {
        if (isBlank(a.nome) || isBlank(a.telefone) || isBlank(a.placa) || isBlank(a.modelo) || a.horario == null)
            throw new RegraNegocioException("Preencha nome, telefone, placa, modelo e horário.");
        if (!a.consentimentoLgpd)
            throw new RegraNegocioException("É necessário o consentimento para tratamento de dados (LGPD).");
        if (a.horario.getMinute() != 0 || a.horario.getHour() < HORA_INICIO || a.horario.getHour() > HORA_FIM)
            throw new RegraNegocioException("Horário fora do expediente (08:00 às 17:00, horas cheias).");
        if (!respeitaAntecedencia(a.horario))
            throw new RegraNegocioException("O agendamento exige antecedência mínima de " + ANTECEDENCIA_HORAS + " horas.");
        a.placa = a.placa.trim().toUpperCase();
        if (repo.existsByPlacaAndHorarioAndStatusNot(a.placa, a.horario, StatusOs.CANCELADO))
            throw new RegraNegocioException("Este veículo já possui agendamento neste horário.");

        a.status = StatusOs.AGENDADO;
        for (int box = 1; box <= BOXES; box++) {
            a.id = null;
            a.box = box;
            try {
                Agendamento salvo = repo.saveAndFlush(a);
                notificacoes.enviar(a.nome + " (" + a.telefone + ")",
                        "Agendamento confirmado para " + a.horario.toLocalDate() + " às " + a.horario.toLocalTime() + " (Box " + box + ").");
                return salvo;
            } catch (DataIntegrityViolationException e) {
                // box ocupado por outra requisição concorrente: tenta o próximo
            }
        }
        throw new RegraNegocioException("Horário indisponível: todos os boxes estão ocupados.");
    }

    public Agendamento mudarStatus(Long id, StatusOs novo) {
        Agendamento a = repo.findById(id).orElseThrow(() -> new RegraNegocioException("Agendamento não encontrado."));
        a.status = novo;
        repo.save(a);
        notificacoes.enviar(a.nome + " (" + a.telefone + ")",
                "Seu veículo (" + a.placa + ") agora está: " + novo.getRotulo() + ".");
        return a;
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}
