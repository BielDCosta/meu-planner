# Meu Planner — Vida 2027

Planner pessoal para Android: metas, tarefas, calendário, hábitos, roda da vida, leitura, finanças e vision board.
Funciona sem internet e guarda os dados no próprio celular.

## Como instalar (Android 8 ou superior)
1. No celular, abra a página **Releases** deste repositório.
2. Baixe o arquivo `MeuPlanner-1.0.apk`.
3. Abra o arquivo e, se o Android pedir, permita instalar apps desta fonte.

## Seus dados
Ficam só no aparelho. Desinstalar o app ou limpar os dados dele apaga tudo.
Faça backup em **Configurações > Salvar backup em arquivo**.

## Para desenvolver
Abra a pasta no Android Studio. Tecnologias: Java, WebView e SQLite.

- `app/src/main/assets/index.html`: telas e lógica do planner
- `app/src/main/java/.../MainActivity.java`: ponte entre o JavaScript e o Android
- `app/src/main/java/.../BancoDados.java`: banco SQLite

Fontes Jost e Cormorant Garamond sob a licença OFL (pasta `licencas`).
