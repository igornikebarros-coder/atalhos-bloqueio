# Atalhos Bloqueio

Widgets 1x1 e 2x1 para a **tela de bloqueio** (One UI 7+) e para a tela inicial: você escolhe qualquer app instalado (ex.: Spotify), o widget mostra o ícone e abre o app ao toque. Há também um widget **Frase** (2x1) com um texto seu, centralizado.

- Kotlin + Jetpack Compose + Material 3, pacote `com.igor.atalhos`
- Seletor com busca, tela principal para trocar o app, o ícone e a frase de cada widget
- Ícone: original do app, galeria interna de ícones de linha, ou uma foto da galeria (Photo Picker, sem permissão de armazenamento; recorte quadrado)
- Widget **Saudação** (2x1): “Bom dia / Boa tarde / Boa noite, Nome”, que muda às 5h, 12h e 18h
- Login com Google (Firebase Auth + Credential Manager) e opção de nome personalizado na saudação
- Temas: Seguir sistema, Claro, Escuro e Preto AMOLED — valem para o app e para o fundo dos widgets
- Se a tela de bloqueio não abrir a configuração, o widget mostra **"Toque para escolher"** (ou **"Toque para escrever"** na frase) e abre o seletor
- Sem `QUERY_ALL_PACKAGES`: usa apenas `<queries>` para apps com ícone de launcher
- Testes Robolectric aplicam os `RemoteViews` de verdade (`./gradlew testDebugUnitTest`)

## Como usar

1. Instale o APK da aba Releases.
2. Tela de bloqueio: toque e segure → Editar → Widgets → Atalhos Bloqueio (1x1, 2x1, Frase ou Saudação).
3. Escolha o app ou escreva a frase. Depois, no app, use "Trocar app", "Trocar ícone" ou "Editar frase".

## Build

```
./gradlew assembleRelease   # assina com signing.properties (storeFile, storePassword, keyAlias) se existir
```

## Limitações

Os atributos de widget da tela de bloqueio da Samsung (`targetHost=lock_and_aod`, `semConfigureActivity`) não são documentados e podem variar entre versões do One UI. O widget não atualiza sozinho se o app escolhido for desinstalado ou trocar de ícone. O ícone monocromático de apps sem camada mono pode virar uma silhueta simples. Não testado em aparelho físico.

Licença MIT.
