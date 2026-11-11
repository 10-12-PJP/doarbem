# DOCUMENTAÇÃO DA PLATAFORMA DOARBEM

# SUMÁRIO

1. Descrição do projeto
2. Descrição dos usuários
3. Requisitos funcionais
4. Requisitos não funcionais
5. Regras de negócio
6. Diagramas
7. Especificação dos casos de uso
8. Matriz de permissões
9. Glossário e valores controlados

# CAPÍTULO 1 — DESCRIÇÃO DO PROJETO

## 1.1 Descrição geral

O DoarBem é uma plataforma web destinada à divulgação e à intermediação de doações entre pessoas doadoras e organizações que necessitam de recursos, como ONGs, instituições e entidades. A plataforma centraliza informações sobre itens disponíveis e facilita o encontro entre o doador e uma instituição interessada.

Visitantes podem consultar as doações sem criar uma conta. Doadores podem publicar itens e acompanhar interesses. Instituições podem localizar doações e manifestar interesse. O doador escolhe uma instituição, e os contatos são liberados somente aos dois participantes selecionados.

O sistema controla os estados da doação, mantém históricos, apresenta notificações internas, permite avaliações depois da conclusão e oferece moderação administrativa.

## 1.2 Objetivos

- Facilitar a divulgação de itens disponíveis.
- Aproximar doadores de instituições.
- Centralizar buscas, interesses e acompanhamento.
- Proteger os dados pessoais durante a negociação.
- Evitar interesses em doações indisponíveis.
- Registrar histórico e reputação.
- Favorecer o reaproveitamento de itens.

## 1.3 Funcionamento geral

1. Um visitante consulta as doações disponíveis.
2. Doador ou Instituição cria sua conta e entra no sistema.
3. O Doador publica uma doação.
4. Instituições autenticadas manifestam interesse.
5. O Doador seleciona uma Instituição.
6. A doação passa para negociação e os contatos são liberados aos selecionados.
7. Uma negociação malsucedida pode devolver a doação para disponível.
8. Depois da entrega, o Doador finaliza a doação.
9. Os participantes podem se avaliar.
10. O Administrador pode moderar usuários, doações e avaliações.

## 1.4 Escopo do MVP

1. Cadastro de doadores e instituições.
2. Login, logout e autenticação por token.
3. Consulta, edição e desativação do próprio perfil.
4. Recuperação de senha por e-mail.
5. Catálogo público, pesquisa, filtros, ordenação e paginação.
6. Detalhes públicos da doação.
7. Cadastro, edição, imagens e cancelamento de doações.
8. Manifestação e cancelamento de interesse.
9. Seleção de uma Instituição e liberação protegida dos contatos.
10. Encerramento e finalização da negociação.
11. Histórico e notificações internas.
12. Avaliações e reputação.
13. Administração e moderação básica.
14. Termos de Uso e Política de Privacidade.

## 1.5 Fora do escopo do MVP

- Favoritos, chat, geolocalização e mapas.
- Denúncias e relatórios administrativos avançados.
- Aprovação documental de instituições.
- Notificações em tempo real.
- E-mails, exceto recuperação de senha.
- Refresh token e opção “Lembrar de mim”.

# CAPÍTULO 2 — DESCRIÇÃO DOS USUÁRIOS

## 2.1 Visitante

Pode consultar, pesquisar, filtrar e visualizar detalhes públicos. Não pode publicar, demonstrar interesse, acessar contatos ou utilizar o dashboard.

## 2.2 Doador

Pode gerenciar seu perfil, publicar e administrar suas doações, consultar interessados, selecionar uma Instituição, acessar o contato da selecionada, encerrar negociações, finalizar ou cancelar doações, consultar o histórico e avaliar. O perfil será DOADOR;

## 2.3 Instituição

Representa ONG, instituição ou entidade. Pode gerenciar seu perfil, consultar doações, manifestar ou cancelar interesse, acessar o contato do Doador quando selecionada, consultar o histórico e avaliar. O perfil será INSTITUICAO.

## 2.4 Administrador

Pode pesquisar usuários, desativar ou reativar contas, moderar doações, ocultar avaliações e registrar motivos. Não pode acessar senhas, hashes ou tokens, nem editar conteúdo em nome de outro usuário. O perfil ADMIN não estará no cadastro público.

