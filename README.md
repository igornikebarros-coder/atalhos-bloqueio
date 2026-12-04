# Atalhos Bloqueio

Widgets 1x1 e 2x1 para a **tela de bloqueio** (One UI 7+) e para a tela inicial: você escolhe qualquer app instalado (ex.: Spotify), o widget mostra o ícone real dele e abre o app ao toque.

- Kotlin + Jetpack Compose + Material 3, pacote `com.igor.atalhos`
- Seletor com busca (`android:configure`), tela principal para trocar o app de cada widget e opção de ícone monocromático
- Se a tela de bloqueio não abrir a configuração, o widget mostra **"Toque para escolher"** e abre o seletor
- Sem `QUERY_ALL_PACKAGES`: usa apenas `<queries>` para apps com ícone de launcher
- Testes Robolectric aplicam os `RemoteViews` de verdade (`./gradlew testDebugUnitTest`)

## Como usar

1. Instale o APK da aba Releases.
2. Tela de bloqueio: toque e segure → Editar → Widgets → Atalhos Bloqueio (1x1 ou 2x1).
3. Escolha o app. Para trocar depois, abra o Atalhos Bloqueio e toque em "Trocar app".

## Build

```
./gradlew assembleRelease   # assina com signing.properties (storeFile, storePassword, keyAlias) se existir
```

## Limitações

Os atributos de widget da tela de bloqueio da Samsung (`targetHost=lock_and_aod`, `semConfigureActivity`) não são documentados e podem variar entre versões do One UI. O widget não atualiza sozinho se o app escolhido for desinstalado ou trocar de ícone (toque em "Trocar app" para recarregar).

Licença MIT.
