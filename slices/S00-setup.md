# S00 Setup
Goal: tools and repo ready, private local test server running.

## User tasks (before the builder starts)
1. Install **Java 21**: Eclipse Temurin 21 from adoptium.net. Tick "Set JAVA_HOME" and "Add to PATH".
2. Install **Prism Launcher** from prismlauncher.org.
3. Get **packwiz** for Windows: github.com/packwiz/packwiz → Actions → latest green run → download the Windows artifact (needs your GitHub login). Unzip `packwiz.exe` into `tools/bin/`.
4. Optional local helper model: install Ollama from ollama.com, run `ollama pull qwen3.6:27b`, then tell the manager "local llm on".

## AI tasks (builder, model sonnet)
- Create the folders from docs/CONVENTIONS.md if missing.
- Download the latest stable NeoForge 21.1.x installer from maven.neoforged.net and install the server into `server/` (`--installServer`). Run it once so it creates `eula.txt` and the config files.
- `server/user_jvm_args.txt`: `-Xms4G -Xmx8G`.
- `server/server.properties`: `server-ip=127.0.0.1`, `online-mode=true`, `white-list=true`, `enforce-whitelist=true`, `motd=Last Bastion DEV`, `spawn-protection=0`.
- Test `tools/logscan.ps1` and `tools/modrinth-check.ps1` (with `create`, `kubejs`, `lootr`), and read `tools/server-check.ps1` for Windows problems. Fix the scripts if needed.

## Test (user)
1. Open `server/eula.txt`, set `eula=true`, save.
2. Run `powershell -NoProfile -ExecutionPolicy Bypass -File tools/server-check.ps1` → it ends with "Result: started".
3. Start the server: double-click `server/run.bat`, then type `whitelist add <your name>`.
4. Prism: add a NeoForge 1.21.1 instance "LB-dev" → Play → Multiplayer → Direct Connection → `localhost` → you can join.
5. Type `stop` in the server window.

## Done when
All five test steps work.
