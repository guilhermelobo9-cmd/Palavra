# Palavra 0.14.1

Aplicativo Android nativo (Kotlin, Jetpack Compose, Room) e aplicativo nativo para iPhone (SwiftUI). A primeira compilação Android usa o Gradle Wrapper incluído neste repositório.

## iPhone

O app iOS fica em `ios/`. Ele é offline, usa os mesmos baralhos TSV, o mesmo motor de intervalos e a mesma rotina de exposição diária.

Requisitos: macOS com Xcode 16 e um simulador de iPhone com iOS 17 ou mais recente.

```bash
xcodebuild -project ios/Palavra.xcodeproj -scheme Palavra -destination 'platform=iOS Simulator,name=iPhone 16' test
```

Abra `ios/Palavra.xcodeproj` no Xcode para instalar no simulador ou em um iPhone. O widget **Palavra** pode ser adicionado à tela inicial e à tela bloqueada. Na tela bloqueada a tradução permanece oculta.

Se novos arquivos Swift forem adicionados, regenere o projeto com `python3 ios/generate_xcodeproj.py`.

## Compilar

Requisitos: JDK 17, Android SDK Platform 37.0 (`platforms;android-37.0`) e SDK Build-Tools 36.0.0 ou 37.0.0.

```bash
./gradlew testDebugUnitTest assembleDebug
```

O APK debug fica em `app/build/outputs/apk/debug/app-debug.apk`. O schema Room v1 gerado está em `app/schemas`.

Versões: AGP 9.1.1, Gradle 9.3.1, Kotlin 2.2.10, KSP 2.2.10-2.0.2, compileSdk/targetSdk 37, minSdk 26.

# Palavra 0.10.0

Veja [ATUALIZACAO-0.10.0.md](ATUALIZACAO-0.10.0.md) para novidades, instalação e limitações.

# Atualização 0.9.1

Consulte [ATUALIZACAO-0.9.1.md](ATUALIZACAO-0.9.1.md). A documentação histórica abaixo descreve a versão 0.9.0.

# Palavra v0.9.0 — MVP em código-fonte (etapas 1–9)

Catálogo premium com dois baralhos de 20 palavras, desbloqueio local explicitamente simulado, TTS manual com voz offline e auditoria final. **Não há APK compilado nem homologação Android.** Consulte `AUDITORIA-MVP.md` para critérios de aceite, resultados de teste, limitações e roteiro de build. A documentação abaixo é histórica; a seção etapa 9 ao final prevalece.

# Palavra — etapa 7 (v0.7.0)

Widget protegido de tela bloqueada com Glance, detecção por instância e continuidade de revisão após desbloqueio. Esta é uma entrega de código-fonte; **APK, testes instrumentados e comportamento em fabricantes reais ainda não validados**. A seção Etapa 7 ao final descreve o comportamento atual; seções antigas são histórico.

# Palavra — etapa 6 (v0.6.0)

Widget de tela inicial integrado ao Room e às notificações. **Ainda não há APK compilado nem validação em Android real.** As seções anteriores são histórico; consulte a etapa 6 no fim deste documento.

# Palavra — etapa 4 (v0.4.0)

Notificações e revisão transparente implementadas em código. **Ainda não há APK compilado ou teste em Android real.** As seções anteriores abaixo são histórico das etapas 1–3; o comportamento atual e a validação estão na seção Etapa 4 ao final.

# Palavra — etapa 3 (v0.3.0)

Motor de repetição espaçada implementado e conectado ao repositório. As seções da etapa 2 abaixo são mantidas como histórico; as regras e a validação da etapa 3 estão no final.
Projeto Android nativo em Kotlin. Esta entrega continua a etapa 1: onboarding em Compose, seleção de par/baralho, rotina, tema e baralho local gratuito de 120 termos em inglês. Nenhum motor SM-2, agendador, notificação, revisão visual, widget, TTS, importador CSV público ou compra foi implementado nesta etapa.

## Abrir e compilar no Windows
1. Instale Android Studio compatível com AGP 9.1.1, SDK Android 17 (API 37), JDK 17 e Gradle 9.3.1.
2. Abra a pasta que contém `settings.gradle.kts`. A sincronização inicial precisa de internet para dependências; o aplicativo não declara INTERNET e não usa rede em runtime.
3. O binário Gradle Wrapper ainda não está incluído. Com Gradle 9.3.1 instalado, execute `gradle wrapper --gradle-version 9.3.1` na raiz.
4. Execute no PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

O APK debug esperado está em `app/build/outputs/apk/debug/app-debug.apk` após build bem-sucedido. O último comando exige emulador ou dispositivo. Use Run no Android Studio para instalar e abrir. Versione o schema v1 gerado pelo Room em `app/schemas`.

**Limitação desta entrega:** não há Gradle, Android SDK ou emulador no ambiente de criação. O APK, o JSON exportado pelo Room, os testes instrumentados e a validação visual/TalkBack não foram gerados/executados. A compilação das dependências Android ainda deve ser confirmada. O tamanho final de 20 MB ainda não foi medido.

