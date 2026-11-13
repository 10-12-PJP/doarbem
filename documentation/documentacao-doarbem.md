# DOCUMENTAÇÃO DA PLATAFORMA DOARBEM

# SUMÁRIO

1. Descrição do projeto
2. Descrição dos usuários
3. Requisitos funcionais
4. Requisitos não funcionais
5. Regras de negócio
6. Especificação dos casos de uso
7. Matriz de permissões
8. Glossário e valores controlados

# CAPÍTULO 1 - DESCRIÇÃO DO PROJETO

## 1.1 Descrição geral

O DoarBem é uma plataforma web destinada à divulgação e à intermediação de doações entre pessoas doadoras e organizações que necessitam de recursos, como ONGs, instituições e entidades. A plataforma centraliza informações sobre itens disponíveis e facilita o encontro entre o doador e uma instituição interessada.

Visitantes podem consultar as doações sem criar uma conta. Doadores podem publicar itens e acompanhar interesses. Instituições podem localizar doações e manifestar interesse. O doador escolhe uma instituição e os contatos são liberados para ambos, após a conclusão positiva da doação o sistema permite ambos se avaliarem.

## 1.2 Objetivos

- Facilitar a divulgação de doações disponíveis.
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

## 1.4 Escopo do MVP

1. Cadastro de doadores e instituições.
2. Login, logout e autenticação por token.
3. Consulta, edição e desativação da própria conta.
4. Catálogo público, pesquisa, filtros, ordenação e paginação.
5. Detalhes públicos da doação.
6. Cadastro, edição e cancelamento de doações.
7. Manifestação e cancelamento de interesse.
8. Seleção de uma Instituição e liberação protegida dos contatos.
9. Encerramento e finalização da negociação.
10. Histórico de doações e interesses.
11. Avaliações e reputação.
12. Visão geral/dashboard

## 1.5 Fora do escopo do MVP

- Favoritos, chat, geolocalização e mapas.
- Upload de imagens.
- Administração, moderação, denúncias, relatórios e histórico administrativos.
- Aprovação documental de instituições.
- Notificações internas.
- E-mails e recuperação de senha.
- Refresh token e opção “Lembrar de mim”.

# CAPÍTULO 2 - DESCRIÇÃO DOS USUÁRIOS

## 2.1 Visitante

Pode consultar, pesquisar, filtrar e visualizar detalhes públicos. Não pode publicar, demonstrar interesse, acessar contatos ou utilizar o dashboard.

## 2.2 Doador

Pode ver e gerenciar seu perfil, desativar sua conta, publicar e administrar suas doações, consultar interessados, selecionar uma Instituição, acessar o contato da selecionada, encerrar negociações, finalizar ou cancelar doações, consultar o histórico e avaliar. O perfil será DOADOR.

## 2.3 Instituição

Representa ONG, instituição ou entidade. Pode ver e gerenciar seu perfil, desativar sua conta, consultar doações, manifestar ou cancelar interesse, acessar o contato do Doador quando selecionada, consultar o histórico e avaliar. O perfil será INSTITUICAO.

## 2.4 Administrador (Fora do MVP)

O perfil ADMIN é previsto no modelo do sistema, mas não possui funcionalidades disponíveis nesta versão. As operações de administração e moderação serão implementadas em uma versão futura.

# CAPÍTULO 3 - REQUISITOS FUNCIONAIS

## RF01 - Cadastro de usuários

O sistema deve permitir o cadastro público de Doador e Instituição. O formulário solicitará nome, documento (CPF ou CNPJ), telefone, e-mail, senha e confirmação da senha. A interface validará se a senha e sua confirmação coincidem; o backend receberá apenas a senha. O perfil será definido pelo tipo de documento válido: CPF para Doador e CNPJ para Instituição. Para ambos os perfis, o backend armazenará o nome no campo nome.

O sistema validará o documento, impedirá a duplicidade de e-mail e CPF/CNPJ e normalizará e-mail e documento antes de armazená-los. A senha deverá ter de 8 a 72 caracteres, com pelo menos uma letra, um número e um caractere especial. O cadastro exigirá o aceite conjunto dos Termos de Uso e da Política de Privacidade e criará a conta como ativa. O sistema registrará a data do aceite e a versão vigente dos termos. Administrador não poderá ser criado pelo cadastro público.

## RF02 - Login e logout