# CAPÍTULO 3 — REQUISITOS FUNCIONAIS

## RF01 — Cadastro de usuários

O sistema deve permitir o cadastro público de Doador e Instituição. O Doador informará nome, CPF, telefone, e-mail, senha e confirmação. A Instituição informará razão social, CNPJ, telefone, e-mail, senha e confirmação.

O sistema validará os dados, impedirá duplicidade de e-mail e CPF/CNPJ, exigirá aceite dos Termos de Uso e da Política de Privacidade e criará a conta como ativa. Data e versão dos termos serão registradas. Administrador não poderá ser criado pelo cadastro público. Não haverá aprovação documental de instituições no MVP.

## RF02 — Login e logout

O sistema deve permitir autenticação por e-mail e senha, emitir JWT válido por 60 minutos e disponibilizar as funções do perfil.

Contas inativas não poderão entrar. A mensagem de credenciais inválidas não revelará se o e-mail existe. No logout, o frontend removerá o token e redirecionará o usuário. “Lembrar de mim” não fará parte do MVP.

## RF03 — Gerenciamento de perfil

O usuário poderá alterar nome ou razão social, telefone e e-mail. O novo e-mail deverá continuar único. CPF/CNPJ, perfil, reputação e situação não poderão ser alterados pelo usuário.

A alteração de senha exigirá a senha atual. O usuário poderá desativar a própria conta, mas deverá antes encerrar doações disponíveis e negociações ativas. Interesses pendentes da Instituição serão cancelados e o histórico será preservado.

## RF04 — Cadastro de doações e imagens

Somente um Doador autenticado poderá publicar. Informará título, categoria, descrição, estado, cidade e bairro. Quantidade e unidade não serão campos; poderão ser informadas na descrição.

Serão aceitas até cinco imagens opcionais em JPG, PNG ou WEBP, com até 5 MB cada. A doação será associada ao Doador e receberá identificador, datas de publicação e atualização e estado DISPONIVEL.

Os arquivos ficarão no diretório configurado pelo backend, enquanto o banco guardará metadados e caminhos. Sem imagens, o frontend usará uma imagem padrão.

## RF05 — Consulta pública de doações

Visitantes e usuários autenticados poderão consultar doações DISPONIVEIS. Serão apresentados título, categoria, descrição, imagens, bairro, cidade, estado, data, nome e reputação do Doador.

CPF, CNPJ, telefone e e-mail não serão públicos. Doações em negociação, finalizadas ou canceladas aparecerão somente em áreas autorizadas.

## RF06 — Pesquisa, filtros, ordenação e paginação

O sistema permitirá pesquisa textual por título e descrição sem diferenciar maiúsculas de minúsculas. Cidade e bairro serão filtros próprios, informados por texto; estado será selecionado em uma lista.

Os filtros serão categoria, estado, cidade e bairro e poderão ser combinados ou limpos. A ordenação oferecerá mais recentes, como padrão, e mais antigas. Cada página terá até 12 resultados. Sem resultados, será exibida uma mensagem adequada.

## RF07 — Interesse em doação

Somente uma Instituição autenticada poderá demonstrar interesse em doação DISPONIVEL. O interesse começará como PENDENTE.

Uma Instituição não poderá possuir dois interesses ativos na mesma doação e poderá cancelar seu interesse pendente. Somente o Doador proprietário verá os interessados. Antes da seleção, serão apresentados razão social, reputação e data do interesse, sem telefone ou e-mail.

## RF08 — Seleção e contato

Somente o Doador proprietário poderá selecionar uma Instituição interessada. A doação passará para EM_NEGOCIACAO, o interesse escolhido para SELECIONADO e novos interesses serão bloqueados.

Telefone e e-mail serão liberados somente entre o Doador e a Instituição selecionada. CPF e CNPJ nunca serão meios de contato. O endereço exato não será armazenado; a retirada será combinada fora da plataforma.

## RF09 — Gerenciamento do fluxo da doação

O sistema controlará os estados DISPONIVEL, EM_NEGOCIACAO, FINALIZADA e CANCELADA.