## Fluxo do primeiro uso
- Preparação local: o asset TSV é validado e instalado no banco em uma transação (Deck + Word + ReviewState inicial). Não se usa rede nem armazenamento paralelo de progresso.
- 1/3 Idiomas: português brasileiro como origem e inglês dos EUA como destino inicial. A direção é origem de tradução → idioma estudado; o estímulo futuro será em inglês.
- 2/3 Baralho: só baralhos gratuitos não vazios que correspondam exatamente ao par escolhido aparecem. Outros pares podem ser escolhidos na lista, mas não podem concluir o onboarding sem conteúdo real. A lista inclui idiomas de baralhos existentes para suportar futuras importações.
- 3/3 Rotina: padrão 08:00–22:00, frequência 120 minutos, limite 12 cartões por dia, tema do sistema. Aceita janela noturna; valida horários HH:MM, frequência 15–1440 min e limite inteiro positivo. O agendamento real será implementado na etapa 4, incluindo respeito a DND e silencioso.
- Salvamento atômico em DataStore, sem alteração parcial durante edição; `deckId` válido indica onboarding completo. Na reabertura, a tela oferece alterar idiomas, baralho e rotina/tema. Pode cancelar edição e restaurar a configuração salva. ViewModel mantém o rascunho em rotação; se o processo for morto antes de salvar, o rascunho é descartado e as preferências confirmadas permanecem.
- Material 3 com tema claro, escuro e sistema, tipografia em sp, layout rolável, alvos de toque mínimos de 48 dp nas escolhas, rótulos e semântica de acessibilidade. As telas de configuração não consultam nem mostram traduções. Não existe tela de revisão nesta entrega.

## Baralho
`app/src/main/assets/decks/en-us-exams-v1.tsv`, UTF-8, 120 termos únicos com tradução, frase contextual original em inglês, classe gramatical em português e tags temáticas. Distribuição: 39 verbos, 42 substantivos, 24 adjetivos, 9 advérbios, 4 conjunções, 2 preposições. Curadoria editorial para leitura acadêmica, administrativa e de concursos; não é ranking estatístico de frequência nem reprodução de questões reais. Os exemplos são originais, sem tradução portuguesa embutida. Cada termo tem uma acepção principal contextualizada. O TSV é formato interno; o CSV do usuário fica na etapa 8.

A identidade v1 é o nome fixo + par pt-BR/en-US + flags gratuito e não importado. Consulta e inserção estão dentro da mesma transação Room; não há substituição, exclusão ou reinicialização do progresso. Um baralho preexistente duplicado ou com contagem diferente de 120 não é sobrescrito e a interface apresenta erro recuperável por nova tentativa. Uma futura atualização de conteúdo deve ter política explícita de versionamento. Não foi adicionado campo de identidade ao schema.

## Arquitetura e compatibilidade
- Mantidos `Entities.kt`, `PalavraDatabase.kt`, `Migrations.kt`, conversores, preferências e repositório de revisão da etapa 1. Apenas duas consultas de catálogo foram adicionadas a DeckDao; o schema continua v1, sem nova migration.
- Compose BOM 2025.08.00, plugin Compose 2.2.10 (mesma versão Kotlin do AGP), Activity Compose 1.10.1, Lifecycle 2.9.2. Versões estáveis fixadas para reduzir mudança de dependências; compatibilidade conjunta ainda requer build Android. Room e DataStore mantidos nas versões da etapa 1.
- Seeder usa o repositório existente em transação Room; ViewModel usa DAOs de catálogo e DataStore para salvar configuração. Interfaces recebem apenas metadados do baralho.
- `MainActivity` é o launcher; `OnboardingScreen`, `OnboardingViewModel` e `OnboardingModel` isolam interface, estado e validações.
- Nenhum código de transição SM-2 foi adicionado. `ReviewTransition` continua apenas contrato da etapa 1.

## Testes
Executados neste ambiente:
- `python check_sql.py`: 24 consultas analisadas no SQLite desktop e 5 verificações funcionais herdadas.
- `python tools/check_onboarding.py`: compila o parser e o modelo reais em Kotlin/JVM (DTOs isolados dos arquivos Android, sem Compose ou Room), valida 120 termos completos, duplicidade, ausência de linhas, campos vazios, horários, frequência, limite, filtragem por par, round-trip e preservação de preferências.
- Comparação dos arquivos do schema, repositório e migrations com a etapa 1.

Escritos, ainda não executados com Gradle:
- `OnboardingModelTest.kt`: testes JUnit das validações e do conteúdo.
- `BundledDeckTest.kt`: teste instrumentado Room de duas instalações concorrentes, 120 revisões iniciais e preservação de progresso em nova instalação.
- Testes Room da etapa 1 preservados.

Checklist manual após instalar: primeira abertura em modo avião; escolher par sem conteúdo (não avançar); escolher pt-BR/en-US, confirmar baralho de 120 palavras; validar janela e limite; salvar; fechar e reabrir; editar e cancelar; mudar tema; testar fonte ampliada, rotação e TalkBack. Nenhuma revisão deve aparecer ainda.

Próxima etapa: motor de repetição espaçada e testes das três avaliações. Somente após aprovação.


