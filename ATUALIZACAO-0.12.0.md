# Palavra 0.12.0 — A Casa do Saber

## Entrega
- Quatro novas ilustrações WebP transparentes (gamer, roqueiro, professor, viajante), cortadas da folha de personagens gerada para esta versão. A logo, o ícone e o mascote original foram preservados sem alteração.
- Galeria de personagens na Casa do Lobinho e seleção de ilustração por baralho no treino, revisão normal e widget inicial. O widget protegido continua usando a imagem original e a mesma política de privacidade.
- Cenário nativo Compose Canvas refinado com gradientes, cortinas, iluminação, poltrona, tapete, plantas, objetos de mesa e atalhos Café, Estudar e Livros. A iluminação muda por período do dia e é reavaliada a cada minuto enquanto a casa está aberta. Em fontes grandes ou telas estreitas, os atalhos dentro do desenho são ocultados; a lista acessível de atividades permanece. O modo simplificado continua disponível. Estantes mostram até 24 livros ilustrativos; o total real é exibido em texto. Não é um cenário de jogo em 3D, nem uma animação de caminhada.
- Restauração de backup lógico JSON v1, com prévia de contagens, confirmação explícita, validação de tipos e referências, verificação de conteúdo original dos baralhos embarcados, reposição dos cinco conjuntos de dados Room, configurações e favoritos. Os identificadores anteriores são conservados. A restauração substitui dados; não mescla. Sessões não concluídas são encerradas sem penalidade para impedir reaproveitamento de ações antigas. Baralhos incorporados ausentes são instalados pelo seeder normal na recarga do onboarding.
- Cópia de resgate interna antes da alteração, escrita com AtomicFile e verificada por releitura. Marcador durável de restauração pendente; se a operação for interrompida, a abertura do app tenta recuperar o estado anterior. Revisões e entregas automáticas são bloqueadas enquanto o marcador existir. A última cópia anterior pode ser exportada em um arquivo separado. Room e DataStore são armazenamentos distintos: o protocolo de resgate não equivale a uma transação única entre os dois; a recuperação por morte de processo ainda precisa ser homologada no Android.
- Seleção e gravação de JSON via seletor de documentos. Limite de 32 MiB por backup. O arquivo contém conteúdo privado e não é criptografado. Escolha armazenamento local, não um provedor remoto. Não desinstale o app ou limpe seus dados para testar recuperação; a cópia interna seria apagada. Guarde também uma cópia exportada fora do app.

## Como instalar
Faça cópia do projeto e extraia o ZIP cumulativo na pasta que contém settings.gradle.kts, por exemplo C:\\Palavra-etapa9\\Palavra-etapa9. O ZIP não inclui local.properties, caches ou Gradle Wrapper; esses arquivos locais devem permanecer no projeto. A configuração de compatibilidade conhecida android.disallowKotlinSourceSets=false está mantida. No terminal PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

Mesmo applicationId br.com.palavra; versionCode 14; Room schema 1. Use a mesma assinatura de desenvolvimento. Não desinstale a versão anterior.

## Testes realizados neste ambiente
- `python tools/check_backup.py`: 9 métodos de validação em Kotlin/JVM, compilando a entidade e preferências reais sem as anotações Room e sem Android; 9/9 passaram. Não executa o parser JSON do Android, o DataStore ou o protocolo de gravação real.
- `python check_sql.py`: 29 consultas DAO verificadas no SQLite, verificações de fila, estatísticas e avaliação passaram.
- `python tools/check_world.py`: 5 métodos de política, 46 perguntas, 10 associações, 737 cartões gratuitos em 23 baralhos passaram.
- `python tools/check_widget.py`: 7 métodos de política do widget passaram.
- Novos testes instrumentados: `BackupRestoreIntegrationTest` (parser Android, restauração em Room em memória, rejeição de dados inválidos, rollback provocado, expiração de sessão). Escritos e NÃO executados aqui.
- Nenhum código de entidades, migrations, motor SM-2 ou conteúdo embarcado anterior foi alterado. Nenhuma mudança no schema.

## Homologação obrigatória antes de confiar no backup
Primeiro no emulador ou dispositivo de teste, não no dispositivo com progresso importante:
1. Crie um baralho particular, responda cartões, favorite um termo e ajuste preferências. Exporte A. Faça mais alterações e exporte B.
2. Restaure A pelo Mundo do Lobinho > Arquivo de segurança. Compare baralhos, histórico, favoritos, datas de revisão e configurações. Exporte a cópia de resgate e verifique que ela representa B.
3. Tente importar uma cópia truncada, de versão diferente, com IDs duplicados, relações inválidas ou conteúdo embarcado alterado. A prévia deve rejeitar e os dados não podem mudar.
4. Em uma instalação descartável, interrompa o processo durante a restauração; reinicie e valide que o resgate foi recuperado se o marcador persistia. Teste também falta de espaço e falha de gravação. Não induza esses casos no seu único aparelho com dados importantes.
5. Verifique widgets, notificações, tela protegida, TalkBack, fontes grandes, tema claro/escuro, mudança de baralho, uso sem rede e tamanho final do APK.

O ambiente de desenvolvimento não dispõe de Android SDK, Gradle ou emulador. Compilação, renderização, integração Room/DataStore e testes de recuperação por interrupção ainda estão pendentes. A imagem promocional gerada durante esta conversa é um conceito artístico, não uma captura nem o fundo real da casa; as quatro ilustrações temáticas são os recursos efetivamente integrados. Nenhum APK foi gerado aqui.

## Escopo preservado
777 cartões embarcados (737 gratuitos + 40 premium simulados), 23 baralhos gratuitos, 7 idiomas. Esta atualização não amplia o catálogo. Animações e expressões faciais específicas por avaliação, cenário totalmente pintado em alta definição e a meta de 5.000 cartões continuam para etapas seguintes.
