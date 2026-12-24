# Palavra v0.9.0 — Auditoria final do MVP

**Status:** código-fonte das nove etapas implementado; não é um APK compilado nem uma versão homologada. Sem Android SDK, Gradle ou emulador neste ambiente. Nenhum teste instrumentado executado aqui.

## Critérios de aceite originais

| # | Critério | Evidência local / implementação | Validação pendente |
|---|---|---|---|
| 1 | Instalar, escolher idiomas, receber primeira notificação e revisar 3 cartões em <40 s sem abrir a tela inicial | Onboarding, WorkManager, PendingIntent e Activity de revisão; motor e limites testados | Instalar, conceder permissão, aguardar janela, cronometrar 3 cartões com Activity translúcida; confirmar comportamento em diferentes fabricantes |
| 2 | Tradução nunca aparece antes de revelar | Projeção Room sem tradução, estado REVELADO obrigatório, 9 verificações SQL de widget, fluxo protegido e prévia CSV | Verificar notification shade, widget inicial, widget protegido, TalkBack, cliques antigos, rotação e troca de cartão. CSV pode conter uma resposta no próprio termo/exemplo; o app não detecta semanticamente conteúdo fornecido pelo usuário. |
| 3 | Erro retorna ao primeiro intervalo e prioridade na fila | 42 transições SM-2, 6 verificações de ordenação SQL; erro = 1 dia + difícil, prioridade quando elegível | Rodar teste instrumentado e consultar ReviewState no Database Inspector antes/depois |
| 4 | 7 dias em modo avião, agendamento sobrevive a reinício | Nenhuma permissão INTERNET declarada (remoção explícita durante merge); assets locais, Room, DataStore, WorkManager persistente | Teste de 7 dias reais, reinício com e sem desbloqueio inicial, Doze e bateria; TTS depende de voz instalada; parada forçada não equivale a reinício |
| 5 | Aparelho sem widget bloqueado continua normal | 8 testes de política lockscreen; detecção de instância, provider protegido separado | Testar aparelho sem suporte e com suporte; confirmar comportamento de launchers e OEMs |
| 6 | CSV inválido indica linha e motivo, sem registros parciais | 14 testes parser; validação completa e transação Room; teste de rollback escrito | Executar testes instrumentados, selecionar arquivo inválido/ válido em provedor local e conferir banco |
| 7 | Horário configurado e Não Perturbe respeitados | 9 testes de agendamento, 7.200 minutos e matriz de 16 combinações; filtro DND antes de publicar, canal silencioso | Testar janela e DND em aparelho real, incluindo mudanças durante publicação e atrasos por Doze; agendamento aproximado aprovado na etapa 1 |

**Não declarar nenhum dos sete critérios integralmente homologado sem validação real.** O critério 3 tem lógica e SQL verificados, mas ainda falta persistência Room gerada em Android. Os demais critérios têm partes verificadas em ambiente local e validação de sistema pendente.

## Requisitos técnicos e riscos remanescentes

