-- Locadora: dados fictícios para desenvolvimento. Execute depois de schema.sql.
-- Os IDs vêm de RETURNING: não importa se o banco já tem registros.
BEGIN;
DO $seed$
DECLARE
    filial_demo int;
    conta_lia int; conta_rui int;
    cliente_lia int; cliente_rui int; atendente int;
    passeio int; utilitario int; van int;
    contrato_encerrado int; contrato_atrasado int; vistoria_final int;
BEGIN
    -- Marcador deste conjunto: repetir o script não duplica os exemplos.
    IF EXISTS (SELECT 1 FROM usuario WHERE lower(btrim(email)) = 'lia.seed@example.invalid') THEN
        RAISE NOTICE 'Dados de demonstração já identificados. Nenhuma linha inserida.';
        RETURN;
    END IF;

    INSERT INTO filial (nome, logradouro, numero, bairro, cidade, uf, cep)
    VALUES ('Unidade Demo Parnamirim', 'Rua de Exemplo', '20', 'Centro', 'Parnamirim', 'RN', '59140000')
    RETURNING id INTO filial_demo;

    INSERT INTO usuario (nome, email, senha)
    VALUES ('Lia Demo', 'lia.seed@example.invalid', 'demo-lia') RETURNING id INTO conta_lia;
    INSERT INTO usuario (nome, email, senha)
    VALUES ('Rui Demo', 'rui.seed@example.invalid', 'demo-rui') RETURNING id INTO conta_rui;

    INSERT INTO cliente (usuario_id, cnh, validade_cnh)
    VALUES (conta_lia, '90000000001', CURRENT_DATE + 730) RETURNING id INTO cliente_lia;
    INSERT INTO cliente (usuario_id, cnh, validade_cnh)
    VALUES (conta_rui, '90000000002', CURRENT_DATE + 365) RETURNING id INTO cliente_rui;
    -- Rui possui os dois perfis e pode reservar pelo mesmo preço de Lia.
    INSERT INTO funcionario (usuario_id, filial_id, matricula, cargo)
    VALUES (conta_rui, filial_demo, 'DEMO-F01', 'Atendente') RETURNING id INTO atendente;

    INSERT INTO veiculo (filial_id, tipo, placa, marca, modelo, ano, quilometragem_atual,
                         valor_diaria, quantidade_lugares, capacidade_porta_malas_litros, carroceria)
    VALUES (filial_demo, 'CARRO_PASSEIO', 'DMS1A01', 'Fiat', 'Argo', 2024, 12000, 140, 5, 300, 'HATCH')
    RETURNING id INTO passeio;
    INSERT INTO veiculo (filial_id, tipo, placa, marca, modelo, ano, quilometragem_atual,
                         valor_diaria, capacidade_carga_kg, volume_carga_litros, situacao)
    VALUES (filial_demo, 'UTILITARIO', 'DMS1A02', 'Fiat', 'Fiorino', 2023, 24000, 190, 650, 3300, 'ALUGADO')
    RETURNING id INTO utilitario;
    INSERT INTO veiculo (filial_id, tipo, placa, marca, modelo, ano, quilometragem_atual,
                         valor_diaria, quantidade_lugares)
    VALUES (filial_demo, 'VAN', 'DMS1A03', 'Renault', 'Master', 2024, 15320, 250, 16)
    RETURNING id INTO van;

    -- Reserva futura de Rui e reserva antiga cancelada. Nenhuma teve retirada.
    INSERT INTO locacao (cliente_id, veiculo_id, filial_retirada_id, retirada_prevista,
                         devolucao_prevista, valor_diaria_contratada, estado)
    VALUES (cliente_rui, passeio, filial_demo, CURRENT_DATE + 2, CURRENT_DATE + 4, 140, 'RESERVADA'),
           (cliente_lia, passeio, filial_demo, CURRENT_DATE - 9, CURRENT_DATE - 7, 140, 'CANCELADA');

    -- O utilitário deveria ter voltado ontem: exemplo para o relatório de atrasos.
    INSERT INTO locacao (cliente_id, veiculo_id, filial_retirada_id, funcionario_retirada_id,
                         retirada_prevista, devolucao_prevista, retirada_real, valor_diaria_contratada, estado)
    VALUES (cliente_lia, utilitario, filial_demo, atendente, CURRENT_DATE - 3, CURRENT_DATE - 1,
            CURRENT_DATE - 3, 190, 'EM_ANDAMENTO') RETURNING id INTO contrato_atrasado;

    -- Van: duas diárias de R$ 250 + 20 km excedentes a R$ 1/km (tarifa de teste).
    INSERT INTO locacao (cliente_id, veiculo_id, filial_retirada_id, funcionario_retirada_id,
                         retirada_prevista, devolucao_prevista, retirada_real, devolucao_real,
                         valor_diaria_contratada, valor_final, estado)
    VALUES (cliente_lia, van, filial_demo, atendente, CURRENT_DATE - 7, CURRENT_DATE - 5,
            CURRENT_DATE - 7, CURRENT_DATE - 5, 250, 520, 'FINALIZADA')
    RETURNING id INTO contrato_encerrado;

    INSERT INTO vistoria (locacao_id, tipo, quilometragem, percentual_combustivel, resultado)
    VALUES (contrato_atrasado, 'RETIRADA', 24000, 80, 'LIBERADA'),
           (contrato_encerrado, 'RETIRADA', 15000, 100, 'LIBERADA');
    INSERT INTO vistoria (locacao_id, tipo, quilometragem, percentual_combustivel, resultado)
    VALUES (contrato_encerrado, 'DEVOLUCAO', 15320, 60, 'COM_NOVAS_AVARIAS')
    RETURNING id INTO vistoria_final;
    INSERT INTO vistoria_avaria (vistoria_id, descricao)
    VALUES (vistoria_final, 'Risco superficial na porta lateral direita.');
    INSERT INTO pagamento (locacao_id, forma, valor_total, data_registro, quantidade_parcelas)
    VALUES (contrato_encerrado, 'CARTAO', 520, CURRENT_DATE - 5, 3);
END;
$seed$;
COMMIT;

-- Conferência: deve listar os quatro exemplos, com os respectivos veículos e clientes.
SELECT u.nome, v.placa, v.modelo, l.estado, l.retirada_prevista, l.devolucao_prevista,
       p.forma AS pagamento, p.valor_total
FROM locacao l
JOIN cliente c ON c.id = l.cliente_id
JOIN usuario u ON u.id = c.usuario_id
JOIN veiculo v ON v.id = l.veiculo_id
LEFT JOIN pagamento p ON p.locacao_id = l.id
WHERE v.placa IN ('DMS1A01', 'DMS1A02', 'DMS1A03')
ORDER BY l.retirada_prevista;
