# BellaTrama — Roadmap

API REST de catálogo para uma loja familiar de bolsas artesanais de crochê. Projeto de estudo (Java 25, Spring Boot 4) e de portfólio. As vendas acontecem pelo WhatsApp, então o foco é um catálogo confiável, administrável e publicado, e não um checkout completo.

Legenda: ✅ feito · 🔄 em andamento · ⬜ planejado · 💤 opcional / depende de necessidade real

---

## Visão geral

| Etapa | Status |
|---|---|
| 1. Catálogo de produtos | ✅ |
| 2. Fotos | ✅ |
| 3. Tratamento de erros e testes | ✅ |
| 4. Base de infraestrutura | ✅ |
| 5. Ajustes de API | 🔄 |
| 6. Segurança mínima | ⬜ |
| 7. Documentação da API | ⬜ |
| 8. Armazenamento de imagens | ⬜ |
| 9. Frontend | ⬜ |
| 10. Deploy | ⬜ |
| 11. Pedidos | 💤 |

---

## Princípios do projeto

1. **Entregar de ponta a ponta antes de ampliar.** Catálogo + login + imagens + frontend + deploy vêm antes de módulos extras.
2. **Regra de negócio com teste.** Toda regra documentada tem um teste que falha quando ela quebra (testado com "quebras" propositais no código).
3. **Simplicidade didática.** Sem biblioteca ou padrão que não reduza complexidade real (ex.: mapeamento manual de DTOs por enquanto).
4. **Decisões registradas.** Cada escolha relevante fica documentada (seção "Decisões" no fim).
5. **Commits pequenos**, uma mudança coerente por commit, suíte sempre verde.

---

## Etapa 1 — Catálogo de produtos ✅

- ✅ Cadastro, listagem, busca por id, atualização e desativação lógica (`ativo = false`)
- ✅ Validações com mensagens em português (Jakarta Validation)
- ✅ Consultas públicas filtram apenas produtos ativos
- ✅ Limites de coluna alinhados com a validação (`nome`, `descricao`, `cor`, `material`)
- ✅ Produto inativo é tratado como inexistente em `buscarPorId`, `atualizar` e `desativarProduto` (404 nas rotas atuais, a revisar na Etapa 5).
- ✅ Mapeamento Entity → Response extraído para método privado (`ProdutoService` e `FotoService`)

## Etapa 2 — Fotos dos produtos ✅

- ✅ Cadastro, listagem, busca, atualização e exclusão
- ✅ Regra da foto principal: no máximo uma por produto; a primeira foto sempre vira principal
- ✅ Não é possível desmarcar a principal isoladamente
- ✅ Ao excluir a principal, a **foto mais antiga** entre as restantes assume (`dataCadastro` + desempate por `id`)
- ✅ Foto sempre buscada junto do produto (`findByIdAndProdutoId`), impedindo acesso cruzado

## Etapa 3 — Tratamento de erros e testes ✅

**Tratamento de erros**
- ✅ `GlobalExceptionHandler` com `ErrorResponse` padronizado
- ✅ Tipos de parâmetro inválidos, JSON malformado, método não permitido (405), mídia não suportada (415), rota inexistente (404)
- ✅ Handler genérico (500) com log e mensagem sem vazar detalhes internos
- ✅ Correção do bug de chave duplicada com várias violações no mesmo campo
- ✅ Exceções 5xx do Spring são registradas em log pelo handler genérico
- ✅ Mensagens de um mesmo campo são agrupadas e ordenadas alfabeticamente, de forma determinística.

**Testes automatizados**
- ✅ `FotoServiceTest` (JUnit 5 + Mockito + AssertJ, organizado com `@Nested`): testes de cadastro, atualização, exclusão, busca por id e listagem de fotos.
- ✅ `GlobalExceptionHandlerTest` (`@WebMvcTest` com controller de teste): testes de tratamento de erros, incluindo 500, 503, JSON malformado, validação e violação da constraint de foto principal (409).
- ✅ `ProdutoServiceTest`: testes das regras de negócio, incluindo cadastro com `ativo = true`, produto inativo não encontrado e desativação.
- ✅ `ProdutoControllerTest`: testes de status HTTP, rotas, `Location`, validação e 404 pelo handler real.
- ✅ `FotoControllerTest`: testes de status HTTP, rotas aninhadas, `Location` e validação.
- ✅ `FotoRepositoryTest` (Testcontainers + PostgreSQL 18): testes de ordenação da foto substituta (mais antiga, desempate por `id`), exclusão da foto removida, isolamento entre produtos e limite de 2048 caracteres da URL.
- ✅ `ProdutoRepositoryTest` (Testcontainers + PostgreSQL 18): testes dos limites de colunas, incluindo descrição e nome, e consultas que excluem produtos inativos.
- ✅ `FotoPrincipalUnicaIndexTest` (Testcontainers + PostgreSQL): testes da restrição de foto principal única por produto, utilizando o `FotoService` e o banco de dados reais.
- ✅ Exportar a coleção do Postman para o repositório.

