import { REPO_URL } from './strings'

export interface StorageRow {
  key: string
  where: string
  what: string
  until: string
}

export interface LegalSection {
  title: string
  paragraphs: string[]
}

export interface FaqItem {
  q: string
  /** Paragraphs; *text* marks an app path. */
  a: string[]
  link?: { label: string; href: string }
}

export interface PageStrings {
  nav: {
    supporters: string
    changes: string
    faq: string
    home: string
    guide: string
    install: string
    about: string
    cookies: string
    terms: string
    menu: string
    close: string
    skip: string
  }
  footer: { product: string; project: string; legal: string; appTerms: string; issues: string; feedback: string }
  notice: { text: string; short: string; more: string; ok: string }
  updated: string
  about: { title: string; lead: string; sections: LegalSection[]; author: { role: string; photoAlt: string; github: string } }
  cookies: { title: string; lead: string; table: { key: string; where: string; what: string; until: string }; rows: StorageRow[]; sections: LegalSection[] }
  terms: { title: string; lead: string; sections: LegalSection[] }
  notFound: { title: string; text: string; home: string; guide: string }
  guideIndex: string
  faq: { title: string; items: FaqItem[] }
  changes: { title: string; lead: string; loading: string; error: string; latest: string; beta: string; onGithub: string; feedback: string }
  supporters: {
    title: string
    lead: string
    supportersTitle: string
    supportersText: string
    empty: string
    poke: string
    ichigo: string
    earlyTitle: string
    earlyText: string
    loading: string
    error: string
    howTitle: string
    how: string
    perks: string
    pixLabel: string
    copy: string
    copied: string
    key: string
    after: string
  }
  verify: { title: string; text: string; label: string; unknown: string; computer: string; app: string }
  meta: { supporters: string; about: string; cookies: string; terms: string; changes: string; notFound: string }
  keysHint: string
}

export const ISSUES_URL = `${REPO_URL}/issues`
export const PIX_CODE = '00020126580014br.gov.bcb.pix0136274972f2-15d1-406e-b968-a072d0b6fbaf5204000053039865802BR5917Vicente Pilonetto6009Concordia62070503***630408C6'
export const PIX_KEY = '274972f2-15d1-406e-b968-a072d0b6fbaf'
export const SUPPORTER_FORM_URL = 'https://forms.gle/LNLL8Te9pQR85Nby9'
export const FEEDBACK_URL = 'https://forms.gle/ZzUGQDPEDN75rBNh7'
export const APP_TERMS_PT = `${REPO_URL}/blob/main/docs/legal/TERMOS.md`
export const APP_TERMS_EN = `${REPO_URL}/blob/main/docs/legal/TERMS.md`

