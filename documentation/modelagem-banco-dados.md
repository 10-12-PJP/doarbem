# Modelagem atual do banco de dados - DoarBem

Este documento descreve o esquema mapeado pelas entidades JPA atuais da aplicação. O banco utiliza MySQL e o Hibernate cria ou atualiza as tabelas a partir dessas entidades.

## 1. Escopo e configuração

O modelo atual contém quatro tabelas:

- `tb_usuarios`
- `tb_doacoes`
- `tb_interesses`
- `tb_avaliacoes`

O datasource é configurado pelas variáveis `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`. A aplicação utiliza `spring.jpa.hibernate.ddl-auto=update`; não há ferramenta de migrations configurada no projeto.

O modo `update` não deve ser tratado como mecanismo para remover tabelas ou colunas que deixaram de existir nas entidades. Antes de uma entrega, bancos existentes devem ser verificados e estruturas obsoletas removidas de forma controlada.

Os tipos MySQL apresentados abaixo resumem o mapeamento JPA atual. O DDL exato é gerado pelo Hibernate e pode variar conforme sua versão e o dialeto do banco.

## 2. Tabela `tb_usuarios`

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| `id` | BIGINT | Sim | Chave primária, gerada por identidade |
| `nome` | VARCHAR(120) | Sim | Nome ou razão social |
| `documento` | VARCHAR(14) | Sim | CPF/CNPJ sem pontuação |
| `email` | VARCHAR(150) | Sim | E-mail normalizado |
| `telefone` | VARCHAR(11) | Sim | Somente dígitos após normalização |
| `senha_hash` | VARCHAR(255) | Sim | Hash BCrypt |
| `tipo_perfil` | VARCHAR(20) | Sim | Enum armazenado como texto |
| `situacao` | VARCHAR(10) | Sim | Enum armazenado como texto |
| `termos_aceitos_em` | DATETIME | Sim | Data e hora do aceite |
| `versao_termos` | VARCHAR(20) | Sim | Versão vigente registrada pelo backend |
| `criado_em` | DATETIME | Sim | Definido na criação da entidade |
| `atualizado_em` | DATETIME | Sim | Definido na criação e atualizado em alterações |

**Valores controlados:**

- `tipo_perfil`: `DOADOR`, `INSTITUICAO`, `ADMIN`. `ADMIN` existe no enum, mas não possui funcionalidades no MVP.
- `situacao`: `ATIVA`, `INATIVA`.

**Restrições:** chave primária em `id`; unicidade de `documento` e de `email`.

O backend valida o documento e sua correspondência com o perfil, normaliza documento, e-mail e telefone, e verifica as regras de cadastro. O banco não possui uma constraint que relacione o tipo do documento ao perfil.

## 3. Tabela `tb_doacoes`

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| `id` | BIGINT | Sim | Chave primária, gerada por identidade |
| `doador_id` | BIGINT | Sim | Chave estrangeira para `tb_usuarios.id` |
| `titulo` | VARCHAR(80) | Sim | De 5 a 80 caracteres, validado pelo backend |
| `categoria` | VARCHAR(20) | Sim | Enum armazenado como texto |
| `descricao` | VARCHAR(600) | Sim | De 20 a 600 caracteres, validado pelo backend |
| `estado` | VARCHAR(2) | Sim | Sigla da UF |
| `cidade` | VARCHAR(100) | Sim | Cidade |
| `bairro` | VARCHAR(100) | Sim | Bairro |
| `status` | VARCHAR(20) | Sim | Enum armazenado como texto |
| `criado_em` | DATETIME | Sim | Definido na criação da entidade |
| `atualizado_em` | DATETIME | Sim | Definido na criação e atualizado em alterações |

**Valores controlados:**

- `categoria`: `ALIMENTOS`, `ROUPAS`, `MOVEIS`, `HIGIENE`, `BRINQUEDOS`, `OUTROS`.
- `status`: `DISPONIVEL`, `EM_NEGOCIACAO`, `FINALIZADA`, `CANCELADA`.

O status inicial `DISPONIVEL` é atribuído pela entidade. O serviço valida o perfil DOADOR, a propriedade da doação e as transições permitidas. O modelo armazena apenas bairro, cidade e estado; não há endereço exato nem relacionamento com imagens.

## 4. Tabela `tb_interesses`

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| `id` | BIGINT | Sim | Chave primária, gerada por identidade |
| `doacao_id` | BIGINT | Sim | Chave estrangeira para `tb_doacoes.id` |
| `instituicao_id` | BIGINT | Sim | Chave estrangeira para `tb_usuarios.id` |
| `status` | VARCHAR(20) | Sim | Enum armazenado como texto |
| `manifestado_em` | DATETIME | Sim | Data e hora da manifestação inicial |
| `atualizado_em` | DATETIME | Sim | Definido na criação e atualizado em alterações |

**Valores de `status`:** `PENDENTE`, `SELECIONADO`, `NAO_SELECIONADO`, `CANCELADO`.

**Restrições:** chave primária em `id`; unicidade do par (`doacao_id`, `instituicao_id`). O mesmo registro de interesse pode ser reativado após cancelamento, em vez de criar outro registro para a mesma Instituição e doação.

