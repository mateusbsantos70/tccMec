package br.senai.autoagenda;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Abre o navegador padrão na página do sistema assim que o servidor termina de iniciar.
 * Para desligar, use autoagenda.abrir-navegador=false no application.properties.
 */
@Component
public class NavegadorAutomatico {
    private static final Logger log = LoggerFactory.getLogger(NavegadorAutomatico.class);

    private final boolean ativo;
    private final int porta;

    public NavegadorAutomatico(@Value("${autoagenda.abrir-navegador:true}") boolean ativo,
                               @Value("${server.port:8080}") int porta) {
        this.ativo = ativo;
        this.porta = porta;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void abrir() {
        String url = "http://localhost:" + porta;
        log.info("AutoAgenda pronto em {}", url);
        if (!ativo) return;
        String so = System.getProperty("os.name", "").toLowerCase();
        try {
            if (so.contains("win")) {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            } else if (so.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else {
                new ProcessBuilder("xdg-open", url).start();
            }
        } catch (Exception e) {
            log.warn("Não consegui abrir o navegador sozinho. Abra manualmente: {}", url);
        }
    }
}