O sistema deve autenticar usuários por e-mail e senha. O e-mail será normalizado antes da busca. Contas inativas não poderão entrar, e mensagens de falha de autenticação não revelarão se o e-mail está cadastrado. Em caso de sucesso, o sistema emitirá um JWT com a identificação e o perfil do usuário, válido por 60 minutos.

No logout, o frontend removerá o token armazenado no navegador e redirecionará o usuário para a tela de login. O backend não possui endpoint de logout nem invalida o token emitido; portanto, um token que ainda esteja válido continuará aceito até expirar.

## RF03 - Gerenciamento de perfil

O usuário poderá consultar seu próprio perfil e atualizar nome, telefone e e-mail. O e-mail deverá ser único. Documento, perfil, reputação e situação não poderão ser alterados pela operação de edição do perfil. A desativação da própria conta será uma operação separada.

Para alterar a senha, o usuário deverá informar a senha atual, a nova senha e a confirmação da nova senha. O sistema validará a senha atual, a igualdade entre a nova senha e sua confirmação e os requisitos da nova senha: de 8 a 72 caracteres, com pelo menos uma letra, um número e um caractere especial.

O usuário poderá desativar a própria conta. A desativação encerrará automaticamente as operações ativas relacionadas. Doações e Interesses pendentes passarão para cancelados e o histórico será preservado.

## RF04 - Cadastro de doações

Somente um Doador autenticado poderá cadastrar uma doação. Deverá informar título, categoria, descrição, estado (sigla válida), cidade e bairro. Título, categoria, descrição e localização serão obrigatórios; título deverá ter de 5 a 80 caracteres, descrição de 20 a 600 caracteres, e cidade e bairro até 100 caracteres cada.

A doação será associada ao Doador autenticado e receberá identificador, datas de criação e atualização e status inicial DISPONIVEL.

O Doador proprietário poderá editar parcialmente os dados da doação enquanto ela estiver DISPONIVEL. Doações em negociação, finalizadas ou canceladas não poderão ser editadas.

## RF05 - Consulta pública de doações

Visitantes e usuários autenticados poderão consultar doações com status DISPONIVEL. A listagem apresentará título, nome do Doador, categoria, descrição, bairro, cidade, estado, status e datas de criação e atualização. O detalhe da doação apresentará esses dados e a reputação do Doador. Imagens não serão exibidas no MVP.

CPF, CNPJ, telefone e e-mail não serão apresentados. Doações em negociação, finalizadas ou canceladas não serão exibidas na consulta pública; poderão ser consultadas por usuários autorizados nos históricos.

## RF06 - Pesquisa, filtros, ordenação e paginação

O catálogo permitirá pesquisar doações disponíveis por trechos do título ou da descrição, sem diferenciar maiúsculas de minúsculas. Também permitirá filtrar por categoria, estado, cidade e bairro. Cidade e bairro serão comparados pelo valor completo, sem diferenciar maiúsculas de minúsculas; o estado será informado por sua sigla. Os filtros poderão ser combinados ou removidos.

Os resultados serão ordenados pela data de criação: mais recentes primeiro por padrão, ou mais antigas quando solicitado. A consulta será paginada, com página inicial 0 e até 12 resultados por página. Serão exibidas apenas doações com status DISPONIVEL. Quando não houver resultados, a interface apresentará uma mensagem adequada.

## RF07 - Interesse em doação

Somente uma Instituição autenticada e ativa poderá manifestar interesse em uma doação DISPONIVEL. O interesse será registrado como PENDENTE. Uma Instituição não poderá manter mais de um interesse ativo na mesma doação e poderá cancelar o próprio interesse enquanto estiver PENDENTE. Se cancelar e depois manifestar interesse novamente, com a doação ainda disponível, o interesse será reativado como PENDENTE.

Somente o Doador proprietário poderá consultar os interessados de sua doação. A lista apresentará nome da Instituição, status e data de manifestação, além de sua reputação. Não serão apresentados documento, telefone ou e-mail.

## RF08 - Seleção e contato

Somente o Doador proprietário poderá selecionar uma Instituição cujo interesse esteja PENDENTE, enquanto a doação estiver DISPONIVEL. A seleção alterará a doação para EM_NEGOCIACAO e o interesse escolhido para SELECIONADO. Enquanto a doação estiver em negociação, não será possível manifestar novos interesses.

Durante a negociação, o Doador e a Instituição selecionada poderão consultar, por meio de acesso autenticado, o nome, o e-mail e o telefone um do outro. Nenhum outro usuário poderá acessar esses dados. CPF e CNPJ não serão apresentados como meios de contato. O sistema armazenará apenas bairro, cidade e estado; o endereço exato e a retirada serão combinados fora da plataforma.

