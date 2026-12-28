# Listonatha — desenvolvimento

App Android para acompanhar animes e mangás com a conta do AniList, usado por mim e por amigos (cada um entra com a própria conta). Não é publicado na Play Store.

- Kotlin + Jetpack Compose (Material 3), MVVM simples
- Apollo Kotlin 4 para a API GraphQL do AniList; o schema fica em `app/src/main/graphql/schema.graphqls`
- Room como cache de tudo: lista, obras, agenda, detalhes, Descobrir, notas especiais, fila offline e rascunhos de review
- DataStore para as configurações, Coil 3 para capas (cache em disco de 300 MB), WorkManager para sincronização e avisos
- minSdk 26, targetSdk 36, interface em português do Brasil

## 1. Criar o cliente no AniList

1. Entre em <https://anilist.co/settings/developer> e clique em **Create New Client**.
2. **Name**: `Listonatha` (ou outro nome).
3. **Redirect URL**: `listaanimes://auth` (exatamente assim; é o deep link do app).
4. Salve e copie o **ID** do cliente (um número). O *secret* não é usado: o app faz login por *implicit grant*.

## 2. Colocar o client ID

Em `local.properties`, na raiz do projeto (o arquivo não vai para o Git):

```properties
sdk.dir=/caminho/para/android-sdk
ANILIST_CLIENT_ID=12345
```

O valor entra no `BuildConfig` na compilação. Sem ele o app compila, mas a tela de login avisa que falta o client ID e o botão fica desativado.

O token do AniList fica cifrado com AES-GCM, com a chave no Android Keystore. Ele vale 1 ano. Quando expira ou é recusado, o Início mostra "Sua sessão do AniList expirou" com o botão **Entrar**, e o cache continua no aparelho.

## 3. Compilar

Requisitos: JDK 17 ou 21 e Android SDK com platform 36.

```bash
./gradlew assembleRelease        # APK otimizado (R8): app/build/outputs/apk/release/Listonatha-<versão>-release.apk (use este no celular)
./gradlew assembleDebug          # APK de debug: app/build/outputs/apk/debug/Listonatha-<versão>-debug.apk (bem mais lento no Compose)
./gradlew testDebugUnitTest      # testes unitários
./gradlew :app:downloadAnilistApolloSchemaFromIntrospection   # atualiza o schema do AniList
```

O release é assinado com a chave de debug para instalar por cima sem complicação. Os dois APKs têm o mesmo pacote (`dev.viko.listaanimes`), então um substitui o outro.

## 4. Instalar no celular

**Via Tailscale (Taildrop)**
```bash
scripts/enviar-celular.sh                # compila o release e envia por Taildrop (nome do aparelho no Tailscale)
scripts/enviar-celular.sh nome-do-aparelho
```
No celular, abra o arquivo pela notificação do Tailscale e toque em *Instalar*.

**Via cabo (adb)**
1. No celular, ative *Opções do desenvolvedor* (toque 7 vezes em *Sobre o telefone > Número da versão*) e depois *Depuração USB*.
2. Conecte o cabo e aceite a chave no celular.
3. `adb install -r app/build/outputs/apk/release/Listonatha-<versão>-release.apk`

**Copiando o arquivo**
1. Copie o APK (`Listonatha-<versão>-release.apk`) para o celular (cabo, Drive, Telegram etc.) e abra pelo app *Arquivos*.
2. Quando o Android pedir, permita **instalar apps desconhecidos** para o app usado para abrir o APK.
3. Toque em *Instalar*. Se o Play Protect avisar, escolha *Instalar mesmo assim*.

Para atualizar, instale o APK novo por cima. Dados e configurações são mantidos.

## Como funciona

### Social e fórum
- Aba **Social**: feed *Seguindo* e *Global*, curtir, responder, postar status (markdown, `img(url)`, `@usuário`), apagar o que é seu.
- Perfis: atividade, lista (só leitura), favoritos, sobre, seguidores/seguindo e o botão Seguir. Busca de usuários na aba Social.
- **Fórum** (ícone na aba Social e "Fórum" no Detalhe de cada obra): tópicos por categoria, *Inscritos*, busca; ler, curtir, comentar e responder comentários (com a árvore de respostas).
- No Detalhe, a seção **Seguindo** mostra quem você segue e tem a obra na lista, com status e nota.
- Links do AniList dentro de textos (obra, usuário, atividade, tópico) abrem no próprio app.
- Notificações do AniList incluem as sociais (curtidas, respostas, menções, seguidores, fórum). O aviso no sistema pode ser ligado em Configurações.
- Ações sociais precisam de internet (não entram na fila offline).

