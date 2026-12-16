-- Cada cliente pertence a um representante (um usuário).
-- Pedidos e desenvolvimentos não ganham coluna: seguem o dono do cliente.
alter table tb_cliente add column representante_id bigint;

-- Os clientes que já existem passam para o ADMIN mais antigo.
-- Se houver clientes e nenhum ADMIN, o NOT NULL abaixo falha e a migration
-- inteira é desfeita: o deploy novo não sobe e a versão antiga segue no ar.
update tb_cliente
   set representante_id = (select min(id) from tb_usuario where role = 'ROLE_ADMIN')
 where representante_id is null;

alter table tb_cliente alter column representante_id set not null;

alter table tb_cliente
    add constraint fk_cliente_representante foreign key (representante_id) references tb_usuario;

-- A listagem do representante filtra por esta coluna em toda requisição.
create index idx_cliente_representante on tb_cliente (representante_id);
