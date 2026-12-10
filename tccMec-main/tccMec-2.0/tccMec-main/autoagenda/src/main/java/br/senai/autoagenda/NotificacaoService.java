package br.senai.autoagenda;

import java.time.LocalDateTime;
import java.util.*;
import org.slf4j.*;
import org.springframework.stereotype.Service;

/** Ponto de integração: trocar o corpo de enviar() por chamada à API de WhatsApp/SMS/e-mail (com fila e reenvio). */
@Service
public class NotificacaoService {
    private static final Logger log = LoggerFactory.getLogger(NotificacaoService.class);
    public record Notificacao(LocalDateTime quando, String destino, String texto) {}
    private final Deque<Notificacao> enviadas = new ArrayDeque<>();

    public synchronized void enviar(String destino, String texto) {
        log.info("Notificação para {}: {}", destino, texto);
        enviadas.addFirst(new Notificacao(LocalDateTime.now(), destino, texto));
        while (enviadas.size() > 50) enviadas.removeLast();
    }
    public synchronized List<Notificacao> listar() { return new ArrayList<>(enviadas); }
}
