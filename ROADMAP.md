# BellaTrama — Roadmap

API REST de catálogo para uma loja familiar de bolsas artesanais de crochê.
Projeto de estudo (Java 25, Spring Boot 4) e de portfólio. As vendas acontecem pelo WhatsApp, então o foco é um catálogo confiável, administrável e publicado, e não um checkout completo.

**Legenda:** ✅ feito · 🔄 em andamento · ⬜ planejado · 💤 opcional / depende de necessidade real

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
- ✅ Produto inativo é tratado como inexistente em `buscarPorId`, `atualizar` e `desativarProduto` (404)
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
- ✅ Mensagens de um mesmo campo são juntas e ordenadas `/`, de forma determinística

**Testes automatizados**
- ✅ `FotoServiceTest` (JUnit 5 + Mockito + AssertJ, organizado com `@Nested`): 18 testes (`cadastrar`, `atualizar`, `deletar`, `buscarPorId`, `listarFotos`)
- ✅ `GlobalExceptionHandlerTest` (`@WebMvcTest` com controller de teste): casos parametrizados, mais os de 500, 503, JSON malformado e validação
- ✅ `ProdutoServiceTest` (regras: `ativo = true` no cadastro, inativo não é encontrado, desativação): 10 testes (cinco métodos, dois testes cada)
- ✅ `ProdutoControllerTest` (status HTTP, rotas, `Location`, validação, 404 pelo handler real)
- ✅ `FotoControllerTest` (status HTTP, rotas aninhadas, `Location`, validação)
- ✅ `FotoRepositoryTest` (Testcontainers + PostgreSQL 18): 7 testes. Ordenação da substituta (mais antiga, desempate por `id`, sem a foto excluída, sem fotos de outro produto), busca de foto que não cruza produtos e limite de 2048 caracteres da URL
- ✅ `ProdutoRepositoryTest` (Testcontainers + PostgreSQL 18): 5 testes. Limite de 500 caracteres da descrição e consultas que excluem produtos inativos
- ✅ Exportar a coleção do Postman para o repositório
- > O esquema do banco de teste é gerado a partir das entidades (`create-drop`). Quando o Flyway for adotado, esses mesmos testes passam a validar o esquema real das migrações.
- > Os testes de integração compartilham um único contêiner PostgreSQL por execução (`BaseRepositoryTest`).

## Etapa 4 — Base de infraestrutura ✅

- ✅ Perfis `dev` / `prod` e credenciais por variáveis de ambiente (nada de senha no repositório)
    - O perfil `dev` é utilizado por padrão. Em produção, é necessário definir explicitamente `SPRING_PROFILES_ACTIVE=prod`.
    - O perfil `prod` utiliza `ddl-auto: validate` e depende de um esquema previamente criado no banco de dados. Com a adoção do Flyway, as migrações serão responsáveis por criar e versionar esse esquema.
- ✅ Flyway: migrações versionadas no lugar de `ddl-auto: update`
    - Migração V1 com o esquema atual, incluindo:
        - Tamanhos de coluna (`nome 100`, `descricao 500`, `cor 50`, `material 100`, `url 2048`).
        - `data_cadastro NOT NULL`.
    - Utilizar `ddl-auto: validate` em todos os perfis.
    - Garantir que os testes de integração sejam executados sobre um banco inicializado pelas migrações do Flyway.
    - Migração V2 com o índice único parcial no PostgreSQL: *uma foto principal por produto*.
- ✅ Índice único parcial no PostgreSQL: *uma foto principal por produto* (atenção à ordem do flush no Hibernate: `saveAndFlush`/`flush` ao trocar a principal).
- ✅ Docker Compose com PostgreSQL (e depois a API).
- ✅ GitHub Actions rodando `mvn verify` em push e pull requests para `master`, com proteção da branch exigindo CI aprovado.
- ✅ README: como rodar, decisões, estrutura do projeto.
  - Atualizar após a adoção do Flyway: revisar a descrição do perfil `dev`, removendo a referência a `ddl-auto: update` e documentando o uso das migrações e de `ddl-auto: validate` em todos os perfis.

## Etapa 5 — Ajustes de API antes de ter consumidor ⬜

