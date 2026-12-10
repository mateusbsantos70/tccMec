# AutoAgenda

Sistema web de agendamento e acompanhamento de serviços para oficina mecânica (TCC – SENAI).
Back-end em Java 17 + Spring Boot 3, front-end em HTML/CSS/JavaScript (uma página para o cliente e outra para a oficina).

## Como rodar

Requisitos: Java 17+ e Maven 3.9+ (ou abrir a pasta `autoagenda` no IntelliJ/VS Code e rodar `AutoAgendaApplication`).

```
cd autoagenda
mvn spring-boot:run
```

Quando o sistema terminar de iniciar, o navegador abre sozinho em http://localhost:8080
(para desligar isso, mude `autoagenda.abrir-navegador` para `false` em `autoagenda/src/main/resources/application.properties`).

| Página | Endereço | Quem usa |
|---|---|---|
| Agendar e acompanhar pela placa | http://localhost:8080 | Cliente (sem login) |
| Painel da oficina | http://localhost:8080/painel.html | Oficina (pede usuário e senha) |

**Login do painel (padrão de desenvolvimento):** usuário `oficina`, senha `oficina123`.
Troque antes de apresentar ou usar de verdade, com as variáveis de ambiente `PAINEL_USUARIO` e `PAINEL_SENHA`
(ou em `application.properties`). O sistema avisa no console enquanto a senha padrão estiver em uso.

## Banco de dados

- **Padrão: H2 em memória.** Não precisa instalar nada; os dados somem ao reiniciar.
- **MySQL 8+ (opcional):**
  1. Rode o script `autoagenda.sql` (na raiz do projeto) no MySQL. Ele recria o banco `autoagenda`.
  2. Edite `autoagenda/src/main/resources/application-mysql.properties` (usuário e senha) ou use as variáveis `DB_USUARIO` e `DB_SENHA`.
  3. Rode com o perfil `mysql`: `mvn spring-boot:run -Dspring-boot.run.profiles=mysql`
     (no IntelliJ: *Run > Edit Configurations > Active profiles = mysql*).

Se você já tinha criado o banco com uma versão anterior do `autoagenda.sql`, rode o script de novo:
a coluna `box` agora aceita `NULL` (usado para liberar o box quando um agendamento é cancelado).

## Regras do sistema

- Expediente de 08:00 às 17:00, em horas cheias, com antecedência mínima de 2 horas.
- 2 boxes por horário; o banco garante com uma restrição única `(horario, box)` que não há horários duplicados, mesmo com dois clientes agendando ao mesmo tempo.
- Cancelar um agendamento libera o box e o horário volta a ficar disponível.
- Status do atendimento só avança (Agendado → Recebido → Em diagnóstico → Aguardando aprovação → Em reparo → Pronto → Entregue) ou vai para Cancelado. *Entregue* e *Cancelado* são finais.
- Placa aceita o formato antigo (ABC1234) e o Mercosul (ABC1D23); telefone precisa de DDD (10 ou 11 dígitos).
- Consentimento LGPD é obrigatório.
- Fotos e vídeos (opcional): até 5 arquivos de 20 MB (JPG, PNG, WEBP, MP4, MOV). Ficam na pasta `uploads/` e só a oficina os vê, pelo painel.

## Privacidade (LGPD)

- O cliente só vê modelo, serviço, horário e status do veículo consultado pela placa. Nome e telefone nunca saem para a página pública.
- Lista completa de agendamentos, telefones, anexos e notificações só aparecem no painel, que exige login.

## Estrutura

```
autoagenda/
  pom.xml
  src/main/java/br/senai/autoagenda/
    AgendamentoController   rotas públicas (horários, agendar, consultar placa)
    PainelController        rotas da oficina (listar, mudar status, anexos, notificações)
    AgendamentoService      regras de negócio
    MidiaService            guarda e entrega fotos/vídeos
    AgendamentoDtos         formatos dos dados trocados com a página
    ApiExceptionHandler     mensagens de erro claras
    SecurityConfig          login do painel
    NavegadorAutomatico     abre o navegador ao iniciar
    Agendamento, StatusOs, AgendamentoRepository, NotificacaoService, RegraNegocioException, RecursoNaoEncontradoException
  src/main/resources/       application*.properties e as páginas (static/index.html, static/painel.html)
  src/test/java/            testes das regras de negócio (mvn test)
autoagenda.sql              script do banco MySQL
autoagenda_diagrama_casos_de_uso.png
Documentação do Sistema AutoAgenda (TCC).pdf
```

## Limitações conhecidas (e próximos passos)

- Há um único usuário da oficina, configurado por propriedade; não há cadastro de usuários nem perfis diferentes (atendente/mecânico).
- O painel usa login HTTP Basic do navegador, sem tela de login própria nem botão de sair (feche o navegador para sair). Com mais de um usuário, o ideal é trocar por login com sessão e proteção CSRF.
- A consulta pública por placa mostra o andamento a quem souber a placa; para algo mais restrito seria preciso um código de acompanhamento enviado ao cliente.
- As notificações são simuladas (ficam em memória e no log); `NotificacaoService` é o ponto para ligar uma API real de WhatsApp/SMS/e-mail.
- Fotos e vídeos ficam em disco local; em produção, usar armazenamento de arquivos próprio (nuvem).
