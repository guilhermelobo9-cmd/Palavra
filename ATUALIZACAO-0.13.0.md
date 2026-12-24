# Palavra 0.13.0 — A Vila do Conhecimento

Base: Palavra v0.12.2. applicationId br.com.palavra, versionCode 17. Room schema v1, DAO, SM-2, mascote original, casa aprovada e baralhos existentes mantidos byte a byte. Os novos baralhos usam a instalação idempotente já existente. Não desinstale a versão anterior. O ZIP cumulativo deve ser extraído por cima da raiz do projeto local (onde está settings.gradle.kts); preserve gradlew.bat, gradle/wrapper e local.properties da instalação local. Compile e teste antes de instalar no telefone principal.

## Alterações
- Vila ilustrada, cinco atalhos sobre os edifícios, nove cartões nativos de navegação acessível; cenários WebP locais de vila, café, biblioteca e escrivaninha com o lobinho desenhado dentro da cena. Casa original continua disponível.
- Hora local atualizada a cada minuto com tonalidade de luz na vila; chuva ilustrativa (não meteorológica), opção de movimento e três loops ambientais sintetizados, desligados por padrão, sem acesso à rede. O áudio só toca enquanto a tela da vila está ativa e em primeiro plano. A casa aprovada mantém a imagem fixa.
- Treino livre: seletor de baralhos independente da rotina, respiração visual opcional do mascote, cartões com ilustrações temáticas depois de revelar nos três novos baralhos. Não equivale a animação articulada nem a uma ilustração individual para cada palavra.
- Dez novas atividades de amostra com interações de seleção, ordenação, texto, TTS local e resposta/exemplo explícitos. Diário em inglês como exercício temporário, sem avaliação automática. O treino livre não atualiza a revisão agendada.
- Grimório: reaproveita favoritos e caderno de erros persistentes, acrescentando busca pelo termo. Anotações pessoais persistentes e diário arquivado não implementados.
- Cinco temas Material3 adicionais selecionáveis na rotina/tema, mantendo opções anteriores. Widgets mantêm a personalização independente existente; não foram adicionados cinco skins novas ao Glance. Ícones vetoriais existentes reutilizados, sem emojis decorativos novos.
- 164 cartões novos (53 Casa, 57 Natureza, 54 Ações), total de 901 gratuitos + 40 premium = 941 cartões embarcados em 26 baralhos gratuitos e 2 premium. Meta de 2.000 não atingida.

## Validação realizada
- tools/check_village.py: 10 modelos, invariantes de ordenação/opções/voz, 3 casos negativos; 4 WebP e 3 Ogg válidos.
- Verificação Python dos TSV: 941 total, 901 gratuitos, 164 novos; campos preenchidos, sem duplicatas por idioma no catálogo gratuito. Conteúdo antigo, Room, DAO, SM-2, logo, mascote e casa iguais à v0.12.2.
- check_sql.py: 29 consultas DAO, testes de fila, revelação, avaliação única, estatísticas e treino.
- A suíte Kotlin check_world.py não terminou dentro do limite desta sessão; não reivindicamos aprovação. A compilação Android, testes de interface, backup/restauração, reprodução real de áudio, acessibilidade TalkBack, compatibilidade e APK final não foram homologados aqui. Não há SDK Android nesta sessão. Testar em emulador e aparelho, inclusive instalação sobre 0.12.2.

## Pendências
- 2.000 cartões, anotações pessoais persistentes integradas ao backup, mais perguntas por modalidade, animações articuladas, transições globais, benchmark, homologação Android e verificação de limite de APK. A prévia no chat não executa Room, TTS Android, notificações ou restauração de dados.
