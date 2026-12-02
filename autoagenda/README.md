# AutoAgenda (Spring Boot)

Requisitos: Java 17+ e Maven 3.9+.

    mvn spring-boot:run

Abra http://localhost:8080

## Regras garantidas
- Antecedência mínima de 2h (AgendamentoService.agendar).
- Sem horários duplicados: restrição única (horario, box) no banco + 2 boxes.

## Próximos passos
- Upload real de mídias (MultipartFile + storage), login/perfis (Spring Security),
  WebSocket/SSE para status em tempo real, PostgreSQL, API real de WhatsApp em NotificacaoService.