- ✅ Rotas no plural (`/produtos`, `/produtos/{id}/fotos`)
- ⬜ Desativação mais explícita (ex.: `PATCH /produtos/{id}/desativar`)
- ⬜ Rotas públicas vs. administrativas definidas (público só vê produtos ativos; admin vê e reativa inativos)
- ⬜ Filtrar produtos ativos nas rotas públicas de fotos quando a segurança existir
- ⬜ Paginação apenas se o catálogo crescer

## Etapa 6 — Segurança mínima ⬜

- ⬜ Spring Security: `GET` público, escrita apenas para o administrador
- ⬜ Um único admin (HTTP Basic ou JWT simples); evitar refresh token e perfis múltiplos
- ⬜ Testes de segurança (anônimo recebe 401/403 nas rotas de escrita)

## Etapa 7 — Documentação da API ⬜

- ⬜ OpenAPI/Swagger com respostas de sucesso e de erro documentadas

## Etapa 8 — Armazenamento de imagens ⬜

- ⬜ Decisão registrada: serviço de armazenamento (Cloudinary, Cloudflare R2 ou volume local)
- ⬜ Interface `ArmazenamentoImagem` para trocar a implementação sem mexer no domínio
- ⬜ Upload com `MultipartFile`, validação de tipo e tamanho, retorno da URL
- ⬜ Substituir URLs digitadas manualmente

## Etapa 9 — Frontend ⬜

- ⬜ Catálogo público: lista, detalhe, galeria de fotos, preço e disponibilidade
- ⬜ Botão "Comprar pelo WhatsApp" com mensagem pronta (`wa.me`), sem checkout
- ⬜ Painel administrativo: produtos e fotos, com validação e mensagens de erro
- ⬜ Tecnologia a definir (frontend simples; o foco do portfólio é o backend)

## Etapa 10 — Deploy ⬜

- ⬜ Dockerfile da API e Compose de produção
- ⬜ HTTPS, variáveis de ambiente, logs
- ⬜ Backup e recuperação do banco
- ⬜ Publicação da API e do frontend
- ⬜ Configurar `server.forward-headers-strategy` para o `Location` sair com o domínio público atrás de proxy reverso.

---

## Etapa 11 — Pedidos 💤 (só se a operação precisar)

Entra depois do deploy, quando houver necessidade real. Pelo escopo atual (vendas no WhatsApp), não bloqueia o uso da loja.

- 💤 `Pedido` (nome e telefone do cliente, observação, data, status, itens) e `ItemPedido` (produto, quantidade, preço unitário)
- 💤 Sem entidade `Cliente` por enquanto (decisão: vendas pelo WhatsApp)
- 💤 Preço unitário gravado no item para preservar o histórico
- 💤 Status: `PENDENTE`, `CONFIRMADO`, `CANCELADO`
- 💤 Estoque diminui apenas ao confirmar; pedidos pendentes não reservam estoque
- 💤 **Antes de codar:** especificar por escrito cancelamento, devolução ao estoque e transições de status válidas
- 💤 Concorrência: dois pedidos confirmando o mesmo estoque (lock otimista ou atualização condicional)

---

## Melhorias opcionais (quando houver tempo)

- 💤 Observabilidade: logs estruturados, métricas básicas
- 💤 Reativação de produtos pelo admin
- 💤 Revisar comparação por `equals` nas entidades se algum dia usar `@EqualsAndHashCode`

---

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
| Produto inativo | Tratado como inexistente em busca, atualização e desativação |
| Fotos e produto inativo | Fotos podem ser gerenciadas mesmo com o produto inativo; rotas públicas filtram só na etapa de segurança |
| Mapeamento Entity → Response | Método privado em cada service (só o service o usa) |
| Erros de validação | Várias mensagens do mesmo campo juntas e em ordem alfabética |

## O que testes com mock **não** provam

**Já cobertos por testes de integração**
- ✅ Que a consulta `findFirstBy...OrderBy...` realmente ordena certo
- ✅ Que `findByIdAndProdutoId` não devolve foto de outro produto
- ✅ Que as colunas aceitam o tamanho que a validação permite
- ✅ Que `findByIdAndAtivoTrue` / `findByAtivoTrue` excluem produtos inativos

**Ainda não cobertos**
- ⬜ Que o `@Transactional` persiste as mudanças sem `save` explícito (dirty checking), como na promoção da substituta em `deletar`
- ⬜ Que o banco impede duas fotos principais no mesmo produto (índice único parcial, Etapa 4)
- ⬜ Que o esquema das migrações do Flyway é o que as entidades esperam (Etapa 4)