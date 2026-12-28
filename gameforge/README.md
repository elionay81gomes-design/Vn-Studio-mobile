# GameForge Studio Mobile 0.2.0

IDE Android experimental, offline-first e adaptada a telas pequenas.

## Recursos
- Editor para 49 linguagens e formatos.
- Abas por arquivo, numeração de linhas e indentação com Tab.
- Salvamento automático e projetos locais.
- Criar, abrir, pesquisar e apagar projetos.
- Importar e exportar projetos JSON usando o seletor de arquivos Android.
- Busca e substituição de texto; formatação básica de JSON, HTML e CSS.
- Modelos offline: jogo 2D Canvas, HTML, Python, C++, Java, Lua e Godot GDScript.
- Prévia isolada para HTML, CSS e JavaScript.
- Console simples e configurações de fonte e tabulação.

## Limitações
Esta é uma IDE/editor. Ainda não incorpora toolchains para executar todas as 49 linguagens. Execução local nesta versão: HTML, CSS e JavaScript. Python, C/C++, Java, Kotlin, Rust, Godot e demais linguagens exigem runtimes e compiladores dedicados, que aumentam o tamanho do APK e os requisitos de memória.

## Build
JDK 17, Android SDK 35, Gradle 8.9:

    gradle --no-daemon -p gameforge assembleDebug

Saída: app/build/outputs/apk/debug/app-debug.apk
