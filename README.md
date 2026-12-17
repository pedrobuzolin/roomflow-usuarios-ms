# usuarios-ms

[![CI](https://github.com/pedrobuzolin/roomflow-usuarios-ms/actions/workflows/ci.yml/badge.svg)](https://github.com/pedrobuzolin/roomflow-usuarios-ms/actions/workflows/ci.yml)

Microsserviço de usuários do [Roomflow](https://github.com/pedrobuzolin/roomflow-microsservicos), um sistema de reserva de salas. É também o **emissor dos tokens JWT** de toda a aplicação, por login com senha ou com GitHub. Para rodar o conjunto completo, use o repositório central.

- **Porta:** 8082
- **Banco:** PostgreSQL `roomflow_usuarios`, gerenciado com Flyway
- **Stack:** Java 26, Spring Boot 4.1, Spring Data JPA, Spring Security (OAuth2 Resource Server e OAuth2 Client), BCrypt, Testcontainers e springdoc-openapi

## Documentação da API

Com o serviço no ar, o Swagger UI fica em `http://localhost:8082/swagger-ui.html` e o JSON OpenAPI em `http://localhost:8082/v3/api-docs`. As duas rotas são públicas.

Para testar rotas protegidas pelo Swagger UI, faça login em `POST /api/v1/auth/login` (usuarios-ms), copie o `accessToken`, clique em **Authorize** e cole o token, sem a palavra `Bearer`.

## Endpoints

| Método | Rota | Acesso | Descrição | Resposta |
|---|---|---|---|---|
| POST | `/api/v1/auth/login` | Público | Login com e-mail e senha. Devolve o JWT | 200, 400, 401 |
| GET | `/oauth2/authorization/github` | Público | Inicia o login com GitHub (redireciona para o GitHub) | 302 |
| GET | `/login/oauth2/code/github` | Público | Retorno do GitHub. Devolve o JWT | 200, 401 |
| GET | `/api/v1/usuarios` | ADMIN | Lista os usuários ativos, ordenados por nome | 200, 401, 403 |
| GET | `/api/v1/usuarios/{id}` | ADMIN ou o próprio usuário | Busca usuário por id | 200, 401, 403, 404 |
| POST | `/api/v1/usuarios` | Público | Cadastra usuário (`nome`, `email`, `senha`). Sempre com perfil `USER` | 201, 400, 409 |
| PUT | `/api/v1/usuarios/{id}` | ADMIN ou o próprio usuário | Atualiza nome e e-mail | 200, 400, 401, 403, 404, 409 |
| DELETE | `/api/v1/usuarios/{id}` | ADMIN ou o próprio usuário | Anonimiza o usuário | 204, 401, 403, 404 |

As rotas de `/oauth2/**` e `/login/oauth2/**` são tratadas por filtros do Spring Security e não têm controller.

## Autenticação

### Token

JWT assinado com HS256 pelo `JWT_SECRET`, com:

| Claim | Valor |
|---|---|
| `iss` | `usuarios-ms` |
| `sub` | id do usuário |
| `perfil` | `USER` ou `ADMIN` (vira a *role* `ROLE_USER` ou `ROLE_ADMIN` nos outros serviços) |
| `exp` | 60 minutos após a emissão (`jwt.expiracao-minutos`) |

Resposta do login:

```json
{ "accessToken": "eyJ...", "tokenType": "Bearer", "expiresIn": 3600 }
```

### Login com senha

A senha tem de 8 a 72 caracteres e é gravada com BCrypt. Usuário inexistente, inativo ou senha errada devolvem o mesmo 401 (`Credenciais inválidas!`), para não revelar se o e-mail existe.

### Primeiro administrador

Na subida, se `ADMIN_EMAIL` e `ADMIN_SENHA` estiverem preenchidas e o e-mail ainda não existir, o serviço cria o usuário `Administrador` com perfil `ADMIN`. Sem as variáveis, nenhum admin é criado.

### Login com GitHub

1. Crie um OAuth App no GitHub com a callback `http://localhost:8082/login/oauth2/code/github`.
2. Informe `ROOMFLOW_GITHUB_CLIENT_ID` e `ROOMFLOW_GITHUB_CLIENT_SECRET`.
3. Abra `http://localhost:8082/oauth2/authorization/github` no navegador, usando `localhost`.

No primeiro acesso, o usuário é criado como `USER`, identificado pelo `github_id` (coluna única), com o nome do perfil (ou o *login*, se não houver nome) e o e-mail `{id}+{login}@users.noreply.github.com`. Nos próximos acessos, o mesmo usuário é reutilizado e a resposta é o JSON do token.

Há **duas cadeias de filtros**: uma só para as rotas do OAuth2, com sessão curta (o `state` do OAuth2 precisa dela, e ela é invalidada ao emitir o token), e outra *stateless* para a API. O GitHub apenas prova a identidade. Quem emite o token continua sendo este serviço.

## Regras

- O e-mail é único. Cadastrar ou atualizar para um e-mail existente devolve 409.
- `ADMIN` ou o próprio usuário podem consultar, atualizar e excluir um cadastro. A verificação é feita com `@PreAuthorize` (`hasRole('ADMIN') or #id.toString() == authentication.name`), antes de a rota consultar o banco. Por isso, outro usuário recebe 403 mesmo que o id não exista.
- Excluir **anonimiza** o usuário: nome e e-mail são substituídos e ele fica inativo. Daí em diante ele responde 404, como se não existisse, e não consegue mais entrar.
- Contrato usado pelo reservas-ms: `GET /api/v1/usuarios/{id}` devolve **200** para usuário ativo e **404** para inexistente ou inativo. O reservas-ms repassa o token de quem está reservando, então a regra "ADMIN ou o próprio" também vale nessa chamada.
- Erros seguem o padrão `ProblemDetail` (RFC 9457), inclusive os 401 e 403 do Spring Security.

## Configuração

| Variável | Descrição | Obrigatória |
|---|---|---|
| `DB_HOST` | Host e porta do PostgreSQL (execução fora do Docker, ex.: `localhost:5433`) | Fora do Docker |
| `DB_USER`, `DB_PASSWORD` | Credenciais do banco | Sim |
| `JWT_SECRET` | Segredo de assinatura, com no mínimo 32 caracteres. **Igual ao dos outros serviços** | Sim |
| `ADMIN_EMAIL`, `ADMIN_SENHA` | Primeiro administrador | Não |
| `ROOMFLOW_GITHUB_CLIENT_ID`, `ROOMFLOW_GITHUB_CLIENT_SECRET` | OAuth App do GitHub. Sem valores, só o login com GitHub fica indisponível | Não |

## Como rodar isoladamente

Defina as variáveis de ambiente do sistema (o Docker Compose as lê do terminal em que roda) e suba o serviço. No Windows, com PowerShell:

```powershell
setx DB_USER "roomflow"
setx DB_PASSWORD "troque-esta-senha"
setx JWT_SECRET "troque-por-um-segredo-com-no-minimo-32-caracteres"
setx ADMIN_EMAIL "admin@roomflow.local"
setx ADMIN_SENHA "troque-a-senha-do-admin"

# opcionais (login com GitHub)
setx ROOMFLOW_GITHUB_CLIENT_ID "seu-client-id"
setx ROOMFLOW_GITHUB_CLIENT_SECRET "seu-client-secret"
```

O `setx` só vale para terminais abertos **depois** dele: feche e abra o PowerShell. Em Linux e macOS, use `export NOME=valor` no terminal atual. Depois:

```bash
docker compose up --build
```

O compose sobe a aplicação e o banco (porta 5433 no host). Para rodar pela IDE, reinicie-a depois de definir as variáveis (ela só lê o ambiente ao abrir) e acrescente `DB_HOST=localhost:5433` na configuração de execução do serviço, porque cada serviço usa uma porta de banco diferente.

## Limitações

- O login com GitHub responde com JSON, para demonstração. Com um front-end, o token seguiria por redirecionamento.
- Não há vínculo entre a conta de senha e a conta GitHub da mesma pessoa, mesmo com o mesmo e-mail.
- A anonimização mantém `senha_hash` e `github_id` no registro. O usuário inativo não consegue entrar, mas um token já emitido vale até expirar.
- Não há *refresh token*, *logout* nem limite de tentativas de login.

## Testes

```bash
./mvnw test      # 43 testes unitários e de controller (sem Docker)
./mvnw verify    # inclui os 8 testes de integração (precisa do Docker aberto)
```

O CI no GitHub Actions roda `mvn verify` a cada push, com os testes unitários e os de integração.

Os testes de controller usam tokens simulados (`jwt()` do `spring-security-test`) e cobrem 401, 403 e a regra de dono.

O `AutenticacaoIT` sobe a aplicação com um PostgreSQL real (Testcontainers) e percorre a API por HTTP: cadastro, login, JWT com `sub` e `perfil`, senha gravada com BCrypt, USER restrito ao próprio cadastro, ADMIN com acesso total, 401 sem token ou com token adulterado, e usuário removido sem acesso ao login.

Os testes de integração usam o perfil `integration`, com a configuração própria em `src/test/resources/application-integration.properties`. Por isso não dependem das variáveis de ambiente do sistema.
