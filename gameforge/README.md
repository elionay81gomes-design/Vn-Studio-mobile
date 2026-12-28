# GameForge Studio Mobile 0.3.0

IDE offline-first para Android, com editor de código, projetos locais e execução integrada de scripts.

## Interface e editor
- Interface redesenhada para telas móveis, com animações de entrada, transições, realces de foco e efeitos discretos.
- Seletor visual pesquisável para criar arquivos em 49 linguagens e formatos.
- Abas por arquivo, numeração de linhas, indentação com Tab e salvamento automático.
- Criar, abrir, pesquisar, importar e exportar projetos.
- Busca e substituição de texto; formatação básica de JSON, HTML e CSS.
- Modelos offline para jogo 2D Canvas, HTML, Python, C++, Java, Lua e Godot GDScript.
- Prévia isolada para HTML, CSS e JavaScript.

## Execução embarcada nesta versão
- Python 3.10 offline, com captura de saída e erros.
- Bibliotecas incluídas: NumPy, SciPy, pandas, Matplotlib, Pillow, SymPy, Requests, scikit-learn, OpenCV e statsmodels.
- HTML, CSS e JavaScript executados na prévia local do WebView.
- As outras linguagens continuam disponíveis para edição e organização de arquivos. Seus compiladores/ambientes de execução ainda não estão integrados.

## Compatibilidade
- minSdk 24.
- APK configurado para arm64-v8a, adequado a celulares Android atuais de 64 bits.
- Python é inicializado sob demanda, apenas quando um script Python é executado.

## Build
JDK 17, Android SDK 35, Gradle 8.9 e Python 3.10:

    gradle --no-daemon -p gameforge assembleDebug