## RF09 - Gerenciamento do fluxo da doação

O sistema controlará os status DISPONIVEL, EM_NEGOCIACAO, FINALIZADA e CANCELADA.

Somente o Doador proprietário poderá encerrar a negociação, finalizar ou cancelar a doação. Para encerrar uma negociação malsucedida, a doação deverá estar EM_NEGOCIACAO: o interesse selecionado passará para CANCELADO, os demais interesses PENDENTES continuarão pendentes e a doação voltará para DISPONIVEL.

Para finalizar, a doação deverá estar EM_NEGOCIACAO e ter uma Instituição selecionada. A doação passará para FINALIZADA; os interesses pendentes passarão para NAO_SELECIONADO, e o interesse selecionado permanecerá SELECIONADO.

O Doador poderá cancelar a doação quando estiver DISPONIVEL ou EM_NEGOCIACAO. Ela passará para CANCELADA, e os interesses PENDENTES ou SELECIONADOS passarão para CANCELADO. Doações não serão excluídas fisicamente; permanecerão no histórico.

## RF10 - Histórico

O Doador poderá consultar seu histórico de doações e filtrar os registros pelo status da doação. A Instituição poderá consultar seu histórico de interesses e filtrá-lo pelo status do interesse; o status atual da doação será apresentado, mas não será um filtro.

Os históricos serão paginados, com até 12 registros por página, e ordenados do mais recente para o mais antigo. O histórico do Doador apresentará a quantidade de interesses pendentes e, quando houver, a Instituição selecionada. O histórico da Instituição apresentará os dados do interesse e da doação. Ambos indicarão quando o usuário ainda poderá avaliar a doação.

Registros finalizados e cancelados permanecerão consultáveis.

## RF11 - Avaliações e reputação

Após a finalização da doação, o Doador e a Instituição selecionada poderão avaliar um ao outro, uma única vez por doação. Somente os participantes poderão avaliar, e não será permitida autoavaliação.

A nota de 1 a 5 será obrigatória, e o comentário será opcional, com até 500 caracteres. No MVP, o autor não poderá editar ou excluir a avaliação.

A reputação será calculada pela média das avaliações visíveis e apresentada com a quantidade de avaliações recebidas. Sem avaliações, não haverá média.

## RF12 - Visão geral

O sistema apresentará a cada usuário um resumo de suas atividades e sua reputação. Para o Doador, mostrará o total de doações publicadas(DISPONIVEIS, EM_NEGOCIACAO ou FINALIZADAS, excluindo CANCELADAS) e o total de doações finalizadas. Para a Instituição, mostrará o total de doações em que manifestou interesse e o total de interesses cujo status atual seja SELECIONADO.

O total de interesses manifestados contará cada relação entre Instituição e doação uma única vez, mesmo que o interesse seja cancelado e manifestado novamente. Cada usuário visualizará apenas seu próprio resumo.

# CAPÍTULO 4 - REQUISITOS NÃO FUNCIONAIS

## RNF01 - Segurança

O sistema utilizará BCrypt para proteger senhas e JWT com validade de 60 minutos. O backend autenticará usuários e autorizará operações conforme o perfil e a propriedade dos recursos.

Após o login, o JWT será enviado ao frontend e armazenado no sessionStorage. Senhas, hashes e segredos de assinatura não serão enviados ao cliente; tokens não serão registrados em logs nem incluídos no repositório. O logout removerá o token do armazenamento do navegador, sem invalidação pelo backend antes de seu vencimento.

O backend validará os dados recebidos, apresentará mensagens genéricas para falhas de autenticação e não exporá stack traces. Em ambiente publicado, serão usados HTTPS e CORS restrito.

## RNF02 - Disponibilidade

O sistema permanecerá disponível enquanto seu ambiente estiver em execução, exceto durante manutenções ou indisponibilidade dos serviços utilizados. O projeto acadêmico não assume garantia formal de disponibilidade contínua.

## RNF03 - Desempenho

Operações comuns deverão responder em até três segundos nas condições do ambiente de demonstração. As listagens serão paginadas.

## RNF04 - Usabilidade

A interface possuirá mensagens claras, campos obrigatórios identificados e estados de carregamento, sucesso, erro, vazio e desabilitado. Ações destrutivas solicitarão confirmação e o padrão visual será preservado.

