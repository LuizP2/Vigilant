# Vigilant — regras do projeto

## Regra nº 1: toda feature nova é feita com TDD

A partir de agora, **nenhuma feature, correção de bug ou mudança de comportamento entra sem seguir TDD**:

1. **Red**: escreva primeiro o teste que descreve o comportamento desejado. Rode e **veja falhar** pelo motivo certo (não por erro de compilação ou de setup).
2. **Green**: escreva o mínimo de código de produção para o teste passar.
3. **Refactor**: limpe o código e os testes com a suíte toda verde.

Obrigatório em cada mudança:
- O teste vem **antes** do código de produção. Em commits separados, o commit do teste precede o da implementação; num commit único, a mensagem diz qual teste guiou a mudança.
- Bug corrigido = primeiro um teste que reproduz o bug.
- Nenhum teste existente é apagado ou enfraquecido para "fazer passar". Se o comportamento mudou de propósito, o teste muda junto, e o motivo vai no commit.
- `./gradlew testDebugUnitTest :core:model:test` (suíte **completa**) verde **localmente** antes de qualquer commit que mude código.
- O CI tem duas camadas (`.github/workflows/ci.yml`):
  - **rápida** (check `test`, todo push/PR, bloqueia merge): testes unitários e de migração de todos os módulos + compilação do app;
  - **completa** (integração, UI e screenshots do `:app`): toda segunda-feira, sob demanda (*Actions › CI › Run workflow*) e **obrigatoriamente antes de cada release** (`release.yml` não publica se algo falhar).
- Teste intermitente não se "resolve" rodando de novo: investigue e corrija a causa (veja o histórico do `waitForText` em `UiIntegrationTest`).
- Refactor puro (sem mudar comportamento) dispensa teste novo, mas a suíte tem de continuar verde.

## Onde cada teste mora

| Tipo | Quando usar | Onde |
|---|---|---|
| Unitário puro | Regras e cálculos sem Android (modelos, formatação, parsers, use cases com fakes) | `src/test` do próprio módulo (JUnit + Truth) |
| Integração | Fluxo entre camadas: ViewModel/use case → repositório → Room/DataStore → porta do sistema | `app/src/test/.../integration/`, estendendo `IntegrationTest` (Hilt real, Room em memória, fakes do `:core:testing`) |
| UI de integração | Comportamento visível na tela com ViewModel real | `UiIntegrationTest` (Compose + `HiltTestActivity`) |
| Screenshot | Mudança visual / tema | `ScreenshotTest` (Roborazzi). Regere com `./gradlew :app:recordRoborazziDebug` |
| Migração de banco | Toda mudança de schema Room | `core/database/src/test/.../MigrationTest.kt` |

## Fakes e portas

- Tudo que toca o Android (UsageStats, PackageManager, matar processo, Não perturbe, abrir apps, GitHub) passa por uma **porta** (interface) em `core:system` / `core:update`.
- Porta nova ⇒ fake novo em `core/testing/.../FakeSystem.kt`, ligado em `TestModules.kt` via `@TestInstallIn`.
- Cenários de aparelho são descritos no `FakeDevice` (apps instalados, uso recente, o que foi encerrado).
- Tempo é sempre `Clock` (nunca `System.currentTimeMillis()` direto); nos testes, `TestClock`.

## Outras regras da casa

- Listas na UI são paginadas (Paging 3) e consultas não fazem N+1 (JOIN / `IN` em lote).
- Mudou o schema Room: suba a `version`, escreva a `Migration` com o SQL do schema exportado e um teste em `MigrationTest`.
- Nada de segredos no repositório (`keystore.properties`, `*.jks` e afins estão no `.gitignore`).
- Mensagens de commit em português, no formato `tipo: descrição` (`feat`, `fix`, `test`, `refactor`, `ci`, `chore`).

## Comandos

```bash
./gradlew testDebugUnitTest :core:model:test     # suíte completa (unit + integração + UI + screenshots)
./gradlew :core:model:test testDebugUnitTest -x :app:testDebugUnitTest :app:compileDebugKotlin   # camada rápida do CI
./gradlew :app:testDebugUnitTest --tests 'com.vigilant.app.integration.*'   # só integração
./gradlew :app:recordRoborazziDebug              # regera screenshots
./gradlew assembleDebug                          # APK de debug
```
