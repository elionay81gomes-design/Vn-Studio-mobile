"""Offline Python runner used by GameForge Studio Mobile."""
import io
import traceback
from contextlib import redirect_stderr, redirect_stdout

def run_code(source: str) -> str:
    output = io.StringIO()
    namespace = {"__name__": "__main__"}
    try:
        with redirect_stdout(output), redirect_stderr(output):
            exec(compile(source, "main.py", "exec"), namespace, namespace)
    except SystemExit as error:
        if error.code not in (None, 0):
            print(f"SystemExit: {error.code}", file=output)
    except BaseException:
        traceback.print_exc(file=output)
    result = output.getvalue()
    return result if result.strip() else "Execução Python concluída sem saída."