O backend valida o perfil INSTITUICAO, a situação da conta, a disponibilidade da doação e as transições do interesse. A seleção única por doação é uma regra de serviço; não há constraint condicional no banco que limite os registros `SELECIONADO`.

## 5. Tabela `tb_avaliacoes`

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| `id` | BIGINT | Sim | Chave primária, gerada por identidade |
| `doacao_id` | BIGINT | Sim | Chave estrangeira para `tb_doacoes.id` |
| `avaliador_id` | BIGINT | Sim | Chave estrangeira para `tb_usuarios.id` |
| `avaliado_id` | BIGINT | Sim | Chave estrangeira para `tb_usuarios.id` |
| `nota` | TINYINT | Sim | De 1 a 5 |
| `comentario` | VARCHAR(500) | Não | Comentário opcional |
| `visivel` | BOOLEAN | Sim | Inicializado como verdadeiro pela entidade |
| `criado_em` | DATETIME | Sim | Definido na criação da entidade |
| `ocultado_em` | DATETIME | Não | Data opcional de ocultação |

**Restrições:** chave primária em `id`; unicidade do par (`doacao_id`, `avaliador_id`); nota entre 1 e 5; avaliador diferente do avaliado.

O backend valida se a doação foi finalizada e se avaliador e avaliado são participantes. Consultas de reputação consideram apenas avaliações com `visivel = true`. O modelo possui os campos de visibilidade, mas não há funcionalidade de moderação de avaliações no MVP.

## 6. Relacionamentos

| Origem | Cardinalidade | Destino | Papel |
|---|---|---|---|
| `tb_usuarios` | 1:N | `tb_doacoes` | Doador publica doações |
| `tb_usuarios` | 1:N | `tb_interesses` | Instituição manifesta interesses |
| `tb_doacoes` | 1:N | `tb_interesses` | Doação recebe interesses |
| `tb_doacoes` | 1:N | `tb_avaliacoes` | Doação recebe avaliações |
| `tb_usuarios` | 1:N | `tb_avaliacoes` | Usuário atua como avaliador |
| `tb_usuarios` | 1:N | `tb_avaliacoes` | Usuário é avaliado |

Os papéis DOADOR e INSTITUICAO das chaves estrangeiras são validados pelo backend; não são diferenciados por constraints de chave estrangeira.

## 7. Diagrama entidade-relacionamento

```mermaid
erDiagram
    TB_USUARIOS {
        BIGINT id PK
        VARCHAR nome
        VARCHAR documento UK
        VARCHAR email UK
        VARCHAR telefone
        VARCHAR senha_hash
        VARCHAR tipo_perfil
        VARCHAR situacao
        DATETIME termos_aceitos_em
        VARCHAR versao_termos
        DATETIME criado_em
        DATETIME atualizado_em
    }

    TB_DOACOES {
        BIGINT id PK
        BIGINT doador_id FK
        VARCHAR titulo
        VARCHAR categoria
        VARCHAR descricao
        VARCHAR estado
        VARCHAR cidade
        VARCHAR bairro
        VARCHAR status
        DATETIME criado_em
        DATETIME atualizado_em
    }

    TB_INTERESSES {
        BIGINT id PK
        BIGINT doacao_id FK
        BIGINT instituicao_id FK
        VARCHAR status
        DATETIME manifestado_em
        DATETIME atualizado_em
    }

    TB_AVALIACOES {
        BIGINT id PK
        BIGINT doacao_id FK
        BIGINT avaliador_id FK
        BIGINT avaliado_id FK
        TINYINT nota
        VARCHAR comentario
        BOOLEAN visivel
        DATETIME criado_em
        DATETIME ocultado_em
    }

    TB_USUARIOS ||--o{ TB_DOACOES : publica
    TB_USUARIOS ||--o{ TB_INTERESSES : manifesta
    TB_DOACOES ||--o{ TB_INTERESSES : recebe
    TB_DOACOES ||--o{ TB_AVALIACOES : recebe
    TB_USUARIOS ||--o{ TB_AVALIACOES : avalia
    TB_USUARIOS ||--o{ TB_AVALIACOES : recebe
```

## 8. Índices

As entidades não declaram índices adicionais com `@Index`. As chaves primárias e constraints de unicidade são declaradas no mapeamento JPA; o banco cria os índices correspondentes conforme o dialeto MySQL.

## 9. Responsabilidades do banco e do backend

**Banco de dados / JPA:**

- Chaves primárias e estrangeiras.
- Campos obrigatórios e tamanhos definidos nas entidades.
- Unicidade de documento, e-mail, interesse por par doação/Instituição e avaliação por par doação/avaliador.
- Constraints de nota válida e ausência de autoavaliação.

**Backend:**

- Validar perfis, situação da conta, propriedade e participação.
- Validar documentos, dados de entrada e transições de estado.
- Aceitar interesse somente em doação disponível e controlar a seleção única.
- Permitir avaliação somente após a finalização e pelos participantes.
- Liberar contatos apenas ao Doador proprietário e à Instituição selecionada.
- Calcular reputação a partir das avaliações visíveis.

As operações que alteram conjuntamente doações e interesses são executadas em transações nos serviços.