## RNF05 - Responsividade

As páginas funcionarão em celular, tablet e computador. Cabeçalho, menu, formulários, cards, filtros, dashboard e modais deverão se adaptar.

## RNF06 - Compatibilidade

As funções principais serão verificadas nas versões atuais de Google Chrome, Microsoft Edge e Mozilla Firefox. Safari será desejável, mas não obrigatório sem ambiente para teste.

## RNF07 - Privacidade e proteção de dados

O sistema adotará princípios básicos inspirados na LGPD, limitando a coleta e a exposição de dados às finalidades da plataforma. CPF e CNPJ não serão públicos; telefone e e-mail serão acessíveis somente ao Doador e à Instituição selecionada durante a negociação. Senhas e hashes nunca serão retornados. O JWT será fornecido ao cliente no login e protegido como credencial de acesso. O aceite dos termos será registrado, a conta poderá ser desativada e as doações armazenarão somente bairro, cidade e estado, sem endereço exato

## RNF08 - Manutenibilidade

O backend será organizado nos pacotes controller, service, repository, model, dto, config, validation e exception, conforme suas responsabilidades. O pacote model conterá as entidades JPA e as enumerações do domínio. Configurações de segurança ficarão no pacote config, e validações específicas, no pacote validation.

Conversões simples entre entidades e DTOs poderão ser realizadas nos services ou em métodos específicos nos próprios DTOs.

## RNF09 - Integridade dos dados

A integridade dos dados será assegurada por validações no frontend e no backend, constraints no MySQL e transações nas operações importantes. O banco garantirá unicidade, relacionamentos válidos e regras das avaliações. O backend validará as transições de status e permitirá apenas uma Instituição selecionada por doação.

## RNF10 - Acessibilidade básica

O frontend oferecerá navegação por teclado, labels, texto alternativo, ícones decorativos ocultos de leitores de tela, foco visível, contraste legível, mensagens acessíveis e controle básico de foco em modais.

## RNF11 - Configuração e portabilidade

Credenciais e segredos usarão variáveis de ambiente. O repositório fornecerá exemplos sem valores reais. O README explicará a configuração, e o projeto e o banco de demonstração poderão ser executados em outro computador.

As configurações incluirão a conexão com o banco de dados e o segredo JWT.

## RNF12 - Logs e rastreabilidade

O backend registrará eventos técnicos necessários à operação e ao diagnóstico, como inicialização, encerramento, erros inesperados e falhas relevantes de autenticação. Esses logs não constituirão um histórico de transições de status acessível aos usuários. Não deverão conter senhas, tokens completos, CPF/CNPJ completos ou outros dados sensíveis desnecessários.

# CAPÍTULO 5 - REGRAS DE NEGÓCIO

## RN01 - CPF/CNPJ único e válido

Doador utilizará CPF e Instituição utilizará CNPJ. A interface aceitará pontuação, mas o banco armazenará somente números. Os dígitos verificadores serão validados, e um documento não pertencerá a mais de uma conta.

## RN02 - E-mail único

Um e-mail não pertencerá a mais de uma conta. Será armazenado em minúsculas e sem espaços externos. Sua alteração dependerá da disponibilidade do novo endereço.

## RN03 - Fluxo da doação

Transições permitidas:

- DISPONIVEL para EM_NEGOCIACAO.
- EM_NEGOCIACAO para FINALIZADA.
- EM_NEGOCIACAO para DISPONIVEL.
- DISPONIVEL para CANCELADA.
- EM_NEGOCIACAO para CANCELADA.

Cada doação pode ter no máximo uma Instituição selecionada

## RN04 - Avaliação

Somente participantes de uma doação finalizada poderão se avaliar. Será permitida uma avaliação por avaliador e por doação, com nota entre 1 e 5 e comentário opcional. Avaliações ocultas não participarão da reputação.

## RN05 - Interesse

Somente Instituições podem demonstrar interesse em doações disponíveis. Uma Instituição não poderá possuir dois interesses ativos na mesma doação. Somente interesses PENDENTES podem ser cancelados e um interesse cancelado pode ser reativado se a doação ainda estiver DISPONIVEL. Os estados serão PENDENTE, SELECIONADO, NAO_SELECIONADO e CANCELADO.

## RN06 - Doação finalizada

Não receberá interesses, permanecerá no histórico e permitirá avaliações. O interesse selecionado permanece SELECIONADO; os demais pendentes passam a NAO_SELECIONADO.