O Doador proprietário poderá selecionar uma Instituição, encerrar negociação malsucedida, finalizar ou cancelar. Ao encerrar negociação malsucedida, o interesse selecionado será cancelado, os demais continuarão pendentes e a doação voltará a DISPONIVEL.

Ao finalizar, interesses pendentes se tornarão NAO_SELECIONADO. Ao cancelar, todos os interesses ativos serão encerrados. Doações não serão excluídas fisicamente. O Administrador poderá cancelar por moderação, registrando o motivo.

## RF10 — Histórico

O histórico será consultado pelos endpoints autenticados `GET /api/doacoes/minhas` e `GET /api/interesses/meus`. O usuário será identificado pelo JWT; não será aceito um identificador de usuário enviado pelo cliente.

`GET /api/doacoes/minhas` será exclusivo do perfil DOADOR e aceitará o filtro opcional `status`, além de `pagina`, `tamanho` e `ordenacao`. Sem filtro de status, serão incluídas doações de todos os estados.

`GET /api/interesses/meus` será exclusivo do perfil INSTITUICAO e aceitará somente o filtro opcional `statusInteresse`, além de `pagina`, `tamanho` e `ordenacao`. Sem filtro, serão incluídos interesses de todos os estados. O status atual da doação será informado no resultado, mas não será um filtro deste endpoint.

Ambos retornarão páginas, com `pagina=0`, `tamanho=12` e ordenação decrescente como padrões. O tamanho máximo será 12; a prévia da Visão geral poderá solicitar três itens. Doações serão ordenadas por data de criação e interesses por data de manifestação, usando o ID como desempate.

O histórico do Doador apresentará os dados da doação, a quantidade de interesses pendentes e, quando existir um interesse atualmente SELECIONADO, a instituição selecionada e sua reputação. O histórico da Instituição apresentará os dados da manifestação e da doação, incluindo os estados atuais de ambas. `podeAvaliar` indicará se o usuário ainda pode avaliar aquela doação finalizada; a API de criação continuará validando essa permissão.

Os resultados não incluirão telefone, e-mail ou documento. O contato permanecerá disponível somente pelo endpoint protegido próprio. O histórico refletirá o estado atual das doações e interesses; não haverá no MVP uma trilha separada de cada transição de status. Registros finalizados e cancelados permanecerão consultáveis.

## RF11 — Avaliações e reputação

Depois da finalização, o Doador poderá avaliar a Instituição selecionada e a Instituição poderá avaliar o Doador. Cada participante poderá fazer uma única avaliação por doação e não poderá avaliar a si mesmo.

A nota de 1 a 5 será obrigatória. O comentário será opcional e terá até 500 caracteres. A avaliação não poderá ser editada ou excluída pelo autor no MVP. O Administrador poderá ocultar conteúdo inadequado.

A reputação será a média das avaliações públicas recebidas. Avaliações ocultas não participarão do cálculo. Sem avaliações, o sistema informará essa condição.

## RF12 — Notificações internas

O sistema armazenará notificações de novo interesse, seleção, negociação encerrada, doação finalizada ou cancelada, avaliação recebida, alteração administrativa da conta e moderação da doação.

Cada notificação terá destinatário, tipo, mensagem, data e hora, situação e referência opcional à doação. Os estados serão NAO_LIDA e LIDA. O usuário poderá marcar uma ou todas como lidas.

Não será exigido tempo real. E-mails serão usados somente para recuperação de senha.

## RF13 — Administração e moderação

O Administrador poderá listar, pesquisar e filtrar usuários por perfil e situação, visualizar dados necessários, desativar e reativar contas.

Também poderá pesquisar e filtrar doações por usuário, categoria e estado, visualizar conteúdo e imagens e cancelar publicações. Poderá ocultar avaliações inadequadas.

Toda moderação registrará administrador, ação, alvo, motivo, data e hora. Os dados permanecerão armazenados. O Administrador não poderá acessar senhas, hashes ou tokens.

## RF14 — Recuperação de senha

O sistema permitirá solicitar recuperação por e-mail. A resposta pública será genérica, exista ou não uma conta.

