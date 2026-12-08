# Vigilant

Um app Android para ver e controlar o que está consumindo o celular, feito em Kotlin com Jetpack Compose.
Ele mostra CPU, RAM, temperatura, armazenamento e bateria em tempo real, lista os apps em segundo plano e os que
iniciam sozinhos, tem modos de otimização, mede o espaço de cada pasta e, com o [Shizuku](https://github.com/RikkaApps/Shizuku), libera controles de nível ADB sem precisar de root.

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

## Como instalar

1. Baixe o `vigilant-x.y.z.apk` da [última release](https://github.com/LuizP2/Vigilant/releases/latest).
2. Abra o arquivo no celular. Se o Android pedir, permita instalar apps desconhecidos.
3. Na primeira vez que abrir, conceda o Acesso ao uso (aparece um aviso na tela Processos).

Depois disso não precisa voltar aqui: as versões novas chegam pelo próprio app, em Ajustes › Atualizações › Procurar atualização.
Ele também confere uma vez por dia e avisa por notificação.

## O que ele faz

### Processos

O painel mostra ao vivo CPU (porcentagem, gráfico dos últimos 60 s, núcleos e frequência), RAM, armazenamento,
bateria (consumo em %/h) e temperatura. Embaixo ficam os apps em primeiro plano, em segundo plano e do sistema, com filtros e ordenação.

Quando você encerra um app, o Desfazer funciona de verdade: o comando só vai para o sistema depois de 4 s.
Apps do sistema e os que estão na lista "Nunca encerrar" ficam protegidos.

### Temperatura e consumo

Pelo cartão "Temperatura e consumo dos apps" você vê o gráfico de temperatura das últimas 24 h (agora, máxima com o horário
e mínima) e três rankings, das últimas 24 h ou dos últimos 7 dias, em ordem decrescente:

- **Esquentam**: processador usado enquanto o celular estava acima de 35 °C, pesando mais quanto mais quente;
- **CPU**: tempo total de processador;
- **RAM**: memória ocupada em média.

Marque os apps que quer e toque em Restringir. Com o Shizuku, o próprio Android bloqueia o segundo plano deles; sem ele,
o Vigilant os encerra quando estiverem rodando em segundo plano. O cadeado libera de novo.

No topo da mesma tela fica o consumo do próprio Vigilant: quanto do processador ele usou na última hora, quanta RAM
ocupa (agora e no pico), quantos comandos mandou ao Shizuku e uma nota de Leve, Moderado ou Pesado. Embaixo aparecem dicas
sobre as configurações que mais pesam, como o FPS no monitor flutuante, o perfil Desempenho e os modos automáticos por app.
A bateria gasta por app continua em Configurações › Bateria, porque o Android não deixa um app ler esse número.

O Vigilant anota a temperatura e lê o consumo dos apps a cada 30 min, pelo agendador do Android. É só uma leitura por vez,
o que não pesa no celular. Os rankings precisam do Shizuku, porque sem ele o Android não informa o uso de CPU e RAM de cada app.

### Modos

Vêm quatro prontos (Jogo, Foto, Foco e Bateria) e dá para criar outros. Cada modo pode:
- limpar apps parados há X minutos, com uma lista dos que devem continuar abertos;
- ligar ou desligar o Não perturbe e o monitor flutuante;
- limitar os apps em cache e trocar o perfil;
- abrir um app ou a câmera quando é aplicado.

Cada modo também pode ter apps de ativação. Eu uso o Free Fire para ligar o Jogo, por exemplo: quando abro o jogo
o modo entra na hora, e quando saio tudo volta ao normal em 10 s. Pular de um app de ativação para outro só troca de modo.
Se você ligou um modo na mão, a ativação automática não mexe nele. Tem um interruptor geral na tela Modos para desligar tudo isso.

Os modos ainda têm boosters, que são desfeitos quando o modo sai: pausar a sincronização de contas (Gmail, Drive, backups)
e deixar as animações mais rápidas ou desligadas (essa precisa do Shizuku). O modo Bateria também liga a
economia de energia do próprio Android (com o Shizuku; sem ele, o app avisa para você ligar).

Ao ativar um modo, o app guarda seus ajustes atuais, e ao desativar ele os devolve. Os modos também aparecem como
atalho quando você segura o ícone do app.

A limpeza rápida encerra os apps que não são do sistema e estão parados há mais de 0, 10, 30 ou 60 minutos, e mostra quanta RAM liberou.

### Espaço

O app varre o armazenamento interno e lista as pastas da mais pesada para a mais leve, cada uma com o total do que tem dentro.
Tocando numa pasta você desce para as subpastas, e cada nível mostra o tamanho, a porcentagem da pasta de cima e a data de modificação.

Tem também uma aba com os maiores arquivos, e os de 1 GB ou mais que ninguém mexe há mais de um ano ganham o selo "Antigo".
O índice fica salvo, então navegar é instantâneo e o último resultado já aparece quando você abre a tela.

### Inicialização

Lista os apps que ligam junto com o aparelho ou acordam sozinhos (quando muda a rede, quando conecta o carregador,
quando desbloqueia...). Cada um tem um impacto estimado, e dá para desativar de uma vez os de impacto alto.

### Junto com a economia de energia do Android

O Vigilant não tenta competir com a economia de energia do celular. Enquanto ela estiver ligada, ele pausa as
limpezas automáticas (ao bloquear a tela e o limite de apps em cache) e o Doze forçado, porque o Android já está
segurando o segundo plano. A limpeza que você pede na mão continua funcionando.

Em Ajustes › Modos do Android dá para ver se ela está ligada e ligar ou desligar ali mesmo (com o Shizuku; sem ele,
o botão abre a página do Android). Um modo só desfaz o que ele mesmo mudou: se a economia já estava ligada antes, ou se
você desligou no meio, ele não mexe. E o modo Jogo nunca desliga a economia por conta própria, só avisa que ela pode
limitar o desempenho.

### Ajustes

São 7 temas, tirados das paletas do design: Verde Android, Azul, Roxo neon, Ciano tech, Âmbar, Magenta synthwave e Claro.

Se o aparelho passar de 70 °C, chega uma notificação (só uma; ela volta a valer quando a temperatura cai abaixo de 65 °C)
e o monitor flutuante fica vermelho enquanto estiver quente.

As automações incluem encerrar apps ao bloquear a tela, limpeza semanal, monitor flutuante, resumo diário,
limite de apps em cache e alerta de CPU alta.

No monitor flutuante você escolhe o que aparece (CPU, RAM, temperatura, bateria e FPS da tela) e em qual das 8 posições
ele fica: cantos, centro de cima, centro de baixo e laterais. A prévia atualiza enquanto você mexe.

A atualização também é feita por aqui, sem sair do app.

### DNS sem anúncios

Em Ajustes › Rede dá para trocar o DNS privado do Android por um que bloqueia anúncios e rastreadores, o que também tira
boa parte dos anúncios dos jogos. Vale no Wi-Fi e nos dados móveis. Opções prontas: AdGuard DNS, Mullvad e Control D,
ou qualquer outro endereço.

Com o Shizuku, um toque em Aplicar troca o DNS. O Vigilant guarda o que estava configurado antes da primeira troca, e o botão
Reverter volta exatamente para isso (Automático, Desligado ou o seu próprio servidor), mesmo que você tenha testado
mais de um no meio. Sem o Shizuku, o app copia o endereço e abre a página de rede para você colar em DNS privado.

Alguns jogos param de dar a recompensa de "assistir anúncio" com o DNS ligado. Se acontecer, é só reverter.

### Com o Shizuku (ADB, sem root)

Instale e inicie o Shizuku pela Depuração sem fio e autorize o Vigilant em Ajustes › Permissões. Se você nunca usou o Shizuku,
o botão ⓘ do lado dele abre um guia: o que ele é, como ativar sem computador e por que é seguro.

Com ele ligado, o app passa a mostrar CPU e RAM de cada app (e ordenar por isso), faz parada forçada de verdade e para
um serviço específico. Em vez de ficar encerrando um app toda hora, ele pede para o próprio Android restringir o segundo plano
(`appops RUN_ANY_IN_BACKGROUND`). Também dá para entrar na economia profunda (Doze) ao bloquear a tela, congelar os apps
em cache e mudar a velocidade das animações.

Sem o Shizuku o resto continua funcionando normalmente, só com o que um app comum pode fazer.

### Leve por padrão

O Vigilant tenta não ser ele mesmo o que deixa o celular pesado:

- com a tela desligada, o monitor faz uma leitura por minuto e não redesenha nada; com ela ligada, a notificação é atualizada
  no máximo a cada 10 s;
- as limpezas automáticas usam só a lista de apps; a leitura de CPU e RAM por app (`dumpsys`, que passa por todos os processos)
  fica para a tela de Processos e para a leitura de 30 em 30 min;
- apps restritos só são encerrados quando estão de fato rodando, e não a cada minuto;
- o histórico grava no máximo um ponto por minuto.

## Permissões e privacidade

O Vigilant não tem servidor, conta, anúncio nem analytics, e nada sai do celular.
A única conexão de rede é para consultar as releases públicas aqui no GitHub e ver se tem atualização.

| Permissão | Para quê |
|---|---|
| Acesso ao uso | Listar os apps em execução e o tempo de uso de cada um |
| Acesso a todos os arquivos | Medir o tamanho das pastas. O app lê só nomes, tamanhos e datas, nunca o conteúdo |
| Sobrepor a outros apps | Monitor flutuante |
| Não perturbe | Modos Jogo, Foto e Foco |
| Notificações | Alertas de CPU, resumo diário e aviso de atualização |
| Ver todos os apps | Lista de processos e receivers de inicialização |
| Encerrar processos em segundo plano | Encerrar apps sem o Shizuku |
| Instalar apps | Instalar a atualização baixada (sempre pedindo sua confirmação) |
| Serviço em primeiro plano | Monitor contínuo, só quando alguma automação precisa |

### Limites do Android

Algumas coisas o Android simplesmente não deixa:
- Sem o Shizuku, ele não informa CPU e RAM de outros apps nem permite parada forçada. Nesse caso a lista mostra o tempo de uso.
- Desde o Android 11, `Android/data` e `Android/obb` são bloqueados para qualquer app. A aba Espaço avisa quantas pastas ficaram de fora.
- O FPS do monitor é o que a tela entrega (`Choreographer`). O FPS interno de um jogo não fica disponível.
- Impedir outro app de iniciar com o aparelho exige root. O que o Vigilant faz é encerrar o app logo depois do boot.

## Arquitetura

O projeto é dividido em vários módulos, com convention plugins (`build-logic/`) e version catalog (`gradle/libs.versions.toml`).
Uso Hilt, Room com Paging 3, DataStore, WorkManager, Navigation type-safe e Compose Material 3, em cima de AGP 9, Gradle 9 e Kotlin 2.4.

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

| Módulo | O que tem |
|---|---|
| `core:model` | Modelos de domínio em Kotlin puro |
| `core:common` | Dispatchers, `Clock`, formatação pt-BR, intents de sistema |
| `core:system` | Portas e adaptadores Android: métricas, UsageStats, PackageManager, armazenamento, controle de processos, shell privilegiado (Shizuku) |
| `core:database` | Room: processos, regras, inicialização, histórico, modos e índice do armazenamento (migrações versionadas e testadas) |
| `core:datastore` | Preferências e cache de início |
| `core:data` | Repositórios e paginação |
| `core:domain` | Casos de uso (encerrar, políticas, modos, limpeza, restrição, ajustes do sistema) |
| `core:designsystem` | Temas, ícones e componentes reutilizáveis |
| `core:update` | Releases do GitHub, comparação de versões, download verificado |
| `core:monitor` | Serviço em primeiro plano, workers, boot receiver, monitor flutuante |
| `core:testing` | Fakes de todas as portas e módulos Hilt de teste |
| `feature:*` | Telas Compose e ViewModels |

Sobre desempenho: o app abre com o último estado salvo (cache de início), todas as listas são paginadas e nenhuma consulta
faz N+1 (uso JOIN e consultas em lote). As métricas vêm de um único fluxo de amostragem compartilhado, que para quando nenhuma tela está olhando.

A parte do Shizuku passa pela porta `ShellExecutor`: em produção é o Shizuku, e nos testes é um fake que só grava os comandos.
O `ShellCommands` monta cada comando e valida os nomes contra injeção, e o `DumpsysParser` lê as saídas.
Os comandos rodam num *UserService* do Shizuku (`ShellService`, via AIDL) com uid de shell.

## Desenvolvimento

Toda feature nova é feita com TDD: primeiro o teste falhando, depois o código, depois a limpeza.
Tem teste unitário, de integração (com o grafo real do Hilt, Room em memória e DataStore, trocando só as portas do Android por fakes),
de UI com ViewModels reais, de screenshot (Roborazzi) e de migração do banco.

O CI roda uma camada rápida (unitários e migrações de todos os módulos, mais a compilação do app) em cada push e PR.
A suíte completa roda antes de cada release, toda segunda-feira e quando eu disparo na mão.

Para compilar você precisa do JDK 17+ e do Android SDK com a plataforma 37.1 (`compileSdk 37`, `compileSdkMinor 1`).
O build usa Gradle 9 e Android Gradle Plugin 9 (com o Kotlin embutido no AGP), e o `./gradlew` já baixa a versão certa do Gradle.

```bash
./gradlew testDebugUnitTest :core:model:test   # suíte completa
./gradlew :app:recordRoborazziDebug            # regera os screenshots
./gradlew assembleDebug                        # APK de debug
```

## Segurança

Se encontrar alguma vulnerabilidade, veja em [`SECURITY.md`](SECURITY.md) como me avisar de forma privada.

## Licença

Copyright (c) 2026 Luiz Paulo Souza de Medeiros.
O código está sob a [PolyForm Noncommercial License 1.0.0](LICENSE.md) ([texto oficial](https://polyformproject.org/licenses/noncommercial/1.0.0)).

Resumindo (o que vale é o texto da licença):

- Sem fins comerciais, você pode usar, estudar, modificar e compartilhar o código: para uso pessoal, pesquisa, ensino, hobby, ou em organizações sem fins lucrativos e instituições públicas.
- Em qualquer cópia ou versão modificada que distribuir, mantenha o aviso do [`NOTICE`](NOTICE) e os termos da licença (ou o link para eles).
- Uso comercial não é permitido sem minha autorização por escrito. Isso inclui vender o app ou o código, publicar com anúncios ou compras, ou usar num produto ou serviço pago. Se quiser uma licença comercial, fala comigo pelo GitHub.

As bibliotecas de terceiros usadas no app seguem as próprias licenças (a maioria é Apache 2.0).