## RN07 - Exposição pública

Somente doações disponíveis serão públicas. Dados de contato, CPF e CNPJ não serão apresentados.

## RN08 - Liberação do contato

Telefone e e-mail serão liberados durante a negociação e apenas entre o Doador proprietário e a Instituição selecionada.

## RN09 - Negociação malsucedida

O interesse selecionado será cancelado, os demais continuarão pendentes e a doação voltará a DISPONIVEL.

## RN10 - Cancelamento e histórico

Doações, interesses e usuários com histórico não serão excluídos fisicamente. Cancelamento ou desativação preservará os relacionamentos.

## RN11 - Situação da conta

Contas serão ATIVA/INATIVA. Contas inativas não poderão entrar ou executar ações protegidas. não haverá reativação no MVP.

## RN12 - Aceite dos termos

O cadastro dependerá do aceite dos Termos de Uso e da Política de Privacidade. A versão registrada é a vigente definida pelo backend.

## RN13 - Edição de doação

Somente o Doador proprietário poderá editar uma doação, e apenas enquanto ela estiver DISPONIVEL. Doações em negociação, finalizadas ou canceladas não poderão ser editadas.

## RN14 - Edição de perfil

Somente o usuário autenticado poderá consultar e editar o próprio perfil. A edição permitirá alterar nome, telefone e e-mail, que deverá permanecer único. CPF/CNPJ, perfil, reputação e situação não poderão ser alterados pela edição do perfil. A troca de senha e a desativação da conta serão operações separadas, sujeitas às regras próprias.

## RN15 - Seleção única por doação

Cada doação poderá ter, no máximo, uma Instituição com interesse no status SELECIONADO.

# CAPÍTULO 6 - ESPECIFICAÇÃO DOS CASOS DE USO

Todos os casos seguem o padrão de ator, objetivo, pré-condições, fluxo principal, exceções, pós-condições e relacionamentos.

## UC01 - Cadastro de usuário

**Ator:** Visitante.

**Objetivo:** Criar uma conta de Doador ou Instituição.

**Pré-condições:** E-mail e CPF/CNPJ ainda não cadastrados; aceite dos termos.

**Fluxo principal:**

1. O Visitante seleciona o tipo de formulário para Doador ou Instituição.
2. Informa seus dados e define a senha e sua confirmação.
3. Aceita conjuntamente os Termos de Uso e a Política de Privacidade e envia o formulário.
4. A interface valida a confirmação da senha; o sistema valida os dados e a unicidade do e-mail e do documento, definindo o perfil conforme o CPF ou CNPJ informado.
5. O sistema cria a conta ativa e a interface redireciona o usuário para o login.

**Exceções:** Dados inválidos, senhas diferentes, termos não aceitos, e-mail ou documento já utilizado.

**Pós-condições:** Conta ativa criada com perfil correspondente ao documento informado.

**Relacionamentos:** RF01; RN01, RN02 e RN12.

## UC02 - Login e logout

**Ator:** Doador ou Instituição.

**Objetivo:** Iniciar e encerrar o acesso autenticado.

**Pré-condições:** Conta cadastrada e ativa.

**Fluxo principal:** O usuário informa e-mail e senha; o sistema valida as credenciais, emite um JWT válido por 60 minutos e apresenta as funções autorizadas ao perfil. No logout, a interface remove o token do navegador e redireciona o usuário para a tela de login; o backend não invalida o token antes do vencimento.

**Exceções:** Credenciais inválidas, conta inativa ou token expirado.

**Pós-condições:** Acesso autenticado iniciado ou token removido do navegador.

**Relacionamentos:** RF02; RN11.

## UC03 - Gerenciamento de perfil

**Ator:** Usuário autenticado.

**Objetivo:** Consultar e alterar seus dados permitidos.

**Pré-condições:** Autenticação válida.

**Fluxo principal:** O usuário consulta o próprio perfil e pode alterar nome, telefone ou e-mail; o sistema valida e salva as alterações. Para trocar a senha, informa a senha atual, a nova senha e sua confirmação.

**Exceções:** E-mail já usado, dados inválidos, senha atual incorreta ou nova senha diferente da confirmação.

**Pós-condições:** Perfil consultado ou atualizado sem alterar documento, perfil, reputação ou situação pela edição do perfil.

**Relacionamentos:** RF03; RN01, RN02, RN11 e RN14.

## UC04 - Desativação da própria conta

**Ator:** Doador ou Instituição.

