# Palavra 0.9.2 — inglês cotidiano e slangs

Base: projeto completo 0.9.1, com identidade do Lobinho do Saber. Mantém applicationId, schema Room v1 e todas as configurações. Dois novos baralhos gratuitos, com 100 cartões cada, instalados ao abrir o aplicativo. Não há alteração no baralho original de 120 palavras nem no catálogo premium (40 cartões). Total: 320 gratuitos / 360 embarcados incluindo premium simulado.

## Uso
No aplicativo, abra Modos de estudo, escolha Inglês do cotidiano ou Inglês — Slangs e expressões e confirme a configuração de rotina. A escolha pode ser feita mesmo se estiver estudando outro idioma. Se o ciclo já foi reservado, o novo baralho será usado no próximo ciclo. O limite diário e a sessão são globais, e as estatísticas permanecem por baralho.

O modo informal reúne gírias, abreviações, expressões idiomáticas e frases de conversação, incluindo jogos e mensagens. Os rótulos e tags distinguem o registro; notas de cautela estão nas traduções quando pertinentes. Os exemplos são originais, em inglês; não são um ranking de frequência. O widget protegido permite mostrar os estímulos dos três baralhos gratuitos oficiais, sem respostas; conteúdo privado continua oculto.

## Atualizar no Windows
Faça backup do projeto. Extraia o ZIP de atualização na pasta que contém settings.gradle.kts, substituindo os arquivos existentes. Não substitua local.properties, gradlew ou a pasta gradle. No terminal da mesma pasta, execute os comandos abaixo:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

Mantenha o mesmo keystore de debug, identificador e instalação do aplicativo para preservar dados; não desinstale o aplicativo. A versão 0.9.2 tem versionCode 11.

## Verificações
Executados: tools/check_free_study.py (parser Kotlin real, 320 termos únicos nos baralhos gratuitos, validação de registros e política pública), check_sql.py (28 consultas e testes de regressão) e tools/check_onboarding.py. Novo teste instrumentado FreeStudyDeckIntegrationTest verifica instalação concorrente, preservação de progresso e ciclo compartilhado; não executado. Não há Android SDK/Gradle disponível no ambiente de criação. Compilação e validação em dispositivo real pendentes. As entidades, DAOs, migrations e layout de widgets 0.9.1 não foram alterados.