Para conta existente, será criado um token aleatório, protegido, de uso único e válido por 30 minutos. Tokens anteriores serão invalidados e um link será enviado. A nova senha seguirá as regras do cadastro. A senha nunca será enviada por e-mail.

# CAPÍTULO 4 — REQUISITOS NÃO FUNCIONAIS

## RNF01 — Segurança

O sistema utilizará BCrypt para senhas, JWT e autorização no backend por perfil e propriedade. O JWT valerá 60 minutos e ficará no sessionStorage.

Em ambiente publicado serão usados HTTPS e CORS restrito. Haverá validação no backend, mensagens genéricas de autenticação, proteção de upload e erros sem stack trace. Senhas, tokens e credenciais não poderão ser enviados ao frontend ou incluídos no repositório.

## RNF02 — Disponibilidade

O sistema permanecerá disponível enquanto seu ambiente estiver em execução, exceto durante manutenções ou indisponibilidade dos serviços utilizados. O projeto acadêmico não assume garantia formal de disponibilidade contínua.

## RNF03 — Desempenho

Operações comuns deverão responder em até três segundos nas condições do ambiente de demonstração. Upload e envio de e-mail não entram nesse limite. Listagens serão paginadas, consultas frequentes usarão índices e imagens não serão retornadas como Base64 no JSON.

## RNF04 — Usabilidade

A interface possuirá mensagens claras, campos obrigatórios identificados e estados de carregamento, sucesso, erro, vazio e desabilitado. Ações destrutivas solicitarão confirmação e o padrão visual será preservado.

## RNF05 — Responsividade

As páginas funcionarão em celular, tablet e computador. Cabeçalho, menu, formulários, cards, filtros, dashboard, tabelas administrativas, modais e galerias deverão se adaptar.

## RNF06 — Compatibilidade

As funções principais serão verificadas nas versões atuais de Google Chrome, Microsoft Edge e Mozilla Firefox. Safari será desejável, mas não obrigatório sem ambiente para teste.

## RNF07 — Privacidade e proteção de dados

O sistema adotará princípios básicos inspirados na LGPD, limitando coleta e exposição às finalidades da plataforma. CPF/CNPJ não serão públicos; contatos serão liberados somente aos selecionados; senhas e tokens nunca serão retornados; o aceite dos termos será registrado; a conta poderá ser desativada; e somente bairro, cidade e estado serão armazenados na doação.

## RNF08 — Manutenibilidade

O backend será organizado nas camadas controller, service, repository,
model, dto, security e exception.

O pacote model conterá as entidades JPA e as enumerações do domínio.
Conversões simples entre entidades e DTOs poderão ser realizadas nos
services ou por métodos específicos nos próprios DTOs, sem a exigência
de uma camada mapper separada.

Pacotes adicionais, como config, somente serão criados quando houver uma
necessidade concreta de configuração que não pertença ao pacote security.

Regras de negócio não ficarão nos controllers, entidades JPA não serão
utilizadas como respostas públicas da API e duplicidade de código deverá
ser evitada. Frontend, backend e documentação permanecerão organizados.

## RNF09 — Integridade dos dados

A integridade será protegida por validação no frontend, validação obrigatória no backend e constraints no MySQL. O sistema garantirá unicidade, relacionamentos válidos, transições permitidas, apenas uma Instituição selecionada e transações nas operações importantes.

## RNF10 — Acessibilidade básica

O frontend oferecerá navegação por teclado, labels, texto alternativo, ícones decorativos ocultos de leitores de tela, foco visível, contraste legível, mensagens acessíveis e controle básico de foco em modais.

## RNF11 — Configuração e portabilidade

Credenciais e segredos usarão variáveis de ambiente. O repositório fornecerá exemplos sem valores reais. O README explicará a configuração, e o projeto e o banco de demonstração poderão ser executados em outro computador.

As configurações incluirão conexão do banco, segredo JWT, e-mail e diretório de upload.

## RNF12 — Logs e rastreabilidade

O backend registrará inicialização, encerramento, erros inesperados, falhas relevantes de autenticação, ações administrativas e mudanças importantes da doação. Logs não conterão senha, token completo, CPF/CNPJ completo ou dados sensíveis desnecessários.

