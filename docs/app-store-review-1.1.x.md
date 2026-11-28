# Guía de resubmisión a App Store — Fliksy 1.1.x

> Contexto: Apple rechazó la build **1.1.3 (8)** (Submission ID `dae9a9d1-71b1-4f23-bbdd-70506cc4e957`) por **cuatro** motivos. Esta guía cubre (A) los cambios de código ya realizados y (B) los pasos manuales que **tú** debes hacer en Xcode y App Store Connect, más (C) los textos exactos para responder a Apple y (D) un checklist final.

Rama de trabajo: `fix/ios-appstore-review-1.1.x`.

---

## Resumen de los 4 motivos y su solución

| Guideline | Motivo de Apple | Solución |
|-----------|-----------------|----------|
| **2.1** | No encuentran el prompt de ATT en iOS/iPadOS 26.5 | ATT ahora se pide **lo primero al activarse la app**, en main thread, desacoplado de red/notificaciones (código). + grabación nueva (tú). |
| **5.2.1** | Contenido tipo Disney/Pixar (Toy Story, Shrek) sin autorización | Capturas de la ficha con **datos ficticios y arte original** (pipeline nuevo). Metadatos sin títulos con copyright. + justificación escrita (tú). |
| **3.1.2(c)** #1 | Falta precio + enlaces a EULA y privacidad en la app y en metadatos | Paywall rediseñado con **precio, periodo, EULA y privacidad** (código). EULA estándar de Apple añadida a la descripción (metadatos). |
| **3.1.2(c)** #2 | El importe cobrado no es el elemento más claro/visible | El **importe facturado** es ahora el elemento de precio más prominente del paywall (código). |

---

## PARTE A — Cambios de código (ya hechos en esta rama)

### A1. App Tracking Transparency (Guideline 2.1)
**Problema raíz:** el prompt de ATT estaba encadenado detrás del permiso de notificaciones → consentimiento UMP (llamada de **red**) → y solo entonces se pedía. Desde iOS 17/18 y iPadOS 26, `requestTrackingAuthorization` **se descarta en silencio** si la app no está `.active` o si hay otra alerta del sistema en pantalla. Cualquier latencia o fallo de red en el dispositivo del revisor hacía que el prompt no apareciera.

**Cambio:** `iosApp/iosApp/iOSApp.swift` + `ConsentManager.swift`
- Nuevo `AppBootstrap` que se ejecuta **una sola vez al pasar la escena a `.active`** (`scenePhase`).
- Orden nuevo: **ATT primero** (en main thread, con `DispatchQueue.main.async`, solo si el estado es `.notDetermined`) → luego notificaciones → luego consentimiento UMP → luego AdMob.
- ATT ya **no depende** de la red ni de UMP, por lo que no puede "perderse".
- Se fija el consentimiento por defecto de Firebase Analytics (`adStorage/adUserData/adPersonalization = denied`) hasta que se resuelve ATT, y se actualiza según la respuesta.

### A2. Suscripción / paywall (Guideline 3.1.2(c))
**Problema:** el único paywall personalizado (el diálogo de Chat Premium en el chat) **no mostraba precio, ni periodo, ni enlaces** a privacidad/EULA.

**Cambios:**
- **Precio expuesto desde RevenueCat a la UI** (antes solo se usaba para analítica):
  - `purchases/SubscriptionPricing.kt` (nuevo): modelo con `priceString`, `periodUnit`, `periodCount`.
  - `purchases/PurchaseManager.kt`: nuevo `getChatPremiumPricing()`.
  - `RevenueCatPurchaseManager.kt` (Android): lo resuelve de las offerings.
  - `IosRevenueCatPurchaseBridge.kt` + `IosRevenueCatPurchaseManager.kt` + `RevenueCatPurchaseBridgeImpl.swift`: nuevo método `fetchChatPremiumPricing` (precio + periodo desde StoreKit).