## Etapa 3 — motor de aprendizagem
- `domain/review/SimplifiedSm2.kt`: função determinística de Kotlin, sem acesso a relógio, rede, serviços Android ou banco. Recebe a avaliação e o instante da resposta, retorna uma cópia de ReviewState.
- `PalavraRepository.rate(...)` usa o motor real por padrão; o parâmetro ReviewTransition anterior continua disponível para os testes de rollback. A transação original ainda exige revelação, protege contra duplicidade, registra histórico, atualiza contadores e encerra a sessão quando necessário.
- Intervalos: 0 (novo), 1, 3, 7, 21, 60 e 120 dias. ACERTEI avança (120 permanece 120), QUASE mantém (novo vai a 1), ERREI retorna a 1 e marca difícil. QUASE preserva a dificuldade e não altera contadores de acertos/erros. ACERTEI remove a marca ao atingir 7 dias ou mais. O fatorFacilidade permanece inalterado; não se trata do SM-2 clássico com fator variável.
- Decisão de implementação: cada dia representa 24 horas decorridas, contadas a partir da resposta efetiva. Não há antecipação de palavras em caso de mudança de fuso ou horário de verão. O dia civil local continua a definir o limite diário de sessões, como na etapa 1.
- Fila existente: apenas palavras elegíveis do baralho selecionado, difíceis primeiro, depois menor proximaRevisao e menor wordId para desempate. A palavra errada volta ao início da fila quando completar o primeiro intervalo, não no mesmo ciclo. O limite de três cartões por ciclo e o limite diário compartilhado são preservados. Nenhuma punição por adiamento.
- A versão do aplicativo passa a 0.3.0 (versionCode 3), mas a versão do banco permanece 1; entidades, DAOs, conversores, migrations, preferências, onboarding, conteúdo e testes anteriores não foram alterados. Não há migration nova nem dependência nova.

### Validação da etapa 3
- `python tools/check_review_engine.py`: executados 8 métodos de teste do motor real com Kotlin/JVM, incluindo 42 combinações (7 intervalos × 3 avaliações × 2 estados de dificuldade), progressão até domínio, recuperação após erro, QUASE inicial, atraso, entradas inválidas, overflow e duração em mudança de horário de verão. O script usa apenas stubs de anotações Room/JUnit no diretório temporário, sem emular o banco. Os mesmos métodos são testes JUnit do projeto.
- `python check_sql.py`: 24 consultas DAO analisadas, 5 verificações funcionais anteriores e 6 novas asserções de fila (elegibilidade no limite exato, desempate, isolamento de baralho, limite e recuperação).
- `python tools/check_onboarding.py`: regressão do parser, conteúdo e regras de configuração aprovada.
- `ReviewEngineIntegrationTest.kt`: 3 testes instrumentados escritos para o motor padrão, persistência dos três tipos, prioridade e recuperação, e avaliação concorrente. Não executados: dependem de Room compilado e dispositivo/emulador.
- Build Android, testes Gradle reais, schema JSON oficial e tamanho do APK seguem pendentes por falta de Android SDK/Gradle/emulador. Não foi criada nenhuma tela nova, notificação, WorkManager, TTS ou widget. Próxima etapa somente após aprovação: notificação e activity de revisão.

## Etapa 4 — notificações e revisão

### Uso
1. Conclua o onboarding, selecione o baralho e salve a rotina. Toque em **Permitir notificações** no Android 13+; caso bloqueadas, use **Abrir configurações de notificações**. No Android 8–12 não existe a solicitação de permissão em runtime.
2. Dentro da janela, aguarde a próxima execução do WorkManager. O cartão tem termo no título, frase em inglês no corpo e ações **Revelar** e **Depois**. Tocar no corpo abre somente o estímulo; tocar em Revelar abre a resposta do cartão indicado.
3. A Activity translúcida é aberta diretamente, sem MainActivity. Após responder, o próximo cartão começa oculto e exige novo toque em Revelar. Após o último cartão a Activity fecha. As opções têm rótulos, alvos de toque de pelo menos 48 dp, layout rolável, tema e live region para resposta. Fechar abandona a interface sem marcar erro; Depois encerra o lote sem penalidade.

