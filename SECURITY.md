# Política de segurança

## Como reportar

Encontrou uma vulnerabilidade? **Não abra uma issue pública.** Use o
[relato privado de vulnerabilidade](../../security/advisories/new) do GitHub
(aba *Security* › *Report a vulnerability*). A resposta vem em até 7 dias.

Inclua, se possível: versão do app, modelo/versão do Android, passos para
reproduzir e o impacto esperado.

## Versões suportadas

Só a versão mais recente publicada em [Releases](../../releases) recebe correções.
O próprio app avisa sobre versões novas (Ajustes › Atualizações).

## Modelo de segurança (resumo)

- **Sem servidor e sem conta.** Nenhum dado sai do aparelho; a única conexão de rede
  é a consulta de releases públicas no GitHub (HTTPS).
- **Atualizações verificadas.** O APK baixado é conferido (hash SHA-256 quando
  publicado, nome do pacote e certificado de assinatura) antes de ir ao instalador.
- **Comandos privilegiados (Shizuku)** são montados a partir de uma lista fixa,
  com nomes de pacote e classe validados contra injeção (`ShellCommands`).
- **Componentes exportados** só os exigidos pelo sistema; a tela principal não executa
  ações vindas de intents de outros apps.
- **Leitura de arquivos**: a aba Espaço lê apenas nomes, tamanhos e datas, nunca o
  conteúdo dos arquivos.
