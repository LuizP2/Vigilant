# Vigilant

App Android nativo (Kotlin + Jetpack Compose) para **monitorar e controlar recursos do aparelho**: CPU, RAM, temperatura, armazenamento e bateria, além dos apps em execução e dos que iniciam sozinhos. A interface segue a paleta **Verde Android** do design.

| Processos | Modos | Editor de modo | Detalhes | Inicialização | Ajustes (tema Ciano) |
|---|---|---|---|---|---|
| ![](app/screenshots/processes.png) | ![](app/screenshots/presets.png) | ![](app/screenshots/preset-editor.png) | ![](app/screenshots/details.png) | ![](app/screenshots/startup.png) | ![](app/screenshots/settings.png) |

## Funcionalidades

- **Painel ao vivo**: CPU (%, gráfico dos últimos 60 s, núcleos/frequência), RAM, armazenamento, bateria (consumo %/h) e temperatura (zona térmica da CPU, ou da bateria como fallback).
- **Processos**: apps em primeiro/segundo plano e do sistema, filtros, ordenação (recente / uso hoje), encerrar com **Desfazer de verdade** (a ação espera 4 s antes de ir ao sistema). Apps do sistema e exceções ficam protegidos.
- **Modos (presets)**: Jogo, Foto, Foco e Bateria prontos, além de modos criados pelo usuário. Cada modo pode encerrar apps em segundo plano parados há X min (com uma lista de apps para manter abertos), ligar/desligar o Não perturbe e o monitor flutuante, mudar o limite de apps em cache e o perfil, e abrir um app ou a câmera ao aplicar. Ao ativar, os ajustes atuais são salvos, e "Desativar" restaura tudo. Os primeiros modos também aparecem como **atalhos no ícone do app** (pressione e segure).
- **Limpeza rápida**: encerra de uma vez os apps fora do sistema parados em segundo plano há mais de 0/10/30/60 min e mostra quanta RAM voltou.
- **Espaço (armazenamento)**: varre o armazenamento interno uma vez e mostra as pastas da mais pesada para a mais leve, cada uma com o total de tudo que tem dentro. Toque para descer nas subpastas; cada nível mostra tamanho, % da pasta-mãe e quando foi modificado. A aba "Maiores arquivos" lista os arquivos mais pesados do aparelho, e arquivos de 1 GB+ parados há mais de 1 ano ganham o selo **Antigo**. O índice fica salvo no banco: a navegação é instantânea e o último resultado aparece na hora. Requer "acesso a todos os arquivos"; pastas que o Android protege (ex.: `Android/data`) não podem ser lidas e são informadas.
- **Detalhes do app**: uso hoje, rede na última hora, armazenamento e cache, histórico (CPU/RAM do aparelho nos últimos 15 min, uso do app em 7 dias), serviços declarados, UID/versão/SDK, "Restringir segundo plano" e "Nunca encerrar".
- **Inicialização**: apps com receivers de boot e gatilhos de despertar (rede, carregador, desbloqueio…), impacto estimado e desativação em lote dos de alto impacto.
- **Aparência**: 7 temas, as paletas do design (Verde Android, Azul original, Roxo neon, Ciano tech, Âmbar, Magenta synthwave e Claro). A troca é instantânea, e o tema salvo é aplicado antes do primeiro frame (a splash espera, então não pisca).
- **Atualização dentro do app**: "Procurar atualização" consulta a última release do GitHub, baixa o APK, confere o hash SHA-256, o nome do pacote e o certificado de assinatura, e só então abre o instalador do Android. Opcionalmente, verifica uma vez por dia e notifica.
- **Ajustes**: perfil (Economia/Equilíbrio/Desempenho define a frequência de amostragem), encerrar ao bloquear a tela, limpeza semanal, monitor flutuante, resumo diário, limite de apps em segundo plano, alerta de CPU alta e lista "nunca encerrar".

### Shizuku (privilégio de ADB, sem root)

