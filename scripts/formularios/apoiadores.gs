/**
 * Formulário de personalização para apoiadores do Listonatha, ligado às issues do GitHub.
 *
 * O que faz:
 *  - Cria o formulário (criarFormulario).
 *  - A cada resposta (aoEnviar), abre uma issue "Personalização para <usuário>" com a etiqueta
 *    "apoiador", com o que a pessoa pediu. Fotos e links NÃO vão para a issue (ela é pública):
 *    ficam só na planilha de respostas, e a issue diz "ver planilha, linha N".
 *
 * Como instalar:
 *  1. script.google.com > Novo projeto > cole este arquivo.
 *  2. Propriedades do script: GITHUB_TOKEN (fine-grained, só deste repositório, Issues: Read and write).
 *  3. Rode criarFormulario e autorize. O link para responder aparece no log.
 *  4. Rode instalarGatilhos uma vez.
 *
 * Para upload direto de fotos, adicione à mão no editor do Forms uma pergunta "Upload de arquivo"
 * com o título igual a P.fotosUpload (o Apps Script não cria esse tipo de pergunta).
 */

const REPO = 'Vicente-PIlonetto/Listonatha';
const ETIQUETAS = ['apoiador', 'enhancement'];

const P = {
  usuario: 'Seu usuário do AniList',
  contato: 'Como falar com você (Discord, Instagram, WhatsApp...)',
  oque: 'O que você quer personalizar?',
  ideia: 'Descreva como você imagina',
  pet: 'Algum pet, personagem ou pessoa que deve aparecer? Qual o nome?',
  fotosLink: 'Link das fotos ou referências',
  fotosUpload: 'Fotos ou referências (upload)',
  estilo: 'Estilo de arte',
  cores: 'Cores preferidas',
  frase: 'Frase ou texto (se tiver)',
  extra: 'Mais alguma coisa?',
};

const OPCOES = [
  'Intro animada',
  'Ícone do app',
  'Cor ou tema do perfil',
  'Selo no perfil (texto ou ícone)',
  'Mascote ou ilustração',
];

function criarFormulario() {
  if (!PropertiesService.getScriptProperties().getProperty('GITHUB_TOKEN')) {
    throw new Error('Antes de criar o formulário, adicione GITHUB_TOKEN em Configurações do projeto > Propriedades do script.');
  }
  const form = FormApp.create('Listonatha - personalização para apoiadores')
    .setDescription(
      'Obrigado por apoiar o Listonatha. Conte o que você quer de personalizado. ' +
      'Abrimos uma tarefa pública no GitHub só com o seu usuário e o resumo do pedido; ' +
      'fotos, links e contato ficam privados.')
    .setCollectEmail(false)
    .setProgressBar(true);

  form.addPageBreakItem().setTitle('Você');
  form.addTextItem().setTitle(P.usuario).setRequired(true);
  form.addTextItem().setTitle(P.contato).setHelpText('Privado. Só para tirar dúvidas e mostrar a prévia.').setRequired(true);

  form.addPageBreakItem().setTitle('O pedido');
  form.addCheckboxItem().setTitle(P.oque).setChoiceValues(OPCOES).showOtherOption(true).setRequired(true);
  form.addParagraphTextItem().setTitle(P.ideia)
    .setHelpText('Ex.: a intro mostra minha gata pulando ao lado da Mimi e escreve "Bem-vindo".').setRequired(true);
  form.addTextItem().setTitle(P.pet);

  form.addPageBreakItem().setTitle('Referências');
  form.addParagraphTextItem().setTitle(P.fotosLink)
    .setHelpText('Pasta do Drive ou álbum do Google Fotos. Privado. 3 a 5 fotos com boa luz ajudam.');
  form.addMultipleChoiceItem().setTitle(P.estilo)
    .setChoiceValues(['Mesmo traço da Mimi (contorno simples)', 'Fofo / chibi', 'Pixel art', 'Anime', 'Tanto faz'])
    .showOtherOption(true);
  form.addTextItem().setTitle(P.cores);
  form.addTextItem().setTitle(P.frase);
  form.addParagraphTextItem().setTitle(P.extra);

  // Planilha de respostas: é onde ficam fotos, links e contato.
  const planilha = SpreadsheetApp.create('Listonatha - respostas dos apoiadores');
  form.setDestination(FormApp.DestinationType.SPREADSHEET, planilha.getId());

  PropertiesService.getScriptProperties().setProperties({ FORM_ID: form.getId(), PLANILHA_URL: planilha.getUrl() });
  Logger.log('Responder: ' + form.getPublishedUrl());
  Logger.log('Editar: ' + form.getEditUrl());
  Logger.log('Planilha (privada): ' + planilha.getUrl());
}

