# Modelagem do Banco de Dados — DoarBem

Proposta de modelagem para Java, Spring Boot, Spring Data JPA, Hibernate e MySQL.

## 1. Visão geral

O banco terá nove tabelas:

- usuarios
- doacoes
- imagens_doacao
- interesses
- avaliacoes
- notificacoes
- tokens_recuperacao_senha
- historicos_status_doacao
- registros_moderacao

Doador, Instituição e Administrador ficarão em usuarios. Perfis, categorias e estados serão enumerações Java armazenadas como texto. Não haverá tabelas para reputação, favoritos, quantidade, unidade ou endereço exato.

## Estratégia de criação e atualização do banco

O banco de dados utilizado pela aplicação será MySQL. O banco `doarbem`
deverá ser criado manualmente como um banco vazio, enquanto suas tabelas,
colunas e relacionamentos serão gerenciados pelo Hibernate a partir das
entidades JPA.

Durante o desenvolvimento será utilizada a configuração:

spring.jpa.hibernate.ddl-auto=update

Nos testes automatizados isolados poderá ser utilizada:

spring.jpa.hibernate.ddl-auto=create-drop

O projeto não utilizará Flyway ou outra ferramenta de migrations no MVP.
Toda alteração na estrutura do banco deverá começar pela atualização das
entidades JPA e deverá ser comunicada no Pull Request.

Antes da entrega, o grupo deverá testar a criação completa das tabelas a
partir de um banco vazio.

## 2. Tabela usuarios

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| id | BIGINT UNSIGNED | Sim | PK, auto incremento |
| nome | VARCHAR(120) | Sim | Nome ou razão social |
| documento | VARCHAR(14) | Sim | CPF/CNPJ sem pontuação, único |
| email | VARCHAR(150) | Sim | Único e em minúsculas |
| telefone | VARCHAR(11) | Sim | Somente números |
| senha_hash | VARCHAR(255) | Sim | Hash da senha |
| tipo_perfil | VARCHAR(20) | Sim | DOADOR, INSTITUICAO ou ADMIN |
| situacao | VARCHAR(10) | Sim | ATIVA ou INATIVA |
| termos_aceitos_em | DATETIME | Sim | Momento do aceite |
| versao_termos | VARCHAR(20) | Sim | Versão aceita |
| criado_em | DATETIME | Sim | Data do cadastro |
| atualizado_em | DATETIME | Sim | Última alteração |

Restrições: PRIMARY KEY (id), UNIQUE (documento) e UNIQUE (email).

O backend validará CPF/CNPJ e sua correspondência com o perfil. A reputação será calculada pelas avaliações públicas.

## 3. Tabela doacoes

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| id | BIGINT UNSIGNED | Sim | PK |
| doador_id | BIGINT UNSIGNED | Sim | FK para usuarios |
| titulo | VARCHAR(80) | Sim | 5 a 80 caracteres |
| categoria | VARCHAR(20) | Sim | Categoria controlada |
| descricao | VARCHAR(600) | Sim | 20 a 600 caracteres |
| estado | CHAR(2) | Sim | Sigla da UF |
| cidade | VARCHAR(100) | Sim | Cidade da retirada |
| bairro | VARCHAR(100) | Sim | Bairro da retirada |
| status | VARCHAR(20) | Sim | Estado atual |
| criado_em | DATETIME | Sim | Publicação |
| atualizado_em | DATETIME | Sim | Última alteração |

FK: doador_id referencia usuarios.id. O usuário deverá possuir perfil DOADOR.

Categorias: ALIMENTOS, ROUPAS, MOVEIS, HIGIENE, BRINQUEDOS e OUTROS.

Estados: DISPONIVEL, EM_NEGOCIACAO, FINALIZADA e CANCELADA.

Quantidade e unidade poderão ser informadas na descrição.

