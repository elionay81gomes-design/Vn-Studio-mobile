# GameForge Studio

IDE Android experimental para editar código em 25 linguagens e criar projetos de jogos diretamente no celular.

## Versão 0.2.1

- Editor de código com fonte monoespaçada.
- 25 linguagens e formatos: Python, JavaScript, TypeScript, HTML, CSS, Java, Kotlin, C, C++, C#, Lua, PHP, Ruby, Go, Rust, Dart, Swift, SQL, JSON, XML, YAML, Bash, R, Perl e Assembly.
- Novo arquivo, salvar e abrir projetos localmente.
- Modelos de projeto Python, Web e jogo 2D em HTML Canvas.
- Runtime Python 3.12 embutido (ARM64), com NumPy 1.26.2 e Pillow 10.1.0.
- CodeMirror offline com realce de sintaxe e ferramentas de edição.
- Armazenamento nativo privado, importação de backups JSON/ZIP e exportação ZIP.
- Terminal integrado para a execução Python e visualização de prévias Web.
- Prévia local para HTML, CSS e JavaScript.
- Interface escura em português, feita para telas móveis.

## Limitações reais

O editor aceita arquivos de todas as linguagens da lista, mas esta primeira versão só executa HTML, CSS e JavaScript localmente. Python, C/C++, Java, Kotlin e demais linguagens precisam dos seus próprios compiladores/interpretadores; eles serão adicionados em etapas separadas. Não é um compilador universal.

## Build

JDK 17, Android SDK 35 e Gradle 8.9.

    gradle --no-daemon assembleDebug

O APK será produzido em app/build/outputs/apk/debug/app-debug.apk.