const pt: PageStrings = {
  nav: {
    supporters: 'Apoiadores',
    changes: 'Novidades',
    faq: 'Dúvidas',
    home: 'Início',
    guide: 'Guia',
    install: 'Instalar',
    about: 'Sobre nós',
    cookies: 'Cookies',
    terms: 'Termos',
    menu: 'Abrir menu',
    close: 'Fechar menu',
    skip: 'Pular para o conteúdo',
  },
  footer: { product: 'App', project: 'Projeto', legal: 'Legal', appTerms: 'Termos do app', issues: 'Issues no GitHub', feedback: 'Sugestões e erros' },
  notice: {
    text: 'Este site não usa cookies. Ele só guarda no seu navegador que você já viu este aviso.',
    short: 'Sem cookies por aqui.',
    more: 'Saiba mais',
    ok: 'Entendi',
  },
  updated: 'Atualizado em 16 de dezembro de 2026',
  about: {
    title: 'Sobre nós',
    lead: 'O Listonatha é um app Android para o AniList, o site onde muita gente organiza os animes que assiste e os mangás que lê.',
    sections: [
      {
        title: 'Como começou',
        paragraphs: [
          'Ele nasceu como projeto pessoal. O AniList funciona bem para organizar a lista, mas no celular a rotina precisava ser mais rápida: abrir o app, marcar o episódio que acabou de ver e seguir com o dia.',
          'Hoje ele é usado por mim e por alguns amigos, cada um com a própria conta do AniList. Tudo que você muda no app aparece no site, e vice-versa.',
        ],
      },
      {
        title: 'Como ele é feito',
        paragraphs: [
          'É gratuito, sem anúncios e de código aberto, sob a licença GPL-3.0. O código está no GitHub para quem quiser ler, compilar ou sugerir mudanças.',
          'Não está na Play Store. As versões saem como APK na página de versões do projeto, e o próprio app avisa quando tem versão nova.',
        ],
      },
      {
        title: 'Quem faz',
        paragraphs: ['Feito por Vicente Pilonetto, com as sugestões de quem usa. A Mimi, a mascote, veio junto no caminho.'],
      },
      {
        title: 'Fale com a gente',
        paragraphs: ['Achou um problema ou tem uma ideia? Conte pelo formulário de sugestões e erros, ou abra uma issue no GitHub. Se quiser apoiar o projeto, qualquer valor pelo Pix ajuda.'],
      },
    ],
    author: { role: 'Quem faz o Listonatha', photoAlt: 'Foto de Vicente Pilonetto', github: 'Ver perfil no GitHub' },
  },
  cookies: {
    title: 'Cookies e armazenamento',
    lead: 'Este site não usa cookies. Não tem anúncios, rastreamento nem ferramentas de análise.',
    table: { key: 'Nome', where: 'Onde fica', what: 'Para que serve', until: 'Até quando' },
    rows: [
      { key: 'listonatha-site-notice', where: 'localStorage', what: 'Lembrar que você já fechou o aviso sobre cookies.', until: 'Até você limpar os dados do site.' },
      { key: 'listonatha-site-release', where: 'sessionStorage', what: 'Guardar as versões do app, para não perguntar ao GitHub a cada página.', until: 'Até fechar a aba.' },
      { key: 'listonatha-site-selos', where: 'sessionStorage', what: 'Guardar a lista de apoiadores, que vem do GitHub.', until: 'Até fechar a aba.' },
    ],
    sections: [
      {
        title: 'O que é guardado',
        paragraphs: ['Só o que está na tabela acima, no próprio navegador. Nada disso é enviado para nós, e nenhum desses dados identifica você.'],
      },
      {
        title: 'Serviços de terceiros',
        paragraphs: [
          'Para mostrar as versões e a lista de apoiadores, o navegador consulta o GitHub. O download do APK também é feito pelo GitHub. Nessas duas situações, o GitHub recebe a requisição como recebe qualquer acesso, e vale a política de privacidade dele.',
          'O formulário de sugestões e erros é do Google Forms. Ele só abre se você clicar no link, e lá vale a política de privacidade do Google.',
          'Fontes e imagens são servidas pelo próprio site.',
        ],
      },
      {
        title: 'Como apagar',
        paragraphs: ['Limpe os dados deste site nas configurações do seu navegador. O site continua funcionando normalmente; este aviso só aparece de novo.'],
      },
      {
        title: 'E o app?',
        paragraphs: ['O app Listonatha tem os próprios termos de uso, que explicam o que ele guarda no celular e o que envia para o AniList.'],
      },
    ],
  },
  terms: {
    title: 'Termos de uso do site',
    lead: 'Este site apresenta o app Listonatha e explica como instalar e usar. Ao navegar por ele, você concorda com estes termos.',
    sections: [
      {
        title: 'O app',
        paragraphs: [
          'O Listonatha é distribuído pela página de versões no GitHub, sob a licença GPL-3.0. Como diz a licença, ele é oferecido como está, sem garantia de qualquer tipo.',
          'O uso do app segue os termos de uso do app e os termos do AniList, já que sua lista fica na sua conta de lá.',
        ],
      },
      {
        title: 'Marcas e imagens',
        paragraphs: [
          'O Listonatha é um projeto pessoal, sem ligação oficial com o AniList. AniList é marca de seus donos.',
          'As capas de anime e mangá que aparecem nas imagens pertencem aos seus detentores de direitos e estão aqui só para mostrar como o app funciona.',
        ],
      },
      {
        title: 'Privacidade',
        paragraphs: ['O site não usa cookies e não coleta dados pessoais. Os detalhes estão na página de cookies e armazenamento.'],
      },
      {
        title: 'Mudanças',
        paragraphs: ['Estes termos podem mudar quando o site ou o app mudarem. A data no topo da página mostra a última atualização.'],
      },
      {
        title: 'Contato',
        paragraphs: ['Dúvidas sobre estes termos podem ser enviadas pelo formulário de sugestões e erros ou como issue no GitHub do projeto.'],
      },
    ],
  },
  notFound: {
    title: 'Página não encontrada',
    text: 'A Mimi procurou por toda parte e não achou essa página. Talvez o endereço tenha mudado ou esteja digitado errado.',
    home: 'Voltar ao início',
    guide: 'Ver o guia',
  },
  guideIndex: 'Ir para uma parte do guia',
  faq: {
    title: 'Dúvidas frequentes',
    items: [
      { q: 'Preciso de conta?', a: ['Sim, uma conta do AniList, que é gratuita. Sua lista fica lá.'] },
      { q: 'Minha senha passa pelo app?', a: ['Não. O login acontece na página do próprio AniList, e o app recebe só uma autorização, guardada de forma cifrada no celular.'] },
      {
        q: 'O Android avisou que o app é desconhecido. É seguro?',
        a: [
          'O Android mostra esse aviso para qualquer app instalado de fora da Play Store. O Listonatha é de código aberto: todo o código está no GitHub.',
          'Cada versão traz um código SHA-256 para você conferir se o arquivo baixado é o original (veja em Como instalar). O próprio app faz essa conferência antes de instalar uma atualização.',
        ],
      },
      { q: 'Como atualizo?', a: ['O app avisa quando sai versão nova e instala por cima, sem perder sua lista, notas e configurações. Também dá para procurar em *Configurações > Sobre > Procurar atualização*.'] },
      {
        q: 'Perco alguma coisa se desinstalar?',
        a: ['Sua lista fica no AniList, então ela volta quando você entra de novo. As notas especiais e as imagens escolhidas da galeria ficam só no celular: salve um backup antes em *Configurações > Backup*.'],
      },
      { q: 'Posso usar mais de uma conta?', a: ['Pode. Em *Configurações > Contas* você troca entre elas. O que só existe no celular (notas especiais, rascunhos, alterações ainda não enviadas) fica separado por conta.'] },
      { q: 'Os avisos de episódio estão atrasando.', a: ['Em celulares Xiaomi e Redmi, a economia de bateria pode segurar os avisos. Deixe o Listonatha em *Sem restrições* nas configurações de bateria do app.'] },
      { q: 'Por que não está na Play Store?', a: ['É um projeto pessoal e gratuito. A instalação é pelo arquivo, como descrito acima.'] },
      {
        q: 'Achei um erro ou tenho uma ideia.',
        a: ['Conte pelo formulário, que não precisa de conta. Se você usa GitHub, também pode abrir uma issue.'],
        link: { label: 'Abrir o formulário de sugestões e erros', href: FEEDBACK_URL },
      },
    ],
  },
  changes: {
    title: 'Novidades',
    lead: 'O que mudou em cada versão do app. As notas vêm da página de versões do GitHub.',
    loading: 'Carregando as versões…',
    error: 'Não deu para carregar as versões agora. Elas estão na página de versões do GitHub.',
    latest: 'Mais recente',
    beta: 'Em teste · só para testers',
    onGithub: 'Ver no GitHub',
    feedback: 'Achou um erro ou tem uma ideia? Conte pelo formulário de sugestões.',
  },
  supporters: {
    title: 'Apoiadores',
    lead: 'O Listonatha é gratuito, sem anúncios e de código aberto. Estas pessoas ajudam a mantê-lo assim. Obrigado!',
    supportersTitle: 'Quem apoia',
    supportersText: 'Quem contribuiu pelo Pix.',
    empty: 'Ainda não tem ninguém aqui. Que tal ser a primeira pessoa?',
    poke: 'Esta é a Poke, a gata do Thigasbm, nosso apoiador nº 1. Ela ganhou uma abertura própria no app, e o Thigasbm decidiu liberar o tema dela para todo mundo.',
    ichigo: 'Este é o Ichigo, do tema Bleach, que veio com o clips1806, nosso apoiador nº 2. A abertura Shikai, o carregamento da Pernida e o ícone da Orihime estão liberados para todo mundo.',
    earlyTitle: 'Early adopters',
    earlyText: 'Quem usou o app desde o começo e ajudou a testar cada versão.',
    loading: 'Carregando a lista…',
    error: 'Não deu para carregar a lista agora. Tente de novo mais tarde.',
    howTitle: 'Como apoiar',
    how: 'Qualquer valor pelo Pix ajuda. No app, também fica em *Configurações > Sobre > Apoiar o projeto (Pix)*.',
    perks: 'Como agradecimento, quem apoia ganha o selo de apoiador no perfil, a Mimi colorida como ícone do app e a abertura completa.',
    pixLabel: 'Pix copia e cola',
    copy: 'Copiar código Pix',
    copied: 'Copiado!',
    key: 'Chave aleatória',
    after: 'Depois de apoiar, mande seu nome de usuário do AniList pelo formulário de apoiadores para entrar na lista e ganhar o selo.',
  },
  verify: {
    title: 'Conferir o arquivo (opcional)',
    text: 'Para ter certeza de que o APK baixado é o original, compare o código SHA-256 dele com o desta versão.',
    label: 'SHA-256 da v',
    unknown: 'O código aparece aqui quando o site consegue falar com o GitHub. Ele também está no fim das notas de cada versão.',
    computer: 'No computador, rode um destes comandos na pasta do arquivo:',
    app: 'Atualizando pelo próprio app, essa conferência é feita sozinha.',
  },
  meta: {
    supporters: 'As pessoas que apoiam o Listonatha, e como apoiar pelo Pix.',
    about: 'Quem faz o Listonatha, por que ele existe e como falar com o projeto.',
    cookies: 'O site do Listonatha não usa cookies. Veja o que fica guardado no seu navegador.',
    terms: 'Termos de uso do site do Listonatha.',
    changes: 'O que mudou em cada versão do Listonatha.',
    notFound: 'Página não encontrada.',
  },
  keysHint: 'Dica: use as setas do teclado para ir de uma parte para outra.',
}

