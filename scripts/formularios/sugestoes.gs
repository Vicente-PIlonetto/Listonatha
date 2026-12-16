/**
 * Formulário de sugestões do Listonatha, ligado às issues do GitHub.
 *
 * O que faz:
 *  - Cria o formulário (criarFormulario).
 *  - Lista as ideias abertas do repositório para a pessoa apoiar (atualizarIdeias, roda 1x por dia).
 *  - A cada resposta (aoEnviar):
 *      - sugestão nova ou erro: abre uma issue com a etiqueta "formulario" para triagem
 *        e registra uma linha na planilha "Sugestões" (o e-mail fica só lá, nunca na issue);
 *      - ideias apoiadas: soma um voto num comentário fixo da issue ("Votos pelo formulário: N")
 *        e, se tiver comentário, publica o texto.
 *  - De hora em hora (verificarDecisoes): olha as issues da planilha e, quando você decide,
 *    manda um e-mail para quem deixou o endereço:
 *      aprovada: etiqueta "aprovado", ou issue fechada como concluída;
 *      recusada: etiqueta "recusado", "wontfix", "duplicate" ou "invalid", ou fechada como "not planned".
 *    O texto do e-mail pode levar um motivo: comente na issue começando com "Resposta:".
 *
 * Como instalar:
 *  1. script.google.com > Novo projeto > cole este arquivo.
 *  2. Configurações do projeto > Propriedades do script > adicione GITHUB_TOKEN
 *     (token fine-grained só deste repositório, permissão Issues: Read and write).
 *  3. Rode criarFormulario e autorize. O link para responder aparece no log.
 *  4. Rode instalarGatilhos uma vez (resposta enviada, ideias 1x por dia, decisões de hora em hora).
 *  5. No GitHub, crie as etiquetas "aprovado" e "recusado" (as outras já existem).
 *
 * As respostas viram issues públicas. O e-mail é opcional e fica só na planilha privada.
 */

const REPO = 'Vicente-PIlonetto/Listonatha';
const ETIQUETA_TRIAGEM = 'formulario';
const ETIQUETAS_IDEIAS = ['enhancement', 'ideia']; // issues abertas com qualquer uma destas aparecem para votar
const MAX_IDEIAS = 60;
const APROVADO = ['aprovado'];
const RECUSADO = ['recusado', 'wontfix', 'duplicate', 'invalid'];
const ABA = 'Sugestões';
const COLUNAS = ['Data', 'Tipo', 'Título', 'Issue', 'Link', 'E-mail', 'Status', 'Avisado em'];

const P = {
  tipo: 'O que você quer mandar?',
  apoiar: 'Ideias que já estão no plano (marque as que você quer)',
  titulo: 'Título curto',
  descricao: 'Descreva',
  porque: 'Por que isso ajudaria você?',
  versao: 'Versão do app (Ajustes > Sobre)',
  usuario: 'Seu usuário do AniList (opcional)',
  email: 'Seu e-mail para receber a resposta (opcional)',
};

const TIPOS = {
  sugestao: 'Sugestão de melhoria ou função nova',
  erro: 'Erro ou algo que não funciona',
  apoio: 'Só apoiar ideias que já existem',
};