- Room v1: entidades, índices, foreign keys, conversores, migrations e classe de banco preservados. Acrescentado apenas SELECT de catálogo ao DAO. JSON oficial do schema v1 será exportado pelo compilador Room; versionar após primeira build bem-sucedida. Nenhuma migration 1→2 fictícia.
- Kotlin, Compose, Glance, WorkManager e DataStore já configurados nas versões fixadas anteriormente; minSdk 26 / compileSdk e targetSdk 37 mantidos. Compatibilidade conjunta, geração KSP e merge de manifesto não foram verificados por build Android. Não há Gradle Wrapper binário no ZIP.
- O limite de 3 cartões é por ciclo compartilhado, conforme aprovação explícita na etapa 1; não depende da contagem física de desbloqueios.
- O WorkManager não garante horário exato. Pode perder uma notificação se o processo morrer entre reservar o ciclo e publicar; foi priorizada a ausência de duplicações.
- A tela bloqueada é melhoria progressiva: o provider protegido não recebe tradução e exige desbloqueio para a revisão; fabricantes podem não respeitar metadados/categorias ou atualizar imediatamente os RemoteViews.
- Estatísticas usam baralho selecionado, dias civis no fuso atual e acertos divididos por todos os cartões respondidos. Histórico sem gamificação punitiva.
- Catálogo demo: 2 SKUs locais, 20 palavras cada, sem preço real, sem assinatura, sem SDK de billing. Só após confirmação o conteúdo é instalado em transação. A linha Deck premium com identidade estável e contagem esperada representa a autorização local. Não é recibo, DRM ou prova de pagamento. Assets ficam no APK; limpar os dados/desinstalar remove o desbloqueio e o progresso. Não há restauração de compra. Uma futura cobrança real exigirá validação de entitlement/recibo e decisão de schema; não foi implementada.
- TTS manual na Activity de revisão, inclusive quando aberta a partir do widget. Apenas o termo no idioma estudado é enviado à voz, sem falar a tradução. Nenhuma reprodução automática, downloads ou fallback online. A seleção exige voz marcada como local e instalada, preferindo o locale exato; outro sotaque do mesmo idioma é permitido se necessário, sem mudar script explícito. Voz ausente → mensagem e revisão normal. O motor TTS é externo ao processo do aplicativo: seu comportamento real precisa de teste em modo avião e não pode ser auditado pelo código do Palavra. O botão usa volume de mídia do dispositivo, não dispara áudio nas notificações. A preferência legada audioAutomatico permanece preservada e não é utilizada nesta versão.
- Tema claro/escuro, fontes dinâmicas e semântica implementados; validar TalkBack, contraste e controles com fontes de 100%, 130% e 200% em aparelho real. Tamanho APK <20 MB ainda não medido; ZIP de código não é evidência de tamanho do APK.
- Sem login, conta, sincronização, analytics de terceiros, anúncios ou pagamento real.

## Testes locais executados na etapa 9

- `python check_sql.py`: 28 consultas DAO; 5 verificações de persistência básica, 6 de fila, 9 de estatísticas e 9 de widget.
- `python tools/check_premium_audio.py`: 8 métodos Kotlin/JVM e 2 assets de 20 cartões completos, únicos dentro de cada baralho.
- `python tools/check_csv.py`: 14 métodos.
- `python tools/check_lockscreen.py`: 8 métodos e verificações estáticas de XML, registro, projeção e atualização.
- `python tools/check_onboarding.py`: 120 registros, validação de configuração, filtros e round-trip.
- `python tools/check_review_engine.py`: 8 métodos, incluindo 42 transições.
- `python tools/check_schedule.py`: 9 métodos, incluindo 7.200 minutos e 16 combinações de política.
- `python tools/check_statistics.py`: 10 métodos.
- `python tools/check_widget.py`: 7 métodos.

Total: 64 métodos Kotlin/JVM executados com sucesso, além do script de onboarding. Os scripts usam apenas anotações/DTOs isolados quando necessário, sem emular Android ou Room. A compilação Android completa e os três novos testes instrumentados (`PremiumIntegrationTest`: concorrência, rollback e reabertura de banco) estão pendentes.

## Roteiro de homologação em Windows

1. Instalar Android Studio, SDK API 37, JDK e Gradle compatíveis com versões fixadas. Abrir raiz com settings.gradle.kts. Usar conexão na configuração/build inicial; runtime não precisa de rede.
2. Gerar wrapper: `gradle wrapper --gradle-version 9.3.1`.
3. PowerShell: ` .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest` (sem o espaço inicial). Corrigir incompatibilidades caso ocorram antes de declarar a build válida.
4. Versionar o schema JSON gerado em `app/schemas`. Conferir manifesto mesclado sem INTERNET e sem SDK de billing. Medir APK de debug e release; documentar variante e tamanho (alvo <20 MB).
5. Conectar aparelho/emulador: ` .\gradlew.bat :app:connectedDebugAndroidTest`.
6. Executar a matriz de aceite acima. Adicionalmente: bloquear premium sem confirmar, cancelar confirmação, desbloquear, selecionar, revisar, reabrir, repetir simulação, importar baralho gratuito, confirmar progresso preservado. Testar vozes locais/online/ausentes com modo avião; nenhuma tradução deve ser lida antes de revelar.
7. Testar em aparelho API 26 ou próximo, Android 13+ (permissão), Android recente sem widget bloqueado e dispositivo com widget bloqueado. Testar modo silencioso, DND, fonte ampliada e TalkBack. Registrar data, aparelho, versão, resultado e evidência para cada caso.
8. Só depois homologar MVP, preparar release assinado e instalar/distribuir. Sem publicação ou integração de pagamentos nesta entrega.