## 4. Tabela imagens_doacao

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| id | BIGINT UNSIGNED | Sim | PK |
| doacao_id | BIGINT UNSIGNED | Sim | FK para doacoes |
| caminho | VARCHAR(500) | Sim | Local do arquivo |
| nome_original | VARCHAR(255) | Sim | Nome enviado |
| tipo_mime | VARCHAR(50) | Sim | Ex.: image/jpeg |
| tamanho_bytes | BIGINT UNSIGNED | Sim | Tamanho |
| ordem | TINYINT UNSIGNED | Sim | Ordem de exibição |
| criado_em | DATETIME | Sim | Data do upload |

FK: doacao_id referencia doacoes.id. Restrição: UNIQUE (doacao_id, ordem).

O backend limitará cada doação a cinco imagens. O MySQL armazenará somente metadados e caminhos.

## 5. Tabela interesses

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| id | BIGINT UNSIGNED | Sim | PK |
| doacao_id | BIGINT UNSIGNED | Sim | FK para doacoes |
| instituicao_id | BIGINT UNSIGNED | Sim | FK para usuarios |
| status | VARCHAR(25) | Sim | Estado do interesse |
| manifestado_em | DATETIME | Sim | Data do interesse |
| atualizado_em | DATETIME | Sim | Última alteração |

FKs: doacao_id referencia doacoes.id e instituicao_id referencia usuarios.id.

Estados: PENDENTE, SELECIONADO, NAO_SELECIONADO e CANCELADO.

Restrição: UNIQUE (doacao_id, instituicao_id). Um registro cancelado poderá retornar para PENDENTE. O backend validará o perfil da Instituição, a disponibilidade da doação e somente um interesse selecionado.

## 6. Tabela avaliacoes

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| id | BIGINT UNSIGNED | Sim | PK |
| doacao_id | BIGINT UNSIGNED | Sim | FK para doacoes |
| avaliador_id | BIGINT UNSIGNED | Sim | Quem avaliou |
| avaliado_id | BIGINT UNSIGNED | Sim | Quem recebeu |
| nota | TINYINT UNSIGNED | Sim | 1 a 5 |
| comentario | VARCHAR(500) | Não | Opcional |
| visivel | BOOLEAN | Sim | Verdadeiro por padrão |
| criado_em | DATETIME | Sim | Data da avaliação |
| ocultado_em | DATETIME | Não | Moderação |

FKs: doacao_id referencia doacoes.id; avaliador_id e avaliado_id referenciam usuarios.id.

Restrições: UNIQUE (doacao_id, avaliador_id), CHECK (nota BETWEEN 1 AND 5) e CHECK (avaliador_id <> avaliado_id).

O backend confirmará a finalização e a participação dos usuários.

## 7. Tabela notificacoes

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| id | BIGINT UNSIGNED | Sim | PK |
| usuario_id | BIGINT UNSIGNED | Sim | Destinatário |
| doacao_id | BIGINT UNSIGNED | Não | Referência opcional |
| tipo | VARCHAR(40) | Sim | Tipo controlado |
| mensagem | VARCHAR(500) | Sim | Texto apresentado |
| status | VARCHAR(15) | Sim | NAO_LIDA ou LIDA |
| criado_em | DATETIME | Sim | Criação |
| lido_em | DATETIME | Não | Leitura |

FKs: usuario_id referencia usuarios.id e doacao_id referencia doacoes.id.

Tipos: NOVO_INTERESSE, INSTITUICAO_SELECIONADA, NEGOCIACAO_ENCERRADA, DOACAO_FINALIZADA, DOACAO_CANCELADA, AVALIACAO_RECEBIDA, CONTA_DESATIVADA, CONTA_REATIVADA e DOACAO_MODERADA.

## 8. Tabela tokens_recuperacao_senha

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| id | BIGINT UNSIGNED | Sim | PK |
| usuario_id | BIGINT UNSIGNED | Sim | FK para usuarios |
| token_hash | CHAR(64) | Sim | Hash SHA-256, único |
| expira_em | DATETIME | Sim | Validade |
| utilizado_em | DATETIME | Não | Utilização |
| invalidado_em | DATETIME | Não | Invalidação |
| criado_em | DATETIME | Sim | Solicitação |