Os testes de integração rodam sobre as migrações do Flyway, utilizando `ddl-auto: validate`. Todos compartilham um único contêiner PostgreSQL por execução (`BaseRepositoryTest`).

## Etapa 4 — Base de infraestrutura ✅

### Perfis e banco de dados

- ✅ Perfis `dev` / `prod` e credenciais por variáveis de ambiente (nada de senha no repositório)
    - O perfil `dev` é utilizado por padrão. Em produção, é necessário definir explicitamente `SPRING_PROFILES_ACTIVE=prod`.
    - O perfil prod utiliza `ddl-auto: validate` e depende de um esquema previamente criado no banco de dados. As migrações do Flyway são responsáveis por criar e versionar esse esquema.
- ✅ Flyway: migrações versionadas no lugar de `ddl-auto: update`
    - Migração V1 com o esquema atual, incluindo:
        - Tamanhos de coluna (`nome 100`, `descricao 500`, `cor 50`, `material 100`, `url 2048`).
        - `data_cadastro NOT NULL`.
- ✅ Utilização de `ddl-auto: validate` em todos os perfis.
- ✅ Testes de integração executados sobre um banco inicializado pelas migrações do Flyway.
- ✅ Índice único parcial no PostgreSQL: *uma foto principal por produto* (atenção à ordem do flush no Hibernate: `saveAndFlush`/`flush` ao trocar a principal).

### Docker

- ✅ Docker Compose com PostgreSQL e API.
- ✅ Dockerfile da API com build em múltiplos estágios.
- ✅ Cache de dependências Maven no Dockerfile utilizando `dependency:go-offline`.
- ✅ Cópia do JAR sem depender do nome e da versão do projeto.
- ✅ Política de reinicialização dos serviços e porta do PostgreSQL restrita ao localhost (`127.0.0.1:5433`).

### Integração contínua e GitHub

- ✅ GitHub Actions executando `./mvnw verify` em `push` e `pull requests` para `master`.
- ✅ Proteção da branch master exigindo Pull Request e CI aprovado.
- ✅ Teste do CI com falha proposital em um Pull Request, confirmando a identificação da falha e sua correção.
- ✅ Construção da imagem Docker no CI utilizando `docker build`, sem publicação em registry.
- ✅ Limite de execução de 15 minutos no job build (`timeout-minutes: 15`).
- ✅ Dependabot configurado para verificar atualizações semanais de Maven, GitHub Actions e imagens Docker.
- ✅ Dependabot Security Updates ativado para propor atualizações relacionadas a vulnerabilidades.
- ✅ Secret Scanning e Push Protection habilitados no GitHub.

### Documentação

- ✅ README: como rodar, decisões e estrutura do projeto.

## Etapa 5 — Ajustes de API antes de ter consumidor 🔄

### Rotas e operações

- ✅ Rotas no plural (`/produtos`, `/produtos/{id}/fotos`).
- ⬜ Implementar desativação e reativação explícitas por `PATCH`.
- ⬜ Implementar as rotas administrativas conforme a tabela abaixo.
- ⬜ Filtrar produtos inativos nas rotas públicas de fotos.
- ⬜ Paginação apenas se o catálogo crescer.

### Separação de rotas públicas e administrativas

Decisão: utilizar o prefixo `/admin` para as operações administrativas.

| Acesso | Rota | Operação |
|---|---|---|
| Público | `GET /produtos` e `GET /produtos/{id}` | Consultar apenas produtos ativos |
| Público | `GET /produtos/{id}/fotos` e `GET /produtos/{id}/fotos/{fotoId}` | Consultar fotos de produtos ativos |
| Admin | `GET /admin/produtos` e `GET /admin/produtos/{id}` | Consultar todos os produtos, incluindo inativos |
| Admin | `POST /admin/produtos` e `PUT /admin/produtos/{id}` | Cadastrar e editar produtos |
| Admin | `PATCH /admin/produtos/{id}/desativar` e `PATCH /admin/produtos/{id}/reativar` | Desativar e reativar produtos |
| Admin | `GET`, `POST /admin/produtos/{id}/fotos` | Listar e cadastrar fotos de qualquer produto |
| Admin | `GET`, `PUT`, `DELETE /admin/produtos/{id}/fotos/{fotoId}` | Consultar, atualizar e excluir fotos de qualquer produto |