### Idiomas
- Interface em português do Brasil, inglês, espanhol, francês, alemão, italiano, russo, japonês e chinês simplificado (*Configurações > Aparência > Idioma*; "Sistema" segue o aparelho). Trocar reinicia o app.
- Os textos ficam no código em português (são as chaves) e as traduções em `app/src/main/assets/i18n/<idioma>.json`. Texto sem tradução aparece em português.
- Sinopses e descrições de personagens têm o botão **Traduzir**: tradução no aparelho (ML Kit). O modelo do idioma é baixado na primeira vez; o texto não sai do celular.

### Contas, conteúdo e perfil
- **Várias contas** (*Configurações > Contas*): trocar, adicionar e remover. Os tokens das outras contas ficam cifrados como o da conta ativa. Trocar baixa a lista da conta escolhida; com alterações não enviadas, o app envia antes (sem internet, não troca).
- **Conteúdo e filtros**: 18+ escondido por padrão; capas e banners 18+ desfocados (ligado por padrão); gêneros e tags bloqueados somem das buscas, do Descobrir e das recomendações (filtro feito no próprio AniList com `genre_not_in`/`tag_not_in`).
- **Personagens favoritos**: coração na ficha do personagem; seção no perfil, com escolha de mostrar ou não e de quais mostrar.
- **Bio** em Você, com edição (vai para o AniList).
- **Sortear** (dado no Descobrir e em Filtros): uma obra popular fora da sua lista, respeitando os filtros.
- **Sobre**: versão, data do build e licenças. Os links de código-fonte e de apoio aparecem se `REPO_URL` e `DONATE_URL` estiverem no `local.properties`.