**Objetivo:** Desativar a própria conta, encerrando as operações ativas e preservando o histórico.

**Pré-condições:** Conta ativa e usuário autenticado.

**Fluxo principal:**

1. O usuário solicita e confirma a desativação da conta.
2. Se for Doador, o sistema altera suas doações DISPONIVEL ou EM_NEGOCIACAO para CANCELADA e os interesses PENDENTE ou SELECIONADO vinculados a essas doações para CANCELADO.
3. Se for Instituição, o sistema altera seus interesses PENDENTE para CANCELADO. Se houver interesse SELECIONADO em uma doação EM_NEGOCIACAO, altera esse interesse para CANCELADO e a doação volta para DISPONIVEL.
4. O sistema marca a conta como INATIVA e preserva os registros e históricos. Doações FINALIZADA e seus interesses SELECIONADOS não são alterados.

**Exceções:** Conta já inativa ou usuário não autenticado.

**Pós-condições:** Conta inativa, operações ativas encerradas conforme o perfil e histórico preservado; não haverá reativação no MVP.

**Relacionamentos:** RF03; RN03, RN05, RN10 e RN11.

## UC05 - Consulta pública de doações

**Ator:** Visitante ou usuário autenticado.

**Objetivo:** Consultar doações disponíveis e detalhes públicos.

**Pré-condições:** Sistema disponível.

**Fluxo principal:** O ator acessa o catálogo de doações DISPONIVEIS, navega pelos resultados e abre uma doação. O detalhe apresenta a reputação do Doador; imagens e dados privados não são exibidos.

**Exceções:** Nenhuma doação disponível ou nenhum resultado correspondente.

**Pós-condições:** Nenhum dado alterado e nenhum contato privado exposto.

**Relacionamentos:** RF05; RN07.

## UC06 - Pesquisa e filtros

**Ator:** Visitante ou usuário autenticado.

**Objetivo:** Localizar doações.

**Pré-condições:** Acesso ao catálogo.

**Fluxo principal:** O ator pesquisa por trechos do título ou da descrição e pode combinar filtros de categoria, estado, cidade e bairro. Cidade e bairro são comparados pelo valor completo, sem diferenciar maiúsculas de minúsculas. O ator escolhe a ordenação e recebe uma página com até 12 resultados. Sem filtros, são apresentadas as doações disponíveis.

**Exceções:** Nenhum resultado correspondente aos critérios informados.

**Pós-condições:** Apenas doações disponíveis são apresentadas.

**Relacionamentos:** RF06; RN07.

## UC07 - Cadastro de doação

**Ator:** Doador.

**Objetivo:** Publicar um item.

**Pré-condições:** Conta ativa, autenticada e com perfil DOADOR.

**Fluxo principal:** O Doador informa título, categoria, descrição, estado, cidade e bairro e confirma. O sistema valida os campos e cria a doação como DISPONIVEL.

**Exceções:** Campo obrigatório inválido ou dado fora dos limites permitidos.

**Pós-condições:** Doação associada ao Doador e visível publicamente.

**Relacionamentos:** RF04; RN03.

## UC08 - Edição e cancelamento de doação

**Ator:** Doador proprietário.

**Objetivo:** Corrigir informações ou cancelar uma publicação.

**Pré-condições:** Autenticação válida e propriedade da doação.

**Fluxo principal:** O Doador edita uma doação DISPONIVEL ou solicita o cancelamento de uma doação DISPONIVEL ou EM_NEGOCIACAO. No cancelamento, o sistema altera a doação para CANCELADA e os interesses pendentes ou selecionados para CANCELADO.

**Exceções:** Usuário não proprietário, tentativa de editar doação que não esteja DISPONIVEL, tentativa de cancelar doação finalizada ou cancelada, ou dados inválidos.

**Pós-condições:** Doação atualizada ou cancelada, sem exclusão física.

**Relacionamentos:** RF04 e RF09; RN03, RN10 e RN13.

## UC09 - Manifestação de interesse

**Ator:** Instituição.

**Objetivo:** Registrar interesse em doação disponível.

**Pré-condições:** Conta ativa, perfil INSTITUICAO, doação disponível e ausência de interesse ativo duplicado.

**Fluxo principal:** A Instituição confirma o interesse; o sistema registra o interesse como PENDENTE. Se já houver um interesse CANCELADO da mesma Instituição pela doação, o sistema o reativa como PENDENTE.

**Exceções:** Doação indisponível ou interesse ativo já existente.

