package br.senai.autoagenda;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Testes das regras de negócio principais (usam o banco H2 em memória). */
@SpringBootTest(properties = "autoagenda.abrir-navegador=false")
class AgendamentoServiceTest {

    @Autowired AgendamentoService service;
    @Autowired AgendamentoRepository repo;

    @BeforeEach
    void limparBanco() {
        repo.deleteAll();
    }

    private LocalDateTime amanha(int hora) {
        return LocalDate.now().plusDays(1).atTime(hora, 0);
    }

    private AgendamentoDtos.Pedido pedido(String placa, LocalDateTime horario) {
        return new AgendamentoDtos.Pedido("Maria Souza", "(27) 99999-0001", placa, "Fiat Uno", "Freios", "Barulho ao frear", horario, true);
    }

    @Test
    void agendaEGuardaPlacaMaiusculaETelefoneSoComNumeros() {
        Agendamento a = service.agendar(pedido("abc-1d23", amanha(9)), 0);
        assertEquals("ABC1D23", a.placa);
        assertEquals("27999990001", a.telefone);
        assertEquals(1, a.box);
        assertEquals(StatusOs.AGENDADO, a.status);
    }

    @Test
    void doisBoxesPorHorarioETerceiroAgendamentoERecusado() {
        service.agendar(pedido("ABC1D23", amanha(9)), 0);
        service.agendar(pedido("XYZ9K88", amanha(9)), 0);
        assertThrows(RegraNegocioException.class, () -> service.agendar(pedido("QWE4R56", amanha(9)), 0));
    }

    @Test
    void cancelarLiberaOBoxEOHorarioVoltaAFicarDisponivel() {
        Agendamento a1 = service.agendar(pedido("ABC1D23", amanha(9)), 0);
        service.agendar(pedido("XYZ9K88", amanha(9)), 0);

        assertFalse(disponivel(9));
        service.mudarStatus(a1.id, StatusOs.CANCELADO);
        assertTrue(disponivel(9));

        Agendamento novo = service.agendar(pedido("QWE4R56", amanha(9)), 0);
        assertEquals(1, novo.box);
        assertNull(repo.findById(a1.id).orElseThrow().box);
    }

    @Test
    void recusaAntecedenciaMenorQueDuasHoras() {
        LocalDateTime logo = LocalDateTime.now().plusMinutes(30).withMinute(0).withSecond(0).withNano(0);
        assertThrows(RegraNegocioException.class, () -> service.agendar(pedido("ABC1D23", logo), 0));
    }

    @Test
    void recusaHorarioForaDoExpedienteEQuebrado() {
        assertThrows(RegraNegocioException.class, () -> service.agendar(pedido("ABC1D23", amanha(7)), 0));
        assertThrows(RegraNegocioException.class, () -> service.agendar(pedido("ABC1D23", amanha(18)), 0));
        assertThrows(RegraNegocioException.class, () -> service.agendar(pedido("ABC1D23", amanha(9).withMinute(30)), 0));
    }

    @Test
    void recusaSemConsentimentoPlacaOuTelefoneInvalidos() {
        var semLgpd = new AgendamentoDtos.Pedido("Maria", "27999990001", "ABC1D23", "Uno", "Freios", "", amanha(9), false);
        assertThrows(RegraNegocioException.class, () -> service.agendar(semLgpd, 0));
        assertThrows(RegraNegocioException.class, () -> service.agendar(pedido("123", amanha(9)), 0));
        var telRuim = new AgendamentoDtos.Pedido("Maria", "123", "ABC1D23", "Uno", "Freios", "", amanha(9), true);
        assertThrows(RegraNegocioException.class, () -> service.agendar(telRuim, 0));
    }

    @Test
    void mesmoVeiculoNaoAgendaDuasVezesNoMesmoHorario() {
        service.agendar(pedido("ABC1D23", amanha(9)), 0);
        assertThrows(RegraNegocioException.class, () -> service.agendar(pedido("abc1d23", amanha(9)), 0));
    }

    @Test
    void statusSoAvancaECanceladoEEntregueSaoFinais() {
        Agendamento a = service.agendar(pedido("ABC1D23", amanha(9)), 0);
        service.mudarStatus(a.id, StatusOs.EM_REPARO);
        assertThrows(RegraNegocioException.class, () -> service.mudarStatus(a.id, StatusOs.AGENDADO));

        service.mudarStatus(a.id, StatusOs.ENTREGUE);
        assertThrows(RegraNegocioException.class, () -> service.mudarStatus(a.id, StatusOs.CANCELADO));

        Agendamento b = service.agendar(pedido("XYZ9K88", amanha(10)), 0);
        service.mudarStatus(b.id, StatusOs.CANCELADO);
        assertThrows(RegraNegocioException.class, () -> service.mudarStatus(b.id, StatusOs.RECEBIDO));
    }

    @Test
    void statusDeAgendamentoInexistenteDaErroDeNaoEncontrado() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.mudarStatus(999999L, StatusOs.RECEBIDO));
    }

    @Test
    void consultaPorPlacaNaoVazaDadosPessoaisEAceitaPlacaComHifen() {
        service.agendar(pedido("ABC1D23", amanha(9)), 0);
        List<AgendamentoDtos.ConsultaPublica> r = service.consultarPorPlaca("abc-1d23");
        assertEquals(1, r.size());
        assertEquals("Fiat Uno", r.get(0).modelo());
        assertTrue(service.consultarPorPlaca("lixo").isEmpty());
        // O tipo ConsultaPublica simplesmente não tem campos de nome nem de telefone.
        assertEquals(4, AgendamentoDtos.ConsultaPublica.class.getRecordComponents().length);
    }

    private boolean disponivel(int hora) {
        String rotulo = String.format("%02d:00", hora);
        return service.horarios(LocalDate.now().plusDays(1)).stream()
                .filter(h -> h.hora().equals(rotulo)).findFirst().orElseThrow().disponivel();
    }
}