A autenticação das rotas administrativas será implementada na Etapa 6.

## Etapa 6 — Segurança mínima ⬜

- ⬜ Implementar Spring Security: proteger todas as rotas `/admin/**` e manter públicas apenas as operações `GET` previstas para o catálogo.
- ⬜ Um único admin (HTTP Basic ou JWT simples); evitar refresh token e perfis múltiplos.
- ⬜ Definir a origem das credenciais do administrador por variáveis de ambiente, armazenando a senha de forma segura, nunca em texto puro.
- ⬜ Testes de segurança: anônimo recebe 401/403 nas rotas administrativas.
- ⬜ Adaptar os testes de controller para o Spring Security, utilizando usuário simulado e csrf() nos testes de operações que exigem CSRF (POST, PUT e DELETE, conforme configuração).
- ⬜ Configurar CORS quando o frontend existir.

## Etapa 7 — Documentação da API ⬜

- ⬜ OpenAPI/Swagger com respostas de sucesso e de erro documentadas.
- ⬜ Verificar a compatibilidade da versão do springdoc com Spring Boot 4.
- ⬜ Decidir se a documentação da API ficará exposta em produção ou restrita.

## Etapa 8 — Armazenamento de imagens ⬜

- ⬜ Decisão registrada: serviço de armazenamento (Cloudinary, Cloudflare R2 ou volume local).
- ⬜ Interface `ArmazenamentoImagem` para trocar a implementação sem mexer no domínio.
- ⬜ Upload com `MultipartFile`, validação de tipo e tamanho, retorno da URL.
- ⬜ Validar o tipo da imagem pelo conteúdo, não apenas pela extensão.
- ⬜ Configurar limites de tamanho do upload utilizando `spring.servlet.multipart.*`.
- ⬜ Substituir URLs digitadas manualmente.
- ⬜ Definir o que acontece com a imagem armazenada quando uma foto é excluída, evitando arquivos órfãos.
- ⬜ Tratar possíveis falhas entre o armazenamento da imagem e a persistência no banco de dados.

## Etapa 9 — Frontend ⬜

- ⬜ Catálogo público: lista, detalhe, galeria de fotos, preço e disponibilidade.
- ⬜ Botão "Comprar pelo WhatsApp" com mensagem pronta (`wa.me`), sem checkout.
- ⬜ Painel administrativo: produtos e fotos, com validação e mensagens de erro.
- ⬜ Tecnologia a definir (frontend simples; o foco do portfólio é o backend).

## Etapa 10 — Deploy ⬜

### Infraestrutura existente

- ✅ Dockerfile da API.
- ✅ Docker Compose de desenvolvimento com PostgreSQL e API.

### Produção

- ⬜ Criar Docker Compose de produção, sem publicar a porta do banco de dados externamente.
- ⬜ Configurar proxy reverso e HTTPS.
- ⬜ Configurar variáveis de ambiente e logs.
- ⬜ Adicionar Spring Boot Actuator (`/actuator/health`) para verificar a saúde da API.
- ⬜ Configurar `healthcheck` da API no Docker Compose.
- ⬜ Configurar rotina de backup do banco de dados.
- ⬜ Testar a restauração de um backup.
- ⬜ Publicação da API e do frontend
- ⬜ Configurar `server.forward-headers-strategy` para que o cabeçalho `Location` utilize o domínio público quando a aplicação estiver atrás de um proxy reverso. No Spring Boot 4.2, escolher explicitamente entre `Forwarded` e `X-Forwarded-*` (padrão do Boot). Testar o `Location` com um proxy reverso real antes do deploy.

## Etapa 11 — Pedidos 💤 (só se a operação precisar)

Entra depois do deploy, quando houver necessidade real. Pelo escopo atual (vendas no WhatsApp), não bloqueia o uso da loja.