### Decisões
- WorkManager `2.11.1`, trabalho periódico único com `KEEP`, a cada 15 minutos, sem restrição de rede; preferências lidas a cada execução. Persistência e reprogramação após reinício são fornecidas pelo WorkManager, sem receiver de boot próprio. O agendamento é registrado antes de confirmar o onboarding e reparado ao reabrir configurações salvas.
- Slots de horário civil local, início inclusivo e fim exclusivo; janelas noturnas usam a data de início. A frequência define o identificador do slot; não é o intervalo de polling. Horários repetidos no fim do horário de verão compartilham o ID. Nunca há uma fila de envios retroativos. Se o usuário salvar no meio de um slot, pode receber um cartão nesse slot. Mudanças de rotina ou fuso passam a valer no próximo tick e podem definir novos slots.
- Um ciclo Room já registrado não dispara novamente, mesmo se a notificação tiver sido descartada ou o app reiniciado. Preferência por entrega no máximo uma vez: se o processo morrer entre reservar a sessão e publicar no sistema, esse ciclo pode ser perdido. Não há transação distribuída entre Room e NotificationManager. Notificações antigas expiram ao fim do slot e são canceladas em novo ciclo.
- `ReviewNotifications` recebe exclusivamente `Stimulus`, não a tradução. PendingIntents explícitos, imutáveis e distintos por cartão/sessão/ação; Activity e receiver não exportados. O botão Depois enfileira trabalho persistente e cancela somente a notificação dessa sessão; a transação confere o cartão atual. A Activity exige ID de sessão válido e slot atual, inclusive antes de avaliar. Rotação restaura somente uma resposta já revelada do mesmo cartão.
- Canal de baixa importância e `setSilent(true)` em todas as notificações (mesmo no modo normal), sem vibração/som; `currentInterruptionFilter == INTERRUPTION_FILTER_ALL` obrigatório. Em DND ativo ou desconhecido não há publicação; nenhum acesso especial à política de DND solicitado, nenhum alarme exato ou bypass. O usuário pode receber dentro do mesmo slot se DND acabar antes de uma entrega. Mudança de DND exatamente entre a consulta e a publicação depende do sistema, que também aplica suas próprias restrições.
- Limite de 3 e limite diário continuam impostos pela transação Room; uma nova consulta conta os cartões reais do lote para exibir o progresso. Nenhuma entidade, migration, repositório SM-2 ou asset alterado. Manifesto remove INTERNET caso alguma dependência o declare; o manifesto mesclado ainda requer build para inspeção.

### Validação
Executados: `python tools/check_schedule.py` (9 testes JVM, incluindo 7.200 minutos em cinco rotinas e 16 combinações de política de entrega), `python check_sql.py` (25 consultas e verificações funcionais), `python tools/check_review_engine.py` (8 testes e 42 transições), `python tools/check_onboarding.py` (parser de 120 termos e regras). Testes JVM usam apenas a anotação JUnit substituta quando necessário; não exercitam APIs Android. `NotificationIntegrationTest.kt` contém dois testes instrumentados novos (payload e ações, unicidade do trabalho), ainda não executados. Os testes anteriores de Room também não foram executados.

### Roteiro obrigatório em dispositivo/emulador (pendente)
- Compilar e executar todos os testes; confirmar manifesto mesclado e schema Room v1 exportado.
- Android API 26 e API 33+: permitir/negar/revogar notificações; conferir canal, título, contexto, duas ações e ausência de tradução no corpo. Confirmar que tocar no corpo não revela, que Revelar abre Activity sem launcher e que o próximo cartão fica oculto após cada avaliação. Medir três cartões em menos de 40 segundos.
- Testar com cinco ou mais cartões elegíveis e limite diário baixo; tocar duas vezes e abrir intents antigos; confirmar uma avaliação por cartão, no máximo três por ciclo e nenhum erro ao adiar. Testar rotação e encerramento do processo entre cartões.
- Conferir janela diurna e noturna, modo silencioso, DND em prioridade/alarmes/total, DND desativado, restrições de bateria e Doze. Não esperar precisão de minuto; WorkManager pode perder slots, especialmente os curtos.
- Reiniciar sem abrir o launcher novamente (desbloquear o aparelho após boot); verificar que o próximo slot ainda gera notificação e que o mesmo slot não duplica. Testar sete dias em avião. Forçar parada via configurações é diferente de fechar ou reiniciar: o Android suspende trabalhos até reabrir o app.
- Validar tema, fontes grandes, TalkBack, comportamento translúcido entre fabricantes e tamanho do APK release. Tudo depende de execução Android real; não foi demonstrado neste ambiente.

Estatísticas, widgets, importação CSV pública, TTS e compra permanecem fora desta entrega. Próxima etapa: estatísticas.


## Etapa 5 — Estatísticas

### Uso e definições
- Após o onboarding, abra **Ver meu aprendizado** nas configurações. A tela apresenta apenas o baralho selecionado; voltar retorna às configurações sem alterar a rotina ou criar sessão.
- Em aprendizado: intervalo menor que 120 dias, incluindo palavras novas (intervalo zero). O subconjunto de palavras ainda não revisadas é indicado separadamente. Dominadas: intervalo de 120 dias ou mais, conforme a consulta original; uma palavra errada retorna ao aprendizado.
- Taxa de acerto: ACERTEI dividido por todas as avaliações finalizadas (ACERTEI, QUASE, ERREI) nas sete datas civis locais, incluindo hoje. Sem avaliações, mostra “Sem dados”, não 0%. Um dia ativo tem ao menos uma avaliação de qualquer tipo. A sequência conta dias consecutivos até hoje, ou até ontem se ainda não houve revisão hoje; uma lacuna anterior encerra a sequência. Não está limitada a sete dias.
- Histórico: sete linhas cronológicas com data, número de cartões respondidos, número de acertos e barra proporcional ao maior volume do período. As barras não são metas. Dias sem atividade têm zero e não geram alerta, penalidade ou notificação. Adiamentos, revelações sem avaliação, cartões expirados e timestamps futuros não contam. Não são exibidos termos nem traduções.

