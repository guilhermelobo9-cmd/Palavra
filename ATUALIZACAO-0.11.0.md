# Palavra 0.11.0 — O Mundo do Lobinho do Saber

Entrega de desenvolvimento incremental; não é APK compilado. Base: ZIP completo 0.10.0. Banco Room v1, applicationId br.com.palavra, arte original e motor de repetição preservados. VersionCode 13. Nenhuma migration nova, dependência nova ou permissão de rede.

## Instalação no Windows

1. Faça uma cópia da sua pasta atual do projeto, inclusive eventuais correções locais.
2. Extraia `Palavra-atualizacao-0.11.0.zip` no diretório que contém `settings.gradle.kts` (na configuração anterior: `C:\Palavra-etapa9\Palavra-etapa9`). É um patch cumulativo desde 0.9.0. Confirme substituição dos arquivos; não sobrescreve `local.properties` nem o Gradle Wrapper. Se fez alterações próprias em arquivos do código, compare antes de sobrescrever.
3. No terminal na mesma pasta, execute `./gradlew.bat :app:assembleDebug` (PowerShell também aceita `.\gradlew.bat`).
4. Execute `.\gradlew.bat :app:installDebug` com apenas um dispositivo conectado, ou escolha o dispositivo no Android Studio. Não desinstale a versão anterior. Mesma assinatura de debug é necessária para manter dados.
5. APK em `app/build/outputs/apk/debug/app-debug.apk`.

## Implementação

- 217 cartões novos gratuitos, em 10 baralhos: Natural e memes (24), falsos cognatos (26), confundíveis (19), phrasal verbs (28), espanhol, francês, alemão, italiano, japonês, coreano (20 cada). Total: 737 cartões gratuitos em 23 baralhos; mais 40 premium simulados, 777 embarcados. A meta de 5.000 continua futura. Conteúdo novo com curadoria manual inicial; precisa de revisão pedagógica/linguística profissional. Não representa classificação CEFR certificada.
- Instalação dos 10 baralhos em uma transação, por identidade estável e sem substituir IDs existentes. Escolha em Explorar novos idiomas e categorias ou Alterar idiomas.
- Casa ilustrada com Canvas Compose, janela, floresta, lareira, estantes, mesa e mascote original. Quatro períodos calculados ao compor a tela. No máximo 24 lombadas na ilustração, contagem real separada. Botões de acesso aos cômodos/módulos; visual simplificado opcional. Não é um ambiente com animações ou personagens móveis.
- Mascote original com emblemas de profissão/tema e feedback textual, sem novas poses desenhadas/expressões faciais animadas.
- 6 conversas guiadas offline (18 turnos), 12 perguntas de gramática, 10 de palavras confundíveis e 6 capítulos narrativos com uma pergunta cada. Primeiro estímulo, depois opções sob pedido e revelação explícita. Avaliação voluntária, não registrada no SM-2. Conversas lineares com feedback, não diálogos generativos ou ramificados.
- 10 associações mnemônicas com símbolos e explicação depois da revelação, nos termos ingleses conhecidos.
- Caderno de erros usa contador de erros real; favoritos persistidos como conjunto de IDs no DataStore. Treino livre e caderno não escrevem no histórico de revisão. Favoritos podem ser marcados após revelar.
- Compartilhamento Android: recebe texto simples até 200 caracteres via menu Compartilhar, confirma idiomas, exige tradução manual antes de salvar; envia apenas o estímulo via seletor do Android. Nada é enviado por rede pelo Palavra.
- Widget inicial: opção de completar frase quando o termo puder ser mascarado e o layout comportar o contexto; caso contrário volta ao significado. Notificações e widget protegido conservam o modo original. A fila e avaliações continuam compartilhadas; o modo não altera o motor. Novos baralhos usam estímulo genérico na tela bloqueada (lista pública protegida original mantida).
- Exportação lógica JSON do conteúdo das cinco tabelas Room, preferências e favoritos via seletor nativo. Não é criptografada; escolha pasta local e proteja o arquivo. O snapshot das tabelas é transacional; preferências e favoritos são lidos separadamente, e alterações simultâneas fora da trava de revisão podem causar diferenças entre os instantes da exportação. Não exporta configurações do sistema operacional, vozes instaladas ou permissões. A restauração automática integral NÃO está implementada; não use este arquivo como garantia de migração para outro aparelho. Não há importação destrutiva ou execução de SQL externo.
- Layout rolável, alvos de toque e semântica de rádio/grupo, feedback com live region, tema original e opção de reduzir estímulos na casa. TalkBack real ainda não verificado.

## Validação

Executado localmente: `tools/check_world.py` (5 métodos, 46 questões, 10 associações e conteúdo gratuito); `tools/check_onboarding.py` (preferências e instalação do parser); `tools/check_practice.py` (5 métodos); `tools/check_widget.py` (7 métodos); `check_sql.py` (29 consultas e verificações funcionais). Os testes Kotlin/JVM isolam DTOs/anotação JUnit quando necessário. `WorldDeckIntegrationTest.kt` escrito para validar instalação concorrente e preservação do progresso no Room; não executado.

Pendente: build Gradle/Android, validação de Compose/Glance/Room, restauração integral, poses ilustradas adicionais, diálogos ramificados, modos adicionais de widget, 5.000 cartões, testes reais de TalkBack, exportação, compartilhamento, sete dias offline, notificações/reinício, desempenho e tamanho APK. Nenhuma aprovação de homologação é reivindicada.