const en: PageStrings = {
  nav: {
    supporters: 'Supporters',
    changes: "What's new",
    faq: 'FAQ',
    home: 'Home',
    guide: 'Guide',
    install: 'Install',
    about: 'About us',
    cookies: 'Cookies',
    terms: 'Terms',
    menu: 'Open menu',
    close: 'Close menu',
    skip: 'Skip to content',
  },
  footer: { product: 'App', project: 'Project', legal: 'Legal', appTerms: 'App terms', issues: 'GitHub issues', feedback: 'Suggestions and bugs' },
  notice: {
    text: 'This site does not use cookies. It only stores in your browser that you have seen this notice.',
    short: 'No cookies here.',
    more: 'Learn more',
    ok: 'Got it',
  },
  updated: 'Updated on December 16, 2026',
  about: {
    title: 'About us',
    lead: 'Listonatha is an Android app for AniList, the site where many people keep track of the anime they watch and the manga they read.',
    sections: [
      {
        title: 'How it started',
        paragraphs: [
          'It started as a personal project. AniList works well for organizing a list, but on a phone the daily routine needed to be faster: open the app, log the episode you just watched, get on with your day.',
          'Today it is used by me and a few friends, each with their own AniList account. Everything you change in the app shows up on the website, and the other way around.',
        ],
      },
      {
        title: 'How it is made',
        paragraphs: [
          'It is free, has no ads and is open source under the GPL-3.0 license. The code is on GitHub for anyone who wants to read it, build it or suggest changes.',
          'It is not on the Play Store. Releases come out as APKs on the project’s releases page, and the app itself tells you when a new version is out.',
        ],
      },
      {
        title: 'Who makes it',
        paragraphs: ['Made by Vicente Pilonetto, with suggestions from the people who use it. Mimi, the mascot, joined along the way.'],
      },
      {
        title: 'Get in touch',
        paragraphs: ['Found a problem or have an idea? Tell us through the suggestions and bugs form, or open an issue on GitHub. If you want to support the project, any amount via Pix helps.'],
      },
    ],
    author: { role: 'The person behind Listonatha', photoAlt: 'Photo of Vicente Pilonetto', github: 'View GitHub profile' },
  },
  cookies: {
    title: 'Cookies and storage',
    lead: 'This site does not use cookies. It has no ads, no tracking and no analytics tools.',
    table: { key: 'Name', where: 'Where', what: 'What it is for', until: 'Kept until' },
    rows: [
      { key: 'listonatha-site-notice', where: 'localStorage', what: 'Remember that you closed the cookie notice.', until: 'You clear the site data.' },
      { key: 'listonatha-site-release', where: 'sessionStorage', what: 'Keep the app versions, so GitHub is not asked on every page.', until: 'You close the tab.' },
      { key: 'listonatha-site-selos', where: 'sessionStorage', what: 'Keep the supporters list, which comes from GitHub.', until: 'You close the tab.' },
    ],
    sections: [
      {
        title: 'What is stored',
        paragraphs: ['Only what is in the table above, in your own browser. None of it is sent to us, and none of it identifies you.'],
      },
      {
        title: 'Third-party services',
        paragraphs: [
          'To show the versions and the supporters list, your browser asks GitHub. The APK download also comes from GitHub. In both cases GitHub receives the request like any other visit, and its privacy policy applies.',
          'The suggestions and bugs form is a Google Form. It only opens if you click the link, and Google’s privacy policy applies there.',
          'Fonts and images are served by this site itself.',
        ],
      },
      {
        title: 'How to delete it',
        paragraphs: ['Clear this site’s data in your browser settings. The site keeps working; this notice just shows up again.'],
      },
      {
        title: 'What about the app?',
        paragraphs: ['The Listonatha app has its own terms of use, which explain what it keeps on your phone and what it sends to AniList.'],
      },
    ],
  },
  terms: {
    title: 'Website terms of use',
    lead: 'This site presents the Listonatha app and explains how to install and use it. By browsing it, you agree to these terms.',
    sections: [
      {
        title: 'The app',
        paragraphs: [
          'Listonatha is distributed on its GitHub releases page under the GPL-3.0 license. As the license says, it is provided as is, without warranty of any kind.',
          'Using the app is covered by the app’s terms of use and by AniList’s terms, since your list lives in your account there.',
        ],
      },
      {
        title: 'Trademarks and images',
        paragraphs: [
          'Listonatha is a personal project, not affiliated with AniList. AniList is a trademark of its owners.',
          'The anime and manga covers shown in the images belong to their rights holders and appear here only to show how the app works.',
        ],
      },
      {
        title: 'Privacy',
        paragraphs: ['This site does not use cookies and does not collect personal data. The details are on the cookies and storage page.'],
      },
      {
        title: 'Changes',
        paragraphs: ['These terms may change when the site or the app changes. The date at the top of the page shows the last update.'],
      },
      {
        title: 'Contact',
        paragraphs: ['Questions about these terms can be sent through the suggestions and bugs form or as an issue on the project’s GitHub.'],
      },
    ],
  },
  notFound: {
    title: 'Page not found',
    text: 'Mimi looked everywhere and couldn’t find this page. Maybe the address changed or has a typo.',
    home: 'Back to home',
    guide: 'See the guide',
  },
  guideIndex: 'Jump to a part of the guide',
  faq: {
    title: 'Questions',
    items: [
      { q: 'Do I need an account?', a: ['Yes, an AniList account, which is free. Your list lives there.'] },
      { q: 'Does my password go through the app?', a: ['No. You sign in on AniList’s own page, and the app only gets an authorization, stored encrypted on your phone.'] },
      {
        q: 'Android said the app is unknown. Is it safe?',
        a: [
          'Android shows that warning for any app installed from outside the Play Store. Listonatha is open source: all the code is on GitHub.',
          'Every version comes with a SHA-256 code so you can check that the file you downloaded is the original (see How to install). The app itself does this check before installing an update.',
        ],
      },
      { q: 'How do I update?', a: ['The app tells you when a new version is out and installs it over the old one, keeping your list, scores and settings. You can also check in *Settings > About > Check for updates*.'] },
      {
        q: 'Do I lose anything if I uninstall?',
        a: ['Your list lives on AniList, so it comes back when you sign in again. Special grades and images picked from the gallery stay only on the phone: save a backup first in *Settings > Backup*.'],
      },
      { q: 'Can I use more than one account?', a: ['Yes. Switch between them in *Settings > Accounts*. What exists only on the phone (special grades, drafts, changes not sent yet) is kept per account.'] },
      { q: 'Episode notifications arrive late.', a: ['On Xiaomi and Redmi phones, battery saving can hold notifications back. Set Listonatha to *No restrictions* in the app’s battery settings.'] },
      { q: 'Why is it not on the Play Store?', a: ['It is a free personal project. You install it from the file, as described above.'] },
      {
        q: 'I found a bug or have an idea.',
        a: ['Tell us through the form, no account needed. If you use GitHub, you can also open an issue.'],
        link: { label: 'Open the suggestions and bugs form', href: FEEDBACK_URL },
      },
    ],
  },
  changes: {
    title: "What's new",
    lead: 'What changed in each version of the app. The notes come from the GitHub releases page.',
    loading: 'Loading versions…',
    error: 'Could not load the versions right now. They are on the GitHub releases page.',
    latest: 'Latest',
    beta: 'In testing · testers only',
    onGithub: 'View on GitHub',
    feedback: 'Found a bug or have an idea? Tell us through the suggestions form.',
  },
  supporters: {
    title: 'Supporters',
    lead: 'Listonatha is free, has no ads and is open source. These people help keep it that way. Thank you!',
    supportersTitle: 'Supporters',
    supportersText: 'People who contributed via Pix.',
    empty: 'Nobody here yet. How about being the first?',
    poke: 'This is Poke, the cat of Thigasbm, our #1 supporter. She got her own opening in the app, and Thigasbm chose to make her theme free for everyone.',
    ichigo: 'This is Ichigo, from the Bleach theme, which came with clips1806, our #2 supporter. The Shikai opening, the Pernida loader and the Orihime icon are free for everyone.',
    earlyTitle: 'Early adopters',
    earlyText: 'People who used the app from the start and helped test every version.',
    loading: 'Loading the list…',
    error: 'Could not load the list right now. Try again later.',
    howTitle: 'How to support',
    how: 'Any amount via Pix (Brazil’s instant payment system) helps. In the app: *Settings > About > Support the project (Pix)*.',
    perks: 'As a thank-you, supporters get the supporter badge on their profile, the colored Mimi as the app icon and the full intro.',
    pixLabel: 'Pix copy-and-paste code',
    copy: 'Copy Pix code',
    copied: 'Copied!',
    key: 'Random key',
    after: 'After supporting, send your AniList username through the supporters form to join the list and get the badge.',
  },
  verify: {
    title: 'Check the file (optional)',
    text: 'To be sure the APK you downloaded is the original, compare its SHA-256 code with the one for this version.',
    label: 'SHA-256 of v',
    unknown: 'The code shows up here when the site can reach GitHub. It is also at the end of each version’s notes.',
    computer: 'On a computer, run one of these in the file’s folder:',
    app: 'When you update from the app itself, this check is done for you.',
  },
  meta: {
    supporters: 'The people who support Listonatha, and how to support it via Pix.',
    about: 'Who makes Listonatha, why it exists and how to reach the project.',
    cookies: 'The Listonatha site uses no cookies. See what is kept in your browser.',
    terms: 'Terms of use for the Listonatha site.',
    changes: 'What changed in each version of Listonatha.',
    notFound: 'Page not found.',
  },
  keysHint: 'Tip: use the arrow keys to move from one part to the next.',
}

export const pages: Record<'pt' | 'en', PageStrings> = { pt, en }