# CAPÍTULO 5 — REGRAS DE NEGÓCIO

## RN01 — CPF/CNPJ único e válido

Doador utilizará CPF e Instituição utilizará CNPJ. A interface aceitará pontuação, mas o banco armazenará somente números. Os dígitos verificadores serão validados, e um documento não pertencerá a mais de uma conta.

## RN02 — E-mail único

Um e-mail não pertencerá a mais de uma conta. Será armazenado em minúsculas e sem espaços externos. Sua alteração dependerá da disponibilidade do novo endereço.

## RN03 — Fluxo da doação

Transições permitidas:

- DISPONIVEL para EM_NEGOCIACAO.
- EM_NEGOCIACAO para FINALIZADA.
- EM_NEGOCIACAO para DISPONIVEL.
- DISPONIVEL para CANCELADA.
- EM_NEGOCIACAO para CANCELADA.

## RN04 — Avaliação

Somente participantes de uma doação finalizada poderão se avaliar. Será permitida uma avaliação por avaliador e por doação, com nota entre 1 e 5 e comentário opcional. Avaliações ocultas não participarão da reputação.

## RN05 — Interesse

Somente Instituições podem demonstrar interesse em doações disponíveis. Uma Instituição não poderá possuir dois interesses ativos na mesma doação. Os estados serão PENDENTE, SELECIONADO, NAO_SELECIONADO e CANCELADO.

## RN06 — Doação finalizada

Não receberá interesses, permanecerá no histórico e permitirá avaliações. Interesses pendentes serão alterados para NAO_SELECIONADO.

## RN07 — Exposição pública

Somente doações disponíveis serão públicas. Dados de contato, CPF e CNPJ não serão apresentados.

## RN08 — Liberação do contato

Telefone e e-mail serão liberados somente depois da seleção e apenas entre o Doador proprietário e a Instituição selecionada.

## RN09 — Negociação malsucedida

O interesse selecionado será cancelado, os demais continuarão pendentes e a doação voltará a DISPONIVEL.

## RN10 — Cancelamento e histórico

Doações, interesses e usuários com histórico não serão excluídos fisicamente. Cancelamento ou desativação preservará os relacionamentos.

## RN11 — Imagens

Uma doação poderá possuir até cinco imagens opcionais, com até 5 MB cada, em JPG, PNG ou WEBP. O backend validará o tipo real do arquivo.

## RN12 — Situação da conta

Contas serão ATIVAS ou INATIVAS. Contas inativas não poderão entrar ou executar ações protegidas. A reativação será administrativa.

## RN13 — Recuperação de senha

O token será individual, protegido, válido por 30 minutos e usado uma vez. Uma nova solicitação invalidará tokens anteriores.

## RN14 — Moderação

Toda ação registrará administrador, alvo, motivo, data e hora. O Administrador não alterará conteúdo em nome do autor; poderá desativar ou reativar usuários, cancelar doações e ocultar ou reexibir avaliações.

## RN15 — Notificações

Cada notificação pertencerá a um destinatário e terá estado NAO_LIDA ou LIDA. Somente o destinatário poderá consultar e alterar a leitura.

## RN16 — Aceite dos termos

O cadastro dependerá do aceite dos Termos de Uso e da Política de Privacidade. Data e versão aceitas serão registradas.

# CAPÍTULO 6 — DIAGRAMAS

Os diagramas serão produzidos na Fase 2, após a aprovação desta documentação.

## 6.1 Diagrama entidade-relacionamento

Deverá considerar inicialmente Usuário, Doação, Imagem da Doação, Interesse, Avaliação, Notificação, Token de Recuperação de Senha e Registro de Moderação.

## 6.2 Diagrama de classes

Deverá representar entidades, enumerações e relacionamentos aprovados. Quantidade e unidade não existirão como atributos da doação.

# CAPÍTULO 7 — ESPECIFICAÇÃO DOS CASOS DE USO

Todos os casos seguem o padrão de ator, objetivo, pré-condições, fluxo principal, exceções, pós-condições e relacionamentos.

## UC01 — Cadastro de usuário

**Ator:** Visitante.

**Objetivo:** Criar uma conta de Doador ou Instituição.