### Arquitetura
- `StatisticsDao` usa duas projeções somente leitura das tabelas existentes; `StatisticsRepository.snapshot` lê ambas na mesma transação. O calculador Kotlin puro agrupa os timestamps pelo fuso local atual; mudar de fuso pode reagrupar revisões antigas, pois o schema v1 guarda instantes e não o fuso de cada resposta.
- `InvalidationTracker.createFlow` observa as tabelas necessárias; a tela também atualiza o relógio/fuso a cada minuto durante coleta ativa, com `collectAsStateWithLifecycle`. Nenhum novo worker, armazenamento, dependência, permissão ou chamada de rede. O repositório lê o histórico completo de avaliações do baralho para calcular sequências longas; é uma escolha simples para o MVP, podendo precisar de paginação/agrupamento caso o histórico cresça muito.
- Compose Material 3, tema escolhido anteriormente, layout rolável de uma coluna para fontes grandes, títulos semânticos, descrições textuais equivalentes ao gráfico e estados de carregamento/erro com nova tentativa. A navegação usa `rememberSaveable` para rotação. Não há números fictícios, metas, rankings, medalhas, punições ou calendário de cobrança.
- Schema v1, entidades, conversores, migrations, preferências, motor, repositório de revisão, baralho e agendamento preservados. Somente dois novos métodos de consulta, um accessor no banco, navegação das configurações, versão do app e documentação/testes foram acrescidos; não há alteração estrutural nem migration nova.

### Validação
- `python tools/check_statistics.py`: dez métodos do calculador Kotlin real executados em JVM, com apenas a anotação JUnit substituída; inclui ausência de dados, os três tipos de avaliação, taxas de 0% e 100%, sete datas e fronteiras, futuro, lacunas, sequência superior a sete dias, fuso, horário de verão e ordem de eventos.
- `python check_sql.py`: 27 consultas DAO analisadas em SQLite desktop e nove asserções adicionais de estatísticas (totais, isolamento de baralho, filtros, datas, estado vazio e retorno do domínio ao aprendizado). Não equivale ao processamento de Room/KSP.
- `StatisticsIntegrationTest.kt`: três testes instrumentados escritos para avaliações reais e domínio, adiamento/revelação e atualização reativa. Ainda não executados.
- Roteiro no Android: instalar e concluir onboarding; abrir estatísticas novas (120 em aprendizado, 0 dominadas, 120 novas, taxa Sem dados, 0 dias); responder cartões pelas notificações, voltar e conferir contadores; mudar tema e fonte, TalkBack, rotação e mudança de dia/fuso; testar atualização ao voltar do background; verificar persistência e isolamento ao trocar de baralho quando disponível. Build, schema JSON, testes instrumentados, tamanho do APK e validação visual/acessibilidade continuam pendentes por falta de Android SDK/Gradle/emulador.

Não foram implementados widgets, importação pública, TTS ou compras. Próxima etapa, somente mediante aprovação: widget de tela inicial.

## Etapa 6 — Widget de tela inicial (v0.6.0)

- Glance 1.2.0, estável; referência: https://developer.android.com/jetpack/androidx/releases/glance . `SizeMode.Responsive` (250x300, 320x300, 250x390, 320x390 dp), metadados `home_screen` somente. Sem widget de bloqueio nesta etapa.
- Adicione o widget Palavra pelo seletor de widgets do launcher após configurar o baralho. O botão Começar usa o mesmo serviço de entrega que o WorkManager; o worker também prepara o ciclo se houver widget instalado, mesmo sem permissão de notificações ou em Não Perturbe. Isso não publica notificação durante DND. Apenas um ciclo global, sem lote paralelo e sem recuperação de ciclos perdidos.
- SharedReview lê estado atual do Room numa transação; a tradução só pode ser obtida se a revelação do cartão já estiver persistida. As interfaces refletem a revelação explícita feita em qualquer canal. Ações trazem identidade de sessão e cartão; broadcasts explícitos com URIs distintas e receptor não exportado. Avaliações sem revelação ou atrasadas não são aplicadas. O limite diário e as transições continuam no repositório anterior.
- A Activity acompanha as alterações do Room e o widget observa o fluxo enquanto sua composição está ativa; atualização explícita de todos os widgets após alterações e a cada execução periódica. A notificação é cancelada após interação, sem republicação a cada cartão. Se houver falha após reservar o ciclo e antes de publicar, não é feito reenvio automático. Um ciclo iniciado sem notificação por DND/permissão não recebe uma notificação tardia.
- Tema claro/escuro conforme preferência ou sistema; layouts compactos truncam textos longos, e Abrir revisão fornece o texto completo. Para fonte do sistema acima de 130% a revisão direta é substituída pelo atalho à Activity, para evitar cortar botões de avaliação. A Activity continua exigindo revelação se o cartão não tiver sido revelado.
- Widgets são RemoteViews em cache: a atualização de visual não é instantânea ou garantida pelo Android. Um cartão expirado pode permanecer visível até o host aplicar a atualização; a ação é validada novamente e não altera outro cartão. Não usar como widget de conteúdo sensível. Atualização de tema também depende do host. Sem serviço permanente.
- Nenhuma tabela, coluna, DAO, migration ou motor alterados. Integrações necessárias: worker, receptor de adiamento, Activity de revisão, confirmação do onboarding, manifesto e Gradle.

