# Parte 3 — DDD, TDD/BDD e CI/CD

Este documento registra a entrega da Parte 3 da disciplina de Infraestrutura de Software: a separação do contexto de atendimento, as práticas de testes automatizados e o fluxo de
integração e publicação contínuas.

## 1. DDD — contexto delimitado `atendimento`

O contexto de atendimento está organizado no pacote
`com.codigovermelho.atendimento`. Ele concentra o modelo de requisições e o
caso de uso que coordena seu atendimento, mantendo o domínio independente de
Spring, JPA, HTTP e dos modelos de persistência legados. As integrações com o
restante da aplicação ficam nas bordas do contexto.

### Camadas

| Camada | Responsabilidade |
|---|---|
| `apresentacao` | Adaptador de entrada HTTP. `RequisicaoController` recebe e valida as solicitações da API e delega à fachada de aplicação existente. |
| `negocio.aplicacao` | Casos de uso e coordenação. `EmitirRequisicao` emite uma requisição; `AtenderRequisicao` coordena validações de destino, rota, estoque, atendimento e transferência através de portas. |
| `negocio.dominio` | Modelo e regras de negócio puros: o agregado `Requisicao`, `Alocacao`, estados, tipos sanguíneos, componentes, urgência e volume. |
| `infraestrutura` | As integrações externas são implementadas no pacote `dados`: adaptadores de persistência, estoque, rota e transferência, além da configuração dos casos de uso. Os adaptadores convertem entre o domínio e os modelos/repositórios usados pela aplicação existente. |

### Agregado `Requisicao` e invariantes

`Requisicao` é a raiz do agregado de atendimento e protege as transições de
estado e a associação de uma alocação válida.

- **Emissão:** a instituição solicitante, o tipo sanguíneo, o componente e a
  urgência são obrigatórios. O volume deve ser positivo. A requisição nasce
  com estado `PENDENTE` e sem alocação.
- **Atendimento:** somente requisições em `PENDENTE`, `EM_ANALISE` ou
  `APROVADA` podem ser atendidas. A alocação precisa ter componente e tipo
  sanguíneo compatíveis, cobrir exatamente o volume solicitado e conter
  somente lotes não vencidos. A soma dos volumes reservados deve ser igual ao
  volume integral da requisição; só então o estado passa a `ATENDIDA`.
- **Encerramento e transições:** `RECUSADA` e `ATENDIDA` não permitem novas
  transições no modelo de domínio. As demais transições administrativas são
  validadas por `StatusRequisicao`; o serviço legado também impede marcar
  diretamente uma requisição como `ATENDIDA`, reservando essa operação ao
  fluxo transacional de criação da transferência.

### Value Objects

O volume é representado no código pelo `record Volume`, que rejeita valores
menores ou iguais a zero e fornece a comparação de cobertura. Embora o pedido
de arquitetura use o nome `VolumeSolicitado`, esse não é o nome do tipo
implementado.

O código da requisição ainda é armazenado como `String` no agregado. Não existe
um Value Object `CodigoRequisicao` dedicado nesta versão. O mapeador integra o
modelo do domínio ao modelo de persistência, onde o código é gerado e mantido.

### Ports & Adapters

Os casos de uso dependem de interfaces de porta em
`negocio.aplicacao.port`; os adaptadores em `dados` conectam essas portas aos
repositórios e serviços concretos:

- `RequisicaoPort` e `CriarRequisicaoPort` abstraem a leitura, atualização e
  criação de requisições; `RequisicaoPortAdapter` implementa ambas e usa os
  repositórios para persistência e consulta da instituição solicitante.
- `ReservarEstoquePort`, `CalcularRotaPort` e `RegistrarTransferenciaPort`
  isolam, respectivamente, reserva FEFO, cálculo da rota e registro da
  transferência.
- `AtendimentoConfiguration` monta os casos de uso com suas portas, mantendo
  as regras de domínio sem dependência direta dos adaptadores.

No código atual não há interfaces com os nomes literais
`RequisicaoRepositorio` ou `InstituicaoConsulta`: suas responsabilidades são
atendidas pelas portas acima e pelos adaptadores que consultam os repositórios
existentes. Também não há um `EventoAtendimentoPublicador` dedicado nem
publicação assíncrona de evento nesse fluxo; a coordenação é síncrona e
transacional.

### Integração com as fachadas existentes

`RequisicaoService` preserva a API e as assinaturas já consumidas pela
aplicação. Ao emitir, converte os tipos recebidos para os tipos do domínio e
delega a criação ao caso de uso `EmitirRequisicao`; listagem e operações
administrativas seguem utilizando os repositórios existentes.