**Pré-condições:** E-mail e CPF/CNPJ ainda não cadastrados; aceite dos termos.

**Fluxo principal:**

1. O Visitante seleciona o tipo de conta.
2. Informa seus dados e define a senha.
3. Aceita os termos e envia o formulário.
4. O sistema valida dados e unicidade.
5. O sistema cria a conta ativa e redireciona para o login.

**Exceções:** Dados inválidos, senhas diferentes, termos não aceitos, e-mail ou documento já utilizado.

**Pós-condições:** Conta ativa criada com perfil permitido.

**Relacionamentos:** RF01; RN01, RN02 e RN16.

## UC02 — Login e logout

**Ator:** Doador, Instituição ou Administrador.

**Objetivo:** Iniciar e encerrar o acesso autenticado.

**Pré-condições:** Conta cadastrada e ativa.

**Fluxo principal:** O usuário informa e-mail e senha; o sistema valida, emite o JWT e apresenta as funções autorizadas. No logout, o token é removido.

**Exceções:** Credenciais inválidas, conta inativa ou token expirado.

**Pós-condições:** Sessão iniciada ou encerrada sem exposição de credenciais.

**Relacionamentos:** RF02; RN12.

## UC03 — Gerenciamento de perfil

**Ator:** Usuário autenticado.

**Objetivo:** Consultar e alterar seus dados permitidos.

**Pré-condições:** Autenticação válida.

**Fluxo principal:** O usuário altera nome/razão social, telefone ou e-mail; o sistema valida e salva. Para trocar a senha, informa a atual e a nova.

**Exceções:** E-mail já usado, dados inválidos ou senha atual incorreta.

**Pós-condições:** Perfil atualizado sem modificar documento, perfil, reputação ou situação.

**Relacionamentos:** RF03; RN01, RN02 e RN12.

## UC04 — Desativação da própria conta

**Ator:** Doador ou Instituição.

**Objetivo:** Desativar o acesso preservando o histórico.

**Pré-condições:** Autenticação válida e ausência de negociação ativa.

**Fluxo principal:** O usuário solicita e confirma; o sistema encerra interesses aplicáveis e torna a conta inativa.

**Exceções:** Doação disponível ou negociação ativa exige encerramento prévio.

**Pós-condições:** Conta inativa e histórico preservado.

**Relacionamentos:** RF03; RN10 e RN12.

## UC05 — Recuperação de senha

**Ator:** Visitante com conta cadastrada.

**Objetivo:** Definir nova senha sem autenticação.

**Pré-condições:** Acesso ao e-mail cadastrado.

**Fluxo principal:** O usuário informa o e-mail, recebe resposta genérica, acessa o link, informa a nova senha e o sistema valida o token e atualiza o hash.

**Exceções:** E-mail inexistente, token inválido, expirado ou utilizado, ou senha inválida.

**Pós-condições:** Senha atualizada e token invalidado quando a solicitação for válida.

**Relacionamentos:** RF14; RN13.

## UC06 — Consulta pública de doações

**Ator:** Visitante ou usuário autenticado.

**Objetivo:** Consultar doações disponíveis e detalhes públicos.

**Pré-condições:** Sistema disponível.

**Fluxo principal:** O ator acessa o catálogo, navega pelos resultados e abre uma doação.

**Exceções:** Nenhuma doação disponível ou página inexistente.

**Pós-condições:** Nenhum dado alterado e nenhum contato privado exposto.

**Relacionamentos:** RF05; RN07.

## UC07 — Pesquisa e filtros

**Ator:** Visitante ou usuário autenticado.

**Objetivo:** Localizar doações.

**Pré-condições:** Acesso ao catálogo.

**Fluxo principal:** O ator informa um termo para pesquisar no título ou na descrição, escolhe filtros de categoria e localização e a ordenação, e recebe uma página com até 12 resultados.

**Exceções:** Nenhum critério, nenhum resultado ou limpeza dos filtros.

**Pós-condições:** Apenas doações disponíveis são apresentadas.

**Relacionamentos:** RF06; RN07.

## UC08 — Cadastro de doação

**Ator:** Doador.

**Objetivo:** Publicar um item.

**Pré-condições:** Conta ativa, autenticada e com perfil DOADOR.