### Verificação local

`python tools/check_widget.py` — 7 métodos Kotlin/JVM (anotação JUnit substituída), 12 combinações de comando/revelação, 4 combinações de reserva, identidade correta e obsoleta. `python check_sql.py` — 27 consultas verificadas, 9 novas asserções de projeção e transição. Regressão dos scripts de onboarding, motor, agendamento e estatísticas: todos retornaram 0.

### Verificação Android pendente

`WidgetIntegrationTest` (não executado aqui): duas superfícies, mesma sessão, corrida entre avaliações, revelação compartilhada, próximo cartão oculto, cap por ciclo e limite diário. Não há SDK Android, Gradle nem emulador neste ambiente. Executar `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:connectedDebugAndroidTest` após configurar o wrapper e SDK conforme instruções anteriores. Testar manualmente em Android 8 e versões recentes: adicionar/remover/redimensionar widgets, duas instâncias, fontes 100% e 200%, TalkBack, alternar tema, negar notificações, DND, abertura por notificação, avaliar pelo outro canal, clicar em ação antiga, adiar e reiniciar. Verificar latência de atualização do launcher e tamanho real do APK. Não há APK nesta entrega.


## Etapa 7 — widget de tela bloqueada

### Arquitetura e privacidade
- `Palavra — revisão` mantém o receiver original e o widget interativo da etapa 6; declara `home_screen|not_keyguard` para solicitar exclusão do seletor de bloqueio. Host explicitamente `HOME_SCREEN` usa o fluxo anterior. Categoria ausente, ambígua ou keyguard usa a apresentação protegida. A decisão é por instância e não por marca ou versão.
- `Palavra — revisão protegida` tem receiver Glance próprio e declara `home_screen|keyguard`, também acessível como alternativa protegida no launcher comum. Usa o mesmo Room, preferências, ciclo e agendador; não reserva lotes paralelos. Nenhuma permissão adicional ou dependência nova.
- `AppWidgetManager.getAppWidgetOptions` e `OPTION_APPWIDGET_HOST_CATEGORY` identificam a categoria informada por um host vinculado; isso não prova que uma versão/fabricante ofereça um seletor. A tela de configuração mostra confirmação somente quando há uma instância keyguard identificada. Ausência de instância não implica incompatibilidade; não há tela de erro nem bloqueio do onboarding.
- O modelo `ProtectedSnapshot` não tem campo de tradução, estatísticas, acertos ou erros. A consulta protegida usa `includeAnswer=false` mesmo se outra superfície já revelou. Só o baralho embarcado identificado pelo nome, idiomas e flags aprovados pode mostrar termo/exemplo. Importados, premium e desconhecidos mostram texto neutro. Não há nova tabela ou preferência.
- `Revelar` no widget protegido dispara `actionStartActivity` diretamente com o ID exato da sessão e cartão e ação REVEAL; a Activity normal e translúcida é aberta pelo sistema, que controla desbloqueio e autenticação. Para conteúdo privado, `Abrir revisão` usa OPEN e não solicita revelação automática. O Room revalida o cartão, e após avaliar o próximo estímulo volta a ocultar a resposta. `Depois` e avaliações ficam na Activity protegida após desbloqueio. Não usa `showWhenLocked=true`, `dismissKeyguard`, sobreposição, full-screen intent, serviços de acessibilidade ou autenticação própria.
- O receiver de comandos rejeita mutações de revisão por cliques de widget antigos quando o keyguard está mostrando (START apenas pode reservar o ciclo; não revela/avalia). O acesso ao banco fica no armazenamento protegido por credenciais; antes do primeiro desbloqueio, usa mensagem neutra quando o sistema renderiza o widget. O componente não é direct-boot aware.
- `WidgetRefresh` atualiza os dois providers por ID; uma falha em uma instância não cancela as demais. WorkManager existente reconhece qualquer instância. As notificações permanecem privadas segundo `VISIBILITY_PRIVATE`; o usuário controla o que o Android mostra. O widget protegido pode mostrar a palavra pública sem som durante DND, que bloqueia notificações mas não estudo voluntário.

### Compatibilidade e limitações
Android 8–14: não presumir seletor de terceiros no bloqueio; usar home/notificações. Pixel Tablet com Android 15 QPR1 introduziu o suporte do Hub Mode. Android 16 QPR1 e posteriores incluem suporte AOSP, mas OEM, políticas corporativas e configurações individuais determinam a disponibilidade. Android 17 também não é garantia universal. Samsung pode oferecer integração por One UI/Good Lock/LockStar dependendo de modelo, região e versão; nenhuma integração proprietária é necessária ou implementada. Não usar `isRequestPinAppWidgetSupported()` como detector de keyguard (é do launcher inicial).