function instalarGatilhos() {
  const form = FormApp.openById(PropertiesService.getScriptProperties().getProperty('FORM_ID'));
  ScriptApp.getProjectTriggers().forEach(t => ScriptApp.deleteTrigger(t));
  ScriptApp.newTrigger('aoEnviar').forForm(form).onFormSubmit().create();
}

function aoEnviar(e) {
  const r = {};
  e.response.getItemResponses().forEach(ir => { r[ir.getItem().getTitle()] = ir.getResponse(); });

  const usuario = (r[P.usuario] || '').trim() || 'apoiador';
  const pedidos = [].concat(r[P.oque] || []);
  const temRef = !!(r[P.fotosLink] || r[P.fotosUpload]);
  const linha = FormApp.openById(PropertiesService.getScriptProperties().getProperty('FORM_ID')).getResponses().length + 1;

  const corpo = [
    '## Pedido',
    '**Apoiador:** ' + usuario + ' (AniList)',
    '**O quê:** ' + pedidos.join(', '),
    '',
    r[P.ideia] || '',
  ];
  if (r[P.pet]) corpo.push('', '**Aparece:** ' + r[P.pet]);
  if (r[P.estilo]) corpo.push('**Estilo:** ' + r[P.estilo]);
  if (r[P.cores]) corpo.push('**Cores:** ' + r[P.cores]);
  if (r[P.frase]) corpo.push('**Frase:** ' + r[P.frase]);
  if (r[P.extra]) corpo.push('', r[P.extra]);
  corpo.push(
    '',
    '## Referências',
    temRef ? 'Fotos e links na planilha privada de respostas, linha ' + linha + '.' : 'Nenhuma enviada.',
    '',
    '## Aceite',
    '- Só aparece para a conta de ' + usuario + ' (pelo selos.json, sem nome fixo no código).',
    '- Funciona nos temas claro e escuro.',
    '- Prévia aprovada pelo apoiador antes de lançar.',
    '',
    '---',
    '_Enviado pelo formulário de apoiadores._');

  gh_('POST', '/issues', {
    title: 'Personalização para ' + usuario + ': ' + pedidos.join(', ').slice(0, 80),
    body: corpo.join('\n'),
    labels: ETIQUETAS,
  });
}

function gh_(metodo, caminho, corpo) {
  const token = PropertiesService.getScriptProperties().getProperty('GITHUB_TOKEN');
  if (!token) throw new Error('Falta GITHUB_TOKEN nas propriedades do script.');
  const opts = {
    method: metodo.toLowerCase(),
    headers: { Authorization: 'Bearer ' + token, Accept: 'application/vnd.github+json' },
    muteHttpExceptions: true,
  };
  if (corpo) { opts.contentType = 'application/json'; opts.payload = JSON.stringify(corpo); }
  const res = UrlFetchApp.fetch('https://api.github.com/repos/' + REPO + caminho, opts);
  if (res.getResponseCode() >= 300) throw new Error(metodo + ' ' + caminho + ': ' + res.getResponseCode() + ' ' + res.getContentText());
  return JSON.parse(res.getContentText() || 'null');
}
