<h1 align="center">DoarBem 💚</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17" />
  <img src="https://img.shields.io/badge/Spring_Boot-4.1.2-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot 4.1.2" />
  <img src="https://img.shields.io/badge/Spring_Security-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white" alt="Spring Security" />
  <img src="https://img.shields.io/badge/MySQL-4479A1?style=for-the-badge&logo=mysql&logoColor=white" alt="MySQL" />
  <img src="https://img.shields.io/badge/Maven_Wrapper-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white" alt="Maven Wrapper" />
  <img src="https://img.shields.io/badge/HTML5-E34F26?style=for-the-badge&logo=html5&logoColor=white" alt="HTML5" />
  <img src="https://img.shields.io/badge/CSS3-1572B6?style=for-the-badge&logo=css3&logoColor=white" alt="CSS3" />
  <img src="https://img.shields.io/badge/JavaScript-F7DF1E?style=for-the-badge&logo=javascript&logoColor=black" alt="JavaScript" />
  <img src="https://img.shields.io/badge/AI_assisted-GitHub_Copilot-8957E5?style=for-the-badge&logo=githubcopilot&logoColor=white" alt="GitHub Copilot" />
</p>

<p align="center">
  <a href="#comecando">Começando</a> •
  <a href="#api">API</a> •
  <a href="#colaboradores">Colaboradores</a>
</p>

## Sobre o projeto

O DoarBem é uma plataforma de doações que conecta doadores a instituições que precisam de recursos. Desenvolvida como Projeto Integrador do curso Jovem Programador do Senac, a plataforma facilita a divulgação de itens disponíveis e aproxima quem deseja doar das organizações que podem aproveitá-los.

Visitantes podem consultar as doações; doadores podem publicar itens e acompanhar os interessados; e instituições podem demonstrar interesse. O doador seleciona uma instituição para iniciar a negociação, e os contatos são disponibilizados somente aos participantes autorizados. Após a conclusão, ambos podem avaliar a experiência.

O projeto é composto por uma API REST em Spring Boot e um frontend web estático em HTML, CSS e JavaScript.

## <a id="comecando"></a>Começando

### Pré-requisitos

- Git
- JDK 17
- MySQL
- Visual Studio Code com a extensão Live Server para executar o frontend

O frontend não exige Node.js nem instalação de dependências JavaScript.

### Clonar o repositório

```bash
git clone https://github.com/10-12-PJP/doarbem.git
cd doarbem
```

### Preparar o banco de dados

Crie o banco no MySQL:

```sql
CREATE DATABASE doarbem CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Use um usuário MySQL com permissão para acessar esse banco.

### Configurar o backend

O backend lê as configurações do banco e do JWT por variáveis de ambiente. Não publique valores reais nem os inclua em commits.

No PowerShell, entre na pasta `backend` e configure as variáveis para a sessão atual:

```powershell
cd backend
$env:DB_URL = "jdbc:mysql://localhost:3306/doarbem"
$env:DB_USERNAME = "seu_usuario_mysql"
$env:DB_PASSWORD = "sua_senha_mysql"

$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
```

`JWT_SECRET` deve ser uma chave codificada em Base64 com pelo menos 32 bytes antes da codificação. O exemplo gera uma chave aleatória para desenvolvimento; gere uma chave própria para cada ambiente.

No Bash, a configuração equivalente pode ser feita assim:

```bash
cd backend
export DB_URL="jdbc:mysql://localhost:3306/doarbem"
export DB_USERNAME="seu_usuario_mysql"
export DB_PASSWORD="sua_senha_mysql"
export JWT_SECRET="$(openssl rand -base64 32)"
```

### Iniciar o backend

Na mesma sessão em que as variáveis foram configuradas:

```powershell
.\mvnw.cmd spring-boot:run
```

No Linux ou macOS:

```bash
./mvnw spring-boot:run
```

A API ficará disponível em `http://localhost:8080`.

Para executar os testes do backend:

```powershell
.\mvnw.cmd test
```

No Linux ou macOS:

```bash
./mvnw test
```

### Iniciar o frontend

No VS Code, abra `frontend/index.html` com a extensão Live Server. A configuração CORS atual do backend permite a origem `http://127.0.0.1:5500`; se o Live Server usar outra origem ou porta, será necessário ajustar a configuração CORS do backend.

O frontend está configurado para acessar a API em `http://localhost:8080`.

## <a id="api"></a>API Endpoints

As rotas protegidas exigem o cabeçalho `Authorization: Bearer <token>`. O login retorna um JWT válido por 60 minutos. As permissões também dependem do perfil e, quando aplicável, da propriedade do recurso.