**Pós-condições:** Interesse pendente associado à Instituição e à doação.

**Relacionamentos:** RF07; RN05.

## UC10 - Cancelamento do interesse

**Ator:** Instituição interessada.

**Objetivo:** Cancelar seu interesse pendente.

**Pré-condições:** Interesse próprio e pendente.

**Fluxo principal:** A Instituição solicita e confirma; o sistema altera o interesse para CANCELADO.

**Exceções:** Interesse selecionado, encerrado ou pertencente a outro usuário.

**Pós-condições:** Interesse cancelado e preservado no histórico.

**Relacionamentos:** RF07; RN05 e RN10.

## UC11 - Seleção de Instituição

**Ator:** Doador proprietário.

**Objetivo:** Selecionar uma Instituição para negociar.

**Pré-condições:** Doação disponível e interesse pendente.

**Fluxo principal:** O Doador seleciona um interesse PENDENTE; o sistema altera a doação para EM_NEGOCIACAO e o interesse para SELECIONADO, bloqueando novos interesses. Durante a negociação, os contatos ficam disponíveis somente ao Doador e à Instituição selecionada.

**Exceções:** Interesse não pendente, doação em outro estado ou usuário não proprietário.

**Pós-condições:** Negociação iniciada e contatos liberados somente aos participantes.

**Relacionamentos:** RF08 e RF09; RN03, RN05, RN08 e RN15.

## UC12 - Negociação sem sucesso

**Ator:** Doador proprietário.

**Objetivo:** Encerrar a negociação e disponibilizar novamente a doação.

**Pré-condições:** Doação em negociação.

**Fluxo principal:** O Doador confirma o encerramento; o sistema altera o interesse selecionado para CANCELADO, mantém os demais PENDENTES e devolve a doação para DISPONIVEL.

**Exceções:** Doação em estado incompatível ou usuário não proprietário.

**Pós-condições:** Doação novamente pública e apta a receber interesses.

**Relacionamentos:** RF09; RN03 e RN09.

## UC13 - Finalização da doação

**Ator:** Doador proprietário.

**Objetivo:** Registrar a conclusão da entrega.

**Pré-condições:** Doação em negociação e Instituição selecionada.

**Fluxo principal:** O Doador confirma a finalização; o sistema altera a doação para FINALIZADA, os interesses PENDENTES para NAO_SELECIONADO, mantém o interesse selecionado como SELECIONADO e habilita as avaliações.

**Exceções:** Estado incompatível ou usuário não proprietário.

**Pós-condições:** Doação finalizada e indisponível no catálogo.

**Relacionamentos:** RF09, RF10 e RF11; RN03, RN04 e RN06.

## UC14 - Avaliação

**Ator:** Doador ou Instituição selecionada.

**Objetivo:** Avaliar a contraparte.

**Pré-condições:** Participação em doação finalizada e ausência de avaliação anterior do mesmo avaliador.

**Fluxo principal:** O usuário escolhe uma nota de 1 a 5, informa opcionalmente um comentário de até 500 caracteres e confirma; o sistema registra a avaliação e atualiza a reputação apresentada.

**Exceções:** Nota inválida, duplicidade, doação não finalizada ou usuário sem participação.

**Pós-condições:** Avaliação registrada e reputação atualizada.

**Relacionamentos:** RF11; RN04.

## UC15 - Visão geral

**Ator:** Doador ou Instituição.

**Objetivo:** Consultar um resumo das próprias atividades e reputação.

**Pré-condições:** Conta ativa e autenticação válida.

**Fluxo principal:** O sistema apresenta os indicadores conforme o perfil. Para o Doador, apresenta o total de doações DISPONIVEIS, EM_NEGOCIACAO ou FINALIZADAS, excluindo CANCELADAS, o total de doações FINALIZADAS e a reputação. Para a Instituição, apresenta o total de relações entre a Instituição e as doações em que manifestou interesse, o total de interesses atualmente SELECIONADOS e a reputação.

**Exceções:** Ausência de doações, interesses ou avaliações; nesse caso, os totais serão apresentados como zero e a reputação sem média.

**Pós-condições:** Indicadores consultados sem alteração dos dados.

**Relacionamentos:** RF12; RN05, RN06 e RN15.

# CAPÍTULO 7 - MATRIZ DE PERMISSÕES