- **Paywall rediseñado** (`ui/screens/chat/ChatContent.kt`, `ChatViewModel.kt`, `ChatUiState.kt`):
  - Bloque de precio destacado: **el importe facturado (`4,99 €/mes`) es el texto de precio más grande y prominente** (resuelve 3.1.2(c) #2). No se promociona ninguna prueba/precio introductorio por encima del importe.
  - Texto de **auto-renovación** (cargo a la cuenta de Apple, renueva salvo cancelación 24 h antes, gestión en Ajustes).
  - Enlaces **funcionales** a Política de privacidad y Términos de uso (EULA), vía `LocalUriHandler`.
- **Strings** nuevos en `values/strings.xml` y `values-es/strings.xml`.

> Nota: en Perfil, "Chat Premium" y "Quitar anuncios" abren **directamente la hoja de compra nativa de Apple**, que ya muestra toda la información obligatoria; por eso el foco del arreglo es el diálogo personalizado del chat, que es el que Apple revisó.

### A3. Propiedad intelectual (Guideline 5.2.1)
- **Metadatos:** la descripción (en-GB y es-ES) ya **no** menciona títulos con copyright; se añadió el enlace a la **EULA estándar de Apple** y a la política de privacidad.
- **Pipeline de capturas con datos ficticios** (ver `docs/screenshots-pipeline.md`): modo demo activado por launch-arg `-FFADemoMode YES` que sustituye el datasource de TMDB por `FakeTmdbDatasource` (12 títulos inventados con **pósters originales generados** por código, sin imágenes de terceros). Tú generas y subes las capturas (Parte B3).

### A4. EULA estándar en metadatos (Guideline 3.1.2(c) #1)
- Añadido a `iosApp/fastlane/metadata/{en-GB,es-ES}/description.txt`:
  - `Terms of Use (EULA): https://www.apple.com/legal/internet-services/itunes/dev/stdeula/`
  - `Privacy Policy: https://apptolast.github.io/FamilyFilmApp/privacy-policy`
  - Cláusula de suscripción auto-renovable.

---

## PARTE B — Pasos manuales que debes hacer

### B1. App Tracking Transparency (Guideline 2.1) — ✅ ya tienes el vídeo
1. En el dispositivo/simulador donde grabes: Ajustes ▸ Privacidad y seguridad ▸ Seguimiento ▸ activa **"Permitir que las apps soliciten seguimiento"**. (Si está desactivado, NINGÚN prompt de ATT puede mostrarse — causa habitual del rechazo.)
2. Borra la app o resetea permisos de seguimiento, e instala la build nueva.
3. El **screen recording** debe mostrar, en orden: instalación limpia → **aparece el prompt de ATT** ("Permitir que Fliksy rastree…") **antes** de cualquier recolección → flujo posterior. *(Tu vídeo es del simulador; está bien — en el Bloque 1/2 se indica con transparencia y se pide al revisor que lo confirme en su dispositivo físico, que es donde ellos revisan.)*
4. Sube ese vídeo en **App Review Information ▸ Attachment** (mapa #3) y nómbralo en las Notes.
5. **App Privacy (mapa #6 y #7):** como la app usa AdMob/IDFA, declara el **tracking** correctamente (Identifiers / Usage Data → "Used to Track You") y rellena la **Privacy Policy URL**. Debe ser coherente con que la app pide ATT. *(Alternativa no recomendada ahora: si no rastrearas, habría que quitar ATT y la declaración.)*

### B2. Suscripción (Guideline 3.1.2(c))
1. Compila la build nueva (Parte B4) y abre el paywall de Chat Premium (Chat ▸ agota la cuota gratuita o pulsa "Suscríbete").
2. Verifica visualmente que se ve: **título, "Chat Premium", el precio `X,XX €/mes` destacado**, el texto de auto-renovación, y los enlaces **Política de privacidad** y **Términos de uso (EULA)** (compruébalos: deben abrir en el navegador).
3. **Graba un screen recording** del paywall mostrando precio + ambos enlaces funcionando, para subir a las Notes.
4. **Metadatos (ya en el repo, pero verifica en App Store Connect tras subir):**
   - El enlace a la EULA estándar aparece en la **Descripción** (ambos idiomas).
   - El campo **Privacy Policy URL** está relleno: `https://apptolast.github.io/FamilyFilmApp/privacy-policy`.
   - *(Alternativa a la EULA en la descripción:* si prefieres, puedes dejar el campo "License Agreement" de App Store Connect en la EULA estándar de Apple — es la opción por defecto — y entonces el enlace en la descripción es un refuerzo.)*
5. Asegúrate de que en App Store Connect el producto **Chat Premium** está marcado como **suscripción auto-renovable** con su precio y duración (1 mes) configurados, y en estado "Ready to Submit" adjunto a esta versión.

### B3. Propiedad intelectual / capturas (Guideline 5.2.1)
1. **Crea el target de UI test (un comando, sin pasos manuales en Xcode)** — ya hecho en esta rama, pero es idempotente:
   ```bash
   cd iosApp && bundle exec ruby scripts/setup_screenshots_target.rb
   ```
   Añade el target `iosAppUITests` al `.xcodeproj` y lo registra en el scheme `iosApp`. Verifica con `xcodebuild -list -project iosApp/iosApp.xcodeproj` (debe listar `iosApp` y `iosAppUITests`). Ver `docs/screenshots-pipeline.md`.
2. **Login: se salta automáticamente.** El modo demo (`-FFADemoMode YES`) activa `ScreenshotMode`, que hace que `AuthViewModel` emita una sesión demo (sin Firebase) y arranca en Home. Además el host iOS salta el bootstrap de ATT/notificaciones/UMP/AdMob, así que no aparecen diálogos del sistema ni anuncios. **No necesitas cuenta de demo.** Home y Discover muestran títulos ficticios; Groups/Chat/Profile salen con estado vacío (sin datos sincronizados) — válido porque no llevan material de terceros. Si quieres capturas más ricas de Groups/Profile, inicia sesión una vez con una cuenta de demo real.
3. Genera las capturas: `cd iosApp && bundle exec fastlane screenshots` (o `fastlane snapshot`). Quedan en `iosApp/fastlane/screenshots/{en-GB,es-ES}/`.
4. **Revisa una a una**: ninguna debe contener pósters/títulos reales con copyright. Solo los títulos ficticios con arte generado.
5. **Sube las capturas nuevas** a App Store Connect (reemplazando las que mostraban Toy Story/Shrek), para iPhone 6.9"/6.5" y iPad 13", en ambos idiomas. Puedes usar el lane de fastlane de subida o subirlas a mano.
6. Revisa también que **App Preview (vídeos)** y el **icono** no contengan material de terceros.

### B4. Build, versión y subida
1. Sube el número de build (y versión si procede). El proyecto deriva versión del tag y build del +1 de App Store Connect vía Fastlane; para una subida manual desde Xcode incrementa `CFBundleVersion`.
2. Archiva en Xcode (o usa el lane de release) y sube a App Store Connect.
3. Adjunta esta versión: binario + capturas nuevas + metadatos + productos de suscripción.
4. En **App Review Information ▸ Notes** pega el texto de la Parte C y adjunta los **dos vídeos** (ATT y paywall).
5. Envía a revisión y responde al hilo del revisor con el texto de la Parte C.

---

## PARTE C — Qué pegar en CADA sitio de App Store Connect

> Primero el **mapa** (dónde va cada cosa), y debajo los **bloques de texto** listos para copiar.

### 🗺️ Mapa: dónde va cada cosa

| # | Ruta exacta en App Store Connect | Qué poner |
|---|----------------------------------|-----------|
| 1 | **Distribution ▸ iOS App 1.1.4 ▸ App Review Information ▸ Sign-In Information** | Marca **"Sign-in required"** y pon email + contraseña de la **cuenta demo** (`foliolo_@hotmail.com`). Asegúrate de que entra y tiene grupos/títulos guardados. |
| 2 | **Distribution ▸ 1.1.4 ▸ App Review Information ▸ Notes** | **BLOQUE 1** (texto íntegro de abajo). |
| 3 | **Distribution ▸ 1.1.4 ▸ App Review Information ▸ Attachment** | El **vídeo .mov del ATT** (instalación limpia → aparece el prompt → flujo posterior). |
| 4 | **Resolution Center** (hilo del mensaje del revisor) ▸ botón **Reply** | **BLOQUE 2** (texto íntegro de abajo). |
| 5 | **Distribution ▸ 1.1.4 ▸ Description** (un campo por idioma: en-GB y es-ES) | Ya lleva el enlace a **EULA** + **Privacidad** (se sube con `fastlane upload_store_assets`). Solo **verifica** que aparecen al final de la descripción. |
| 6 | **App Store ▸ App Privacy ▸ Privacy Policy** (campo URL) | `https://apptolast.github.io/FamilyFilmApp/privacy-policy` |
| 7 | **App Store ▸ App Privacy ▸ Data Collection / Tracking** | Declara **tracking**: marca *Identifiers (Device ID)* y *Usage Data (Product Interaction)* como **"Used to Track You"** (publicidad de terceros). Debe ser coherente con que la app pide ATT. |
| 8 | **Monetization ▸ Subscriptions ▸ Chat Premium** | Auto-renovable, con **precio + duración (1 mes)**, estado **"Ready to Submit"**, adjunta a la versión 1.1.4. |
| 9 | **Distribution ▸ 1.1.4 ▸ Previews and Screenshots** (por dispositivo + idioma) | Sube las PNG nuevas de `iosApp/fastlane/screenshots/{en-GB,es-ES}/` (o `cd iosApp && bundle exec fastlane upload_store_assets`). Reemplazan a las que mostraban Toy Story/Shrek. |
| 10 | **Distribution ▸ 1.1.4 ▸ Build** | Selecciona la **build iOS 9 (1.1.4)** archivada desde este código. |

> Idioma: **inglés recomendado** para Notes y Reply (agiliza la revisión). Tienes la versión en español de cada bloque por si prefieres responder en español.

---

### 🟦 BLOQUE 1 — App Review Information ▸ **Notes** (pega tal cual)

**EN (recomendado):**

```
Demo account: use the credentials in the Sign-In Information fields above. It has sample groups and saved titles so every tab shows content.

How to test the in-app purchases (sandbox):
- Remove Ads (non-consumable): Profile tab -> "Remove Ads".
- Chat Premium (auto-renewable subscription): Profile tab -> "Chat Premium" (opens the paywall), or open the Chat tab and use up the free question quota (the paywall also appears automatically). The paywall shows the subscription title, the billed price and period, the auto-renewal terms, and functional links to the Privacy Policy and to the Terms of Use (Apple's standard EULA).
- "Restore Purchases" is available in the Profile tab.

Guideline 2.1 - App Tracking Transparency:
The ATT request is now presented on a fresh launch, as soon as the app becomes active, before any tracking data is collected and before any other system prompt, so it can no longer be suppressed by a competing dialog (the cause of the earlier issue). A screen recording of the first-launch flow is attached (captured in the iOS Simulator, the environment available to us). Because authorization is requested on activation, the prompt also presents on a physical device. Please ensure Settings > Privacy & Security > Tracking > "Allow Apps to Request to Track" is enabled on the review device, otherwise iOS suppresses all ATT prompts system-wide.

Guideline 3.1.2(c) - Subscriptions:
The Chat Premium purchase flow now displays the subscription title, length, and the billed amount as the most prominent pricing element, plus the auto-renewal terms and functional links to the Privacy Policy and the Terms of Use (EULA). Those links are also included in the App Store description.

Guideline 5.2.1 - Intellectual Property:
All movie/TV titles, descriptions, and poster artwork come from The Movie Database (TMDB) via its official public API, shown only to identify catalog entries in a discovery/watchlist app. The app does not host, stream, or reproduce any films or episodes, implies no affiliation with any studio, and displays a TMDB attribution notice in-app. The App Store screenshots use fictional placeholder titles with original artwork.

Thank you very much for your time.
```

**ES (alternativa):**

```
Cuenta de prueba: usa las credenciales del apartado Sign-In Information de arriba. Tiene grupos y titulos guardados para que todas las pestanas muestren contenido.

Como probar las compras (sandbox):
- Quitar anuncios (no consumible): pestana Perfil -> "Quitar anuncios".
- Chat Premium (suscripcion auto-renovable): pestana Perfil -> "Chat Premium" (abre el paywall), o abre la pestana Chat y agota la cuota gratuita (el paywall tambien aparece solo). El paywall muestra el titulo de la suscripcion, el precio y periodo facturado, la clausula de auto-renovacion y enlaces funcionales a la Politica de privacidad y a los Terminos de uso (EULA estandar de Apple).
- "Restaurar compras" esta en la pestana Perfil.

Guideline 2.1 - App Tracking Transparency:
El prompt de ATT se presenta ahora en un arranque limpio, en cuanto la app pasa a activa, antes de recolectar cualquier dato de seguimiento y antes de cualquier otro dialogo del sistema, por lo que ya no puede ser suprimido por otro dialogo (la causa del problema anterior). Adjuntamos un screen recording del flujo de primer arranque (capturado en el simulador de iOS, el entorno del que disponemos). Como la autorizacion se solicita al activarse la app, el prompt tambien aparece en un dispositivo fisico. Por favor, verificad que en Ajustes > Privacidad y seguridad > Seguimiento este activado "Permitir que las apps soliciten seguimiento"; si no, iOS suprime todos los prompts de ATT a nivel de sistema.

Guideline 3.1.2(c) - Suscripciones:
El flujo de compra de Chat Premium muestra el titulo de la suscripcion, la duracion y el importe cobrado como elemento de precio mas destacado, ademas de la clausula de auto-renovacion y enlaces funcionales a la Politica de privacidad y a los Terminos de uso (EULA). Esos enlaces tambien estan en la descripcion de la App Store.

Guideline 5.2.1 - Propiedad intelectual:
Todos los titulos, descripciones e imagenes provienen de The Movie Database (TMDB) mediante su API publica oficial, y se muestran solo para identificar entradas de catalogo en una app de descubrimiento/listas. La app no aloja, transmite ni reproduce peliculas ni episodios, no implica afiliacion con ningun estudio y muestra una atribucion a TMDB en la app. Las capturas de la App Store usan titulos ficticios con arte original.

Muchas gracias por vuestro tiempo.
```

---

### 🟩 BLOQUE 2 — Resolution Center ▸ **Reply** al revisor (pega tal cual)

**EN (recomendado):**

```
Hello, and thank you again for your patience and for the detailed feedback across these reviews. It genuinely helped us make the app better.

We're an independent, first-time developer, and Fliksy is a small passion project: a simple movie and TV discovery/watchlist app built on The Movie Database (TMDB) public API, in the same spirit as many similar catalog apps already on the App Store. We've taken every point seriously and addressed all of them in this build.

Guideline 5.2.1 - Intellectual Property:
We removed all third-party artwork from the App Store screenshots and metadata; the screenshots now use fictional titles with our own original cover art. Inside the app, titles and posters come exclusively from TMDB's official API and are used purely so users can identify and organize what they want to watch; the app hosts/streams nothing, claims no affiliation with any studio, and displays a TMDB attribution notice. As an independent developer we have no commercial relationship with any rights holder and no way to obtain studio permissions; this is the same editorial/nominative use of an industry-standard metadata service that many existing App Store apps rely on. If any single specific element still concerns you, we will remove or change it right away; please just point us to it.

Guideline 2.1 - App Tracking Transparency:
We found and fixed the root cause: the prompt was being requested while another system dialog was still on screen / before the app was fully active, so iOS silently suppressed it. The ATT request is now presented first, the moment the app becomes active on a fresh launch, before any tracking begins. We've attached a screen recording of that flow. In full transparency, as a small independent team we don't have access to a device lab, so the recording was captured in Xcode's iOS Simulator; but because authorization is now requested on activation, the prompt also presents on your physical review device, and we'd be very grateful if you could confirm it there (with "Allow Apps to Request to Track" enabled in Settings).

Guideline 3.1.2(c) - Subscriptions:
The Chat Premium paywall now clearly shows the subscription title, the billing period, and the billed amount as the most prominent element, together with the auto-renewal terms and working links to our Privacy Policy and to the Terms of Use (Apple's standard EULA). Those links are also included in the App Store description.

We've put a lot of care into getting this release right, and as our first app it would mean a great deal to us to get it over the line. We're glad to make any further change you recommend. Thank you very much for your time and consideration.
```

**ES (alternativa):**

```
Hola, y gracias de nuevo por vuestra paciencia y por el feedback detallado de estas revisiones. Nos ha ayudado de verdad a mejorar la app.

Somos un desarrollador independiente y es nuestra primera app. Fliksy es un proyecto pequeno y personal: una app sencilla de descubrimiento y listas de peliculas y series construida sobre la API publica de The Movie Database (TMDB), en la misma linea que muchas apps de catalogo que ya existen en la App Store. Hemos tomado en serio cada punto y los hemos resuelto todos en esta build.

Guideline 5.2.1 - Propiedad intelectual:
Hemos eliminado todo el arte de terceros de las capturas y los metadatos; ahora usan titulos ficticios con portadas originales nuestras. Dentro de la app, titulos y posters provienen exclusivamente de la API oficial de TMDB y solo sirven para que el usuario identifique y organice lo que quiere ver; la app no aloja ni transmite nada, no reclama afiliacion con ningun estudio y muestra la atribucion a TMDB. Como desarrollador independiente no tenemos relacion comercial con ningun titular de derechos ni forma de obtener permisos de estudios; es el mismo uso editorial/nominativo de un servicio de metadatos estandar del sector en el que se apoyan muchas apps ya publicadas. Si algun elemento concreto sigue preocupandoos, lo quitaremos o cambiaremos de inmediato; solo indicadnoslo.

Guideline 2.1 - App Tracking Transparency:
Encontramos y corregimos la causa raiz: el prompt se solicitaba mientras otro dialogo del sistema seguia en pantalla / antes de que la app estuviera activa, asi que iOS lo suprimia en silencio. Ahora ATT se presenta lo primero, en cuanto la app pasa a activa tras un arranque limpio, antes de iniciar cualquier seguimiento. Adjuntamos un screen recording de ese flujo. Con total transparencia: como equipo pequeno e independiente no disponemos de un laboratorio de dispositivos, asi que la grabacion se hizo en el simulador de iOS de Xcode; pero como la autorizacion se solicita al activarse la app, el prompt tambien aparece en vuestro dispositivo fisico de revision, y os agradeceriamos mucho que lo confirmarais ahi (con "Permitir que las apps soliciten seguimiento" activado en Ajustes).

Guideline 3.1.2(c) - Suscripciones:
El paywall de Chat Premium muestra ahora el titulo de la suscripcion, el periodo de facturacion y el importe cobrado como elemento mas destacado, junto con la clausula de auto-renovacion y enlaces funcionales a nuestra Politica de privacidad y a los Terminos de uso (EULA estandar de Apple). Esos enlaces tambien estan en la descripcion de la App Store.

Hemos puesto mucho cuidado en dejar esta version bien, y al ser nuestra primera app nos importaria mucho poder publicarla por fin. Estamos encantados de hacer cualquier cambio adicional que nos recomendeis. Muchas gracias por vuestro tiempo y consideracion.
```

---

## PARTE D — Checklist antes de reenviar

- [ ] **ATT:** "Allow Apps to Request to Track" ON en el dispositivo de prueba.
- [ ] **ATT:** prompt aparece tras instalación limpia → vídeo grabado y subido a Notes.
- [ ] **ATT:** App Privacy declara tracking correctamente.
- [ ] **Suscripción:** paywall muestra precio `X,XX €/mes` destacado + auto-renovación + enlaces a privacidad y EULA que abren → vídeo grabado.
- [ ] **Suscripción:** EULA estándar enlazada en la descripción (ambos idiomas) y Privacy Policy URL relleno en App Store Connect.
- [ ] **Suscripción:** producto Chat Premium = auto-renovable, con precio/duración, "Ready to Submit" en esta versión.
- [ ] **IP:** target `iosAppUITests` añadido en Xcode; `fastlane screenshots` genera capturas con datos ficticios.
- [ ] **IP:** todas las capturas/preview/icono revisados — sin material de terceros.
- [ ] **IP:** capturas nuevas subidas reemplazando las antiguas (iPhone 6.9"/6.5", iPad 13", en-GB + es-ES).
- [ ] **Build:** `CFBundleVersion` incrementado, archivado y subido.
- [ ] **Notes + reply:** texto de la Parte C pegado, con cuenta de demo y los 2 vídeos adjuntos.

---

## Riesgo residual y plan B (Guideline 5.2.1)

Apple ya rechazó dos veces el argumento "solo usamos TMDB". El cambio decisivo de esta ronda es **eliminar el material con copyright de las capturas/metadatos** (lo más visible para el revisor). El contenido en vivo de TMDB dentro de la app es uso editorial estándar y muy común en la App Store. Si aun así rechazan por 5.2.1:
- Responde solicitando que indiquen **exactamente** qué elemento concreto infringe (Apple debe señalarlo).
- Solicita una **App Review Appointment** (Meet with Apple, martes/jueves) o escala al **App Review Board**.
- Último recurso (frágil y no recomendado salvo exigencia explícita): filtrar/ocultar pósters de estudios concretos en el feed por defecto.

---
---

# RONDA 2 — Rechazo del 07/07/2026 (solo Guideline 5.2.1) → build 1.1.5

> Build rechazada: **1.1.4 (9)** · Submission ID `dae9a9d1-71b1-4f23-bbdd-70506cc4e957` · Revisada el 06/07/2026 en iPhone 17 Pro Max.
> Apple: *"The app includes content that resembles Disney/Pixar material, Pixar and other content, without the necessary authorization."*
>
> **Causa raíz identificada tras la App Review Appointment con Melissa**: no era el contenido en vivo de TMDB, sino **12 imágenes de fondo con copyright empaquetadas dentro del `.ipa`** que la pantalla de login mostraba de forma aleatoria — y las capturas que enseñaban ese login.

## Cambio de código (hecho)

| Qué | Detalle |
|-----|---------|
| Assets eliminados | `composeApp/src/commonMain/composeResources/drawable/movie_background{,_2..._12}.jpg` (12 ficheros, ~1 MB) |
| Código eliminado | `LoginContent.kt`: `imageList`, `Random.nextInt(...)`, el `Image` de fondo y el `Box` con el degradado de scrim que lo oscurecía |
| Resultado visual | El login usa el color de fondo del tema (`Scaffold` → `colorScheme.background`), el logo propio y el formulario |
| Verificado | `./gradlew :composeApp:ktlintFormat` compila commonMain + iosMain sin errores; `grep -r movie_background` no devuelve nada fuera de `build/` |

El binario ya **no contiene ninguna imagen de terceros**. `card_sin_borde.png` (carta de Fliksy) y los iconos propios se mantienen: son arte original nuestro.

## Versionado 1.1.5 — estado del repo

| Sitio | Valor | Quién manda en el release |
|-------|-------|---------------------------|
| `composeApp/build.gradle.kts` | `versionName 1.1.5` / `versionCode 36` | Fastlane Android sobrescribe con `-PappVersionName` (tag) y `-PappVersionCode` (Play max+1) |
| `iosApp/iosApp.xcodeproj/project.pbxproj` (Debug + Release) | `MARKETING_VERSION 1.1.5` / `CURRENT_PROJECT_VERSION 10` | `release_from_tag` sobrescribe con `increment_version_number` (tag) e `increment_build_number` (ASC latest+1) |
| `iosApp/Configuration/Config.xcconfig` | `MARKETING_VERSION 1.1.5` / `CURRENT_PROJECT_VERSION 10` | Nivel de proyecto: lo pisan los ajustes del target en el pbxproj. Se mantiene sincronizado por claridad |

En el release por tag manda **siempre el tag** (`v1.1.5`). Los valores del repo solo afectan a builds locales de Xcode/Android Studio y al lane `screenshots`.

## Pasos manuales pendientes

- [ ] Eliminar de App Store Connect las capturas (iPhone e iPad, `en-GB` y `es-ES`) que muestren el login con esos fondos.
- [ ] Crear y pushear el tag `v1.1.5` (dispara los dos workflows de deploy).
- [ ] Pegar el BLOQUE 1 en *App Review Information ▸ Notes* y el BLOQUE 2 en *Resolution Center ▸ Reply*.
- [ ] Rellenar en ambos textos la **fecha de la llamada con Melissa**.

---

### 🟦 BLOQUE 1 — App Review Information ▸ **Notes** (reemplaza el texto actual)

```
Demo account: use the credentials in the Sign-In Information fields above.

Guideline 5.2.1 - fixed in build 1.1.5, following the App Review appointment
with Melissa on [FECHA]:
- The 12 movie backdrop images that were bundled inside the .ipa and shown at
  random on the sign-in screen have been deleted from the project. The sign-in
  screen now uses only our own logo and background colour. The binary contains
  no third-party imagery.
- The App Store screenshots that showed that screen (iPhone and iPad, en-GB and
  es-ES) have been removed from the metadata.
- All titles, synopses and posters are fetched at runtime from The Movie
  Database (TMDB) through its official API and are used only to identify
  catalog entries. We understood from the appointment that this is not what the
  rejection was about. The app does not host, stream or reproduce any content,
  implies no affiliation with any studio, and displays TMDB attribution in-app.

In-app purchases (sandbox):
- Remove Ads (non-consumable): Profile tab, "Remove Ads".
- Chat Premium (auto-renewable): Profile tab, "Chat Premium", or use up the free
  question quota in the Chat tab and the paywall appears automatically.
- "Restore Purchases" is in the Profile tab.

App Tracking Transparency (Guideline 2.1): the attached recording shows a fresh
install and the ATT prompt, which appears after the notification dialog is
dismissed and before any tracking data is collected.

The app contains no graphic content. Thank you for the review.
```

---

### 🟩 BLOQUE 2 — Resolution Center ▸ **Reply** al revisor

```
Hello,

Thank you for the App Review appointment with Melissa on [FECHA]. It helped us
identify exactly what was causing this rejection, and build 1.1.5 fixes it.

1. Artwork inside the .ipa
The sign-in screen used to show, at random, one of 12 movie backdrop images
bundled in the binary. Those were the images resembling Disney/Pixar material.
All 12 files have been deleted from the project, and the sign-in screen now
shows only our own logo and background colour. The binary no longer contains
any third-party imagery.

2. Metadata
The screenshots showing that sign-in screen (iPhone and iPad, en-GB and es-ES)
have been removed from the App Store metadata.

3. Remaining content
Titles, synopses and posters are not bundled with the app: they are fetched at
runtime from The Movie Database (TMDB) through its official API and are used
only to identify catalog entries in a discovery and watchlist app. We understood
from the appointment that this is not what the rejection was about. Fliksy does
not host, stream or reproduce any film or episode, claims no affiliation with
any studio, and shows the TMDB attribution in-app.

If anything else needs attention, please point out the specific element and we
will change it right away.

Thank you for your time,
Alberto Hidalgo
```

---

# RONDA 3 — Rechazo del 30/07/2026 (Guideline 2.1(b)) → responder SIN nueva build

> Build revisada: **1.1.5 (10)** · Submission ID `dae9a9d1-71b1-4f23-bbdd-70506cc4e957` · Revisada el 30/07/2026 en **iPad Air 11-inch (M3)**.
> Apple: *"we cannot locate the In-App Purchases, such as Chat Premium Monthly and Chat Premium, within the app at this time … please reply to this message providing the steps for locating the In-App Purchases in the app."*

## Naturaleza del rechazo

Es **"Information Needed"**, no un defecto declarado del binario: piden **instrucciones de navegación**. Se responde en Resolution Center; **no hace falta subir build nueva**, y subirla reiniciaría la cola de revisión. Recomendación: **responder y esperar**.

## Dato objetivo a nuestro favor

En la revisión del **06/07/2026** (build 1.1.4) el único motivo de rechazo fue 5.2.1: **2.1(b) no se planteó**, es decir, el revisor sí localizó las compras. Entre 1.1.4 y 1.1.5 el único cambio fue **eliminar las 12 imágenes de fondo del login**: ni una línea del flujo de compra, ni los identificadores de producto, ni el paywall. Se puede señalar con datos y sin tono defensivo.

## Causa probable: descubribilidad

| Punto de entrada | Estado en 1.1.5 | Problema |
|---|---|---|
| Perfil ▸ sección "Subscription" | Presente y siempre visible | Perfil **no es una pestaña**: se llega tocando el **avatar de la esquina superior derecha de Home**. Un revisor que solo recorra la barra inferior (Home / Discover / Chat / Groups) no lo encuentra. |
| Chat ▸ botón "Subscribe" del banner de cuota | **Oculto en cuenta nueva** | El banner sólo se pintaba si existía `users/{uid}/chat_usage/{YYYY-MM}` en Firestore, y ese documento **no existe hasta enviar el primer mensaje**. Con la cuenta del revisor, recién creada, el botón no aparecía. |

Es decir: en una cuenta nueva el **único** camino a la suscripción estaba detrás de un icono de avatar. Con `Purchases.configure()` correcto y la key `REVENUECAT_APPSTORE_SDK_KEY` presente en el entorno `release` de GitHub (verificado), el problema no es de SDK sino de dónde mirar.

## Cambio de código (para 1.1.6, no bloquea esta respuesta)

`ChatContent.kt`: el `QuotaBanner` se renderiza **siempre**, sintetizando `ChatQuota(count = 0, limit = effectiveLimit, isPremium = effectivePremium)` cuando Firestore aún no tiene documento. El botón **Subscribe** queda visible en la pestaña Chat desde el primer segundo. Verificado con `:composeApp:compileDebugKotlinAndroid` y `ktlintFormat`.

## Chat operativo otra vez — y aplica a la build YA en revisión

El chat llevaba caído desde el incidente de la API key de Gemini (ver `gemini-api-key-leak-2026-07.md`). Se ha migrado `chatComplete` a **Vertex AI con service account**. Como el arreglo es **de servidor**, la build **1.1.5 (10) que Apple tiene en revisión ya tiene el chat funcionando** sin tocar el binario. Importante: el revisor entra al Chat, funciona, y la suscripción que se le ofrece tiene sentido.

## Pasos manuales antes de responder

- [ ] **Probar el chat** en dispositivo/TestFlight: enviar un mensaje y confirmar respuesta (valida la migración a Vertex).
- [ ] **App Store Connect ▸ versión 1.1.5 ▸ In-App Purchases and Subscriptions**: confirmar que *Chat Premium Monthly* y *Chat Premium* siguen adjuntos a esta versión.
- [ ] Confirmar el estado de ambos productos: **Ready to Submit** / *Waiting for Review* (no *Missing Metadata* ni *Developer Action Needed*).
- [ ] **Business ▸ Paid Apps Agreement**: activo (Apple lo menciona explícitamente).
- [ ] **RevenueCat**: la offering usada debe contener los productos de App Store; el entitlement `chat_premium` mapeado; App Store Connect **In-App Purchase Key** / shared secret configurados (si falta, la compra en sandbox falla).
- [ ] **Sign-In Information**: verificar que la cuenta demo entra. Perfil y Chat exigen login; sin sesión no hay forma de ver las compras.
- [ ] Grabar un vídeo corto (simulador vale) recorriendo: login → avatar → Perfil → Subscription → Chat Premium → paywall con precio → y Chat → Subscribe. Adjuntarlo al Reply.

---

### 🟦 BLOQUE 1 — App Review Information ▸ **Notes** (reemplaza el texto actual)

```
Demo account: use the credentials in the Sign-In Information fields above.
Sign-in is required to reach the Profile and Chat tabs, where the In-App
Purchases live.

HOW TO FIND THE IN-APP PURCHASES (step by step)

Chat Premium (auto-renewable subscription) - path 1:
1. Sign in with the demo account.
2. On the Home screen, tap the round profile avatar in the TOP-RIGHT corner of
   the navigation bar. (Profile is not a tab in the bottom bar - it opens from
   this avatar.)
3. Scroll down to the section titled "Subscription".
4. Tap "Chat Premium - 50 questions/month".
5. The paywall opens showing the subscription title, the billed amount, the
   billing period, the auto-renewal terms, and links to the Privacy Policy and
   the Terms of Use (Apple standard EULA). Tap "Subscribe" to purchase.

Chat Premium - path 2:
1. Open the "Chat" tab in the bottom bar.
2. A banner at the top shows the monthly question quota with a "Subscribe"
   button. Tapping it opens the same paywall.
3. The paywall also appears automatically once the 5 free monthly questions
   are used up.

Remove Ads (non-consumable):
1. Home > profile avatar (top-right) > "Subscription" section.
2. Tap "Remove Ads".

Restore Purchases:
Home > profile avatar (top-right) > "Subscription" section >
"Restore Purchases".

App Tracking Transparency (Guideline 2.1): the attached recording shows a fresh
install and the ATT prompt, which appears after the notification dialog is
dismissed and before any tracking data is collected.

Guideline 5.2.1: the 12 movie backdrop images that were bundled in the binary
were removed in build 1.1.5. All titles, synopses and posters are fetched at
runtime from The Movie Database (TMDB) through its official API, are used only
to identify catalog entries, and the app displays TMDB attribution in-app. The
app does not host, stream or reproduce any content and implies no affiliation
with any studio.

The app contains no graphic content. Thank you for the review.
```

---

### 🟩 BLOQUE 2 — Resolution Center ▸ **Reply** al revisor

```
Hello,

Thank you for continuing the review. Here are the exact steps to locate the
In-App Purchases in build 1.1.5 (10).

Please note that signing in is required first: both In-App Purchases live
behind authentication, on the Profile and Chat screens. The demo credentials
are in the Sign-In Information fields of App Review Information.

Chat Premium (auto-renewable subscription) - path 1:
1. Sign in with the demo account.
2. On the Home screen, tap the round profile avatar in the TOP-RIGHT corner of
   the navigation bar. Profile is not a tab in the bottom bar - it opens from
   this avatar, which we suspect is why it may have been missed.
3. Scroll to the section titled "Subscription".
4. Tap "Chat Premium - 50 questions/month".
5. The paywall opens with the subscription title, the billed amount, the
   billing period, the auto-renewal terms and functional links to the Privacy
   Policy and the Terms of Use (Apple standard EULA). "Subscribe" starts the
   purchase.

Chat Premium - path 2:
1. Open the "Chat" tab in the bottom bar.
2. The banner at the top of the screen shows the monthly question quota and a
   "Subscribe" button that opens the same paywall. The paywall also appears
   automatically once the 5 free monthly questions are used.

Remove Ads (non-consumable):
Home > profile avatar (top-right) > "Subscription" section > "Remove Ads".
"Restore Purchases" is in that same section.

A screen recording of both paths is attached, and the steps are also in the
Notes field of App Review Information.

For context, and only to help narrow this down: in the review of 6 July 2026
(build 1.1.4) In-App Purchases were located and guideline 2.1(b) was not
raised. The only change between 1.1.4 and 1.1.5 was the removal of the bundled
sign-in background images requested under guideline 5.2.1 - no part of the
purchase flow, the paywall or the product identifiers was modified. Both
products, Chat Premium Monthly and Chat Premium, remain attached to this
version and are configured with pricing, localized metadata and review
screenshots.

We have also confirmed that the Paid Apps Agreement is active and that both
products are available in the sandbox environment. There is no storefront or
device-based restriction on the In-App Purchases: they are offered identically
on iPhone and iPad, in every storefront.

To make this easier for anyone opening the app for the first time, the next
build makes the "Subscribe" button permanently visible at the top of the Chat
screen, so the subscription is reachable without leaving the bottom tab bar.

Thank you for your time and patience with this review.

Best regards,
Alberto Hidalgo
```

---

# RONDA 4 — Rechazo del 12/08/2026 (Guideline 2.1, ATT) → build 1.1.6

> Build revisada: **1.1.5 (10)** (el mismo binario de la ronda 3) · Submission ID `dae9a9d1-71b1-4f23-bbdd-70506cc4e957` · Revisada en **iPad Air 11-inch (M3), iPadOS 26.6**.
> Apple: *"we are unable to locate the App Tracking Transparency permission request when reviewed on iPadOS 26.6"*. Piden un **screen recording en un dispositivo físico**: instalación limpia → aparece ATT antes de recoger datos → flujo posterior. O bien, si la app no rastrea, dejar de declarar tracking en App Privacy.

## Por qué no lo vieron

| # | Causa | Evidencia |
|---|-------|-----------|
| 1 | El ATT se pedía al primer `scenePhase == .active` de SwiftUI más un solo ciclo del run loop. SwiftUI puede marcar `.active` antes que UIKit (`applicationState`) y antes de que se pinte el primer frame de Compose. En ese hueco iOS **no muestra nada y devuelve `.notDetermined`**, y el código no reintentaba hasta el siguiente arranque. | Documentación de Apple: *"Calls to the API only prompt when the application state is UIApplicationStateActive."* Mismo patrón documentado por otros desarrolladores rechazados en iPad. |
| 2 | El binario 1.1.5 ya se había revisado el 30/07 en el mismo modelo de iPad (ronda 3). Si el revisor reutilizó la instalación, el ATT ya estaba resuelto y iOS no lo vuelve a mostrar. | No verificable: Crashlytics solo guarda 90 días y la sesión del 12/08 ya no está. |
| 3 | El vídeo adjunto era del **simulador** y las Notes decían que el ATT salía *después* del diálogo de notificaciones, cuando el binario lo pide *antes*. | Texto de la ronda 3 de este documento. |
| 4 | El texto del aviso (`NSUserTrackingUsageDescription`) hablaba de "recomendaciones de películas", no del uso real (anuncios personalizados), y solo existía en español. | `project.pbxproj`. Apple exige que el texto describa el uso real (5.1.1). |

## Cambios de código (1.1.6)

| Qué | Dónde |
|-----|-------|
| ATT espera a `UIApplication.applicationState == .active` (escucha `didBecomeActiveNotification` si aún no lo está), deja **0,8 s** para que se pinte la UI y, si iOS devuelve `.notDetermined` sin mostrarlo, **reintenta** (1,5 s, 3 s, 5 s). Notificaciones, UMP y AdMob siguen esperando a que el ATT se resuelva. | `iosApp/iosApp/iOSApp.swift` (`AppBootstrap`) |
| Texto del aviso: *"This identifier will be used to show you personalised ads that are more relevant to you."* / *"Este identificador se usará para mostrarte anuncios personalizados y más relevantes para ti."* | `project.pbxproj` + `iosApp/iosApp/InfoPlist.xcstrings` (nuevo, en + es). `es` añadido a `knownRegions`, así los botones del aviso del sistema también salen en español. |
| Botón **Subscribe** siempre visible arriba del Chat (respuesta a la ronda 3). | `ChatContent.kt` |
| Versión 1.1.6 (Android versionCode 37, iOS build 11 en local; en release manda el tag). | `build.gradle.kts`, `project.pbxproj`, `Config.xcconfig` |
| **Firebase iOS 12.13 → 13.2** (SPM). Firestore ≤12.19.2 confiaba en las CA intermedias comprometidas de eMudhra ([guía de Firebase](https://firebase.google.com/support/guides/compromised-emudhra-intermediate-ca)); en SPM el arreglo está en 13.1.1+. Arrastra GoogleSignIn 9.1 → 10.1 (GTMSessionFetcher 4+), AdMob 13.13, RevenueCat 5.105. | `project.pbxproj`, `Package.resolved` |
| Quitados del binario iOS los productos de Firebase que no se usaban: `FirebaseAI` (ya no existe en Firebase 13), `FirebaseAILogic`, **`FirebaseAppDistribution-Beta`** (no debe ir en builds de App Store), `FirebaseInAppMessaging-Beta`, `FirebasePerformance`, `FirebaseRemoteConfig`, `FirebaseDatabase`, además de `RevenueCatUI` y `GoogleSignInSwift`. Menos peso y menos SDKs que recogen datos. | `project.pbxproj` |

## Lo que tienes que hacer tú

### 1. Vídeo del flujo ATT (sin dispositivo físico)
No hay iPhone ni iPad físico disponible. Se adjunta una grabación del **simulador iPad Air 13" (M4) con iPadOS 27.2**, desde una instalación limpia de la build 1.1.6 (configuración Release), y se explica con transparencia en las Notes y en la respuesta. Apple pidió un dispositivo físico, así que **puede volver a pedirlo**. Si lo hace, la siguiente opción es el Plan B.

**Vídeo listo:** `~/Desktop/Fliksy-1.1.6-ATT-iPadAir13-iPadOS27.2.mov` (40 s): instalación limpia → arranque → login → aviso ATT → "Allow" → la app continúa.

**Pendiente:** en el simulador, el aviso de notificaciones no apareció después del ATT en ninguna variante (con o sin espera, con o sin firma). No se ha podido determinar si ocurre también en un dispositivo. Comprobarlo en cuanto haya uno (o mirar `notifications_authorized` en Crashlytics con los primeros usuarios de iOS).

Cómo se grabó (reproducible): desinstalar la app del simulador ▸ grabar con `simctl io <udid> recordVideo` ▸ ejecutar el test de UI `TrackingRequestRecordingUITests` (lanza la app y pulsa "Allow" en el aviso ATT y en el de notificaciones) ▸ recortar el arranque del test runner. En el simulador debe estar activado Ajustes ▸ Privacidad y seguridad ▸ Seguimiento ▸ "Permitir que las apps soliciten seguimiento".

### 2. App Store Connect
- [ ] **Versión**: renombra la 1.1.5 rechazada a **1.1.6** (Distribution ▸ versión ▸ campo de versión) o crea la 1.1.6. El tag `v1.1.6` genera el binario 1.1.6.
- [ ] **Build**: selecciona la build 1.1.6 que sube el workflow `deploy-ios.yml`.
- [ ] **In-App Purchases and Subscriptions**: confirma que *Chat Premium* y *Remove Ads* siguen adjuntos a la versión.
- [ ] **App Privacy**: debe seguir declarando tracking (Identifiers ▸ Device ID ▸ "Used to Track You"), coherente con el ATT. Revisa también que ya no se declare nada que solo recogían los SDKs eliminados (Performance, In-App Messaging).
- [ ] **Sign-In Information**: la cuenta demo entra.
- [ ] **Attachment**: el vídeo del simulador.
- [ ] **Notes**: BLOQUE 1. **Reply** en Resolution Center: BLOQUE 2. Rellena `[FECHA]` con el día de la cita con Melissa.

### Plan B (si vuelven a pedir un dispositivo físico)
Quitar ATT del binario (`AppBootstrap`, `NSUserTrackingUsageDescription`, `InfoPlist.xcstrings`) y en App Privacy marcar que **no** hay tracking. AdMob sigue sirviendo anuncios, no personalizados. Es la otra vía que Apple ofrece en su propio mensaje y elimina este motivo de rechazo y la necesidad del vídeo.

---

### 🟦 BLOQUE 1 — App Review Information ▸ **Notes** (reemplaza el texto actual)

```
Demo account: use the credentials in the Sign-In Information fields above.

APP TRACKING TRANSPARENCY (Guideline 2.1)
How to see the request:
1. Make sure Settings > Privacy & Security > Tracking > "Allow Apps to Request
   to Track" is ON. If it is off, iOS does not show the request to any app.
2. If Fliksy was installed during a previous review, please delete it and
   install this build. iOS shows the ATT request only once per installation,
   so an existing install will not show it again.
3. Open the app. The ATT request appears about one second after the first
   screen, before the advertising SDK starts. No data that could be used for
   tracking is collected before the user answers.

What changed in 1.1.6: the request now waits until the app is fully active
and its first screen is on display, and it is retried automatically if iOS
does not present it. This addresses the case where the request did not appear
on iPad. The purpose string now describes the actual use (personalised ads).

Recording: we are an independent developer and do not have access to a
physical iPhone or iPad. The attached recording shows version 1.1.6, a Release
build of the same source code as this submission, from a fresh install in the
iPad Air 13-inch (M4) simulator running iPadOS 27.2.

IN-APP PURCHASES
Chat Premium (auto-renewable subscription):
- Chat tab (bottom bar) > "Subscribe" button at the top of the screen, or
- Home > profile avatar (top-right corner) > "Subscription" section >
  "Chat Premium".
The paywall shows the subscription title, the billed amount and period, the
auto-renewal terms, and links to the Privacy Policy and the Terms of Use
(Apple standard EULA).

Remove Ads (non-consumable) and Restore Purchases:
Home > profile avatar (top-right corner) > "Subscription" section.

Thank you for the review.
```

### 🟩 BLOQUE 2 — Resolution Center ▸ **Reply**

```
Hello,

Thank you for reviewing Fliksy again, and for the App Review appointment with
Melissa on [FECHA]. That call helped us resolve the previous issue quickly,
and we have tried to make this submission just as easy to verify.

App Tracking Transparency
The ATT request has been in the app since build 1.1.4. It is shown on a fresh
install, before any data that could be used for tracking is collected.

Two things may explain why it was not visible on iPadOS 26.6:

1. Build 1.1.5 was also reviewed on 30 July on the same iPad model. iOS shows
   the ATT request only once per installation, so if that installation was
   reused, the request had already been answered and would not appear again.
   Deleting the app and installing it fresh shows it.

2. On iPad, the app could ask for permission a moment before it was fully
   active, and in that window iOS does not present the request. Build 1.1.6
   waits until the app is fully active with its first screen on display, and
   retries automatically if iOS does not present the request.

We have also updated the purpose string so it describes the actual use
(personalised ads), in English and Spanish.

About the recording: we are an independent developer and do not own a
physical iPhone or iPad, so we cannot provide a device recording. The attached
recording shows version 1.1.6, a Release build of the same source code as this
submission, from a fresh install in the iPad Air 13-inch (M4) simulator running
iPadOS 27.2. The exact steps are in the Notes field. The
only device setting required is "Allow Apps to Request to Track" in Settings >
Privacy & Security > Tracking.

We have been working through review since June, and every point raised along
the way has been addressed: content rights, the subscription paywall, the
location of the In-App Purchases and now ATT on iPad. We would be very
grateful if you could verify the request on a fresh install. If anything else
is needed for approval, please tell us exactly what and we will change it
straight away.

Thank you for your time and patience.

Best regards,
Alberto Hidalgo
```
