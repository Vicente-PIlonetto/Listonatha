# Lançamento de uma versão

Lista para seguir em toda versão, a partir da 1.6.0. O que o CI confere sozinho está marcado com (CI).

## Antes do pull request

- [ ] `versionCode` maior que o da última versão e `versionName` certo em `app/build.gradle.kts`.
- [ ] Seção da versão no `CHANGELOG.md`, com a data, e o link de comparação no fim do arquivo.
- [ ] Se o banco mudou: migração nova em `AppDatabase.MIGRATIONS`, esquema exportado em `app/schemas` e teste em `MigrationTest`.
- [ ] `./gradlew testDebugUnitTest` sem falhas, e `./gradlew lintDebug` sem erros novos (os antigos são 6: permissão em `Notifier` e `LocalContext` em `UpdateScreens`).
- [ ] Textos novos traduzidos nos 8 idiomas (`TranslationsTest`).
- [ ] Nenhum arquivo privado no commit (CI).

## No celular

Instale o APK de release **por cima** da última versão pública, sem desinstalar.

- [ ] A conta continua logada, e a lista, as notas especiais e as listas de curadoria estão lá.
- [ ] +1, desfazer, dar nota e editar uma obra; a mudança aparece no site do AniList.
- [ ] Buscar com filtros, abrir uma obra, a agenda, o social e as Estatísticas.
- [ ] Trocar de tema e voltar ao app depois de um tempo fora dele.
- [ ] Marcar um episódio sem internet e conferir o envio quando ela volta.

## Publicar

1. Junte o pull request com o CI verde.
2. Crie a tag na `main`: `git tag v1.6.0 && git push origin v1.6.0`.
3. O workflow *Release APK* roda os testes, gera o APK assinado e confere versão, certificado e arquivos (CI). Ele deixa um rascunho com o `Listonatha.apk` e o `SHA-256`.
4. Escreva as notas em português e inglês a partir do `CHANGELOG.md`, entre `<!-- lang:pt-BR -->` e `<!-- lang:en -->`. Mantenha a linha `SHA-256:` no fim: o app usa para conferir o download.
5. Publique. Versão com `-` no nome sai como pré-release e só aparece para testers.

## Depois

- [ ] No celular, *Sobre → Procurar atualização* acha a versão e instala.
- [ ] Issues da versão fechadas e cartões do projeto em *Done*.
- [ ] Cópia do APK guardada fora do repositório.