Com o [Shizuku](https://github.com/RikkaApps/Shizuku) instalado e autorizado (Ajustes › Permissões), o Vigilant ganha:

- **CPU % e RAM por app** na lista de Processos, com ordenação por CPU e por RAM (`dumpsys cpuinfo` / `meminfo`, uma chamada para todos os apps);
- **parada forçada real** (`am force-stop`) e **parar um serviço específico** em Detalhes;
- **"Restringir segundo plano" aplicado pelo próprio Android** (`appops RUN_ANY_IN_BACKGROUND ignore`), em vez de encerrar o app de tempos em tempos;
- **economia profunda ao bloquear**: entra em Doze assim que a tela apaga;
- **congelar apps em cache** e **velocidade das animações**.

Arquitetura: `ShellExecutor` é a porta (Shizuku em produção, um fake que grava comandos nos testes). `ShellCommands` monta cada comando validando nomes de pacote e classe contra injeção, e `DumpsysParser` lê as saídas. Os comandos rodam num *UserService* do Shizuku (`ShellService`, via AIDL) com uid de shell. Sem o Shizuku, tudo volta ao comportamento sem privilégio.

### Limites sem root e sem Shizuku

- O Android não expõe CPU/RAM **por app** de terceiros desde a versão 8. Por isso, sem o Shizuku, a lista mostra **tempo de uso**, e as métricas de CPU/RAM são do aparelho.
- `killBackgroundProcesses` só encerra processos em segundo plano.
- Bloquear a inicialização de outro app não é possível. O Vigilant **encerra o app logo após o boot** (`BootReceiver` + `BootEnforcementWorker`).
- O FPS do monitor flutuante é a taxa que a tela entrega (`Choreographer`); o FPS interno de um jogo não é exposto.
- Permissões especiais concedidas nas configurações do sistema: *Acesso ao uso*, *Sobrepor a outros apps*, *Notificações*, *Não perturbe* e *Acesso a todos os arquivos*.

## Arquitetura

Projeto multi-módulo com convention plugins (`build-logic/`) e version catalog (`gradle/libs.versions.toml`).

```mermaid
graph TD
  app --> feature:processes & feature:details & feature:startup & feature:settings
  app --> core:monitor
  feature:processes & feature:details & feature:startup & feature:settings --> core:domain & core:designsystem
  core:monitor --> core:domain
  core:domain --> core:data
  core:data --> core:system & core:database & core:datastore
  core:system & core:database & core:datastore & core:designsystem --> core:model
```

| Módulo | Responsabilidade |
|---|---|
| `core:model` | Modelos de domínio em Kotlin puro (JVM) |
| `core:common` | Dispatchers, `Clock`, formatação pt-BR, intents de sistema |
| `core:system` | **Portas** e adaptadores Android: métricas, UsageStats, PackageManager, StorageStats/NetworkStats, controle de processos |
| `core:database` | Room: snapshot de processos, regras por app, inicialização, histórico de métricas |
| `core:datastore` | Preferências do usuário + **cache de início** |
| `core:data` | Repositórios (interfaces + implementações), configuração única de Paging |
| `core:domain` | Casos de uso: `KillAppUseCase`, `EnforcePoliciesUseCase`, `DisableHighImpactStartupUseCase`, `QuickCleanUseCase`, `ApplyPresetUseCase`, `DeactivateModeUseCase` |
| `core:designsystem` | Tema Verde Android, ícones, componentes reutilizáveis (cards, switch, gráficos, sheets…) |
| `core:update` | Release mais recente (GitHub), comparação de versões, download verificado e instalação |
| `core:monitor` | Serviço em primeiro plano, workers (WorkManager), boot receiver, monitor flutuante, notificações |
| `feature:storage` | Aba Espaço: varredura, navegação por pastas e maiores arquivos |
| `feature:presets` | Modos, limpeza rápida e editor de modo |
| `feature:*` | Telas Compose + ViewModels (Hilt), cada uma com sua rota type-safe |

### Desempenho e dados

- **Cache de início**: o último snapshot e o histórico de CPU ficam salvos (DataStore + memória), e a lista de processos sai de uma tabela Room. Assim o primeiro frame já mostra dados reais, antes da primeira leitura ao vivo. Inclui splash screen e `profileinstaller`.
- **Sem consultas sem paginação**: todas as listas usam **Paging 3**: Room `PagingSource` para processos, inicialização e exceções, e `ListPagingSource` para APIs sem paginação nativa (PackageManager). O histórico é limitado por janela de tempo e `LIMIT` no SQL.
- **Sem N+1**: as regras por app vêm por `LEFT JOIN` na mesma consulta da página. Os rótulos dos apps saem de uma única varredura do PackageManager (`describe`), e escritas em lote usam um `SELECT … IN` + um `UPSERT` em transação. Os dados de detalhes são carregados em paralelo.
- O banco tem migrações versionadas (v1→v2 testada com `MigrationTestHelper`), então atualizar o app não apaga regras nem modos.
- Um único fluxo de amostragem compartilhado (`shareIn` + `WhileSubscribed`) que para quando nenhuma tela observa. O histórico é podado a cada 24 h.

## Desenvolvimento orientado a testes

Toda feature nova é feita com **TDD** (red → green → refactor). As regras completas estão em [`CLAUDE.md`](CLAUDE.md). A suíte tem:

- **Unitários** por módulo (modelos, formatação, parsers, use cases);
- **Integração** (`app/src/test/.../integration`): grafo real do Hilt, Room em memória e DataStore, com só as portas do Android trocadas por fakes do `:core:testing` (`FakeDevice` descreve o "celular");
- **UI de integração**: telas reais com ViewModels reais, guiadas pelo Compose;
- **Screenshots** (Roborazzi) e **migração do banco**.

O CI (`.github/workflows/ci.yml`) roda tudo em cada push e PR.

## Build

Requisitos: JDK 17+ e Android SDK 35.

```bash
./gradlew assembleDebug            # APK em app/build/outputs/apk/debug
./gradlew testDebugUnitTest        # testes unitários
./gradlew :app:recordRoborazziDebug  # regera os screenshots (Robolectric + Roborazzi)
```

## Publicar uma versão (atualização pelo app)

O botão "Procurar atualização" lê `https://api.github.com/repos/<repo>/releases/latest` (padrão `LuizP2/Vigilant`; mude com `-Pvigilant.updateRepo=dono/repo`). O repositório precisa ser **público**, pois o app não carrega token. As releases de um repositório privado não são visíveis para o app.

Configuração única, em *Settings › Secrets and variables › Actions*:

| Secret | Valor |
|---|---|
| `VIGILANT_KEYSTORE_BASE64` | `base64 -w0 vigilant-release.jks` |
| `VIGILANT_STORE_PASSWORD` | senha do keystore |
| `VIGILANT_KEY_ALIAS` | `vigilant` |
| `VIGILANT_KEY_PASSWORD` | senha do keystore (a mesma) |

Para lançar uma versão, suba `versionCode`/`versionName` em `app/build.gradle.kts` e então:

- **pelo GitHub (inclusive no celular)**: *Actions › Release › Run workflow*, ou
- **por tag**:

```bash
git tag v1.3.0
git push origin v1.3.0
```

O workflow `.github/workflows/release.yml` roda os testes, gera o APK assinado e cria a release com o APK anexado. O Android só aceita a atualização se o APK for assinado com **a mesma chave**: guarde o `vigilant-release.jks` e a senha. Localmente, a assinatura vem de `keystore.properties` (ignorado pelo git).
