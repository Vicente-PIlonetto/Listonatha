export const REPO_URL = 'https://github.com/Vicente-PIlonetto/Listonatha'
export const DOWNLOAD_URL = `${REPO_URL}/releases/latest`

export type FeatureId = 'track' | 'scores' | 'schedule' | 'discover' | 'social' | 'yours'

export interface Feature {
  id: FeatureId
  icon: string
  /** Short name for the guide track and chips. */
  short: string
  title: string
  text: string
  shot: string
  alt: string
  /** Steps of the usage guide; text between *asterisks* is an app path or button. */
  howTo: string[]
}

export interface MoreItem {
  icon: string
  title: string
  text: string
}

export interface Strings {
  guide: { howTo: string; mimi: string }
  meta: { title: string; description: string }
  nav: { features: string; install: string; github: string; download: string }
  hero: {
    title: string
    subtitle: string
    download: string
    requirements: string
    howToInstall: string
  }
  phone: {
    label: string
    anime: string
    watching: string
    rate: string
    schedule: string
    week: string
    calendar: string
    today: string
    date: string
    available: (ep: number) => string
    inHours: (ep: number, h: number) => string
    tabs: [string, string, string, string, string]
    now: string
    notif: string
    saved: string
    tryIt: string
    completed: string
    onlyInApp: string
    scoreTitle: string
    view: string
    views: [string, string, string]
    month: string
    weekdays: string[]
    dayLine: (day: number, n: number) => string
    manga: string
    search: string
    season: string
    seeAll: string
    want: string
    inList: string
    wantSaved: string
    nextEp: string
    counts: string
    followers: string
    following: string
    early: string
    stats: [string, string, string, string]
    animeMean: string
    mangaMean: string
    seeStats: string
    about: string
    aboutText: string
    themeSaved: string
    back: string
    favorited: string
    favorite: string
    actions: [string, string, string, string]
  }
  features: Feature[]
  more: { title: string; items: MoreItem[] }
  install: { title: string; steps: string[]; after: string; safeTitle: string; safe: string[]; moreQuestions: string }
  qr: { title: string; text: string; ios: string; here: string; close: string }
  news: { title: string; lead: string; loading: string; error: string; beta: string; betaNote: string; all: string; versions: string; testerText: string; tester: string; testerSubject: string; testerBody: string }
  footer: {
    github: string
    license: string
    terms: string
    termsUrl: string
    disclaimer: string
  }
}