**Fluxo principal:** O Doador informa título, categoria, descrição e localização, adiciona opcionalmente imagens e confirma. O sistema cria a doação como disponível.

**Exceções:** Campo inválido, mais de cinco imagens, tipo inválido ou arquivo maior que 5 MB.

**Pós-condições:** Doação associada ao Doador e visível publicamente.

**Relacionamentos:** RF04; RN03 e RN11.

## UC09 — Edição e cancelamento de doação

**Ator:** Doador proprietário.

**Objetivo:** Corrigir informações ou cancelar uma publicação.

**Pré-condições:** Autenticação válida e propriedade da doação.

**Fluxo principal:** O Doador altera dados permitidos ou confirma o cancelamento; o sistema valida o estado e registra a ação.

**Exceções:** Usuário não proprietário, estado incompatível ou dados inválidos.

**Pós-condições:** Doação atualizada ou cancelada, sem exclusão física.

**Relacionamentos:** RF09; RN03 e RN10.

## UC10 — Manifestação de interesse

**Ator:** Instituição.

**Objetivo:** Registrar interesse em doação disponível.

**Pré-condições:** Conta ativa, perfil INSTITUICAO, doação disponível e ausência de interesse ativo duplicado.

**Fluxo principal:** A Instituição confirma o interesse; o sistema registra como pendente e notifica o Doador.

**Exceções:** Doação indisponível ou interesse ativo já existente.

**Pós-condições:** Interesse pendente associado à Instituição e à doação.

**Relacionamentos:** RF07 e RF12; RN05.

## UC11 — Cancelamento do interesse

**Ator:** Instituição interessada.

**Objetivo:** Cancelar seu interesse pendente.

**Pré-condições:** Interesse próprio e pendente.

**Fluxo principal:** A Instituição solicita e confirma; o sistema altera o interesse para CANCELADO.

**Exceções:** Interesse selecionado, encerrado ou pertencente a outro usuário.

**Pós-condições:** Interesse cancelado e preservado no histórico.

**Relacionamentos:** RF07; RN05 e RN10.

## UC12 — Seleção de Instituição

**Ator:** Doador proprietário.

**Objetivo:** Selecionar uma Instituição para negociar.

**Pré-condições:** Doação disponível e interesse pendente.

**Fluxo principal:** O Doador seleciona um interessado; o sistema inicia a negociação, bloqueia novos interesses, libera os contatos e notifica a Instituição.

**Exceções:** Interesse não pendente, doação em outro estado ou usuário não proprietário.

**Pós-condições:** Negociação iniciada e contatos liberados somente aos participantes.

**Relacionamentos:** RF08 e RF09; RN03, RN05 e RN08.

## UC13 — Negociação sem sucesso

**Ator:** Doador proprietário.

**Objetivo:** Encerrar a negociação e disponibilizar novamente a doação.

**Pré-condições:** Doação em negociação.

**Fluxo principal:** O Doador confirma; o sistema cancela o interesse selecionado, mantém os demais pendentes, devolve a doação para DISPONIVEL e notifica.

**Exceções:** Doação em estado incompatível ou usuário não proprietário.

**Pós-condições:** Doação novamente pública e apta a receber interesses.

**Relacionamentos:** RF09 e RF12; RN03 e RN09.

## UC14 — Finalização da doação

**Ator:** Doador proprietário.

**Objetivo:** Registrar a conclusão da entrega.

**Pré-condições:** Doação em negociação e Instituição selecionada.

**Fluxo principal:** O Doador confirma; o sistema finaliza, encerra os demais interesses, atualiza históricos, notifica e habilita avaliações.

**Exceções:** Estado incompatível ou usuário não proprietário.

**Pós-condições:** Doação finalizada e indisponível no catálogo.

**Relacionamentos:** RF09, RF10, RF11 e RF12; RN03, RN04 e RN06.

## UC15 — Avaliação

**Ator:** Doador ou Instituição selecionada.

**Objetivo:** Avaliar a contraparte.

**Pré-condições:** Participação em doação finalizada e ausência de avaliação anterior do mesmo avaliador.

**Fluxo principal:** O usuário escolhe a nota, informa opcionalmente comentário e confirma; o sistema registra e recalcula a reputação.