### Aparência e atalhos
- **Ícone do app**: segue a cor de destaque ou uma cor fixa, com fundo claro ou escuro (*Aparência > Ícone do app*). Troca ao sair do app (são `activity-alias` no manifesto).
- **Agenda**: aba *Semana* e aba *Calendário* (mês inteiro, a capa do primeiro episódio pinta o dia; toque num dia para ver a lista).
- **Personagens**: toque num personagem no Detalhe para ver a ficha (dados, descrição com spoilers escondidos, onde aparece, voz japonesa).
- Gêneros e tags do Detalhe abrem a busca filtrada; *Filtros* (ícone ao lado de Descobrir) tem atalhos de nichos (Isekai, Iyashikei, Villainess…), que no AniList são tags.
- **Onde assistir** abre o app do serviço (Crunchyroll, Netflix…) se estiver instalado; senão abre a Play Store.
- Ao marcar **Completo** pelo toque longo, o app pergunta a nota (dá para pular; desligável em *Listas e títulos*).
- Foto de perfil e banner da galeria ficam só no app: o AniList não aceita envio de imagens por apps, então há um atalho para a página de configurações do site.
- **Abertura**: no primeiro carregamento, o logo do splash ganha vida (onda nas barras, ponto pulando) e se expande revelando o app. O splash do sistema segue o tema escolhido.
- **Perfil personalizável** (Você > Personalizar): cor do perfil (as 7 do AniList, que podem ir para o site, ou degradês especiais do app), banner (do AniList, da galeria ou de um anime da lista) e fundo animado (aurora, pétalas, estrelas, ondas, bolhas, brasas). Banner e fundo ficam só no app. Perfis de amigos usam a cor que eles escolheram no AniList.
- **Nota pela grade** (opcional, em Configurações > Listas e títulos).
- Configurações separadas por categoria.
- Tema sistema/claro/escuro/**preto (OLED)**, **Material You** (Android 12+; no MIUI as cores do papel de parede podem não vir) e escolha da **cor de destaque** (terracota, azul, verde, rosa, roxo, âmbar, vermelho).
- **Grade ou lista**: botão no topo do Início, da Lista e das listagens do Descobrir (vale para todas).
- **Toque longo em qualquer capa** abre o status rápido: marcar como Completo (já vi), Quero ver, Vendo etc., sem abrir a obra.
- Cada status tem um ícone próprio.
- Cada obra pinta a tela com a cor da capa: +1, barra de progresso e o Detalhe inteiro (fundo, banner desfocado). Status têm cores próprias.
- Descobrir com carrossel grande que avança sozinho; Anime/Mangá trocam deslizando o dedo.
- Animações: listas entram em cascata, carregamento com esqueleto brilhando, a capa "voa" da lista para o Detalhe, telas deslizam com mola, o +1 e os números de progresso rolam, banner com parallax, curtir "pula".

### Sincronização e modo offline
- O AniList é a fonte da verdade. Ao entrar (e ao puxar para baixo no Início, na Lista e em Você), o app envia a fila e baixa as listas completas de anime e mangá (`MediaListCollection`, em blocos de 500).
- Toda alteração (progresso, status, nota, datas, repetições, anotação, privado) é gravada no Room e entra numa fila. Cada item leva o estado completo da entrada, e os itens são enviados **na ordem em que foram feitos**. Vários "+1" seguidos na mesma obra viram um envio só. Sem conexão, o WorkManager envia quando a rede volta.
- Enquanto uma obra tem alteração pendente, a sincronização não sobrescreve a versão local.
- Favorito precisa de conexão, porque o AniList só oferece "alternar".

### Limite de requisições
O cliente lê `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `X-RateLimit-Reset` e `Retry-After` em cada resposta. Com poucas requisições restantes, espaça as próximas no ritmo do limite. Num 429, espera o tempo do `Retry-After` e tenta de novo (até 3 vezes). Consultas são agrupadas: as 6 fileiras do Descobrir de anime saem numa requisição só, as recomendações das suas 6 maiores notas também, e a agenda vem em páginas de 50. Em novembro de 2026 o AniList estava respondendo com limite de **30/min**.

### Notas
Toda nota é guardada como inteiro 0–100 (o `scoreRaw`, que é o valor enviado). Cada sistema é só uma forma de mostrar e digitar:

| Sistema | Grava | Mostra um valor do AniList |
|---|---|---|
| 0–100 | o número | o número |
| 0–10 com decimal | 7,5 → 75 | 75 → 7,5 |
| 0–10 | 7 → 70 | arredonda (72 → 7) |
| 5 estrelas | 3,5 → 70 | arredonda para meia estrela |
| 3 carinhas | 35 / 60 / 85 | a mais próxima |
| 0–7 e 7 carinhas | meio da faixa (7 = 97 … 1 = 10) | pela faixa base |
| Letras | tabela F−− … A++ | a letra mais próxima (72 → B−−) |

- Em empates de "mais próximo", vale o valor menor. Assim 84 vira B++ e 39 vira E++, o que bate com as faixas base.
- **Notas especiais** (S … SSS+++, só no sistema de letras) ficam na tabela `special_score` com a posição exata 1–12. O AniList recebe o valor comprimido (S/S+ = 95 … SSS++/SSS+++ = 100). Se a nota mudar no site e não bater mais, a especial é descartada na próxima sincronização.
- Sem nota especial guardada, 95–96 aparece como S, 97–98 como SS e 99–100 como SSS.
- Ordenar por nota usa `nota × 100 + posição especial`, então SSS+++ fica acima de tudo.

### Reviews
Regras conferidas no schema do AniList (`SaveReview`, novembro de 2026): resumo de **20 a 120** caracteres, texto com **no mínimo 2600** (o schema não define máximo), nota **0–100** e campo `private`. O botão *Publicar* só fica ativo dentro dessas regras. O rascunho é salvo no Room meio segundo depois de cada alteração.

### Notificações
Todas começam desligadas. Tipos: episódio novo, obra relacionada, mudança em obra da lista e social. A permissão (Android 13+) só é pedida quando você liga a primeira.
- **Episódio novo**: a cada 6 h (só com internet), um worker sincroniza e busca no `airingSchedule` os episódios das próximas 24 h dos animes em *Vendo/Revendo*. Depois agenda um trabalho para o horário de cada episódio. Episódios com até 30 min de diferença saem numa notificação só.
- **Obra relacionada adicionada** e **Mudança em obra da lista**: vêm das notificações do AniList, filtradas para os tipos não sociais.
- Xiaomi/Redmi: em *Configurações > Apps > Listonatha > Economia de bateria*, escolha *Sem restrições* para os avisos chegarem na hora.

### Backup
*Você > Configurações > Backup* exporta um JSON (pelo seletor de arquivos do Android) com o que só existe no app: notas especiais, sistemas de nota, meus serviços, rascunhos de review e configurações. Importar substitui esses dados. Desde a v1.5.0 (formato 2) o arquivo guarda a conta e a versão do app; restaurar um backup de outra conta pede confirmação.

### Histórico de episódios
`ProgressTimeline` junta as marcações do app (`progress_event`, hora exata) com as atividades do AniList (`list_activity`), sem repetir: numa mesma obra, o que está nos dois lugares com até 7 dias de diferença conta uma vez. Voltar o progresso em até 10 minutos é correção e não aparece. A tela mostra primeiro o que já está no aparelho e baixa um ano por vez ao chegar no fim da lista.

### Tags e Estatísticas
A lista guarda as tags do AniList com 60% de relevância ou mais (`TAG_MIN_RANK`), sem spoilers. As Estatísticas são contadas a partir da lista (`LocalStats`), e cada barra abre um `StatsGroup`, que usa a mesma regra da contagem. Tag, gênero, formato e status chegam na lista como filtro ligado (`ListFilter.from`); nota e duração continuam como grupo.

### Primeiros passos
`Onboarding.shouldShow` decide se aparecem: só na primeira abertura, sem conta neste aparelho. O passo atual fica nas preferências `ui`, porque trocar de idioma reabre o app. Para ver de novo, use as ferramentas de teste.

### Modo minimalista
`Settings.shown()` devolve as configurações com os enfeites desligados, sem apagar as escolhas; é o que `LocalSettings` entrega. As telas de configuração usam `LocalChosenSettings`. Cartões somem por `Palette.flat`, em `Modifier.panel()`.

### Estilo colorido
`AppTheme.palette` devolve uma variação da paleta conforme a posição na composição (`Palette.at`). Itens em fila usam `AppTheme.paletteAt(i)`, para vizinhos não repetirem a cor. O contraste das 8 cores é coberto por `ColorfulTest`.

### Postagens e imagens
`ComposeScreen` escreve status e tópicos; as regras ficam em `ComposeRules`. O AniList só aceita endereços de imagem, então `ImageHost` regrava a foto (sem local nem dados da câmera) e envia ao catbox.moe, depois do aviso na tela.

### Forma e brilho do Vytra
O Vytra é um estilo (`Settings.vytraStyle`), não uma paleta: `Palette.vytraStyled()` aplica borda, luz e transparência sobre as cores de qualquer tema. O tema Vytra UI liga o estilo e usa as cores próprias (`vytraColors`).

Cartões usam `Modifier.panel()`; botões cheios, `themeShape()` com `Modifier.buttonGlow()` (ou `glow()` fora do `Button` do Material). Nos outros temas eles não mudam nada. A luz é desenhada uma vez por formato e cor, em `HaloCache`, e esticada como 9-patch: sombra refeita em cada cartão trava a rolagem. A força da luz vem de `Palette.glow` e acompanha a opção de transparência.

### Ícone dos conectores
Sem imagem escolhida, `SiteIcons` pede o ícone direto ao site cadastrado, sem serviço de terceiros, e guarda em `files/site-icons`. SVG fica de fora.

### Contas
Cada conta tem os próprios dados locais (notas especiais, rascunhos, fila de envio, estilo do perfil, filtros recentes). Ao trocar de conta, os da conta que saiu vão para a tabela `account_stash` e os da que entrou voltam; o cache do AniList é apagado. A fila só é enviada depois de conferir que o token atual é da conta dona dela (`FlushGuard`).

### Atualizações
Ao abrir, o app lê `GET /repos/Vicente-PIlonetto/Listonatha/releases` (no máximo a cada 6 h; sem internet usa a última lista). Só releases publicadas contam (sem rascunho e sem pré-release), com tag `v1.2.3`. Até 3 versões atrás: aviso que dá para adiar (uma vez por dia). Mais que isso: tela que só sai atualizando. O APK baixado só é instalado se tiver a mesma assinatura, `versionCode` maior e, quando as notas da release têm uma linha `SHA-256: <hash>`, o mesmo hash.

Os passos de cada versão, do código às notas, estão em [LANCAMENTO.md](LANCAMENTO.md), e o que mudou em cada uma, no [CHANGELOG](../CHANGELOG.md).

Publicar uma versão: anexe o APK de release (assinado com a chave da seção abaixo) e coloque nas notas `SHA-256: ` + a saída de `sha256sum Listonatha.apk`. Para testar o aviso no celular, compile com `-PtestVersionName=1.0.0` (bloqueio) ou uma versão 1–3 releases atrás (aviso).

### Assinatura
O Android só instala uma atualização por cima se o APK novo tiver **a mesma chave** do instalado. Se a chave se perder, todo mundo precisa desinstalar (e perde as notas especiais) para instalar versões novas. Por isso o release usa um keystore próprio, fora do repositório:

```properties
# local.properties
RELEASE_STORE_FILE=/caminho/para/listonatha-release.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=androiddebugkey
RELEASE_KEY_PASSWORD=...
```

- A chave é a mesma que assinou da v1.0 à v1.4.4 (era o `debug.keystore` do Android SDK). Digest SHA-256 do certificado: `c551cd79b4b281f79c00e39ce3f1686146be81ba2c231c86ac6244b0c3d8f52b`.
- Guarde uma cópia do `.jks` e das senhas fora do computador. Sem `RELEASE_STORE_FILE` o build usa a chave de debug da máquina (serve para testar, não para publicar).
- Conferir um APK: `apksigner verify --print-certs Listonatha.apk` precisa mostrar o digest acima.
- Trocar de chave não é uma opção: a rotação de chave (APK Signature Scheme v3) exige Android 9, e o app roda a partir do Android 8.

### Build no GitHub (`.github/workflows/release.yml`)
- **Tag `v*`** (ex.: `git tag v1.6.0-beta3 && git push origin v1.6.0-beta3`): roda os testes, gera o APK assinado e confere a versão (igual à tag), o certificado (digest acima) e os sprites da Poke. Cria um release em **rascunho** (pré-release se a tag tiver `-`) com o `Listonatha.apk` e a linha `SHA-256:`. Escreva as notas e publique.
- **Manual** (Actions → *Release APK* → *Run workflow*, escolhendo a branch): mesmo build, entregue como artefato. Opcional: um nome de teste (`1.6.0-test30`).
- Segredos do repositório: `RELEASE_KEYSTORE_B64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`, `LOCAL_PROPERTIES` (client ID do AniList, links, PIX, email dos relatórios) e `PRIVATE_FILES_1..6` (dois pacotes tar.gz em base64, divididos por causa do limite de 48 KB por segredo: 1 a 3 com as imagens de `app/src/main/assets/secret` e `app/src/secret`, 4 a 6 com o áudio de `app/src/main/assets/secret`). Ao mudar um arquivo privado, gere as partes de novo e atualize os segredos (se passar de 6 partes, acrescente `P7` no workflow).

## Histórico de atividades (Annual Recap e histórico de episódios)

O AniList não tem estatística por ano. O app baixa as atividades de lista da conta (`ANIME_LIST` e `MANGA_LIST`) e guarda no aparelho, na tabela `list_activity`, separadas por conta (`domain/ActivityHistory.kt`, `data/repo/ActivitySync.kt`).

**Como baixa**
- Sempre a página 1 com um cursor de data (`createdAt_lesser`): a paginação por número do AniList para em cerca de 600 itens e diz que não há mais páginas.
- Primeiro as novidades desde a última vez, com uma semana de folga (o AniList junta atualizações seguidas na mesma atividade, então a faixa de episódios de uma atividade antiga pode crescer). Depois volta no tempo até passar de 1º de janeiro do ano pedido.
- Cada página é salva na hora; se a tela fechar no meio, continua de onde parou. A espera entre pedidos é a do `RateLimiter`.

**O que conta**
- "watched episode 5 - 7" conta 3 episódios; "read chapter 20" conta 1 capítulo.
- "completed" só soma os episódios que faltavam quando existe um progresso anterior da mesma obra e o total é conhecido (viu o 10 de uma obra de 12 e concluiu: soma 11 e 12).
- Reassistir e reler ("rewatched episode", "reread chapter") ficam separados da primeira vez.

**Limitações (nada disso é estimado ou preenchido)**
- Atividades apagadas pelo usuário somem do histórico.
- Quem desativa a criação de atividades de lista nas configurações do AniList não tem histórico desse período.
- O AniList junta atualizações seguidas da mesma obra numa atividade só (tempo configurável pelo usuário); o total de episódios continua certo, mas a data é a da primeira atualização do grupo.
- Conclusões sem progresso antes (importação de lista, marcar como concluído direto) não somam episódios. Exemplo real: uma conta criada com importação gera centenas de "completed" no mesmo dia.
- Mudanças de status sem progresso ("plans to watch", "dropped", "paused") não contam episódios.
- O histórico só existe a partir da criação da conta no AniList.

## Testar no emulador
O APK de **debug** tem um modo *Visitante* na tela de login: digite um usuário público do AniList para abrir a lista dele só para leitura, sem login. O release não tem isso.

## Estrutura

```
app/src/main/graphql/            schema + operações GraphQL
app/src/main/java/dev/viko/listaanimes/
  domain/                        modelos, regras de progresso, review, texto
  domain/score/                  sistemas de nota, letras, notas especiais
  data/api/                      cliente Apollo/OkHttp e limite de requisições
  data/auth/                     login OAuth e token no Keystore
  data/db/                       Room (entidades e DAOs)
  data/repo/                     repositórios e mapeamento da API
  data/sync/                     fila offline, workers, notificações
  data/settings/, data/backup/   DataStore e backup JSON
  ui/                            tema, componentes e telas
app/src/test/                    testes unitários
```

## Créditos
Dados do [AniList](https://anilist.co). O app não é afiliado ao AniList. Fontes IBM Plex Sans e IBM Plex Mono (SIL Open Font License 1.1).