const pt: Strings = {
  guide: { howTo: 'Como usar', mimi: 'Mimi, a mascote do Listonatha' },
  meta: {
    title: 'Listonatha · sua lista do AniList no bolso',
    description:
      'App Android para o AniList: marque episódios num toque, dê notas do seu jeito, saiba o que sai hoje e acompanhe seus amigos. Grátis e de código aberto.',
  },
  nav: { features: 'Recursos', install: 'Instalar', github: 'GitHub', download: 'Baixar' },
  hero: {
    title: 'Sua lista do AniList, no bolso.',
    subtitle:
      'Marque episódios num toque, dê notas do seu jeito, saiba o que sai hoje e acompanhe seus amigos. Tudo que você muda aqui aparece no site, e vice-versa.',
    download: 'Baixar para Android',
    requirements: 'Grátis e de código aberto · Android 8 ou mais novo',
    howToInstall: 'Como instalar',
  },
  phone: {
    label: 'Demonstração do Listonatha: toque no +1, na nota e nas abas',
    anime: 'Anime',
    watching: 'Vendo',
    rate: 'Dar nota',
    schedule: 'Agenda',
    week: 'Semana',
    calendar: 'Calendário',
    today: 'Hoje',
    date: '15 dez',
    available: (ep) => `EP ${ep} disponível`,
    inHours: (ep, h) => `EP ${ep} em ${h} h`,
    tabs: ['Início', 'Agenda', 'Descobrir', 'Social', 'Você'],
    now: 'agora',
    notif: 'Saiu o EP 11 de Tsuihou Sareta Cheat Fuyo Majutsushi',
    saved: 'Nota salva',
    tryIt: 'Toque no +1, na nota ou na Agenda para testar.',
    completed: 'Completo! Que tal dar uma nota?',
    onlyInApp: 'Essa aba só no app',
    scoreTitle: 'Sua nota',
    view: 'Visualizar',
    views: ['Grade', 'Lista', 'Compacta'],
    month: 'Dezembro 2026',
    weekdays: ['D', 'S', 'T', 'Q', 'Q', 'S', 'S'],
    dayLine: (d, n) => `${d} de dezembro · ${n} episódios`,
    manga: 'Mangá',
    search: 'Buscar',
    season: 'Esta temporada · Inverno 2027',
    seeAll: 'ver tudo',
    want: 'Quero ver',
    inList: 'Na lista',
    wantSaved: 'Adicionado a Quero ver',
    nextEp: 'EP 1 em 31 d',
    counts: '513 animes · 27 mangás',
    followers: 'seguidores',
    following: 'seguindo',
    early: 'Early adopter',
    stats: ['Dias assistidos', 'Episódios', 'Capítulos', 'Volumes'],
    animeMean: 'Média anime',
    mangaMean: 'Média mangá',
    seeStats: 'Ver estatísticas',
    about: 'Sobre mim',
    aboutText: 'Nothing much too say in here. Just that I wish you would try my app!',
    themeSaved: 'Cor de destaque trocada',
    back: 'Voltar',
    favorited: 'Nos favoritos',
    favorite: 'Favoritar',
    actions: ['Nota', 'Editar', 'Resenha', 'Fórum'],
  },
  features: [
    {
      id: 'track',
      icon: 'acompanhar',
      short: 'Acompanhar',
      title: 'Acompanhe sem esforço',
      text: 'O +1 marca o próximo episódio ou capítulo. O Início separa o que você está vendo, quer ver, revendo e pausou, e avisa quando tem episódio novo esperando. Segurando o dedo numa capa, você muda o status ou dá nota sem abrir nada. Na lista, filtre por tags e gêneros, incluindo ou deixando de fora.',
      shot: 'pt/inicio',
      alt: 'Tela inicial com as capas do que está sendo visto',
      howTo: [
        'Toque em *+1* na capa para marcar o próximo episódio ou capítulo.',
        'Segure o dedo numa capa para mudar o status ou dar nota sem abrir a obra.',
        'Escolha a ordem das categorias em *Configurações > Listas e títulos > Ordem das categorias*.',
        'Veja tudo que marcou, dia por dia, em *Você > Histórico*.',
      ],
    },
    {
      id: 'scores',
      icon: 'notas',
      short: 'Notas',
      title: 'Notas do seu jeito',
      text: 'Letras de F a A++, 5 estrelas, carinhas coloridas, de 0 a 10 ou de 0 a 100. E as notas especiais, de S até SSS+++, para aquela obra que merece mais que a nota máxima. Dá para mostrar duas escalas lado a lado.',
      shot: 'pt/detalhe',
      alt: 'Página de uma obra com progresso, nota e informações',
      howTo: [
        'Escolha o sistema em *Configurações > Sistemas de nota*.',
        'Com letras, as notas especiais (de S a SSS+++) aparecem no seletor de nota.',
        'Escolha também uma segunda escala para ver as duas lado a lado.',
      ],
    },
    {
      id: 'schedule',
      icon: 'agenda',
      short: 'Agenda',
      title: 'Nunca perca um episódio',
      text: 'A semana dia a dia e o calendário do mês, com a capa de cada dia. Veja só a sua lista ou tudo que está em lançamento, e receba um aviso quando sair episódio novo.',
      shot: 'pt/agenda',
      alt: 'Agenda da semana com os horários de cada episódio',
      howTo: [
        'Na aba *Agenda*, use *Semana* para ver dia a dia ou *Calendário* para o mês.',
        'Alterne entre *Minha lista* e *Todos em lançamento*.',
        'Ligue os avisos de episódio novo em *Configurações > Notificações*.',
      ],
    },
    {
      id: 'discover',
      icon: 'descobrir',
      short: 'Descobrir',
      title: 'Ache o próximo favorito',
      text: 'Em alta, temporada atual e a próxima, recomendações a partir das suas melhores notas, filtros por gênero e por nichos como isekai e iyashikei, e um botão de sortear para quando bater a dúvida. Cada obra mostra onde assistir.',
      shot: 'pt/descobrir',
      alt: 'Tela Descobrir com obras em alta e filtros',
      howTo: [
        'Na aba *Descobrir*, veja o que está *Em alta* e as temporadas.',
        'Filtre por gênero ou nicho, ou toque em *Sortear* quando bater a dúvida.',
        'Marque seus serviços em *Configurações > Meus serviços de streaming* para eles aparecerem primeiro em *Onde assistir*.',
      ],
    },
    {
      id: 'social',
      icon: 'social',
      short: 'Social',
      title: 'Junto com os amigos',
      text: 'Veja o que seus amigos estão vendo, curta, responda e publique com imagens. Converse em particular, mande uma obra para alguém e crie tópicos no fórum do AniList. Postagens em outro idioma podem ser traduzidas no próprio celular.',
      shot: 'pt/social',
      alt: 'Feed de atividades dos amigos',
      howTo: [
        'Na aba *Social*, curta, responda e publique.',
        'Em *Social > Conversas*, fale em particular com quem quiser.',
        'Abra o perfil de alguém para ver a lista completa, com as notas no formato da pessoa.',
        'Na página de uma obra, veja quem você segue que também está nela.',
      ],
    },
    {
      id: 'yours',
      icon: 'personalizar',
      short: 'Do seu jeito',
      title: 'Do seu jeito',
      text: 'Tema claro, escuro ou preto, cor de destaque e um ícone que combina. Escolha também o estilo: Vytra, com blocos e brilho, minimalista ou colorido. No perfil: banner, cores especiais, bio, personagens favoritos e conquistas, com uma platina para quem completar todas. E a Mimi, a mascote, aparece de vez em quando pelas telas.',
      shot: 'pt/voce',
      alt: 'Perfil com estatísticas e o texto "Sobre mim"',
      howTo: [
        'Mude tema, cor e ícone em *Você > Personalizar*.',
        'Veja seus números em *Você > Ver estatísticas*.',
        'Toque na Mimi para ver o que acontece.',
      ],
    },
  ],
  more: {
    title: 'E mais',
    items: [
      { icon: 'offline', title: 'Funciona sem internet', text: 'O que você muda offline vai para o AniList quando a rede volta, na ordem certa.' },
      { icon: 'historico', title: 'Histórico completo', text: 'Episódios e capítulos dia por dia, desde o começo da sua conta no AniList.' },
      { icon: 'contas', title: 'Várias contas', text: 'Troque de conta sem misturar nada entre elas.' },
      { icon: 'atualizacao', title: 'Sempre atualizado', text: 'O app avisa da versão nova, confere a assinatura e se atualiza.' },
      { icon: 'estatisticas', title: 'Seus números', text: 'Dias assistidos, notas, gêneros e tags. Toque num número para ver as obras por trás dele.' },
      { icon: 'idiomas', title: 'Em 9 idiomas', text: 'Sinopses traduzidas no próprio celular, sem mandar o texto para fora.' },
    ],
  },
  news: {
    title: 'O que há de novo',
    lead: 'Os destaques de cada versão, direto das notas do GitHub.',
    loading: 'Buscando as versões…',
    error: 'Não deu para buscar as versões agora. Elas estão no GitHub.',
    beta: 'em teste',
    betaNote: 'Versão beta, só para quem tem o selo de tester.',
    all: 'Todas as novidades',
    versions: 'Versões',
    testerText: 'Quer testar as novidades antes de todo mundo e ajudar a achar bugs?',
    tester: 'Quero ser tester',
    testerSubject: 'Quero ser tester do Listonatha',
    testerBody: 'Quero testar as versões beta do Listonatha.',
  },
  install: {
    title: 'Instalar em três passos',
    steps: [
      'Baixe o Listonatha.apk na página de versões.',
      'Abra o arquivo no celular. Se o Android pedir, permita instalar apps desconhecidos pelo navegador ou gerenciador de arquivos.',
      'Abra o Listonatha e toque em Entrar com AniList.',
    ],
    after: 'Depois disso, o próprio app avisa quando sai versão nova e se atualiza sem perder nada.',
    safeTitle: 'É seguro?',
    safe: [
      'O login é feito na página do próprio AniList. O app nunca vê sua senha.',
      'O código é aberto: qualquer pessoa pode ler o que o app faz no GitHub.',
      'O aviso de "app desconhecido" aparece para todo app fora da Play Store. Ele só não está lá por ser um projeto pessoal e gratuito.',
      'Cada versão tem uma impressão digital (SHA-256) para você conferir que o arquivo é o original.',
    ],
    moreQuestions: 'Mais dúvidas',
  },
  qr: {
    title: 'Baixe no celular',
    text: 'Aponte a câmera do seu Android para o código. Ele abre a página de download da versão mais recente.',
    ios: 'O Listonatha é só para Android por enquanto.',
    here: 'Baixar neste computador mesmo',
    close: 'Fechar',
  },
  footer: {
    github: 'Código no GitHub',
    license: 'Licença GPL-3.0',
    terms: 'Termos de uso',
    termsUrl: `${REPO_URL}/blob/main/docs/legal/TERMOS.md`,
    disclaimer: 'Projeto pessoal, sem ligação oficial com o AniList.',
  },
}