function criarFormulario() {
  if (!PropertiesService.getScriptProperties().getProperty('GITHUB_TOKEN')) {
    throw new Error('Antes de criar o formulário, adicione GITHUB_TOKEN em Configurações do projeto > Propriedades do script.');
  }
  const form = FormApp.create('Listonatha - sugestões e erros')
    .setDescription(
      'Sugestões, ideias e erros do Listonatha. Cada resposta vira uma issue pública no GitHub ' +
      '(github.com/' + REPO + '), então não escreva dados pessoais no texto. ' +
      'Se deixar seu e-mail, ele fica privado e só serve para avisar se a sugestão foi aprovada ou não.')
    .setCollectEmail(false)
    .setProgressBar(true);

  const tipo = form.addMultipleChoiceItem().setTitle(P.tipo).setRequired(true);

  const pgApoio = form.addPageBreakItem().setTitle('Ideias que já existem');
  form.addCheckboxItem().setTitle(P.apoiar)
    .setHelpText('Cada marcação conta como um voto na issue. A lista é atualizada todo dia.')
    .setChoiceValues(['(carregando)']);
  form.addParagraphTextItem().setTitle('Algum comentário sobre elas? (opcional)');

  const pgNova = form.addPageBreakItem().setTitle('Sua sugestão ou erro')
    .setGoToPage(FormApp.PageNavigationType.SUBMIT);
  form.addTextItem().setTitle(P.titulo).setRequired(true);
  form.addParagraphTextItem().setTitle(P.descricao)
    .setHelpText('Para erro: o que você fez, o que esperava e o que aconteceu.').setRequired(true);
  form.addParagraphTextItem().setTitle(P.porque);
  form.addTextItem().setTitle(P.versao);
  form.addTextItem().setTitle(P.usuario);
  form.addTextItem().setTitle(P.email)
    .setHelpText('Privado. Não aparece na issue.')
    .setValidation(FormApp.createTextValidation().requireTextIsEmail().setHelpText('Digite um e-mail válido.').build());

  tipo.setChoices([
    tipo.createChoice(TIPOS.sugestao, pgNova),
    tipo.createChoice(TIPOS.erro, pgNova),
    tipo.createChoice(TIPOS.apoio, pgApoio),
  ]);

  // Planilha privada com a aba "Sugestões": uma linha por sugestão ou erro, com a issue e o status.
  const planilha = SpreadsheetApp.create('Listonatha - sugestões');
  const aba = planilha.getSheets()[0].setName(ABA);
  aba.appendRow(COLUNAS);
  aba.setFrozenRows(1);
  aba.getRange(1, 1, 1, COLUNAS.length).setFontWeight('bold');

  PropertiesService.getScriptProperties().setProperties({ FORM_ID: form.getId(), PLANILHA_ID: planilha.getId() });
  atualizarIdeias();
  Logger.log('Responder: ' + form.getPublishedUrl());
  Logger.log('Editar: ' + form.getEditUrl());
  Logger.log('Planilha (privada): ' + planilha.getUrl());
}

function instalarGatilhos() {
  const form = abrirForm_();
  const meus = ['aoEnviar', 'atualizarIdeias', 'verificarDecisoes'];
  ScriptApp.getProjectTriggers()
    .filter(t => meus.includes(t.getHandlerFunction()))
    .forEach(t => ScriptApp.deleteTrigger(t));
  ScriptApp.newTrigger('aoEnviar').forForm(form).onFormSubmit().create();
  ScriptApp.newTrigger('atualizarIdeias').timeBased().everyDays(1).atHour(4).create();
  ScriptApp.newTrigger('verificarDecisoes').timeBased().everyHours(1).create();
}

/** Lista as issues abertas de ideia como opções de voto ("#79 Achievement System"). */
function atualizarIdeias() {
  const vistas = {};
  ETIQUETAS_IDEIAS.forEach(et => {
    gh_('GET', '/issues?state=open&per_page=100&labels=' + encodeURIComponent(et))
      .filter(i => !i.pull_request)
      .forEach(i => { vistas[i.number] = i.title; });
  });
  const opcoes = Object.keys(vistas).map(Number).sort((a, b) => a - b)
    .slice(0, MAX_IDEIAS).map(n => '#' + n + ' ' + vistas[n]);
  const item = abrirForm_().getItems(FormApp.ItemType.CHECKBOX)
    .find(i => i.getTitle() === P.apoiar).asCheckboxItem();
  item.setChoiceValues(opcoes.length ? opcoes : ['(nenhuma ideia aberta)']);
}

function aoEnviar(e) {
  const r = respostas_(e.response);
  const tipo = r[P.tipo];

  if (tipo === TIPOS.apoio) {
    const comentario = (r['Algum comentário sobre elas? (opcional)'] || '').trim();
    [].concat(r[P.apoiar] || []).forEach(op => {
      const m = /^#(\d+)/.exec(op);
      if (!m) return;
      somarVoto_(m[1]);
      if (comentario) gh_('POST', '/issues/' + m[1] + '/comments', { body: 'Pelo formulário de sugestões:\n\n> ' + citar_(comentario) });
    });
    return;
  }

  const erro = tipo === TIPOS.erro;
  const linhas = [
    '## ' + (erro ? 'Erro relatado' : 'Sugestão'),
    r[P.descricao] || '',
  ];
  if (r[P.porque]) linhas.push('', '## Por que ajudaria', r[P.porque]);
  if (r[P.versao]) linhas.push('', '**Versão:** ' + r[P.versao]);
  if (r[P.usuario]) linhas.push('**AniList:** ' + r[P.usuario]);
  linhas.push('', '---', '_Enviado pelo formulário de sugestões. Aguardando triagem._');

  const titulo = (r[P.titulo] || 'sem título').slice(0, 120);
  const issue = gh_('POST', '/issues', {
    title: (erro ? '[Erro] ' : '[Sugestão] ') + titulo,
    body: linhas.join('\n'),
    labels: [ETIQUETA_TRIAGEM, erro ? 'erro' : 'ideia'],
  });

  const email = (r[P.email] || '').trim();
  aba_().appendRow([new Date(), erro ? 'Erro' : 'Sugestão', titulo, issue.number, issue.html_url, email, 'Em análise', '']);
  if (email) {
    MailApp.sendEmail(email, 'Listonatha: recebemos sua ' + (erro ? 'mensagem' : 'sugestão'),
      'Oi! Recebemos "' + titulo + '" e ela está em análise.\n\n' +
      'Acompanhe aqui: ' + issue.html_url + '\n\n' +
      'Vamos te avisar por este e-mail quando decidirmos.\n\nListonatha');
  }
}