| Funcionalidade | Visitante | Doador | Instituição |
|---|---|---|---|
| Consultar, pesquisar, filtrar e ordenar doações disponíveis | Sim | Sim | Sim |
| Consultar detalhes públicos e reputação do Doador | Sim | Sim | Sim |
| Criar conta | Sim | Não | Não |
| Consultar e editar o próprio perfil ou alterar a própria senha | Não | Próprio | Próprio |
| Desativar a própria conta | Não | Própria | Própria |
| Consultar a própria visão geral e reputação | Não | Própria | Própria |
| Cadastrar doação | Não | Sim | Não |
| Consultar o próprio histórico de doações | Não | Próprio | Não |
| Editar doação | Não | Proprietário, enquanto DISPONIVEL | Não |
| Cancelar doação | Não | Proprietário, enquanto DISPONIVEL ou EM_NEGOCIACAO | Não |
| Manifestar interesse em doação | Não | Não | Sim, enquanto DISPONIVEL |
| Consultar o próprio histórico de interesses | Não | Não | Próprio |
| Cancelar o próprio interesse | Não | Não | Próprio, enquanto PENDENTE |
| Consultar interessados de uma doação | Não | Proprietário | Não |
| Selecionar Instituição para negociação | Não | Proprietário | Não |
| Consultar contato protegido | Não | Doador proprietário durante a negociação | Instituição selecionada durante a negociação |
| Encerrar negociação sem sucesso | Não | Proprietário | Não |
| Finalizar doação | Não | Proprietário | Não |
| Avaliar participante de doação finalizada | Não | Quando participante e ainda não avaliou | Quando selecionada e ainda não avaliou |

# CAPÍTULO 8 - GLOSSÁRIO E VALORES CONTROLADOS

## 8.1 Perfis

- DOADOR — usuário responsável por cadastrar e administrar suas doações.
- INSTITUICAO — usuário que consulta doações e manifesta interesse nelas.
- ADMIN — perfil previsto no modelo, mas sem funcionalidades ou permissões no MVP.

## 8.2 Situação do usuário

- ATIVA — conta habilitada para autenticação e uso das funcionalidades permitidas ao perfil.
- INATIVA — conta sem acesso à autenticação e às ações protegidas; não há reativação no MVP.

## 8.3 Estado da doação

- DISPONIVEL — publicada e apta a receber interesses.
- EM_NEGOCIACAO — possui uma Instituição selecionada e não recebe novos interesses.
- FINALIZADA — entrega concluída; permanece no histórico.
- CANCELADA — retirada pelo Doador; permanece no histórico e não aparece no catálogo público.

## 8.4 Estado do interesse

- PENDENTE — interesse registrado que ainda aguarda decisão do Doador.
- SELECIONADO — interesse escolhido para a negociação; permanece nesse estado após a finalização.
- NAO_SELECIONADO — interesse pendente que não foi escolhido antes da finalização.
- CANCELADO — interesse encerrado pela Instituição ou como parte do cancelamento ou encerramento malsucedido da doação.

## 8.5 Categorias

- ALIMENTOS
- ROUPAS
- MOVEIS
- HIGIENE
- BRINQUEDOS
- OUTROS

## 8.6 Validações gerais

| Campo | Regra |
|---|---|
| Nome ou razão social | Obrigatório no cadastro, de 3 a 120 caracteres; até 120 caracteres na edição do perfil |
| CPF/CNPJ | Obrigatório, válido e único; CPF para Doador e CNPJ para Instituição; armazenado somente com números |
| E-mail | Obrigatório no cadastro, válido, único, com até 150 caracteres e normalizado em minúsculas, sem espaços externos |
| Telefone | Obrigatório; armazenado com 10 ou 11 dígitos após a remoção de caracteres não numéricos |
| Senha | De 8 a 72 caracteres, com pelo menos uma letra, um número e um caractere especial |
| Confirmação da senha | Obrigatória no cadastro e deve coincidir com a senha; validada pela interface |
| Aceite dos termos | Obrigatório no cadastro; o backend registra a versão vigente |
| Título da doação | Obrigatório, de 5 a 80 caracteres |
| Categoria | Obrigatória; deve corresponder a uma das categorias controladas |
| Descrição da doação | Obrigatória, de 20 a 600 caracteres |
| Estado | Obrigatório; deve ser uma sigla válida de estado brasileiro |
| Cidade e bairro | Obrigatórios, com até 100 caracteres cada |
| Nota da avaliação | Obrigatória, de 1 a 5 |
| Comentário da avaliação | Opcional, até 500 caracteres |