- 💤 `Pedido` (nome e telefone do cliente, observação, data, status, itens) e `ItemPedido` (produto, quantidade, preço unitário).
- 💤 Sem entidade `Cliente` por enquanto (decisão: vendas pelo WhatsApp).
- 💤 Preço unitário gravado no item para preservar o histórico.
- 💤 Status: `PENDENTE`, `CONFIRMADO`, `CANCELADO`.
- 💤 Estoque diminui apenas ao confirmar; pedidos pendentes não reservam estoque.
- 💤 **Antes de codar:** especificar por escrito cancelamento, devolução ao estoque e transições de status válidas.
- 💤 Concorrência: dois pedidos confirmando o mesmo estoque (lock otimista ou atualização condicional).

## Melhorias opcionais (quando houver tempo)

- 💤 Observabilidade: logs estruturados, métricas básicas.
- 💤 Revisar comparação por `equals` nas entidades se algum dia usar `@EqualsAndHashCode`.
- 💤 Criar migração V3 com índice em `tb_foto.produto_id` e avaliar índice composto (`produto_id`, `data_cadastro`, `id`) conforme as consultas utilizadas.
- 💤 Criar teste de fumaça no CI para subir a aplicação com o perfil prod em um banco vazio e verificar se a API responde corretamente.

## Decisões já tomadas

| Tema | Decisão |
|---|---|
| Exclusão de produto | Lógica (`ativo = false`), nunca física |
| Estoque zero | Não desativa o produto automaticamente |
| Foto principal | Exatamente uma quando há fotos; troca por promoção de outra |
| Substituta ao excluir a principal | A mais antiga (`dataCadastro`, desempate por `id`) |
| Imagens (hoje) | Apenas URLs; upload real na Etapa 8 |
| DTOs | Mapeamento manual (sem MapStruct) |
| Testes de service | Unitários com Mockito; o que o mock não prova vai para integração |
| Pedidos | Adiados; sem entidade `Cliente` |
| Produto inativo | Nas rotas públicas atuais, é tratado como inexistente em busca, atualização e desativação; nas rotas administrativas, poderá ser consultado e editado. |
| Fotos e produto inativo | A administração gerencia fotos de qualquer produto; as rotas públicas de leitura de fotos atenderão apenas produtos ativos (a implementar na Etapa 5) |
| Mapeamento Entity → Response | Método privado em cada service (só o service o usa) |
| Erros de validação | Várias mensagens do mesmo campo juntas e em ordem alfabética |
| Migrações | Aplicadas, nunca editadas: mudanças vão para uma nova versão (V3...) |
| Uma principal por produto | Garantida pelo banco (índice único parcial); violação vira 409 |
| Ordem de gravação | Flush explícito ao trocar a principal, porque o Hibernate grava inserts e updates antes de deletes |
| Fluxo de trabalho | master protegida; toda mudança entra por Pull Request com o CI verde |
| Credenciais | Sem senha padrão, .env fora do Git, `.env.example` versionado |
| Banco no Compose | Publicado somente em `127.0.0.1` |
| Imagens Docker | Tags de major flutuantes, atualizadas pelo Dependabot e verificadas pelo CI |
| Location no 201 | Montado a partir da requisição atual (URL absoluta) |
| Rotas públicas e administrativas | Prefixo `/admin` para operações administrativas; rotas públicas permitem consultar apenas produtos ativos |
| Acesso administrativo | Operações administrativas exigirão autenticação, implementada na Etapa 6 |
| Política de upgrades | Realizar upgrades somente após CI verde e teste manual do contêiner. |

## O que testes com mock não provam

### Já cobertos por testes de integração

- ✅ Que a consulta `findFirstBy...OrderBy...` realmente ordena certo.
- ✅ Que `findByIdAndProdutoId` não devolve foto de outro produto.
- ✅ Que as colunas aceitam o tamanho que a validação permite.
- ✅ Que `findByIdAndAtivoTrue` / `findByAtivoTrue` excluem produtos inativos.
- ✅ Que o `@Transactional` persiste as mudanças sem save explícito (`dirty checking`), como na promoção da substituta em deletar. O teste precisou de `flush` e `clear` antes da operação, pois a transação única do teste escondia o problema.
- ✅ Que o banco impede duas fotos principais no mesmo produto (índice único parcial), incluindo a identificação do nome da constraint pelo handler e retorno 409.
- ✅ Que o esquema das migrações do Flyway é compatível com as entidades (validate), incluindo a restrição `NOT NULL` da V1 verificada por SQL nativo.

### Ainda não cobertos

- ⬜ Que a aplicação sobe e responde corretamente com o perfil prod em um ambiente Docker Compose iniciado com banco vazio (validado manualmente, mas ainda sem automação no CI).
- ⬜ Concorrência real: duas requisições simultâneas tentando modificar o mesmo recurso.