`TransferenciaService` também preserva a fachada existente. Antes de concluir
a criação, delega o atendimento a `AtenderRequisicao`, que valida o destino,
calcula a rota, reserva estoque elegível e registra a transferência através
das portas. A anotação transacional envolve o fluxo da transferência, evitando
que falhas de validação, estoque ou rota sejam tratadas como um atendimento
concluído.

## 2. Estratégia de testes — TDD e BDD/Cucumber

A suíte automatizada é executada por Maven com `clean verify`. Ela reúne testes
unitários das regras de domínio e casos de uso, além de testes de integração e
HTTP para os fluxos existentes. A execução registrada da entrega concluiu com
**166 testes** aprovados.

Os testes de domínio e aplicação verificam, entre outros aspectos, transições
de estado, compatibilidade sanguínea, volume integral, validade dos lotes e
coordenação do atendimento sem acoplar as regras a transporte HTTP ou banco.

O BDD é especificado em
`backend/src/test/resources/features/atendimento/requisicao.feature`, em
Gherkin em português, e executado pelo Cucumber com configuração Spring.
São **4 cenários**:

1. Rejeitar incompatibilidade ABO/Rh sem alterar requisição ou estoque.
2. Rejeitar lote vencido sem alterar requisição ou estoque.
3. Atender o volume integral e consumir o estoque em ordem FEFO.
4. Rejeitar falha de rota sem consumir estoque nem atender a requisição.

Comando exato para reproduzir a validação a partir da raiz do repositório:

```powershell
.\backend\mvnw.cmd -f .\backend\pom.xml -B clean verify
```

## 3. CI/CD e ambiente publicado no Render

O workflow está definido em `.github/workflows/build.yml` e encadeia os
estágios para impedir uma publicação quando os testes falham:

```text
Pull request/push → gate de testes (clean verify)
Push na main      → gate verde → build e push Docker no GHCR → deploy no Render
```

1. **Gate de testes:** o job `testes` usa JDK 17 e roda `./mvnw -B clean
   verify` no backend em pull requests e pushes. Os jobs seguintes dependem de
   sua conclusão bem-sucedida.
2. **Imagem Docker:** em push na `main`, o job `imagem` constrói a imagem com
   `backend/Dockerfile` e publica no GitHub Container Registry (GHCR) com as
   tags `latest` e o SHA do commit.
3. **Deploy:** após a publicação da imagem, o job `deploy` chama os Deploy
   Hooks do Render para o backend e o frontend. O hook do frontend é opcional:
   se não estiver configurado, o workflow registra a informação e pula esse
   deploy. Os hooks são fornecidos por GitHub Actions Secrets.

### URLs de produção

- **Frontend:** [https://codigo-vermelho-1.onrender.com](https://codigo-vermelho-1.onrender.com)
- **Backend API — requisições:** [https://codigo-vermelho.onrender.com/api/v1/requisicoes](https://codigo-vermelho.onrender.com/api/v1/requisicoes)

## 🤖 Uso de IA (`PO-CESAR-021` — Condicionado)

A IA foi usada como apoio ao desenvolvimento e à documentação, sem substituir
a revisão técnica:

| Ferramenta | Finalidade |
|---|---|
| Assistente de IA integrado ao Copilot no VS Code | Apoiar a exploração do código existente, a análise de erros de build, a organização das explicações da arquitetura e a redação de documentação e cenários de teste. |
| Git e revisão de diff | Conferir as alterações propostas e garantir que os arquivos modificados correspondessem ao escopo solicitado. |
| Maven Wrapper, JUnit e Cucumber | Executar as verificações automatizadas do backend, inclusive os testes de domínio/aplicação e os cenários BDD. |
| npm, Vite e TypeScript | Construir o frontend e verificar os tipos antes da publicação. |
| GitHub Actions e Render | Automatizar o gate de testes, publicação da imagem e deploy; conferir a disponibilidade dos serviços publicados por smoke tests HTTP. |

As saídas foram verificadas por revisão do diff (`git diff --check`), pelo
`clean verify` verde (**166 testes**, incluindo 4 cenários Cucumber), pelo
build e type-check do frontend, e pelo workflow
[`build.yml`](.github/workflows/build.yml). A execução mais recente consultada,
em push na `main`, concluiu com sucesso os jobs de testes, build/push da imagem
no GHCR e deploy no Render ([execução #143](https://github.com/Yasmink-godinho/codigo-vermelho/actions/runs/46702860471)).
Como smoke tests HTTP, o frontend e o endpoint de requisições da API responderam
**200 OK** em `https://codigo-vermelho-1.onrender.com` e
`https://codigo-vermelho.onrender.com/api/v1/requisicoes`.

