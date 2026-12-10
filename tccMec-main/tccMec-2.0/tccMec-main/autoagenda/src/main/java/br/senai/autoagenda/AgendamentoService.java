package br.senai.autoagenda;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class AgendamentoService {
    public static final int BOXES = 2;
    public static final int ANTECEDENCIA_HORAS = 2;
    public static final int HORA_INICIO = 8, HORA_FIM = 17;

    /** Placa antiga (ABC1234) ou Mercosul (ABC1D23). */
    private static final Pattern PLACA = Pattern.compile("[A-Z]{3}[0-9][A-Z0-9][0-9]{2}");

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

    /** Tira espaços e hífen e deixa em maiúsculas: "abc-1d23" vira "ABC1D23". */
    static String normalizarPlaca(String s) {
        return s == null ? "" : s.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    /** Fica só com os números e aceita o prefixo 55 do Brasil. Devolve "" se não parecer um telefone. */
    static String normalizarTelefone(String s) {
        String d = s == null ? "" : s.replaceAll("\\D", "");
        if (d.length() >= 12 && d.startsWith("55")) d = d.substring(2);
        return (d.length() == 10 || d.length() == 11) ? d : "";
    }

    /**
     * Sem @Transactional de propósito: cada tentativa de save é uma transação própria,
     * e a restrição única do banco decide a corrida entre dois clientes.
     *
     * @param midias quantidade de fotos/vídeos já validados que serão guardados em seguida
     */
    public Agendamento agendar(AgendamentoDtos.Pedido p, int midias) {
        if (isBlank(p.nome()) || isBlank(p.telefone()) || isBlank(p.placa()) || isBlank(p.modelo()) || p.horario() == null)
            throw new RegraNegocioException("Preencha nome, telefone, placa, modelo e horário.");
        if (!p.consentimentoLgpd())
            throw new RegraNegocioException("É necessário o consentimento para tratamento de dados (LGPD).");

        String placa = normalizarPlaca(p.placa());
        if (!PLACA.matcher(placa).matches())
            throw new RegraNegocioException("Placa inválida. Use o formato ABC1D23 ou ABC1234.");
        String telefone = normalizarTelefone(p.telefone());
        if (telefone.isEmpty())
            throw new RegraNegocioException("Telefone inválido. Informe o DDD e o número (10 ou 11 dígitos).");

        LocalDateTime horario = p.horario();
        if (horario.getMinute() != 0 || horario.getHour() < HORA_INICIO || horario.getHour() > HORA_FIM)
            throw new RegraNegocioException("Horário fora do expediente (08:00 às 17:00, horas cheias).");
        if (!respeitaAntecedencia(horario))
            throw new RegraNegocioException("O agendamento exige antecedência mínima de " + ANTECEDENCIA_HORAS + " horas.");
        if (repo.existsByPlacaAndHorarioAndStatusNot(placa, horario, StatusOs.CANCELADO))
            throw new RegraNegocioException("Este veículo já possui agendamento neste horário.");

        for (int box = 1; box <= BOXES; box++) {
            Agendamento a = new Agendamento();
            a.nome = p.nome().trim();
            a.telefone = telefone;
            a.placa = placa;
            a.modelo = p.modelo().trim();
            a.servico = p.servico() == null ? null : p.servico().trim();
            a.descricao = p.descricao() == null ? null : p.descricao().trim();
            a.horario = horario;
            a.box = box;
            a.midias = midias;
            a.consentimentoLgpd = true;
            a.status = StatusOs.AGENDADO;
            try {
                Agendamento salvo = repo.saveAndFlush(a);
                notificacoes.enviar(a.nome + " (" + a.telefone + ")",
                        "Agendamento confirmado para " + horario.toLocalDate() + " às " + horario.toLocalTime() + " (Box " + box + ").");
                return salvo;
            } catch (DataIntegrityViolationException e) {
                // box ocupado (por outra requisição ao mesmo tempo): tenta o próximo box
            }
        }
        throw new RegraNegocioException("Horário indisponível: todos os boxes estão ocupados.");
    }

    /** Consulta pública: só devolve dados do veículo e do andamento, nunca nome ou telefone. */
    public List<AgendamentoDtos.ConsultaPublica> consultarPorPlaca(String placaDigitada) {
        String placa = normalizarPlaca(placaDigitada);
        if (!PLACA.matcher(placa).matches()) return List.of();
        return repo.findByPlacaOrderByHorarioDesc(placa).stream().map(AgendamentoDtos.ConsultaPublica::de).toList();
    }

    public List<Agendamento> listarTodos() {
        return repo.findAllByOrderByHorarioAsc();
    }

    public Agendamento buscar(Long id) {
        return repo.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado."));
    }

    public Agendamento mudarStatus(Long id, StatusOs novo) {
        Agendamento a = buscar(id);
        if (a.status == novo) return a;
        if (!a.status.podeIrPara(novo))
            throw new RegraNegocioException("Não é possível mudar de \"" + a.status.getRotulo() + "\" para \"" + novo.getRotulo() + "\".");
        a.status = novo;
        // Cancelar libera o box: sem isso o horário continuaria ocupado no banco.
        if (novo == StatusOs.CANCELADO) a.box = null;
        repo.save(a);
        notificacoes.enviar(a.nome + " (" + a.telefone + ")",
                "Seu veículo (" + a.placa + ") agora está: " + novo.getRotulo() + ".");
        return a;
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}
