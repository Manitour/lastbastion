# Start here (once)

1. Install **Git for Windows** and **Claude Code**, if they aren't installed yet.
2. On GitHub, create an empty **public** repo named `lastbastion`. It hosts the pack for auto-updates; no secrets go in it.
3. Unzip this package to `C:\lastbastion`.
4. Open a terminal in `C:\lastbastion` and run:
   ```
   git init -b main
   git add .
   git commit -m "S00: start"
   git remote add origin https://github.com/<your-name>/lastbastion.git
   git push -u origin main
   ```
5. Start the manager: `claude` (the project settings pick Opus 5.5 with extra high effort).
6. Type: `start`

After every finished slice the manager tells you to run `/clear` and type `next`. That keeps token use low.