FK: usuario_id referencia usuarios.id. Restrição: UNIQUE (token_hash).

Somente o hash será armazenado; o token original seguirá no link enviado por e-mail.

## 9. Tabela historicos_status_doacao

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| id | BIGINT UNSIGNED | Sim | PK |
| doacao_id | BIGINT UNSIGNED | Sim | FK para doacoes |
| responsavel_id | BIGINT UNSIGNED | Não | Usuário responsável |
| status_anterior | VARCHAR(20) | Não | Nulo na criação |
| status_novo | VARCHAR(20) | Sim | Novo estado |
| motivo | VARCHAR(500) | Não | Motivo opcional |
| criado_em | DATETIME | Sim | Data da mudança |

FKs: doacao_id referencia doacoes.id e responsavel_id referencia usuarios.id.

Exemplo: NULL → DISPONIVEL → EM_NEGOCIACAO → DISPONIVEL → EM_NEGOCIACAO → FINALIZADA.

## 10. Tabela registros_moderacao

| Coluna | Tipo MySQL | Obrigatório | Observação |
|---|---|---:|---|
| id | BIGINT UNSIGNED | Sim | PK |
| administrador_id | BIGINT UNSIGNED | Sim | Administrador |
| usuario_alvo_id | BIGINT UNSIGNED | Não | Usuário moderado |
| doacao_alvo_id | BIGINT UNSIGNED | Não | Doação moderada |
| avaliacao_alvo_id | BIGINT UNSIGNED | Não | Avaliação moderada |
| tipo_acao | VARCHAR(30) | Sim | Ação |
| motivo | VARCHAR(500) | Sim | Justificativa |
| criado_em | DATETIME | Sim | Data |

FKs: administrador_id e usuario_alvo_id referenciam usuarios.id; doacao_alvo_id referencia doacoes.id; avaliacao_alvo_id referencia avaliacoes.id.

Exatamente um alvo deverá estar preenchido. Ações: DESATIVAR_USUARIO, REATIVAR_USUARIO, CANCELAR_DOACAO, OCULTAR_AVALIACAO e REEXIBIR_AVALIACAO.

As três FKs opcionais preservam melhor a integridade do que tipo_alvo e alvo_id genéricos.

## 11. Relacionamentos e cardinalidades

| Origem | Cardinalidade | Destino |
|---|---|---|
| Usuário | 1:N | Doações publicadas |
| Usuário | 1:N | Interesses manifestados |
| Doação | 1:N | Interesses recebidos |
| Doação | 1:N | Imagens |
| Doação | 1:N | Avaliações |
| Usuário | 1:N | Avaliações realizadas |
| Usuário | 1:N | Avaliações recebidas |
| Usuário | 1:N | Notificações |
| Doação | 1:0..N | Notificações |
| Usuário | 1:N | Tokens de recuperação |
| Doação | 1:N | Históricos de estado |
| Usuário | 1:0..N | Mudanças de estado |
| Administrador | 1:N | Registros de moderação |

## 12. Diagrama MER em Mermaid

