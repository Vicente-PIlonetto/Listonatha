# Retrospectiva: regras e limitações

Como o Listonatha calcula a Retrospectiva do ano (issues #46, #47 e #48) e o que o AniList não permite saber. O código está em `domain/recap/` e não depende do Android; o ano é parâmetro.

## De onde vem cada número

| Número | Fonte | Certeza |
|---|---|---|
| Obras terminadas no ano | Lista (`completedAt`) | Exato |
| Mais bem avaliadas, média e distribuição de notas | Lista (nota + nota especial guardada no app) | Exato |
| Gêneros favoritos | Lista + gêneros da obra | Exato |
| Mês mais movimentado | Lista (`completedAt`) | Exato |
| Obra mais longa terminada | Lista + episódios x duração (anime) ou capítulos (mangá) | Exato |
| Episódios e capítulos do ano | Histórico de atividades | Exato quando a cobertura basta; senão, indisponível |
| Tempo assistido | Episódios do ano x duração média do episódio | Sempre estimativa |

Cada número sai do motor com `EXACT`, `ESTIMATE` ou `UNAVAILABLE` (`Stat`). A tela mostra estimativas marcadas como tal e números indisponíveis como "indisponível", nunca um valor inventado ou extrapolado. Estatísticas de todos os tempos (tela Estatísticas) nunca aparecem como se fossem do ano.

## Regras da lista

- **Terminada no ano**: status `COMPLETED` ou `REPEATING` com data de término que tem ano, mês e dia, e ano igual ao pedido.
- **Data parcial** (só ano, ou ano e mês) ou impossível (ex.: 31/02) no ano pedido: fica fora dos totais e é mostrada à parte, para a pessoa poder completar a data.
- **Sem data de término**: fica fora de qualquer ano e é só contada, porque pode ser de qualquer época.
- **Revisões (`repeat`)**: a lista guarda só quantas vezes, sem datas. Não são contadas de novo. Quem está revendo (`REPEATING`) e tem a data de término no ano conta uma vez.
- **Notas**: ordenadas como no resto do app (`Scores.sortKey`), então uma nota especial fica acima da nota comprimida igual. A média é na escala 0–100 e a tela converte para o sistema de nota escolhido.
- **Gêneros**: cada obra terminada no ano vale 1 para cada gênero dela, anime e mangá juntos.
- **Mês mais movimentado**: o de mais obras terminadas; em caso de empate, todos os meses empatados aparecem.

## Regras do histórico de atividades

- Só contam atividades de progresso: `watched episode`, `rewatched episode`, `read chapter`, `reread chapter`. Mudanças só de status (`completed`, `dropped`, `plans to watch`...) não somam nada.
- O progresso `"5"` vale 1 e `"5 - 7"` vale 3. Texto vazio, invertido, com decimais ou em outro formato é ignorado, não adivinhado.
- O ano da atividade é o do fuso do aparelho (uma atividade às 23h de 31/12 no Brasil é do ano que termina).
- A soma é **indisponível** quando:
  - a paginação parou antes de chegar ao início do ano (erro, cancelamento); ou
  - a lista tem obras terminadas no ano, mas o histórico não tem nenhuma atividade de progresso (histórico apagado ou desligado).
- O tempo assistido usa a duração média do episódio informada pelo AniList. Obras sem duração ficam fora e são contadas à parte.

## Limitações do AniList

- O AniList não tem estatística por ano: tudo é calculado no aparelho, a partir da lista e do histórico.
- **Atividades apagadas** somem do histórico e não podem ser recuperadas.
- **Atividade de lista desligada** nas configurações do AniList: nada é registrado nesse período.
- **Progresso juntado**: atualizações seguidas viram uma atividade só (`"1 - 5"`); o total continua certo, mas a data é a da última atualização.
- **Marcar como completo** sem passar pelos episódios cria só a atividade `completed`, sem progresso: esses episódios não entram na soma.
- **Datas de término** são editáveis e às vezes ficam em branco ou parciais; o app não as corrige sozinho.

Na Retrospectiva, um aviso curto resume isso quando algum número estiver indisponível ou for estimativa.
