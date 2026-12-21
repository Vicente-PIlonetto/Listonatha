# Listonatha · site

Página de apresentação do [Listonatha](https://github.com/Vicente-PIlonetto/Listonatha), feita com Vite, React e TypeScript.

```bash
npm install
npm run dev      # desenvolvimento
npm test         # testes (Vitest)
npm run build    # gera dist/, com um HTML pronto por página
npm run serve    # serve dist/ como a Cloudflare Pages (porta 4317)
```

O build tem três etapas: o site normal, uma versão para o servidor (`src/entry-server.tsx`) e `scripts/prerender.mjs`, que gera `index.html`, `sobre/`, `cookies/`, `termos/`, `novidades/`, as versões em inglês (`about/`, `terms/`, `changes/`) e `404.html`. Cada uma sai com título, descrição e conteúdo próprios. As versões do app são buscadas no GitHub na hora do build. Se isso falhar, a página busca no navegador.

Publicação: o workflow `.github/workflows/site.yml` gera e publica o site no GitHub Pages (https://vicente-pilonetto.github.io/Listonatha/) a cada mudança em `site/` no `main` e a cada versão nova do app.

Variáveis do build:

- `SITE_URL`: endereço final do site (ex.: `https://listonatha.pages.dev`). Com ele, a imagem de prévia e o link canônico saem com o endereço completo, que é o que WhatsApp e Discord precisam.
- `BASE_PATH`: para publicar num subcaminho (no Pages, `/Listonatha/`).

Os textos ficam em `src/i18n/strings.ts` (página inicial) e `src/i18n/pages.ts` (demais páginas, dúvidas, novidades). O idioma segue o navegador. O celular animado do topo está em `src/phone/` (`scenes.ts` define as cenas e o tempo de cada uma). As imagens em `public/img` vêm de `docs/img` do repositório do app.
