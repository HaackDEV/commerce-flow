-- Catálogo de demonstração: fornecedores e produtos (todos fictícios).
--
-- Por que SQL e não a API: criar catálogo é só do ADMIN, e o script de
-- povoamento não usa a senha do ADMIN. O catálogo não tem regra de negócio
-- além dos campos, então inserir direto é seguro.
--
-- Pode rodar mais de uma vez: o que já existe é pulado.
-- Rodar no SQL Editor do Supabase. Depois, rodar o povoar.py.

begin;

insert into tb_fornecedor (nome_fantasia)
select nome
  from (values ('Fábrica Alfa Calçados'),
               ('Beta Esportivos'),
               ('Gama Couros'),
               ('Delta Sandálias')) as novos(nome)
 where not exists (select 1 from tb_fornecedor f where f.nome_fantasia = novos.nome);

insert into tb_produto (fornecedor_id, codigo_produto, descricao, tipo, cor, material, valor_custo, valor_venda)
select f.id, p.codigo, p.descricao, p.tipo, p.cor, p.material, p.custo, p.venda
  from (values
        ('Fábrica Alfa Calçados', 'ALF-101', 'Sapatênis casual',          'Sapatênis', 'Marrom',  'Couro',            92.00, 189.90),
        ('Fábrica Alfa Calçados', 'ALF-102', 'Sapato social clássico',    'Sapato',    'Preto',   'Couro',           118.00, 249.90),
        ('Fábrica Alfa Calçados', 'ALF-103', 'Mocassim leve',             'Mocassim',  'Caramelo','Camurça',          85.00, 179.90),
        ('Fábrica Alfa Calçados', 'ALF-104', 'Oxford tratorado',          'Sapato',    'Café',    'Couro',           130.00, 279.90),
        ('Beta Esportivos',       'BET-201', 'Tênis de corrida',          'Tênis',     'Azul',    'Tecido respirável', 74.00, 159.90),
        ('Beta Esportivos',       'BET-202', 'Tênis de caminhada',        'Tênis',     'Cinza',   'Malha',            68.00, 139.90),
        ('Beta Esportivos',       'BET-203', 'Tênis infantil com velcro', 'Tênis',     'Vermelho','Sintético',        39.00,  89.90),
        ('Beta Esportivos',       'BET-204', 'Tênis casual de lona',      'Tênis',     'Branco',  'Lona',             45.00,  99.90),
        ('Gama Couros',           'GAM-301', 'Bota de cano curto',        'Bota',      'Preto',   'Couro',           145.00, 299.90),
        ('Gama Couros',           'GAM-302', 'Bota de trabalho',          'Bota',      'Marrom',  'Couro',           160.00, 329.90),
        ('Gama Couros',           'GAM-303', 'Coturno feminino',          'Bota',      'Preto',   'Couro sintético', 110.00, 229.90),
        ('Gama Couros',           'GAM-304', 'Cinto de couro',            'Acessório', 'Marrom',  'Couro',            28.00,  69.90),
        ('Delta Sandálias',       'DEL-401', 'Sandália rasteira',         'Sandália',  'Dourado', 'Sintético',        22.00,  59.90),
        ('Delta Sandálias',       'DEL-402', 'Sandália de salto bloco',   'Sandália',  'Nude',    'Couro',            58.00, 129.90),
        ('Delta Sandálias',       'DEL-403', 'Chinelo de borracha',       'Chinelo',   'Azul',    'Borracha',          9.00,  24.90),
        ('Delta Sandálias',       'DEL-404', 'Papete esportiva',          'Sandália',  'Preto',   'Nylon',            34.00,  79.90)
       ) as p(fornecedor, codigo, descricao, tipo, cor, material, custo, venda)
  join tb_fornecedor f on f.nome_fantasia = p.fornecedor
on conflict (codigo_produto) do nothing;

commit;

-- Conferência: deve mostrar 4 fornecedores com 4 produtos cada.
select f.nome_fantasia, count(p.id) as produtos
  from tb_fornecedor f
  join tb_produto p on p.fornecedor_id = f.id
 where p.codigo_produto similar to '(ALF|BET|GAM|DEL)-%'
 group by f.nome_fantasia
 order by f.nome_fantasia;