/** Confere as issues da planilha e avisa por e-mail quando forem aprovadas ou recusadas. */
function verificarDecisoes() {
  const aba = aba_();
  const dados = aba.getDataRange().getValues();
  const c = nome => COLUNAS.indexOf(nome);
  for (let i = 1; i < dados.length; i++) {
    const linha = dados[i];
    if (linha[c('Avisado em')] || !linha[c('Issue')]) continue;

    const issue = gh_('GET', '/issues/' + linha[c('Issue')]);
    const etiquetas = issue.labels.map(l => l.name.toLowerCase());
    let status = null;
    if (etiquetas.some(e => RECUSADO.includes(e)) || issue.state_reason === 'not_planned') status = 'Recusada';
    else if (etiquetas.some(e => APROVADO.includes(e)) || (issue.state === 'closed' && issue.state_reason === 'completed')) status = 'Aprovada';
    if (!status) continue;

    const email = String(linha[c('E-mail')] || '').trim();
    if (email) MailApp.sendEmail(email, 'Listonatha: sua sugestão foi ' + status.toLowerCase(), textoDecisao_(issue, status, linha[c('Título')]));
    aba.getRange(i + 1, c('Status') + 1).setValue(status + (issue.milestone ? ' (' + issue.milestone.title + ')' : ''));
    aba.getRange(i + 1, c('Avisado em') + 1).setValue(email ? new Date() : 'sem e-mail');
  }
}

function textoDecisao_(issue, status, titulo) {
  const motivo = gh_('GET', '/issues/' + issue.number + '/comments?per_page=100')
    .map(cm => cm.body.trim()).filter(b => /^resposta:/i.test(b)).pop();
  const partes = ['Oi! Sobre "' + titulo + '":', ''];
  if (status === 'Aprovada') {
    partes.push('Boa notícia: ela foi aprovada e entrou no plano do Listonatha' +
      (issue.milestone ? ', previsto para a versão ' + issue.milestone.title : '') + '.');
  } else {
    partes.push('Dessa vez ela não foi aprovada.');
  }
  if (motivo) partes.push('', motivo.replace(/^resposta:\s*/i, ''));
  partes.push('', 'Detalhes: ' + issue.html_url, '', 'Obrigado por ajudar a melhorar o app.', 'Listonatha');
  return partes.join('\n');
}

// --- utilitários ---

/** Um comentário por issue com o total de votos; o id dele e a contagem ficam nas propriedades do script. */
function somarVoto_(n) {
  const lock = LockService.getScriptLock(); lock.waitLock(20000);
  try {
    const props = PropertiesService.getScriptProperties();
    const votos = Number(props.getProperty('votos_' + n) || 0) + 1;
    const texto = 'Votos pelo formulário de sugestões: **' + votos + '**';
    const id = props.getProperty('comentario_' + n);
    if (id) {
      gh_('PATCH', '/issues/comments/' + id, { body: texto });
    } else {
      props.setProperty('comentario_' + n, String(gh_('POST', '/issues/' + n + '/comments', { body: texto }).id));
    }
    props.setProperty('votos_' + n, String(votos));
  } finally { lock.releaseLock(); }
}

function aba_() {
  return SpreadsheetApp.openById(PropertiesService.getScriptProperties().getProperty('PLANILHA_ID')).getSheetByName(ABA);
}

function abrirForm_() {
  return FormApp.openById(PropertiesService.getScriptProperties().getProperty('FORM_ID'));
}

function respostas_(resp) {
  const r = {};
  resp.getItemResponses().forEach(ir => { r[ir.getItem().getTitle()] = ir.getResponse(); });
  return r;
}

function citar_(t) { return t.replace(/\n/g, '\n> '); }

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
