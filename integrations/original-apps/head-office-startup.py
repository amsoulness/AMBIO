from pathlib import Path


def main() -> None:
    root = Path(__file__).resolve().parents[2]
    app_file = root / ".ambient-build/echo/app/src/main/kotlin/com/music/echo/App.kt"
    if not app_file.is_file():
        raise SystemExit(f"Generated Application source is missing: {app_file}")

    source = app_file.read_text(encoding="utf-8")
    call = "    AmbioHeadOfficeClient.start(this)\n"
    if call in source:
        return

    anchor = "    if (!isMainProcess()) {\n      return\n    }\n\n"
    if source.count(anchor) != 1:
        raise SystemExit("Could not find the unique main-process startup point in App.onCreate().")
    source = source.replace(anchor, anchor + call + "\n", 1)
    app_file.write_text(source, encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