const en: Strings = {
  guide: { howTo: 'How to use', mimi: 'Mimi, the Listonatha mascot' },
  meta: {
    title: 'Listonatha · your AniList list in your pocket',
    description:
      'Android app for AniList: log episodes with one tap, score titles your way, see what airs today and keep up with your friends. Free and open source.',
  },
  nav: { features: 'Features', install: 'Install', github: 'GitHub', download: 'Download' },
  hero: {
    title: 'Your AniList list, in your pocket.',
    subtitle:
      'Log episodes with one tap, score titles your way, see what airs today and keep up with your friends. Everything you change here shows up on the website, and the other way around.',
    download: 'Download for Android',
    requirements: 'Free and open source · Android 8 or newer',
    howToInstall: 'How to install',
  },
  phone: {
    label: 'Listonatha demo: tap +1, the score and the tabs',
    anime: 'Anime',
    watching: 'Watching',
    rate: 'Rate',
    schedule: 'Schedule',
    week: 'Week',
    calendar: 'Calendar',
    today: 'Today',
    date: '15 Dec',
    available: (ep) => `EP ${ep} available`,
    inHours: (ep, h) => `EP ${ep} in ${h} h`,
    tabs: ['Home', 'Schedule', 'Discover', 'Social', 'You'],
    now: 'now',
    notif: 'EP 11 of Tsuihou Sareta Cheat Fuyo Majutsushi is out',
    saved: 'Score saved',
    tryIt: 'Tap +1, a score or Schedule to try it.',
    completed: 'Completed! How about a score?',
    onlyInApp: 'That tab is in the app',
    scoreTitle: 'Your score',
    view: 'View',
    views: ['Grid', 'List', 'Compact'],
    month: 'December 2026',
    weekdays: ['S', 'M', 'T', 'W', 'T', 'F', 'S'],
    dayLine: (d, n) => `December ${d} · ${n} episodes`,
    manga: 'Manga',
    search: 'Search',
    season: 'This season · Winter 2027',
    seeAll: 'see all',
    want: 'Plan to watch',
    inList: 'In your list',
    wantSaved: 'Added to Plan to watch',
    nextEp: 'EP 1 in 31 d',
    counts: '513 anime · 27 manga',
    followers: 'followers',
    following: 'following',
    early: 'Early adopter',
    stats: ['Days watched', 'Episodes', 'Chapters', 'Volumes'],
    animeMean: 'Anime mean',
    mangaMean: 'Manga mean',
    seeStats: 'See statistics',
    about: 'About me',
    aboutText: 'Nothing much too say in here. Just that I wish you would try my app!',
    themeSaved: 'Accent color changed',
    back: 'Back',
    favorited: 'In favorites',
    favorite: 'Favorite',
    actions: ['Score', 'Edit', 'Review', 'Forum'],
  },
  features: [
    {
      id: 'track',
      icon: 'acompanhar',
      short: 'Tracking',
      title: 'One-tap tracking',
      text: 'The +1 button logs the next episode or chapter. Home groups titles by Watching, Planning, Rewatching and Paused, and highlights new episodes. Long-press any cover to change its status or score without opening it. Filter your list by tags and genres, including or leaving them out.',
      shot: 'en/inicio',
      alt: 'Home screen with covers of what is being watched',
      howTo: [
        'Tap *+1* on a cover to log the next episode or chapter.',
        'Long-press a cover to change its status or score without opening it.',
        'Choose the group order in *Settings > Lists and titles > Category order*.',
        'See everything you logged, day by day, in *You > History*.',
      ],
    },
    {
      id: 'scores',
      icon: 'notas',
      short: 'Scores',
      title: 'Scores your way',
      text: 'Letter grades from F to A++, 5 stars, colored faces, 0–10 or 0–100. Plus special grades from S to SSS+++ for titles that deserve more than the maximum. Two scales can be shown side by side.',
      shot: 'en/detalhe',
      alt: 'Title page with progress, score and details',
      howTo: [
        'Pick a system in *Settings > Score systems*.',
        'With letter grades, the special grades (S to SSS+++) show up in the score picker.',
        'Pick a second scale too, to see both side by side.',
      ],
    },
    {
      id: 'schedule',
      icon: 'agenda',
      short: 'Schedule',
      title: 'Airing schedule',
      text: 'The week day by day and a monthly calendar with a cover on each day, for your list or for everything airing, with optional new-episode notifications.',
      shot: 'en/agenda',
      alt: 'Weekly schedule with airing times',
      howTo: [
        'In the *Schedule* tab, use *Week* for day by day or *Calendar* for the month.',
        'Switch between *My list* and *All airing*.',
        'Turn on new-episode alerts in *Settings > Notifications*.',
      ],
    },
    {
      id: 'discover',
      icon: 'descobrir',
      short: 'Discover',
      title: 'Discover',
      text: 'Trending, this season and next, recommendations based on your highest scores, genre and tag filters like isekai and iyashikei, and a random pick for when you can’t decide. Each title shows where to watch.',
      shot: 'en/descobrir',
      alt: 'Discover screen with trending titles and filters',
      howTo: [
        'In the *Discover* tab, see what is *Trending* and the seasons.',
        'Filter by genre or tag, or tap *Random pick* when you can’t decide.',
        'Mark yours in *Settings > My streaming services* so they come first under *Where to watch*.',
      ],
    },
    {
      id: 'social',
      icon: 'social',
      short: 'Social',
      title: 'Social',
      text: 'Friends’ activity with likes, replies and posts with images. Talk in private, send a title to someone and create threads on the AniList forum. Posts in another language can be translated on the phone itself.',
      shot: 'en/social',
      alt: 'Friends activity feed',
      howTo: [
        'In the *Social* tab, like, reply and post.',
        'In *Social > Chats*, talk to someone in private.',
        'Open anyone’s profile to see their full list in their own score format.',
        'On a title page, see which people you follow also have it.',
      ],
    },
    {
      id: 'yours',
      icon: 'personalizar',
      short: 'Your way',
      title: 'Customization',
      text: 'Light, dark or black theme, accent color and a matching icon. Pick a style too: Vytra, with tiles and a glow, minimalist or colorful. Profile banner, special colors, bio, favorite characters and achievements, with a platinum badge for completing them all. And Mimi, the mascot, shows up around the app now and then.',
      shot: 'en/voce',
      alt: 'Profile with statistics and favorites',
      howTo: [
        'Change theme, color and icon in *You > Customize*.',
        'See your numbers in *You > See statistics*.',
        'Tap Mimi and see what happens.',
      ],
    },
  ],
  more: {
    title: 'And more',
    items: [
      { icon: 'offline', title: 'Works offline', text: 'Changes made without a connection reach AniList, in order, once you are back online.' },
      { icon: 'historico', title: 'Full history', text: 'Episodes and chapters day by day, back to the start of your AniList account.' },
      { icon: 'contas', title: 'Several accounts', text: 'Switch accounts without anything leaking between them.' },
      { icon: 'atualizacao', title: 'Always up to date', text: 'The app tells you about new versions, checks the signature and updates itself.' },
      { icon: 'estatisticas', title: 'Your numbers', text: 'Days watched, scores, genres and tags. Tap a number to see the titles behind it.' },
      { icon: 'idiomas', title: '9 languages', text: 'Synopses translated on the device, without sending the text anywhere.' },
    ],
  },
  news: {
    title: "What's new",
    lead: "Each version's highlights, straight from the GitHub notes.",
    loading: 'Fetching versions…',
    error: 'Could not fetch the versions right now. They are on GitHub.',
    beta: 'in testing',
    betaNote: 'Beta build, only for accounts with the tester badge.',
    all: 'Everything that changed',
    versions: 'Versions',
    testerText: 'Want to try new features before everyone else and help find bugs?',
    tester: 'I want to be a tester',
    testerSubject: 'I want to be a Listonatha tester',
    testerBody: 'I would like to test the Listonatha beta versions.',
  },
  install: {
    title: 'Install in three steps',
    steps: [
      'Download Listonatha.apk from the releases page.',
      'Open the file on your phone. If Android asks, allow installing unknown apps for your browser or file manager.',
      'Open Listonatha and tap Sign in with AniList.',
    ],
    after: 'After that, the app tells you when a new version is out and updates itself without losing anything.',
    safeTitle: 'Is it safe?',
    safe: [
      'You sign in on AniList’s own page. The app never sees your password.',
      'The code is open: anyone can read what the app does on GitHub.',
      'The "unknown app" warning shows for every app outside the Play Store. It is not there only because it is a free, personal project.',
      'Every version has a fingerprint (SHA-256) so you can check the file is the original.',
    ],
    moreQuestions: 'More questions',
  },
  qr: {
    title: 'Get it on your phone',
    text: 'Point your Android camera at the code. It opens the download page of the latest version.',
    ios: 'Listonatha is Android only for now.',
    here: 'Download on this computer anyway',
    close: 'Close',
  },
  footer: {
    github: 'Code on GitHub',
    license: 'GPL-3.0 license',
    terms: 'Terms of use',
    termsUrl: `${REPO_URL}/blob/main/docs/legal/TERMS.md`,
    disclaimer: 'A personal project, not affiliated with AniList.',
  },
}

export const strings: Record<'pt' | 'en', Strings> = { pt, en }
