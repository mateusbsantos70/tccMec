package br.senai.autoagenda;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Objetos usados na conversa entre a página e o servidor (JSON).
 * Eles existem para expor só o necessário: o cliente nunca recebe dados de outras pessoas.
 */
public final class AgendamentoDtos {
    private AgendamentoDtos() {}

    /** O que o cliente envia para agendar. */
    public record Pedido(
            @NotBlank(message = "Informe o nome.")
            @Size(max = 100, message = "O nome pode ter no máximo 100 caracteres.") String nome,
            @NotBlank(message = "Informe o telefone (WhatsApp).")
            @Size(max = 30, message = "Telefone inválido.") String telefone,
            @NotBlank(message = "Informe a placa.")
            @Size(max = 10, message = "Placa inválida.") String placa,
            @NotBlank(message = "Informe o modelo do veículo.")
            @Size(max = 60, message = "O modelo pode ter no máximo 60 caracteres.") String modelo,
            @Size(max = 60, message = "O serviço pode ter no máximo 60 caracteres.") String servico,
            @Size(max = 1000, message = "A descrição pode ter no máximo 1000 caracteres.") String descricao,
            @NotNull(message = "Escolha um horário.") LocalDateTime horario,
            boolean consentimentoLgpd) {}

    /** O que o cliente recebe depois de agendar (sem nome nem telefone). */
    public record Confirmacao(Long id, LocalDateTime horario, Integer box, String placa) {}

    /** O que a consulta pública por placa devolve (sem nome nem telefone do cliente). */
    public record ConsultaPublica(String modelo, String servico, LocalDateTime horario, String status) {
        public static ConsultaPublica de(Agendamento a) {
            return new ConsultaPublica(a.modelo, a.servico, a.horario, a.status.name());
        }
    }

    /** Corpo do PATCH de mudança de status (painel da oficina). */
    public record MudarStatus(@NotNull(message = "Informe o novo status.") StatusOs status) {}

    /** Visão completa, só para a oficina (painel protegido por login). */
    public record Detalhe(Long id, String nome, String telefone, String placa, String modelo, String servico,
                          String descricao, LocalDateTime horario, Integer box, String status,
                          List<String> proximos, List<String> midias) {
        public static Detalhe de(Agendamento a, List<String> midias) {
            List<String> proximos = Arrays.stream(StatusOs.values())
                    .filter(a.status::podeIrPara).map(Enum::name).toList();
            return new Detalhe(a.id, a.nome, a.telefone, a.placa, a.modelo, a.servico, a.descricao,
                    a.horario, a.box, a.status.name(), proximos, midias);
        }
    }
}
