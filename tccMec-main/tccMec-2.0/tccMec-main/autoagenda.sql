-- =====================================================
-- AutoAgenda - Banco de dados MySQL 8+
-- Baseado na entidade Agendamento.java e no StatusOs.java
-- Use junto com o perfil "mysql" da aplicação (veja o README).
-- =====================================================

DROP DATABASE IF EXISTS autoagenda;
CREATE DATABASE autoagenda
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE autoagenda;

-- -----------------------------------------------------
-- Tabela: agendamento
-- Os nomes das colunas seguem o padrão do Spring/Hibernate
-- (consentimentoLgpd -> consentimento_lgpd)
-- -----------------------------------------------------
CREATE TABLE agendamento (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    nome                VARCHAR(255)  NOT NULL,
    telefone            VARCHAR(255)  NOT NULL,
    placa               VARCHAR(255)  NOT NULL,
    modelo              VARCHAR(255)  NOT NULL,
    servico             VARCHAR(255)  NULL,
    descricao           VARCHAR(1000) NULL,
    horario             DATETIME(6)   NOT NULL,
    -- NULL = agendamento cancelado (box liberado). O MySQL aceita vários NULL numa restrição UNIQUE,
    -- por isso um horário cancelado não bloqueia novos agendamentos.
    box                 INT           NULL,
    midias              INT           NOT NULL DEFAULT 0,
    consentimento_lgpd  BIT(1)        NOT NULL DEFAULT b'0',
    status              VARCHAR(30)   NOT NULL DEFAULT 'AGENDADO',

    PRIMARY KEY (id),

    -- Mesma regra do @UniqueConstraint: um box só pode ter 1 agendamento por horário
    CONSTRAINT uk_agendamento_horario_box UNIQUE (horario, box),

    -- Garante que o status seja um dos valores do enum StatusOs
    CONSTRAINT ck_agendamento_status CHECK (status IN (
        'AGENDADO', 'RECEBIDO', 'EM_DIAGNOSTICO', 'AGUARDANDO_APROVACAO',
        'EM_REPARO', 'PRONTO', 'ENTREGUE', 'CANCELADO'
    )),

    -- Os boxes do sistema são 1 e 2 (AgendamentoService.BOXES = 2); NULL só para cancelados
    CONSTRAINT ck_agendamento_box CHECK (
        (status = 'CANCELADO' AND box IS NULL) OR
        (status <> 'CANCELADO' AND box BETWEEN 1 AND 2)
    )
) ENGINE=InnoDB;

-- Índice para a consulta por placa (findByPlacaOrderByHorarioDesc)
CREATE INDEX idx_agendamento_placa ON agendamento (placa, horario);

-- Índice para contagem por horário e status (countByHorarioAndStatusNot)
CREATE INDEX idx_agendamento_horario_status ON agendamento (horario, status);

-- -----------------------------------------------------
-- Dados de exemplo (opcional - pode apagar esta parte)
-- -----------------------------------------------------
INSERT INTO agendamento
    (nome, telefone, placa, modelo, servico, descricao, horario, box, midias, consentimento_lgpd, status)
VALUES
    ('Maria Souza', '27999990001', 'ABC1D23', 'Fiat Uno',  'Freios',      'Barulho ao frear',         DATE_ADD(NOW(), INTERVAL 1 DAY), 1, 0, b'1', 'AGENDADO'),
    ('João Lima',   '27999990002', 'XYZ9K88', 'VW Gol',    'Revisão',     'Revisão dos 20 mil km',    DATE_ADD(NOW(), INTERVAL 1 DAY), 2, 0, b'1', 'RECEBIDO'),
    ('Ana Pereira', '27999990003', 'QWE4R56', 'Honda Fit', 'Suspensão',   'Batida na roda dianteira', DATE_ADD(NOW(), INTERVAL 2 DAY), 1, 0, b'1', 'EM_REPARO');

-- Conferindo
SELECT id, nome, placa, servico, horario, box, status FROM agendamento ORDER BY horario;
