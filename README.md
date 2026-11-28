# Vigilant

**Monitor e controle de recursos para Android**, nativo em Kotlin + Jetpack Compose.
CPU, RAM, temperatura, armazenamento e bateria ao vivo; apps em segundo plano; inicialização automática;
modos de otimização; análise do armazenamento por pasta e, com o [Shizuku](https://github.com/RikkaApps/Shizuku), controles de nível ADB sem root.

[![CI](https://github.com/LuizP2/Vigilant/actions/workflows/ci.yml/badge.svg)](https://github.com/LuizP2/Vigilant/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/LuizP2/Vigilant)](https://github.com/LuizP2/Vigilant/releases/latest)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84)
[![Licença: PolyForm Noncommercial 1.0.0](https://img.shields.io/badge/licen%C3%A7a-PolyForm%20Noncommercial%201.0.0-blue)](LICENSE.md)

| Processos | Modos | Espaço | Pasta | Detalhes |
|---|---|---|---|---|
| ![](app/screenshots/processes-shizuku.png) | ![](app/screenshots/presets.png) | ![](app/screenshots/storage.png) | ![](app/screenshots/storage-folder.png) | ![](app/screenshots/details.png) |

| Inicialização | Ajustes | Editor de modo | Tema Claro | Tema Roxo |
|---|---|---|---|---|
| ![](app/screenshots/startup.png) | ![](app/screenshots/settings.png) | ![](app/screenshots/preset-editor.png) | ![](app/screenshots/theme-claro.png) | ![](app/screenshots/theme-roxo.png) |

## Instalar

1. Baixe o `vigilant-x.y.z.apk` da [última release](https://github.com/LuizP2/Vigilant/releases/latest).
2. Abra o arquivo no celular e permita "instalar apps desconhecidos" se o Android pedir.
3. Na primeira abertura, conceda **Acesso ao uso** (banner na tela Processos).

Depois disso, novas versões chegam pelo próprio app: **Ajustes › Atualizações › Procurar atualização**
(ou pela checagem diária automática, com notificação).

## Funcionalidades

### Processos
- Painel ao vivo: CPU (%, gráfico de 60 s, núcleos/frequência), RAM, armazenamento, bateria (consumo %/h) e temperatura.
- Apps em primeiro/segundo plano e do sistema, com filtros e ordenação.
- Encerrar app com **Desfazer de verdade**: a ação só vai ao sistema depois de 4 s.
- Apps do sistema e a lista "Nunca encerrar" ficam protegidos.

### Modos
- Prontos: **Jogo**, **Foto**, **Foco** e **Bateria**. Também dá para criar os seus.
- Cada modo pode:
  - limpar apps parados há X min, com uma lista para manter abertos;
  - ligar/desligar o Não perturbe e o monitor flutuante;
  - limitar apps em cache e mudar o perfil;
  - abrir um app ou a câmera ao aplicar.
- **Ativação automática por app**: cada modo tem seus apps de ativação (ex.: Free Fire liga o Jogo). Abrir o app aplica o modo na hora; sair dele restaura tudo em 10 s. Ir de um app de ativação para outro troca de modo. Modos ligados à mão nunca são tocados. Há um interruptor geral na tela Modos.
- **Boosters** por modo, desfeitos ao sair: pausar a sincronização de contas (Gmail, Drive, backups) e animações rápidas ou desligadas (Shizuku).
- Ativar salva seus ajustes; **Desativar restaura**.
- Atalhos no ícone do app (pressione e segure).
- **Limpeza rápida**: encerra apps fora do sistema parados há mais de 0/10/30/60 min e mostra a RAM liberada.

### Espaço
- Varre o armazenamento interno e lista **as pastas da mais pesada para a mais leve**, cada uma com o total de tudo que tem dentro.
- Toque para descer nas subpastas: cada nível mostra tamanho, % da pasta-mãe e data de modificação.
- Aba **Maiores arquivos**. Selo **Antigo** em arquivos de 1 GB+ parados há mais de 1 ano.
- O índice fica salvo: a navegação é instantânea e o último resultado aparece na hora.

### Inicialização
- Apps que ligam com o aparelho ou "despertam sozinhos" (rede, carregador, desbloqueio…).
- Impacto estimado de cada um e desativação em lote dos de alto impacto.

### Ajustes
- **7 temas** das paletas do design: Verde Android, Azul, Roxo neon, Ciano tech, Âmbar, Magenta synthwave e Claro.
- **Alerta de superaquecimento a 70 °C**: notificação única (rearma abaixo de 65 °C), e o monitor flutuante fica vermelho enquanto estiver quente.
- Automações: encerrar ao bloquear, limpeza semanal, monitor flutuante, resumo diário, limite de apps em cache, alerta de CPU alta.
- **Monitor flutuante personalizável**: escolha uma a uma o que ele mostra (CPU, RAM, temperatura, bateria e **FPS da tela**) e em qual das 8 posições da tela ele fica (cantos, centro de cima/baixo e laterais), com prévia ao vivo.
- Atualização dentro do app.

### Com Shizuku (ADB, sem root)
Instale e inicie o Shizuku (pela "Depuração sem fio") e autorize o Vigilant em **Ajustes › Permissões**. Nunca usou o Shizuku? O botão **ⓘ** ao lado dele abre um guia passo a passo: o que é, como ativar sem computador e por que é seguro. Isso libera:
- **CPU % e RAM de cada app**, com ordenação por CPU e por RAM;
- **parada forçada real** e **parar um serviço específico**;
- **restrição de segundo plano aplicada pelo próprio Android** (`appops RUN_ANY_IN_BACKGROUND`), em vez de encerrar o app repetidamente;
- **economia profunda (Doze) ao bloquear** a tela;
- **congelar apps em cache** e **velocidade das animações**.

Sem o Shizuku, tudo continua funcionando com os recursos sem privilégio.

## Permissões e privacidade

O Vigilant **não tem servidor, conta, anúncios nem analytics**. Nada sai do aparelho.
A única conexão de rede é a consulta de releases públicas no GitHub, para atualizações.

| Permissão | Para quê |
|---|---|
| Acesso ao uso | Listar os apps em execução e o tempo de uso de cada um |
| Acesso a todos os arquivos | Medir o tamanho das pastas. **Só nomes, tamanhos e datas são lidos, nunca o conteúdo** |
| Sobrepor a outros apps | Monitor flutuante |
| Não perturbe | Modos Jogo, Foto e Foco |
| Notificações | Alertas de CPU, resumo diário e aviso de atualização |
| Ver todos os apps | Lista de processos e receivers de inicialização |
| Encerrar processos em segundo plano | Encerrar apps sem o Shizuku |
| Instalar apps | Instalar a atualização baixada (sempre com sua confirmação) |
| Serviço em primeiro plano | Monitor contínuo, só quando uma automação precisa dele |

### Limites do Android
- Sem o Shizuku, o Android não expõe CPU/RAM de outros apps nem permite parada forçada. A lista mostra o tempo de uso.
- `Android/data` e `Android/obb` são bloqueados para qualquer app desde o Android 11; a aba Espaço avisa quantas pastas não pôde ler.
- O FPS do monitor é a taxa que a tela entrega (`Choreographer`); o FPS interno de um jogo não é exposto.
- Bloquear a inicialização de outro app exige root. O Vigilant encerra o app logo após o boot.

## Arquitetura

Projeto multi-módulo com convention plugins (`build-logic/`) e version catalog (`gradle/libs.versions.toml`).
Hilt, Room + Paging 3, DataStore, WorkManager, Navigation type-safe e Compose Material 3, sobre AGP 9 / Gradle 9 / Kotlin 2.4.

```mermaid
graph TD
  app --> feature:processes & feature:details & feature:presets & feature:storage & feature:startup & feature:settings
  app --> core:monitor & core:update
  feature:processes & feature:details & feature:presets & feature:storage & feature:startup & feature:settings --> core:domain & core:designsystem
  core:monitor --> core:domain
  core:domain --> core:data
  core:data --> core:system & core:database & core:datastore
  core:system & core:database & core:datastore & core:designsystem --> core:model
```

| Módulo | Responsabilidade |
|---|---|
| `core:model` | Modelos de domínio em Kotlin puro |
| `core:common` | Dispatchers, `Clock`, formatação pt-BR, intents de sistema |
| `core:system` | **Portas** e adaptadores Android: métricas, UsageStats, PackageManager, armazenamento, controle de processos, shell privilegiado (Shizuku) |
| `core:database` | Room: processos, regras, inicialização, histórico, modos e índice do armazenamento (migrações versionadas e testadas) |
| `core:datastore` | Preferências + cache de início |
| `core:data` | Repositórios e paginação |
| `core:domain` | Casos de uso (encerrar, políticas, modos, limpeza, restrição, ajustes do sistema) |
| `core:designsystem` | Temas, ícones e componentes reutilizáveis |
| `core:update` | Releases do GitHub, comparação de versões, download verificado |
| `core:monitor` | Serviço em primeiro plano, workers, boot receiver, monitor flutuante |
| `core:testing` | Fakes de todas as portas + módulos Hilt de teste |
| `feature:*` | Telas Compose + ViewModels |

**Desempenho:** abre com o último estado salvo (cache de início); todas as listas são paginadas; nenhuma
consulta N+1 (JOINs e lotes); um único fluxo de amostragem compartilhado que para quando nenhuma tela observa.

**Shizuku:** `ShellExecutor` é a porta (Shizuku em produção, um fake que grava comandos nos testes).
`ShellCommands` monta cada comando validando nomes contra injeção; `DumpsysParser` lê as saídas. Os comandos rodam num
*UserService* do Shizuku (`ShellService`, via AIDL) com uid de shell.

## Desenvolvimento

**Toda feature nova é feita com TDD** (red → green → refactor). As regras completas estão em [`CLAUDE.md`](CLAUDE.md).
A suíte tem testes unitários, de **integração** (grafo real do Hilt, Room em memória e DataStore, com só as portas do
Android trocadas por fakes), de **UI** com ViewModels reais, **screenshots** (Roborazzi) e de **migração do banco**.
O CI roda a camada **rápida** (unitários e migrações de todos os módulos + compilação) em cada push e PR, e a **suíte completa** antes de cada release, toda semana e sob demanda.

Requisitos: JDK 17+ e Android SDK com a plataforma **37.1** (`compileSdk 37`, `compileSdkMinor 1`). Build com Gradle 9 e Android Gradle Plugin 9 (Kotlin embutido no AGP); o `./gradlew` baixa a versão certa do Gradle.

```bash
./gradlew testDebugUnitTest :core:model:test   # suíte completa
./gradlew :app:recordRoborazziDebug            # regera os screenshots
./gradlew assembleDebug                        # APK de debug
```

### Publicar uma versão

1. Suba `versionCode` e `versionName` em `app/build.gradle.kts`.
2. Em **Actions › Release › Run workflow** (ou com uma tag `vX.Y.Z`), o workflow roda os testes, gera o APK
   assinado e cria a release. O app de quem já tem o Vigilant encontra a versão nova sozinho.

A assinatura usa os secrets `VIGILANT_KEYSTORE_BASE64`, `VIGILANT_STORE_PASSWORD`, `VIGILANT_KEY_ALIAS` e
`VIGILANT_KEY_PASSWORD`. O Android só aceita a atualização se o APK for assinado com **a mesma chave**: guarde o
keystore fora do repositório. Localmente, a assinatura vem de `keystore.properties` (ignorado pelo git).

## Segurança

Veja [`SECURITY.md`](SECURITY.md) para reportar vulnerabilidades de forma privada.

## Licença

Copyright (c) 2026 Luiz Paulo Souza de Medeiros.
Distribuído sob a [PolyForm Noncommercial License 1.0.0](LICENSE.md) ([texto oficial](https://polyformproject.org/licenses/noncommercial/1.0.0)).

Resumo (não substitui o texto da licença):

- ✅ **Pode**, sem fins comerciais: usar, estudar, modificar e compartilhar o código, para uso pessoal, pesquisa, ensino, hobby, ou em organizações sem fins lucrativos e instituições públicas.
- ⚠️ **Precisa**: manter o aviso de [`NOTICE`](NOTICE) e os termos da licença (ou o link deles) em qualquer cópia ou versão modificada que distribuir.
- ❌ **Não pode**: uso comercial, como vender o app ou o código, publicá-lo com anúncios ou compras, ou usá-lo num produto ou serviço pago, sem autorização prévia por escrito do autor. Para licenciamento comercial, entre em contato pelo GitHub.

As bibliotecas de terceiros usadas pelo app seguem as próprias licenças (em geral Apache 2.0).

