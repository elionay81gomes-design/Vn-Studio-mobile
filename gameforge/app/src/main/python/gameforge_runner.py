"""Small in-app Python runner used by GameForge Mobile."""
import contextlib
import io
import traceback
from time import perf_counter

MAX_OUTPUT_CHARS = 30000


def run_code(source: str) -> str:
    """Execute one user script and return captured stdout/stderr."""
    output = io.StringIO()
    started = perf_counter()
    namespace = {
        "__name__": "__main__",
        "__package__": None,
    }

    try:
        compiled = compile(source, "<GameForge>", "exec")
        with contextlib.redirect_stdout(output), contextlib.redirect_stderr(output):
            exec(compiled, namespace, namespace)
    except BaseException:
        traceback.print_exc(file=output)

    result = output.getvalue()
    elapsed = (perf_counter() - started) * 1000.0

    if not result:
        result = "Código executado sem saída."
    if len(result) > MAX_OUTPUT_CHARS:
        result = result[:MAX_OUTPUT_CHARS] + "\n... saída truncada pelo GameForge."

    return f"{result}\n\n[Python 3.12 • {elapsed:.1f} ms]"
