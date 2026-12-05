![License](https://img.shields.io/badge/License-Proprietary-red)
<p align="center">
  <img src="frontend/website/img/marca/logo.png" alt="UniLink" width="96">
</p>
<h1 align="center">UniLink</h1>
<p align="center"><strong>Transformando conhecimento em oportunidades.</strong></p>
<p align="center">
  <img alt="Java 25" src="https://img.shields.io/badge/Java-25-ED8B00?style=flat-square">
  <img alt="Spring Boot 4.1.2" src="https://img.shields.io/badge/Spring%20Boot-4.1.2-6DB33F?style=flat-square&logo=springboot&logoColor=white">
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-316192?style=flat-square&logo=postgresql&logoColor=white">
  <img alt="HTML5" src="https://img.shields.io/badge/HTML5-E34F26?style=flat-square&logo=html5&logoColor=white">
  <img alt="CSS3" src="https://img.shields.io/badge/CSS3-1572B6?style=flat-square">
  <img alt="JavaScript" src="https://img.shields.io/badge/JavaScript-F7DF1E?style=flat-square&logo=javascript&logoColor=black">
  <img alt="Flyway" src="https://img.shields.io/badge/Flyway-migrations-CC0200?style=flat-square&logo=flyway&logoColor=white">
</p>
<p align="center"><a href="#sobre-o-projeto">Projeto</a> · <a href="#funcionalidades">Funcionalidades</a> · <a href="#tecnologias">Tecnologias</a> · <a href="#arquitetura">Arquitetura</a> · <a href="#frontend">Frontend</a> · <a href="#api-rest">API REST</a> · <a href="#banco-de-dados">Banco de dados</a> · <a href="#execucao-local">Execução</a> · <a href="#testes">Testes</a></p>

## Sobre o projeto

O **UniLink** é uma aplicação web fullstack, desenvolvida como projeto acadêmico de tecnologia e inovação, que conecta pessoas interessadas em aprender, universitários que desejam oferecer seus conhecimentos e, na visão de expansão do produto, empresas em busca de novos talentos.

O projeto surgiu da identificação de três problemas complementares:

- **Universitários:** dificuldade de gerar renda, conciliar trabalho e estudos e adquirir experiência relacionada à própria formação.
- **Alunos e famílias:** necessidade de encontrar professores particulares acessíveis para reforço escolar, preparação acadêmica e aprendizado de novas habilidades.
- **Empresas:** dificuldade de encontrar profissionais para demandas específicas, projetos temporários e oportunidades de início de carreira.

A solução combina um marketplace educacional com ferramentas de gestão de aulas e acompanhamento da aprendizagem. O MVP atual concentra-se na experiência de alunos e professores; a expansão profissional e empresarial permanece no roadmap.

## Funcionalidades

| Área | Recursos disponíveis no MVP |
| --- | --- |
| Conta e perfis | Cadastro, login, logout, edição de perfil, foto, alteração de senha e exclusão de conta; adição e remoção dos perfis de aluno e professor |
| Marketplace | Catálogo público de professores, pesquisa, filtros por matéria, universidade, curso, cidade, modalidade, preço e avaliação; detalhes e favoritos |
| Aulas | Solicitação, confirmação, rejeição, cancelamento, expiração automática, reagendamento, conclusão bilateral, contestação, histórico e eventos |
| Aluno | Visão geral, indicadores de aulas, agenda, tarefas pessoais e de estudo, professores favoritos, materiais e despesas acompanhadas |
| Professor | Visão geral, perfil público, matérias, modalidades, preço/hora, agenda, solicitações, lista de alunos, materiais, avaliações e ganhos acompanhados |
| Materiais | Envio de arquivos por matéria, compartilhamento individual ou em lote, resposta com anexo, pesquisa, visualização e download |
| Financeiro | Resumo mensal, acumulado, evolução de seis meses e histórico paginado de valores previstos, concluídos e em disputa |
| Avaliações | Notas de 1 a 5 em intervalos de 0,5, vinculadas às aulas concluídas; média e quantidade de avaliações no perfil do professor |

Uma mesma conta pode atuar como aluno e professor (`STUDENT_TEACHER`), com dados e operações separados em cada contexto. Há cadastro e perfil de empresa, mas o fluxo de vagas e candidaturas ainda não compõe o MVP funcional.

## Tecnologias

| Camada | Tecnologias e finalidade |
| --- | --- |
| Frontend | HTML5 (estrutura), CSS3 (layout e apresentação), JavaScript puro (lógica, DOM e integração HTTP), Fetch API e Boxicons 2.1.4 |
| Backend | Java 25, Spring Boot 4.1.2, Spring Web MVC e API REST |
| Persistência | PostgreSQL, JDBC, Spring Data JPA, Jakarta Persistence e Hibernate |
| Validação e segurança | Jakarta Validation, Spring Security, BCrypt e sessões HTTP |
| Migrations | Flyway com suporte a PostgreSQL |
| Documentação | OpenAPI / Swagger UI com Springdoc 3.2.0 |
| Build e testes | Maven Wrapper, JUnit, dependências de teste do Spring Boot, PowerShell e cURL |
| Versionamento | Git e GitHub |

As versões explícitas do backend são definidas no [`pom.xml`](backend/unilink-api/pom.xml); as dependências gerenciadas pelo Spring Boot seguem seu gerenciamento de versões.

## Arquitetura

A aplicação utiliza um frontend sem framework, separado de uma API REST organizada em camadas. O navegador envia requisições JSON ou multipart e mantém a sessão por cookie. O PostgreSQL é a fonte persistente dos dados; as regras de negócio são executadas no servidor.

```mermaid
flowchart LR
    A[Frontend HTML CSS JS] -->|HTTP JSON ou multipart| B[Controllers REST]
    B --> C[Services]
    C --> D[Repositories JPA]
    D --> E[(PostgreSQL)]
    F[Flyway] --> E
    B -.-> G[DTOs e validação]
    B -.-> H[Resolução de sessão]
```

```text
unilink/
├── backend/unilink-api/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   └── src/
│       ├── main/
│       │   ├── java/com/unilink/api/
│       │   │   ├── config/        # CORS, segurança, OpenAPI e inicialização do banco
│       │   │   ├── controller/    # Rotas REST por módulo
│       │   │   ├── dto/           # Contratos request/response
│       │   │   ├── entity/        # Entidades JPA e enums
│       │   │   ├── exception/     # Erros e tratamento global
│       │   │   ├── repository/    # Persistência, consultas e projeções
│       │   │   ├── security/      # SessionUserResolver
│       │   │   └── service/       # Regras de negócio e transações
│       │   └── resources/
│       │       ├── application.properties
│       │       └── db/migration/  # V1 a V13
│       └── test/java/            # Teste de contexto Spring
└── frontend/website/
    ├── *.html                    # Páginas públicas e painéis
    ├── css/                      # Estilos gerais e por área
    ├── js/
    │   ├── api/                  # Cliente REST compartilhado
    │   ├── auth/                 # Cadastro, login, sessão e navegação
    │   ├── dashboard/            # Integrações dos painéis
    │   ├── favorites/            # Operações de favoritos
    │   ├── lessons/              # Utilitários de aulas
    │   └── marketing/            # Marketplace e páginas públicas
    └── img/                      # Marca e recursos visuais
```

## Frontend

O site utiliza páginas HTML independentes e scripts organizados por responsabilidade. Não exige Node.js, npm ou um processo de build do frontend para execução local.

### Páginas públicas e de conta

| Páginas em [`frontend/website`](frontend/website/) | Finalidade |
| --- | --- |
| `index.html` | Página institucional e professores em destaque |
| `como-funciona.html`, `sobre.html`, `faq.html` | Apresentação, funcionamento e dúvidas frequentes |
| `empresas.html` | Apresentação da proposta empresarial |
| `professores.html` | Marketplace, filtros e listagem de professores |
| `perfil-professor.html` | Detalhes públicos, matérias, avaliações e contratação de aulas |
| `login.html`, `register.html` | Autenticação e cadastro por tipo de conta |
| `dashboard.html` | Entrada na área autenticada |
| `perfil.html`, `configuracoes.html` | Perfil, configurações e gerenciamento de conta |
| `painel-empresa.html` | Interface empresarial; funcionalidades de oportunidades ainda não concluídas |

### Painéis de aluno e professor

| Funcionalidade | Página do aluno | Página do professor |
| --- | --- | --- |
| Visão geral | `painel-aluno.html` | `painel-professor.html` |
| Aulas | `painel-aulas.html` | `painel-aulas-professor.html` |
| Agenda | `painel-agenda.html` | `painel-agenda-professor.html` |
| Meus Alunos | — | `painel-alunos.html` |
| Tarefas | `painel-tarefas.html` | — |
| Materiais | `painel-materiais.html` | `painel-materiais-professor.html` |
| Favoritos | `painel-favoritos.html` | — |
| Financeiro | `painel-financeiro.html` | `painel-financeiro-professor.html` |

### Organização JavaScript e integração

| Diretório ou script em [`js/`](frontend/website/js/) | Responsabilidade |
| --- | --- |
| `api/client.js` | URL base da API, `apiRequest`, cookies (`credentials: "include"`), JSON/multipart, erros HTTP e funções dos módulos |
| `auth/login.js`, `register.js`, `session.js`, `nav.js` | Formulários de autenticação, sessão, navegação e seleção de painel por perfil |
| `dashboard/dashboard.js`, `painel.js`, `metricas.js` | Estrutura dos painéis, navegação e indicadores |
| `dashboard/aulas.js`, `aulas-professor.js`, `aula-detalhe.js`, `agenda.js` | Listagens, calendário, detalhes e operações sobre aulas |
| `dashboard/alunos.js` | Agrupamento dos alunos a partir das aulas solicitadas ao professor |
| `dashboard/tarefas.js`, `tarefas-resumo.js` | Gerenciamento e resumo das tarefas do aluno |
| `dashboard/materiais-aluno.js`, `materiais-professor.js` | Envio, recebimento, resposta e consulta de materiais |
| `dashboard/financeiro.js` | Resumos, histórico, filtros e paginação financeira dos dois perfis |
| `dashboard/favoritos.js`, `favoritos-resumo.js`; `favorites/favorites.js` | Favoritos e integração com o marketplace |
| `dashboard/perfil.js`, `configuracoes.js`, `conta.js` | Dados de perfil e configurações de conta |
| `dashboard/list-utils.js`, `lessons/lesson-utils.js` | Utilitários de listagem e aulas |
| `marketing/professores.js`, `perfil-professor.js`, `destaques-index.js`, `faq.js`; `script.js` | Marketplace, páginas públicas e interações gerais |

Os estilos ficam em `css/styles.css` e em arquivos específicos nas pastas `css/auth/`, `css/dashboard/` e `css/marketing/`, além dos estilos das páginas institucionais. Os painéis apresentam estados de carregamento, listas vazias e erros conforme as respectivas integrações.

## Regras de negócio

### Ciclo de vida das aulas

```mermaid
flowchart TD
    P[PENDING] -->|Professor aceita| C[CONFIRMED]
    P -->|Professor recusa| R[REJECTED]
    P -->|Prazo termina| X[EXPIRED]
    P -->|Cancelamento| K[CANCELLED]
    C -->|Cancelamento antes do início| K
    C -->|Solicitação de conclusão| CP[COMPLETION_PENDING]
    CP -->|Outra parte confirma| D[COMPLETED]
    CP -->|Outra parte contesta| S[DISPUTED]
```

- O aluno seleciona professor, matéria, modalidade, data e duração. A modalidade deve estar habilitada para a matéria.
- A duração deve estar entre 60 e 240 minutos, em intervalos de 30 minutos; o início também deve respeitar os intervalos de meia hora. O agendamento deve respeitar a antecedência mínima de duas horas e máxima de 60 dias.
- Solicitações pendentes têm prazo de até 48 horas, limitado ao início da aula. A confirmação verifica conflitos de horário do professor e do aluno.
- O preço/hora e o preço total ficam registrados na aula (`BigDecimal`), preservando o valor contratado mesmo se o professor atualizar seu perfil.
- O reagendamento tem um fluxo próprio (`PENDING`, `ACCEPTED`, `REJECTED`, `CANCELLED`, `EXPIRED`), e a proposta depende da resposta da outra parte. A aula mantém seu status principal durante a negociação.
- A conclusão depende da confirmação de outra pessoa participante da aula. O modo de demonstração flexibiliza a restrição temporal, não a autorização.
- `LessonExpirationService` executa tarefas agendadas de expiração; os eventos registram alterações no ciclo de vida.
- **Meus Alunos** é uma visão derivada das solicitações/aulas do professor, não um cadastro independente de vínculos.

### Materiais, tarefas e avaliações

Materiais são associados ao par professor/aluno e à matéria. O compartilhamento depende de uma aula elegível; uma simples solicitação pendente não autoriza a troca. Um professor pode distribuir um arquivo a até 100 alunos elegíveis; os compartilhamentos e respostas permanecem privados para cada destinatário. São aceitos PDF, PNG, JPEG, DOCX e XLSX de até 10 MiB. O arquivo é armazenado em `BYTEA` no PostgreSQL.

As tarefas do aluno podem ser pessoais (`PERSONAL`) ou de estudo (`STUDY`), com prioridade `LOW`, `MEDIUM` ou `HIGH`, status `TODO`, `IN_PROGRESS` ou `DONE`, prazo opcional, matéria e professor vinculado ou externo. A API permite criação, edição, mudança de status, exclusão, pesquisa, filtros e resumo.

A avaliação é feita pelo aluno participante de uma aula `COMPLETED`, uma vez por aula, com notas de 1 a 5 em passos de 0,5. O perfil público do professor utiliza a agregação das avaliações registradas.

### Financeiro

| Status da aula | Categoria financeira |
| --- | --- |
| `CONFIRMED`, `COMPLETION_PENDING` | `EXPECTED` — valor previsto |
| `COMPLETED` | `COMPLETED` — valor de aulas concluídas |
| `DISPUTED` | `DISPUTED` — valor em disputa |
| `PENDING`, `REJECTED`, `CANCELLED`, `EXPIRED` | Fora dos indicadores |

O total acompanhado é a soma das três categorias, em BRL. O resumo utiliza o mês de início da aula no fuso `America/Sao_Paulo`, apresenta o mês selecionado, o acumulado e os seis meses terminando no período de referência. Os valores são calculados diretamente das aulas; não existe tabela de transações financeiras, cobrança, saldo bancário ou integração com gateway de pagamentos.

## API REST

**Base URL:** `http://localhost:8080/api/v1` · **Swagger:** `http://localhost:8080/swagger-ui/index.html` · **OpenAPI:** `http://localhost:8080/v3/api-docs`.

Abaixo estão as 68 operações HTTP declaradas nos controllers da aplicação, agrupadas por módulo. Os caminhos são relativos a `/api/v1`; `{id}` representa o UUID do recurso.

### Saúde, autenticação e conta (9)

| Método | Rota | Operação |
| --- | --- | --- |
| GET | `/health` | Verificar disponibilidade da API |
| POST | `/auth/register/student` | Cadastrar aluno |
| POST | `/auth/register/teacher` | Cadastrar professor |
| POST | `/auth/register/company` | Cadastrar empresa |
| POST | `/auth/login` | Autenticar e iniciar sessão |
| GET | `/auth/me` | Consultar identidade e perfis da sessão |
| POST | `/auth/logout` | Invalidar sessão |
| PATCH | `/auth/password` | Alterar senha |
| DELETE | `/auth/account` | Excluir a própria conta |

### Perfis e fotos (13)

| Método | Rota | Operação |
| --- | --- | --- |
| PUT | `/profile/personal` | Atualizar dados pessoais |
| PUT | `/profile/student` | Atualizar perfil de aluno |
| PUT | `/profile/teacher` | Atualizar perfil de professor |
| PUT | `/profile/company` | Atualizar perfil de empresa |
| PUT | `/profile/teacher/subject-modes` | Configurar modalidades por matéria |
| PUT | `/profile/teacher/visibility` | Configurar visibilidade no catálogo |
| POST | `/profile/student` | Adicionar perfil de aluno à conta |
| POST | `/profile/teacher` | Adicionar perfil de professor à conta |
| DELETE | `/profile/student` | Remover perfil de aluno |
| DELETE | `/profile/teacher` | Remover perfil de professor |
| PUT | `/profile/photo` | Enviar foto (`multipart/form-data`, campo `photo`) |
| GET | `/profile/photo` | Consultar foto da própria conta |
| DELETE | `/profile/photo` | Remover a própria foto |

As fotos aceitam JPEG/PNG de até 5 MiB, com validação de imagem e dimensões. São persistidas como data URL Base64. A foto pública do professor possui uma rota própria no catálogo.

### Marketplace e favoritos (7)

| Método | Rota | Operação |
| --- | --- | --- |
| GET | `/teachers` | Pesquisar professores públicos |
| GET | `/teachers/{teacherId}` | Consultar perfil público |
| GET | `/teachers/{teacherId}/photo` | Obter foto pública |
| GET | `/students/me/favorites` | Listar professores favoritos |
| GET | `/students/me/favorites/status` | Consultar status de favoritos por `teacherIds` |
| POST | `/students/me/favorites/{teacherId}` | Adicionar favorito |
| DELETE | `/students/me/favorites/{teacherId}` | Remover favorito |

Filtros do catálogo: `subject`, `university`, `course`, `city`, `mode`, `minRate`, `maxRate`, `minRating`, `page` e `size`.

### Aulas, agenda e indicadores (10)

| Método | Rota | Operação |
| --- | --- | --- |
| POST | `/lessons` | Solicitar aula |
| POST | `/lessons/{id}/confirm` | Confirmar solicitação |
| POST | `/lessons/{id}/reject` | Rejeitar solicitação |
| POST | `/lessons/{id}/cancel` | Cancelar aula |
| GET | `/lessons/student` | Listar aulas do aluno |
| GET | `/lessons/teacher` | Listar aulas do professor |
| GET | `/lessons/{id}` | Consultar detalhes |
| GET | `/lessons/{id}/events` | Consultar histórico de eventos |
| GET | `/lessons/student/metrics` | Indicadores educacionais do aluno |
| GET | `/lessons/teacher/metrics` | Indicadores educacionais do professor |

As listagens de aulas aceitam `status`, `page` e `size`. A agenda e a lista de alunos reutilizam esses dados, sem endpoints próprios de cadastro de alunos no professor.

### Reagendamentos e conclusão (8)

| Método | Rota | Operação |
| --- | --- | --- |
| POST | `/lessons/{lessonId}/reschedules` | Propor novo horário |
| GET | `/lessons/{lessonId}/reschedules` | Consultar propostas de reagendamento |
| POST | `/lesson-reschedules/{requestId}/accept` | Aceitar proposta |
| POST | `/lesson-reschedules/{requestId}/reject` | Recusar proposta |
| POST | `/lesson-reschedules/{requestId}/cancel` | Cancelar proposta |
| POST | `/lessons/{id}/completion/request` | Solicitar conclusão |
| POST | `/lessons/{id}/completion/confirm` | Confirmar conclusão |
| POST | `/lessons/{id}/completion/dispute` | Contestar conclusão |

### Avaliações (3)

| Método | Rota | Operação |
| --- | --- | --- |
| POST | `/lessons/{id}/rating` | Avaliar professor após aula concluída |
| GET | `/lessons/{id}/rating` | Consultar avaliação de uma aula |
| GET | `/teachers/{teacherId}/rating-summary` | Consultar média e quantidade de avaliações |

### Tarefas (7)

| Método | Rota | Operação |
| --- | --- | --- |
| POST | `/student/tasks` | Criar tarefa |
| GET | `/student/tasks` | Listar, pesquisar e filtrar tarefas |
| GET | `/student/tasks/summary` | Consultar resumo de tarefas |
| GET | `/student/tasks/{id}` | Consultar tarefa |
| PUT | `/student/tasks/{id}` | Atualizar tarefa |
| PATCH | `/student/tasks/{id}/status` | Alterar status |
| DELETE | `/student/tasks/{id}` | Excluir tarefa |

Filtros incluem `search`, `taskType`, `status`, `priority`, `subject`, `linkedTeacherId`, `externalTeacherName`, `overdue`, `withoutDeadline`, ordenação e paginação.

### Materiais didáticos (7)

| Método | Rota | Operação |
| --- | --- | --- |
| POST | `/materials` | Enviar arquivo (`multipart/form-data`: `metadata` JSON e `file`) |
| GET | `/materials` | Listar compartilhamentos acessíveis |
| GET | `/materials/eligible-students` | Listar alunos elegíveis por `teacherSubjectId` |
| GET | `/materials/eligible-teachers` | Listar professores e matérias elegíveis |
| GET | `/materials/{id}` | Consultar compartilhamento |
| GET | `/materials/{id}/content` | Visualizar ou baixar (`download=true`) |
| DELETE | `/materials/{id}` | Excluir compartilhamento autorizado |

A listagem permite filtros por professor, aluno, matéria, nome do arquivo, remetente, período e paginação. O envio permite observação (`note`) e referência a uma mensagem de material anterior (`replyToId`), sem constituir um chat geral.

### Financeiro (4)

| Método | Rota | Operação |
| --- | --- | --- |
| GET | `/finance/student/summary` | Resumo de despesas acompanhadas |
| GET | `/finance/student/entries` | Histórico financeiro do aluno |
| GET | `/finance/teacher/summary` | Resumo de ganhos acompanhados |
| GET | `/finance/teacher/entries` | Histórico financeiro do professor |

Os resumos aceitam `month` (AAAA-MM); os históricos aceitam `month`, `status`, `page` e `size` (1 a 50). Sem `month`, o resumo usa o mês atual e o histórico consulta todo o período. A API é somente leitura neste módulo.

### Contratos e respostas

Requisições comuns utilizam `application/json`; upload de arquivos utiliza multipart. A identidade das operações privadas é inferida da sessão, e não de um identificador de usuário enviado pelo cliente. Listagens paginadas usam Spring Data `Page`; a numeração começa em zero.

| HTTP | Significado |
| --- | --- |
| `200 OK`, `201 Created`, `204 No Content` | Consulta, criação ou operação concluída |
| `400 Bad Request` | Requisição ou parâmetro inválido |
| `401 Unauthorized` | Sessão ausente ou inválida |
| `403 Forbidden` | Perfil ou acesso não autorizado |
| `404 Not Found` | Recurso indisponível ou inexistente |
| `409 Conflict` | Conflito de estado, agendamento ou regra de negócio |

O `GlobalExceptionHandler` padroniza as respostas de erro, incluindo mensagem e erros de validação quando disponíveis. Os DTOs em [`dto/`](backend/unilink-api/src/main/java/com/unilink/api/dto/) definem os contratos de entrada e saída. O Swagger apresenta as operações e seus esquemas.

## Banco de dados

O PostgreSQL mantém os dados relacionais e os arquivos da aplicação. As migrations são aplicadas automaticamente pelo Flyway; o Hibernate valida o schema (`ddl-auto=validate`).

| Migration | Escopo |
| --- | --- |
| V1 | Usuários e perfis pessoais |
| V2 | Perfis de aluno e professor, matérias |
| V3 | Empresas |
| V4 | Fotos de perfil |
| V5 | Modalidades de ensino por matéria |
| V6 | Visibilidade do perfil de professor |
| V7 | Professores favoritos |
| V8 | Aulas, participantes, horário, preço e status |
| V9 | Solicitações de reagendamento |
| V10 | Eventos de aulas |
| V11 | Avaliações de professores |
| V12 | Tarefas dos alunos |
| V13 | Arquivos didáticos e compartilhamentos |

As migrations podem ser consultadas em [`src/main/resources/db/migration/`](backend/unilink-api/src/main/resources/db/migration/). A modelagem usa UUIDs, chaves estrangeiras, restrições e índices; as consultas financeiras agregam a tabela `lessons`, sem migration adicional.

### Relacionamentos principais (visão simplificada)

```mermaid
erDiagram
    USERS ||--|| PERSONAL_PROFILE : possui
    USERS ||--o| STUDENT_PROFILES : possui
    USERS ||--o| TEACHER_PROFILES : possui
    TEACHER_PROFILES ||--o{ TEACHER_SUBJECTS : oferece
    USERS ||--o{ LESSONS : aluno
    USERS ||--o{ LESSONS : professor
    TEACHER_SUBJECTS o|--o{ LESSONS : materia
    LESSONS ||--o{ LESSON_EVENTS : registra
    LESSONS ||--o{ LESSON_RESCHEDULE_REQUESTS : recebe
    LESSONS ||--o| TEACHER_RATINGS : avaliada
    STUDENT_PROFILES ||--o{ STUDENT_TASKS : organiza
    MATERIAL_FILES ||--o{ MATERIAL_SHARES : distribui
    STUDENT_PROFILES ||--o{ MATERIAL_SHARES : participa
    TEACHER_PROFILES ||--o{ MATERIAL_SHARES : participa
```

O diagrama representa os relacionamentos conceituais centrais, não a totalidade das colunas e restrições do schema.

## Autenticação e segurança

- Sessões HTTP com cookie `JSESSIONID`; o frontend envia credenciais nas requisições por meio da Fetch API. Não há autenticação JWT.
- Senhas protegidas por hash BCrypt. A conta autenticada é resolvida pelo `SessionUserResolver`.
- Controllers e services aplicam as verificações de sessão, perfil, estado da conta e acesso ao recurso; as operações privadas não confiam em um UUID de usuário fornecido para escolher a identidade do solicitante.
- As regras do MVP utilizam CORS restrito a `localhost:5500` e `127.0.0.1:5500`, com credenciais habilitadas. A configuração do Spring Security permite a passagem das requisições à aplicação e desabilita CSRF; a autorização é aplicada pelas regras internas dos módulos.
- O projeto é voltado ao desenvolvimento e demonstração local. Antes de produção, é necessário revisar CSRF, cookies, CORS, credenciais, gestão de sessões, limites de requisições, upload de arquivos e o modo de demonstração.

## Execução local

**Pré-requisitos:** Git, JDK 25 (`JAVA_HOME` configurado), PostgreSQL ativo e servidor HTTP local para o frontend (por exemplo, Live Server). O Maven Wrapper permite executar o backend sem uma instalação separada do Maven.

```bash
git clone https://github.com/DanielPicello/unilink.git
cd unilink/backend/unilink-api
```

### 1. Configurar PostgreSQL

A configuração padrão utiliza `localhost:5432`, banco `unilinkdb` e conexão administrativa com o banco `postgres`. Ajuste as credenciais locais em `src/main/resources/application.properties` ou, preferencialmente, por variáveis de ambiente. Não publique senhas reais no GitHub.

Exemplo de configuração no PowerShell (substitua os valores pelas suas credenciais locais):

```powershell
$env:SPRING_DATASOURCE_USERNAME = 'seu_usuario'
$env:SPRING_DATASOURCE_PASSWORD = 'sua_senha_local'
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/unilinkdb'
$env:APP_DATABASE_ADMIN_URL = 'jdbc:postgresql://localhost:5432/postgres'
```

O `DatabaseInitializer` cria o banco caso não exista, se o usuário possuir as permissões necessárias. O Flyway aplica as migrations na inicialização.

### 2. Iniciar backend

No Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

No Linux/macOS: `./mvnw spring-boot:run`.

### 3. Iniciar frontend

Abra `frontend/website/` com um servidor HTTP na porta `5500` e acesse `http://localhost:5500/index.html`. Use o mesmo hostname `localhost` para frontend e backend. A URL base da API fica em [`js/api/client.js`](frontend/website/js/api/client.js); as origens permitidas são configuradas em `CorsConfig.java`.

| Serviço | Endereço |
| --- | --- |
| Website | http://localhost:5500/index.html |
| API | http://localhost:8080/api/v1 |
| Health check | http://localhost:8080/api/v1/health |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |

### 4. Modo de demonstração

O backend possui a propriedade `unilink.demo.enabled`, controlada pela variável `UNILINK_DEMO_ENABLED`, que está habilitada por padrão na configuração atual. O frontend possui a constante `DEMO_ENABLED` em `js/api/client.js`. Essa opção permite demonstrar a conclusão de aulas sem esperar o horário real de término.

Para executar o backend sem a flexibilização temporal:

```powershell
$env:UNILINK_DEMO_ENABLED = 'false'
.\mvnw.cmd spring-boot:run
```

Também desative `DEMO_ENABLED` no frontend para alinhar a interface ao comportamento do backend. O modo de demonstração não deve permanecer ativo em produção.

## Testes

O projeto possui um teste de contexto Spring no repositório e foi validado também por testes funcionais externos via HTTP, com PowerShell/cURL. Os testes criam contas novas, estabelecem sessões e exercitam os fluxos da aplicação contra o PostgreSQL local.

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd clean package
```

Resultados registrados durante o desenvolvimento (testes funcionais executados fora do repositório):

| Módulo | Verificações aprovadas | Falhas |
| --- | ---: | ---: |
| Materiais didáticos | 133 | 0 |
| Financeiro (dev mode) | 215 | 0 |

Os cenários financeiros cobrem cadastro, login, permissões, perfis híbridos, agendamento, cancelamento, conclusão, disputa, cálculos, histórico, filtros, paginação e logout. Os cenários de materiais cobrem vínculo entre participantes, privacidade, uploads, download, integridade por hash e exclusão. Os números representam verificações dos scripts nas execuções registradas, não testes JUnit nem garantia de cobertura integral.

## Roadmap

A entrega atual prioriza a homologação do MVP educacional para a apresentação acadêmica. Após essa etapa, a evolução prevê mensagens privadas, notificações, gestão avançada de disponibilidade, marketplace de oportunidades, candidaturas, gerenciamento empresarial, compatibilidade entre candidatos e vagas, pagamentos reais e preparação para produção.

## Licença e propriedade intelectual

Copyright © 2026 UniLink. Todos os direitos reservados.

Este projeto possui código proprietário e não é disponibilizado
sob uma licença de código aberto.

Para mais informações, consulte o arquivo [LICENSE](./LICENSE).

---

**UniLink** · Projeto acadêmico de tecnologia e inovação.
