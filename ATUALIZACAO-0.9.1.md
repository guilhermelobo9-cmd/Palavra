# Palavra 0.9.1 — Lobinho do Saber

## Mudanças
- Identidade visual da segunda logo aprovada: creme, oliva e grafite, nos temas claro e escuro.
- Logo no onboarding/configurações e no widget em repouso; versão compacta do lobinho na revisão e no cabeçalho dos widgets; ícone do aplicativo.
- Widget usa SizeMode.Exact e o espaço real do host; tamanho padrão 4x3, podendo reduzir até 180x140 dp conforme launcher.
- Fundo arredondado via recurso drawable, texto centralizado e margens adaptativas. Em tamanhos pequenos ou fontes grandes, abre a revisão completa para evitar controles cortados; cartões continuam compartilhados.
- O estado Até o próximo ciclo permanece intencional: Atualizar não ignora a rotina nem cria sessões extras.
- Sem alteração no schema, motor, agendamento, conteúdo, permissões ou identidade do pacote.

## Instalar sobre a versão que compilou
Feche o app no celular/emulador antes de atualizar. Faça backup da pasta do projeto. Extraia Palavra-atualizacao-0.9.1.zip diretamente na pasta que contém settings.gradle.kts (no PC usado durante a conversa: C:\Palavra-etapa9\Palavra-etapa9). Autorize substituir os arquivos coincidentes. O patch não inclui gradle.properties, local.properties, Wrapper, schemas ou arquivos de build gerados. A distribuição completa inclui a configuração de compatibilidade android.disallowKotlinSourceSets=false, mas não inclui os arquivos locais do seu PC.

No mesmo PowerShell em que Java e SDK foram configurados:
```
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```
Mantenha a mesma assinatura e applicationId; não desinstale a versão anterior se quiser manter os dados. Se o widget não redesenhar logo após atualizar, toque em Atualizar ou remova e adicione apenas o widget (não o aplicativo).

## Validação
- 4 testes novos de dimensionamento executados em Kotlin/JVM com stub da anotação JUnit.
- 7 testes de comandos e 8 de privacidade do widget executados; 28 consultas SQL e verificações de regressão aprovadas no SQLite.
- APK 0.9.1 ainda não compilado aqui: sem SDK/Gradle/emulador. Verificar cortes, escalas de fonte, cantos e interação em launchers reais; tamanhos mínimos dependem do fabricante. A prévia do seletor utiliza a logo, não uma captura do widget.