```mermaid
erDiagram
    USUARIOS {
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
    DOACOES {
        BIGINT id PK
        BIGINT doador_id FK
        VARCHAR titulo
        VARCHAR categoria
        VARCHAR descricao
        CHAR estado
        VARCHAR cidade
        VARCHAR bairro
        VARCHAR status
        DATETIME criado_em
        DATETIME atualizado_em
    }
    IMAGENS_DOACAO {
        BIGINT id PK
        BIGINT doacao_id FK
        VARCHAR caminho
        VARCHAR nome_original
        VARCHAR tipo_mime
        BIGINT tamanho_bytes
        TINYINT ordem
        DATETIME criado_em
    }
    INTERESSES {
        BIGINT id PK
        BIGINT doacao_id FK
        BIGINT instituicao_id FK
        VARCHAR status
        DATETIME manifestado_em
        DATETIME atualizado_em
    }
    AVALIACOES {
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
    NOTIFICACOES {
        BIGINT id PK
        BIGINT usuario_id FK
        BIGINT doacao_id FK
        VARCHAR tipo
        VARCHAR mensagem
        VARCHAR status
        DATETIME criado_em
        DATETIME lido_em
    }
    TOKENS_RECUPERACAO_SENHA {
        BIGINT id PK
        BIGINT usuario_id FK
        CHAR token_hash UK
        DATETIME expira_em
        DATETIME utilizado_em
        DATETIME invalidado_em
        DATETIME criado_em
    }
    HISTORICOS_STATUS_DOACAO {
        BIGINT id PK
        BIGINT doacao_id FK
        BIGINT responsavel_id FK
        VARCHAR status_anterior
        VARCHAR status_novo
        VARCHAR motivo
        DATETIME criado_em
    }
    REGISTROS_MODERACAO {
        BIGINT id PK
        BIGINT administrador_id FK
        BIGINT usuario_alvo_id FK
        BIGINT doacao_alvo_id FK
        BIGINT avaliacao_alvo_id FK
        VARCHAR tipo_acao
        VARCHAR motivo
        DATETIME criado_em
    }

    USUARIOS ||--o{ DOACOES : publica
    USUARIOS ||--o{ INTERESSES : manifesta
    DOACOES ||--o{ INTERESSES : recebe
    DOACOES ||--o{ IMAGENS_DOACAO : possui
    DOACOES ||--o{ AVALIACOES : permite
    USUARIOS ||--o{ AVALIACOES : realiza
    USUARIOS ||--o{ AVALIACOES : recebe
    USUARIOS ||--o{ NOTIFICACOES : recebe
    DOACOES o|--o{ NOTIFICACOES : referencia
    USUARIOS ||--o{ TOKENS_RECUPERACAO_SENHA : solicita
    DOACOES ||--o{ HISTORICOS_STATUS_DOACAO : registra
    USUARIOS o|--o{ HISTORICOS_STATUS_DOACAO : realiza
    USUARIOS ||--o{ REGISTROS_MODERACAO : administra
    USUARIOS o|--o{ REGISTROS_MODERACAO : usuario_alvo
    DOACOES o|--o{ REGISTROS_MODERACAO : doacao_alvo
    AVALIACOES o|--o{ REGISTROS_MODERACAO : avaliacao_alvo
```

## 13. Índices recomendados

```text
doacoes(status, criado_em)
doacoes(categoria, status)
doacoes(estado, cidade, status)
doacoes(doador_id, status)
interesses(doacao_id, status)
interesses(instituicao_id, status)
avaliacoes(avaliado_id, visivel)
notificacoes(usuario_id, status, criado_em)
tokens_recuperacao_senha(usuario_id, expira_em)
historicos_status_doacao(doacao_id, criado_em)
registros_moderacao(administrador_id, criado_em)
```

Os índices serão reavaliados quando as consultas da API forem definidas.

## 14. Regras que ficam no backend

O backend será responsável por:

- Garantir perfil DOADOR para o proprietário.
- Garantir perfil INSTITUICAO para o interessado.
- Aceitar interesses somente em doações disponíveis.
- Permitir somente uma Instituição selecionada.
- Limitar cada doação a cinco imagens.
- Aceitar avaliação somente depois da finalização.
- Confirmar a participação do avaliador e do avaliado.
- Permitir gerenciamento somente pelo proprietário.
- Permitir moderação somente para Administrador.
- Validar as transições de estado.
- Liberar contato somente aos participantes selecionados.
- Bloquear ações protegidas de contas inativas.

Essas regras ficarão na camada service do Spring Boot. Operações que alterem mais de uma tabela deverão utilizar transações.

O banco será responsável por chaves, campos obrigatórios, unicidade, checks simples e integridade dos relacionamentos.
