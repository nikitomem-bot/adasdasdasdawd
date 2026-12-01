Visuals Mod (Fabric, Minecraft 1.21.11)

1. Распакуй zip.
2. В репозитории на GitHub: удали старые файлы (в том числе .github/workflows/blank.yml),
   затем Add file -> Upload files и перетащи ВСЁ содержимое папки visuals
   (build.gradle, settings.gradle, gradle.properties, src, .github, .gitignore) в корень.
3. Commit changes. Во вкладке Actions дождись зелёной галочки.
4. Jar: страница запуска -> внизу Artifacts -> visualsmod-jar.
5. Положи jar (без -sources) и Fabric API в папку mods клиента Fabric 1.21.11.

Если сборка упала, пришли логи (Actions -> запуск -> ... -> Download log archive).