**Exceções:** Nota inválida, duplicidade, doação não finalizada ou usuário sem participação.

**Pós-condições:** Avaliação registrada e reputação atualizada.

**Relacionamentos:** RF11; RN04.

## UC16 — Gerenciamento de notificações

**Ator:** Usuário autenticado.

**Objetivo:** Consultar e marcar notificações como lidas.

**Pré-condições:** Autenticação válida.

**Fluxo principal:** O usuário acessa suas notificações, abre uma ou marca todas como lidas.

**Exceções:** Nenhuma notificação ou tentativa de acessar notificação alheia.

**Pós-condições:** Situação de leitura atualizada.

**Relacionamentos:** RF12; RN15.

## UC17 — Moderação administrativa

**Ator:** Administrador.

**Objetivo:** Moderar usuários, doações e avaliações.

**Pré-condições:** Conta ADMIN ativa e autenticada.

**Fluxo principal:** O Administrador pesquisa o recurso, escolhe a ação, informa o motivo e confirma; o sistema aplica e registra a moderação.

**Exceções:** Recurso inexistente, estado incompatível, motivo ausente ou usuário não autorizado.

**Pós-condições:** Recurso moderado sem exclusão do histórico.

**Relacionamentos:** RF13; RN10, RN12 e RN14.

# CAPÍTULO 8 — MATRIZ DE PERMISSÕES

| Funcionalidade | Visitante | Doador | Instituição | Administrador |
|---|---:|---:|---:|---:|
| Consultar catálogo público | Sim | Sim | Sim | Sim |
| Criar conta pública | Sim | Sim | Sim | Não |
| Gerenciar o próprio perfil | Não | Sim | Sim | Sim |
| Cadastrar doação | Não | Sim | Não | Não |
| Editar ou cancelar doação | Não | Proprietário | Não | Moderação |
| Demonstrar interesse | Não | Não | Sim | Não |
| Cancelar interesse | Não | Não | Próprio | Não |
| Ver interessados | Não | Proprietário | Não | Não |
| Selecionar Instituição | Não | Proprietário | Não | Não |
| Ver contato protegido | Não | Se envolvido | Se selecionada | Não |
| Finalizar negociação | Não | Proprietário | Não | Não |
| Consultar histórico | Não | Próprio | Próprio | Próprio |
| Avaliar | Não | Quando autorizado | Quando autorizada | Não |
| Consultar notificações | Não | Próprias | Próprias | Próprias |
| Gerenciar usuários | Não | Não | Não | Sim |
| Moderar doações e avaliações | Não | Não | Não | Sim |

# CAPÍTULO 9 — GLOSSÁRIO E VALORES CONTROLADOS

## 9.1 Perfis

- DOADOR
- INSTITUICAO
- ADMIN

## 9.2 Situação do usuário

- ATIVA
- INATIVA

## 9.3 Estado da doação

- DISPONIVEL
- EM_NEGOCIACAO
- FINALIZADA
- CANCELADA

## 9.4 Estado do interesse

- PENDENTE
- SELECIONADO
- NAO_SELECIONADO
- CANCELADO

## 9.5 Estado da notificação

- NAO_LIDA
- LIDA

## 9.6 Categorias

- ALIMENTOS
- ROUPAS
- MOVEIS
- HIGIENE
- BRINQUEDOS
- OUTROS

## 9.7 Validações gerais

| Campo | Regra |
|---|---|
| Nome ou razão social | Obrigatório, de 3 a 120 caracteres |
| CPF/CNPJ | Obrigatório, válido, único e salvo sem pontuação |
| E-mail | Obrigatório, válido, único, em minúsculas e até 150 caracteres |
| Telefone | Obrigatório e salvo com 10 ou 11 números |
| Senha | De 8 a 72 caracteres, com pelo menos uma letra e um número |
| Título | Obrigatório, de 5 a 80 caracteres |
| Descrição | Obrigatória, de 20 a 600 caracteres |
| Comentário da avaliação | Opcional, até 500 caracteres |
| Imagem | JPG, PNG ou WEBP, até 5 MB |
| Imagens por doação | Até cinco |