No aparelho: abra as opções de personalização da tela bloqueada, procure widgets e selecione `Palavra — revisão protegida`, se oferecido. Em Pixel Tablet: Configurações > Hub Mode > Tela bloqueada > Personalizar widgets. Se o seletor não existir, use a tela inicial ou notificações normalmente. O widget protegido também pode ser escolhido no launcher. A decisão de exigir desbloqueio para tradução/avaliação é intencional. Widget compacto pode omitir exemplo. Alguns hosts podem não abrir Activities a partir da tela bloqueada ou não identificar corretamente a categoria; nesse caso, desbloquear e usar os demais canais. `not_keyguard` é uma solicitação respeitada pelo host, não uma barreira de segurança; um OEM que ignore a categoria/opt-out pode expor a versão interativa (inclusive conteúdo já revelado, eventualmente em cache). Para privacidade em hosts não confiáveis, usar exclusivamente a versão protegida. Não há garantia contra cache ou implementação não conforme do fabricante.

### Validação
`python tools/check_lockscreen.py`: oito métodos Kotlin/JVM (anotação JUnit substituída apenas no runner desktop) e verificações estáticas do XML, wiring e projeção. `python check_sql.py`: 27 consultas DAO e smoke/regressões SQL. `ProtectedWidgetIntegrationTest.kt` adiciona dois testes instrumentados: projeção protegida + sessão compartilhada + rejeição de ação antiga + baralho importado privado, e registro do componente sem permissão de overlay. Não executados sem SDK. Regressões desktop executadas com sucesso: onboarding/baralho, 8 métodos SM-2 (42 transições), 9 de agendamento, 10 de estatísticas, 7 do widget inicial e 8 da política de bloqueio. Schema v1 inalterado; geração do JSON oficial continua pendente. Não há APK ou medição dos 20 MB.

Matriz manual obrigatória após compilar: (1) API 26/34 sem lock widget — onboarding, home widget e notificação; (2) Pixel Tablet compatível e Pixel com Android 16 QPR compatível — adicionar provider protegido, verificar antes/depois do desbloqueio com PIN, biometria, cancelamento de autenticação, sem PIN e após reinício; (3) Samsung One UI e outro OEM — verificar seletor e comportamento de clique, sem supor suporte; (4) dois widgets e uma notificação — revelar, avaliar e adiar, nenhum cartão adicional, ações antigas rejeitadas; (5) baralho privado e relock após revelar — nenhum termo privado ou tradução na versão protegida; (6) fora da janela, limite diário, DND, modo avião e primeiro desbloqueio pós-boot; (7) tema, redimensionamento, fonte e TalkBack; (8) atualizar da etapa 6 com banco preenchido, conferir progresso e identidade do receiver original.

Referências oficiais consultadas em 16/12/2026:
- https://android-developers.googleblog.com/2025/03/widgets-on-lock-screen-faq.html
- https://developer.android.com/reference/android/appwidget/AppWidgetProviderInfo
- https://developer.android.com/reference/android/appwidget/AppWidgetManager#OPTION_APPWIDGET_HOST_CATEGORY
- https://developer.android.com/reference/kotlin/androidx/glance/appwidget/GlanceAppWidgetManager
- https://developer.android.com/reference/android/app/KeyguardManager
- https://source.android.com/docs/compatibility/16/android-16-cdd
- https://support.google.com/googlepixeltablet/answer/15627499
- https://www.samsung.com/levant/mobile-phone-buying-guide/what-are-widgets/

Importação CSV (etapa 8), compras (etapa 9) e TTS não implementados nesta entrega.

## Etapa 8 — Importação CSV (v0.8.0)

### Uso
No onboarding (idiomas/baralhos) ou nas configurações, selecione **Importar baralho CSV**. Informe o nome, idioma de origem (tradução) e idioma estudado (termo), escolhendo um idioma da lista ou digitando um código BCP 47. Abra um arquivo pelo seletor nativo (`ACTION_OPEN_DOCUMENT`, `CATEGORY_OPENABLE`, `EXTRA_LOCAL_ONLY`), sem permissão ampla de armazenamento. O seletor aceita MIME genérico porque provedores frequentemente classificam CSV incorretamente; o conteúdo é validado pelo parser. Não há código de rede no app. O provedor de documentos controla a disponibilidade local; arquivos remotos não baixados podem falhar.

O cabeçalho deve ter exatamente `termo,traducao,exemplo,tags` (ordem livre, nomes sem acentos, insensíveis a maiúsculas). Salvar em UTF-8, com ou sem BOM. Delimitador escolhido pelo cabeçalho: vírgula ou ponto e vírgula. Aspas duplas delimitam campos com separadores ou quebras de linha; `""` representa uma aspa literal. Aceita CRLF/LF/CR e linhas vazias. Termo e tradução obrigatórios; exemplo e tags podem ficar vazios. Separar tags com `|`, vírgula ou ponto e vírgula (colocar o campo entre aspas se contiver o delimitador do CSV). A classe gramatical fica nula, pois não pertence ao formato solicitado. Limites: 2 MiB, 5.000 cartões, nome de 100 caracteres, termo de 200, tradução de 1.000, exemplo de 2.000 e tags de 500. Erros de conteúdo são coletados por linha física inicial de cada registro; erro estrutural irrecuperável (aspas, cabeçalho, UTF-8 etc.) interrompe a análise e indica a linha. Erros de arquivo inteiro usam linha 1; erros não reproduzem conteúdo privado.