| Método e rota | Descrição | Acesso |
|---|---|---|
| `POST /api/usuarios` | Cadastra um doador ou uma instituição | Público |
| `POST /api/auth/login` | Autentica o usuário e retorna um JWT | Público |
| `GET /api/doacoes` | Lista doações disponíveis; aceita filtros e paginação | Público |
| `GET /api/doacoes/{id}` | Consulta os detalhes de uma doação disponível | Público |
| `GET /api/doacoes/{id}/proximas` | Consulta doações relacionadas | Público |
| `POST /api/doacoes` | Publica uma doação | Doador |
| `GET /api/doacoes/minhas` | Consulta o histórico de doações | Doador |
| `PATCH /api/doacoes/{id}` | Atualiza uma doação disponível própria | Doador proprietário |
| `PATCH /api/doacoes/{id}/cancelamento` | Cancela uma doação própria | Doador proprietário |
| `GET /api/doacoes/{id}/interesses` | Consulta os interessados na doação | Doador proprietário |
| `POST /api/doacoes/{id}/interesses` | Demonstra interesse em uma doação | Instituição |
| `PATCH /api/doacoes/{doacaoId}/interesses/{interesseId}/selecao` | Seleciona uma instituição interessada | Doador proprietário |
| `GET /api/doacoes/{id}/contato` | Consulta contatos durante a negociação | Participantes autorizados |
| `PATCH /api/doacoes/{id}/encerramento-negociacao` | Encerra uma negociação | Doador proprietário |
| `PATCH /api/doacoes/{id}/finalizacao` | Finaliza uma doação em negociação | Doador proprietário |
| `GET /api/interesses/meus` | Consulta o histórico de interesses | Instituição |
| `PATCH /api/interesses/{interesseId}/cancelamento` | Cancela um interesse próprio | Instituição |
| `POST /api/doacoes/{doacaoId}/avaliacoes` | Avalia uma doação finalizada | Participante |
| `GET /api/usuarios/meu-perfil` | Consulta o próprio perfil | Autenticado |
| `PATCH /api/usuarios/meu-perfil` | Atualiza o próprio perfil | Autenticado |
| `PATCH /api/usuarios/meu-perfil/alterar-senha` | Altera a própria senha | Autenticado |
| `DELETE /api/usuarios/meu-perfil` | Desativa a própria conta | Autenticado |
| `GET /api/usuarios/meu-resumo` | Consulta o resumo do dashboard | Autenticado |

### Exemplo: cadastro

O perfil é determinado pelo documento: CPF para doador e CNPJ para instituição. Não envie um campo `tipoPerfil`.

**POST** `/api/usuarios`

```json
{
  "nome": "Nome da pessoa ou instituição",
  "documento": "52998224725",
  "telefone": "47999990000",
  "email": "usuario@exemplo.com",
  "senha": "Senha#123",
  "aceitouTermos": true
}
```

### Exemplo: login

**POST** `/api/auth/login`

```json
{
  "email": "usuario@exemplo.com",
  "senha": "Senha#123"
}
```

A resposta contém o campo `token`, que deve ser enviado nas rotas autenticadas como `Authorization: Bearer <token>`.

### Exemplo: publicar uma doação

**POST** `/api/doacoes` — requer token de Doador.

```json
{
  "titulo": "Cesta de alimentos",
  "categoria": "ALIMENTOS",
  "descricao": "Cesta com alimentos não perecíveis, fechados e dentro da validade.",
  "estado": "SC",
  "cidade": "Blumenau",
  "bairro": "Centro"
}
```

Categorias disponíveis: `ALIMENTOS`, `ROUPAS`, `MOVEIS`, `HIGIENE`, `BRINQUEDOS` e `OUTROS`.

Para os requisitos funcionais, regras de negócio e detalhes completos, consulte a [documentação do projeto](documentation/documentacao-doarbem.md) e a [modelagem do banco de dados](documentation/modelagem-banco-dados.md).

## <a id="colaboradores"></a>Colaboradores

<table>
  <tr>
    <td align="center">
      <a href="https://github.com/Andrewgsouza">
        <img src="https://github.com/Andrewgsouza.png" width="100px" alt="Perfil GitHub de Andrewgsouza" /><br />
        <sub><b>Andrewgsouza</b></sub>
      </a>
    </td>
    <td align="center">
      <a href="https://github.com/ZyyLee">
        <img src="https://github.com/ZyyLee.png" width="100px" alt="Perfil GitHub de ZyyLee" /><br />
        <sub><b>ZyyLee</b></sub>
      </a>
    </td>
  </tr>
</table>
