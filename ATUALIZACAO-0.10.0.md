# Palavra 0.10.0 — A Biblioteca do Lobinho (primeira entrega)

Base: projeto 0.9.2. Application ID `br.com.palavra`, Room v1 e o motor SM-2 continuam iguais. VersionCode 12. Sem dependências novas. Mantidos assets do mascote e identidade 0.9.1.

## Novidades
- 10 baralhos temáticos gratuitos de 20 cartões cada, com termos, traduções, exemplos originais, classe e tags; níveis estimados por tema (não certificação CEFR). 520 gratuitos, 40 premium simulados, 560 registros embarcados. Nenhum baralho antigo foi editado. Instalação apenas dos baralhos ausentes, ao abrir o app.
- Laboratório voluntário: significado, tradução inversa, escrita com autoavaliação, completar frases com lacunas, escuta usando TTS local, sinônimos nos 10 termos com curadoria. Mistura baralhos acessíveis do mesmo par e filtra palavras difíceis. Treino é somente leitura: não grava Session, não altera estatísticas, não altera SM-2 nem limites de entrega. Conjunto embaralhado ao entrar/mudar filtros e reiniciável ao terminar.
- Biblioteca: estantes por baralho acessível com domínio atual do Room e livros simbólicos (até 8 desenhados por estante, contagem numérica real). Se uma palavra volta ao aprendizado, a contagem de domínio atual diminui; não é punição nem perda do histórico. Atualiza ao entrar na tela ou mudar os baralhos disponíveis.
- Minhas palavras: cadastro manual transacional, em baralho privado por par de idiomas, com duplicatas normalizadas; pode ser selecionado no fluxo existente. CSV continua disponível.
- Seis histórias originais em inglês com perguntas de compreensão e revelação explícita; treino separado do SM-2.
- Personalização dos dois widgets: Floresta, Pergaminho, Meia-noite, Minimalista ou tema padrão; mascote opcional. Preferências em DataStore, com defaults retrocompatíveis. Controle de pausa das notificações, sem apagar progresso; não desativa o widget ou treino voluntário. Mensagens de incentivo do lobinho e opção de reduzir estímulos no treino livre.
- Minidicionário de 10 palavras do baralho de concursos com IPA, sinônimos próximos, antônimo quando apropriado e tradução do exemplo, exibidos somente depois de revelar no treino livre.

## Ainda não entregue
- 2.000+ cartões; esta expansão é de 200 cartões curados. Não foram gerados milhares de combinações artificiais.
- Novas ilustrações/poses animadas do mascote, cenário ilustrado de biblioteca e decoração personalizável; a biblioteca atual é uma estante simbólica com a arte existente.
- Backup/restauração completos do progresso; transparência e escala própria do widget; dicionário integral para todos os cartões, classificação individual A1–C2 e validação de pronúncia/escrita automática. O modo misto e filtro difícil são apenas para treino livre; notificações continuam usando o baralho selecionado. Não há compra real nem rede em runtime.

## Instalação no Windows (atualização cumulativa)
1. Faça cópia da pasta do projeto atual. Extraia o ZIP de atualização na raiz que contém `settings.gradle.kts`, confirmando substituir arquivos. A atualização inclui o código completo do módulo e funciona sobre 0.9.0/0.9.1/0.9.2. Não substitui `gradle.properties`, `local.properties`, Gradle Wrapper ou keystore do computador.
2. Execute `.\gradlew.bat :app:assembleDebug` e, com um aparelho/emulador conectado, `.\gradlew.bat :app:installDebug`. Não desinstale nem limpe os dados. O ID e o schema foram mantidos; preserve a mesma assinatura.
3. Abra o app para instalar os 10 novos baralhos. Na tela inicial, teste Treino livre, Biblioteca, Minhas palavras, Histórias e Personalizar.

## Validação desta entrega
Executados no ambiente de desenvolvimento: `check_sql.py` (29 consultas e 4 novas asserções de treino, mais regressões SQL); `tools/check_free_study.py` (520 termos distintos nos 13 baralhos gratuitos, parser real e privacidade); `tools/check_onboarding.py` (configuração e preservação de preferências novas); `tools/check_practice.py` (5 métodos); `tools/check_lockscreen.py` (8 métodos e checks estáticos); `tools/check_widget.py` (7 métodos). Os testes Kotlin desktop não compilam Android/Compose/Glance. Teste Room para cadastro manual escrito, e teste de instalação atualizado para 13 baralhos, ainda não executados. SDK/Gradle Android indisponível neste ambiente, portanto não há APK novo nem validação visual real. Verificar no aparelho: abertura e atualização sem perder dados, 13 baralhos, treino de cada modo, biblioteca, cadastro de duplicatas, pause/retome, temas nos dois widgets e nenhuma tradução antecipada. Se houver falha de build, enviar log completo; não desinstalar.