A prévia mostra um cartão por vez. Tradução e tags aparecem somente após Revelar; a troca de cartão ou arquivo e a rotação reiniciam a revelação. A prévia não registra avaliações ou sessões. O app não consegue inferir se o autor do CSV colocou a própria resposta dentro do termo ou exemplo: forneça exemplos no idioma estudado, sem traduções embutidas. Não armazena o URI nem o arquivo bruto; após importar, persiste apenas as entidades existentes. Se o processo for encerrado durante a prévia, é necessário escolher novamente o arquivo.

### Persistência e integração
`CsvDeckParser` valida todo o conteúdo antes de entregar `ValidatedCsv`. `CsvDeckImporter` utiliza `Room.withTransaction` e `PalavraRepository.createDeck`, incluindo Deck, Word e ReviewState (novas, elegíveis no momento da importação). Nenhuma linha inválida chega ao banco. Duplicatas internas são rejeitadas considerando espaço externo, caixa e normalização Unicode NFC; tags repetidas são consolidadas. Termos iguais em baralhos distintos são permitidos; o mesmo nome normalizado e par de idiomas de um baralho gratuito não pode ser importado duas vezes, inclusive em solicitações concorrentes. Não há mesclagem ou sobrescrita de baralhos. Sinônimos do mesmo termo podem ser colocados em uma única tradução. Importar cria baralho gratuito com `isImportado=true`. A seleção e os horários só são alterados ao confirmar o passo de rotina já existente. O baralho embarcado e o histórico existente não são modificados. O widget protegido não expõe termos ou exemplos de conteúdo importado, conforme etapa 7. As entidades, DAOs, migrations, repositório de aprendizagem e algoritmo permanecem inalterados; nenhuma dependência nova.

### Validação
`python tools/check_csv.py`: executa 14 métodos do parser Kotlin real com anotação JUnit substituída apenas para o runner desktop. `python check_sql.py`: 27 consultas e testes SQL anteriores. `python tools/check_onboarding.py`: valida o baralho de 120 palavras e onboarding. `CsvImportIntegrationTest.kt`: três testes instrumentados escritos (revisão real do baralho importado, duplicata concorrente e arquivo inválido, rollback com trigger que falha na inserção de ReviewState). Executar no Android com `./gradlew testDebugUnitTest connectedDebugAndroidTest`; o ambiente desktop atual não possui SDK/Gradle/emulador. O arquivo de exemplo `examples/modelo-baralho.csv` não é instalado automaticamente. Teste manual: selecionar arquivo local, cancelar seletor, importar CSV inválido com linha 3 inválida, importar válido em novo par, revelar e trocar prévia, rodar configuração, revisar pelos três canais, conferir que as estatísticas e progresso do baralho anterior foram preservados. Testar TalkBack, fonte ampliada, rotação, modo avião e falhas de leitura. APK, tamanho final e schema JSON oficial seguem pendentes.

Referência oficial: https://developer.android.com/training/data-storage/shared/documents-files/

Estrutura de compras (etapa 9) e TTS não implementados nesta entrega.


## Etapa 9 — catálogo e TTS

Abra Baralhos adicionais · simulação no onboarding ou configurações. Confirme explicitamente Simular compra única; não existe cobrança. O catálogo fica disponível offline e os baralhos pagos simulados só são inseridos no Room depois da confirmação, com identidade baseada no SKU fixo e metadados Deck; reabrir a tela ou repetir simulação não apaga progresso. Escolha Usar este baralho e confirme a rotina. Baralhos gratuitos e importados continuam selecionáveis. Dois assets TSV de 20 palavras, inglês acadêmico e espanhol cotidiano. Sem novas bibliotecas, sem alteração de schema ou migrations. O acesso simulado é apenas local, não segurança de compra real.

Na Activity de revisão, toque Ouvir pronúncia · offline para ouvir o termo. O widget permite abrir a mesma Activity. Nenhuma reprodução automática; a voz precisa estar instalada e declarada offline pelo sistema. Ausência/falha da voz não impede revisão. Recursos TTS são encerrados no fim da Activity e interrompidos ao mudar cartão ou sair da tela. A consulta de serviço TTS no manifesto é visibilidade de pacotes, não permissão de rede. O idioma usado é o idioma estudado do baralho selecionado.

Executados oito testes novos Kotlin/JVM, dois assets verificados, 28 consultas SQL e regressões locais das etapas anteriores. Três novos testes instrumentados estão escritos, mas não executados. A primeira compilação Android, exportação de schema v1, APK e testes em aparelhos continuam pendentes. Ver `AUDITORIA-MVP.md`.


## Atualização 0.9.2
Veja [ATUALIZACAO-0.9.2.md](ATUALIZACAO-0.9.2.md) para os novos modos gratuitos, testes e instruções de atualização.

## v0.11.0
Consulte ATUALIZACAO-0.11.0.md para conteúdo, instalação e limitações.

## Versão 0.12.0

Veja [ATUALIZACAO-0.12.0.md](ATUALIZACAO-0.12.0.md) para novos recursos, instruções e limitações da restauração.

## Versão 0.12.2

Veja [ATUALIZACAO-0.12.2.md](ATUALIZACAO-0.12.2.md).
