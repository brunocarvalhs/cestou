# Task: Criar o app iOS nativo do Cestou (iPhone e iPad) com paridade funcional da develop

- **Slug:** ios-app-port
- **Autor do plano:** Code-Planner (SDD)
- **Data:** 2026-11-26
- **Status:** ready. Fases 0–6 podem ser desenvolvidas já; validação real de Sign in with Apple, compra no sandbox da App Store e TestFlight ficam para janeiro/2027, quando a conta Apple Developer paga existir (§9).
- **Versão-alvo:** iOS `1.0.0` (versionamento próprio; o Android não muda de versão)
- **Tipo de mudança:** feature (novo produto em outro repositório)
- **Impacto público (módulo):** none no Android · additive no backend compartilhado (app iOS no Firebase, novas chaves de Remote Config)

## 1. Contexto e Motivação
- O Cestou só existe para Android (`settings.gradle.kts`: 1 app, 14 módulos core, 10 features, 1 wear; cerca de 47 mil linhas de Kotlin em `src/main`). O pedido é um app iOS nativo, 100% Swift, para iPhone e iPad, em uma pasta separada `cestou-ios`, com o mesmo comportamento da `develop`.
- Pedido do usuário: "com base no código atual do cestou, crie uma versão em outra pasta cestou-ios um projeto iOS para iphone e tablets, totalmente em swift funcional igual a develop".
- Decisões tomadas com o usuário nesta sessão:
  1. **Escopo:** iPhone e iPad, entregue em fases. watchOS, App Intents/Siri (equivalente a `core:appfunctions`) e widgets ficam como epics futuros.
  2. **Assinatura:** StoreKit 2 **só local**. O PRO do iOS não depende do Android: quem assinou no Android não tem PRO no iPhone.
  3. **Plataforma:** iOS 17+ com SwiftUI e Observation (`@Observable`).
  4. **IA:** igual ao Android. As chaves vêm do build (`.xcconfig`, equivalente ao `.env`) e o Remote Config pode sobrepor. A exposição descrita em `architecture/04-integracoes-externas.md:36-50` foi aceita e se repete no iOS.
- Rastreabilidade principal: `architecture/01-visao-geral-arquitetura.md:5-36`, `architecture/02-regras-de-negocio.md:5-57`, `architecture/03-modelos-de-dominio.md`, `architecture/04-integracoes-externas.md:5-97`.

## 2. Escopo
- **Inclui (paridade com o app de celular Android):**
  - Auth: e-mail/senha (cadastro, login, reset), Google, **Sign in with Apple** e os demais provedores atrás das mesmas flags. Inclui Welcome e CompleteName (`WelcomeScreen`, `EmailSignInScreen`, `EmailSignUpScreen`, `PasswordResetScreen`, `CompleteNameScreen`).
  - Listas: criar, editar, duplicar, reabrir, excluir (uma ou várias), favoritar, ordenar, entrar por código curto, link e QR, compartilhar, orçamento e meta mensal (`ShoppingScreen`, `ShoppingDetailScreen`, `ShoppingDetailPagerScreen`, `ShoppingSettingsScreen`).
  - Produtos: CRUD, verificação de duplicidade, catálogo `common-products`, ordenação, histórico de atividade, busca, receitas para lista e leitura de foto (`ProductScreen`).
  - Carrinho (`CartScreen`), histórico e insights de gasto (`HistoryScreen`, `SpendingInsightsScreen`), notificações entre membros (`NotificationsScreen`).
  - Chat com IA (Gemini e OpenRouter), com as 15 ações de agente, confirmação Aprovar/Recusar, histórico de conversas e configurações de IA (`AiChatScreen`, `AiHistoryScreen`, `AiSettingsScreen`).
  - Assinatura StoreKit 2: paywall (inclusive multi-planos), gerenciar assinatura e gates PRO (`PaywallScreen`, `ManageSubscriptionScreen`).
  - Perfil e Configurações: tema, idioma, moeda, notificações e lembrete, dados (opt-out de analytics, excluir dados, excluir conta), conteúdo legal, licenças e novidades da versão.
  - Feedback: NPS, CSAT, sentimento e pedido de avaliação na loja (`FeedbackSurveyScreen`), além de force update (`ForceUpdateBlockedScreen`).
  - Telemetria: Firebase Analytics com os **mesmos** nomes de evento, tela e parâmetro, além de Crashlytics e Performance.
  - Idiomas `pt-BR`, `en` e `es` (as três pastas `values*` atuais).
  - Layout adaptativo para iPad (split view com lista e detalhe), Dynamic Type, Dark Mode e VoiceOver.
- **Exclui:**
  - watchOS e o pareamento estilo WhatsApp (`PairingWearScreen`, `LinkPhoneWearScreen`, `LinkWearDeviceScreen`, `PhoneWearPairingScreen`, sdd-054/055). A tela de "vincular relógio" não aparece no iOS.
  - App Intents/Siri/Atalhos (equivalente às 18 flags `feat_app_functions_*` em `RemoteConfigKeys.kt:80-144`) e widgets.
  - PRO compartilhado entre plataformas (decisão 2). Sem validação no servidor e sem App Store Server API.
  - Mudanças no app Android, em `firestore.rules` ou em Cloud Functions.
  - Proxy de IA no servidor (decisão 4).

## 3. Impacto Arquitetural

### 3.1 Repositório e build
- Pasta irmã `../cestou-ios` (fora do repo Android), com git próprio e branch padrão `develop`.
- **XcodeGen** (`project.yml`) gera o `.xcodeproj`, e o `.xcodeproj` não é versionado. Isso evita conflito no `project.pbxproj`. Pré-requisito: `brew install xcodegen swiftlint` (nenhum dos dois está instalado; Xcode 27.2 está).
- Modularização em **um Swift Package local `CestouKit`** com um target por módulo Gradle. Assim, a Dependency Rule do Konsist (`app/src/test/.../architecture/ArchitectureTest.kt`) vira regra do compilador: um target só importa o que declara.
- **Desvios registrados na implementação (2026-11-26):** (1) `lottie-spm` entrou como dependência para a animação da Welcome ficar igual à develop (`WelcomeScreen.kt:262-280`); (2) o target de `:core:data` chama `CoreDataLayer`, porque `CoreData` colide com o framework da Apple.
- Dependências SPM: `firebase-ios-sdk` (Auth, Firestore, RemoteConfig, Analytics, Crashlytics, Performance, Storage se usado) e `GoogleSignIn-iOS`. **Nenhuma outra.** Gemini e OpenRouter usam REST via `URLSession`, porque o SDK `generative-ai-swift` foi descontinuado. QR usa CoreImage, OCR usa Vision, e câmera e scanner usam VisionKit.

### 3.2 Mapa de módulos Android → iOS

| Gradle | Target SPM | Observação |
|---|---|---|
| `:core:common` | `CoreCommon` | utilitários, `Result`/erros, formatadores de moeda e data |
| `:core:domain` | `CoreDomain` | modelos e protocolos puros, sem `import Firebase` |
| `:core:data` | `CoreData` | Firestore, UserDefaults, armazenamento em arquivo; `wearable/` fica fora |
| `:core:network` | `CoreNetwork` | `HTTPClient` com retry e timeout lidos de `api_retry_*` e `api_request_timeout_seconds` |
| `:core:auth` | `CoreAuth` | FirebaseAuth, GoogleSignIn, AuthenticationServices |
| `:core:remote-config` | `CoreRemoteConfig` | mesmas chaves e defaults de `RemoteConfigKeys.kt`/`RemoteConfigDefaults.kt` |
| `:core:analytics` | `CoreAnalytics` | `AnalyticsTracker`, sanitizer e as 170 constantes de `AnalyticsEvents.kt` |
| `:core:ai` | `CoreAI` | `AgentAction`, `AgentActionUseCase`, `AiSession`, `ApprovalRequest` |
| `:core:billing` | `CoreBilling` | StoreKit 2 (`Product`, `Transaction.currentEntitlements`, `Transaction.updates`) |
| `:core:theme` / `:core:ui` | `DesignSystem` | tokens de cor e tipografia do M3 traduzidos e componentes `App*` |
| `:core:navigation` | `AppNavigation` | `enum Route: Hashable` e deeplinks `cestou://` |
| `:feature:*` | `Feature<Nome>` | mesmas 10 features, sem `ai-agent` → `FeatureAIAgent` |
| `:app` | target Xcode `Cestou` | Composition Root, `@main`, `AppDelegate` do Firebase |
| `:core:appfunctions`, `:wear` | — | fora do escopo |

### 3.3 Anatomia de uma feature (espelha `architecture/01-visao-geral-arquitetura.md:25-36`)
```
CestouKit/Sources/FeatureShopping/
├── Domain/        modelos da feature, protocolos de repositório, use cases (struct + callAsFunction)
├── Data/          RepositoryImpl, DTOs Firestore (toMap/fromMap), mappers
├── Presentation/  View (SwiftUI) + Content (stateless) + Store (@Observable) + State + Intent
├── Navigation/    rotas da feature e builder de destinos
└── DI/            fábrica da feature (recebe dependências do Composition Root)
```

### 3.4 Padrão MVI em Swift
- `State`: `struct` `Equatable` e imutável, como o `UiState` Kotlin.
- `Intent`: `enum` com associated values, como a `sealed interface` Kotlin.
- `Store`: `@MainActor @Observable final class`, com `send(_ intent:)` e um único `private(set) var state`. Efeitos rodam em `Task` com cancelamento guardado. Eventos de efeito único (navegar, toast) saem por `AsyncStream<Effect>`, equivalente ao `Channel`/`SharedFlow`.
- Inversão Screen/Content (memória `project_compose_components_refactor`): `XScreen` liga o Store, e `XContent(state:onIntent:)` é puro e testável em Preview e snapshot.
- Observação de dados: os repositórios expõem `AsyncThrowingStream<T, Error>` a partir de `addSnapshotListener`, equivalente ao `callbackFlow`. O listener é removido no `onTermination`.

### 3.5 DI
- Sem framework. Um `AppContainer` (Composition Root no target `Cestou`) cria os singletons, como o `@Singleton` do Hilt, e cada feature expõe `struct FeatureXFactory { init(deps: FeatureXDependencies) }`, onde `FeatureXDependencies` é um `protocol` com só o que a feature consome.
- Injeção na View via `@Environment(\.featureXFactory)`. É proibido service locator global: a auditoria sdd-025 (A-01, `AgentRegistry`) já pegou esse problema no Android.
- O registro dos agentes de IA é feito por uma lista explícita montada no Container (`[any AgentActionUseCase]`), equivalente ao multibinding planejado em sdd-027. Nada de `object` global.

### 3.6 Diagrama
```
┌──────────────────────── Cestou (app target) ────────────────────────┐
│ CestouApp(@main) ─► AppContainer ─► RootView                         │
│                                   ├─ iPhone: TabView + NavigationStack│
│                                   └─ iPad:   NavigationSplitView      │
└───────────────┬─────────────────────────────────────────────────────┘
                │ factories (protocol deps)
   ┌────────────┼──────────────┬──────────────┬──────────────┐
FeatureShopping FeatureProducts FeatureCart  FeatureChat ─► FeatureAIAgent
   │  Store(@Observable) ◄─ Intent ── View                 │ Gemini/OpenRouter REST
   │      │ use cases                                      │ tool calling → AgentActionUseCase
   ▼      ▼                                                ▼
CoreDomain (protocols, models)  ◄── implementa ──  CoreData / CoreAuth / CoreBilling
                                                     │ Firestore (offline cache)
                                                     │ RemoteConfig · Analytics · StoreKit 2
                                                     ▼
                                   Firebase (MESMO projeto do Android)
```

### 3.7 Equivalências de plataforma

| Android | iOS | Diferença de comportamento |
|---|---|---|
| Hilt `@Singleton` | instância única no `AppContainer` | — |
| Coroutines + `Dispatchers.IO` | `async/await`, `actor` para estado mutável compartilhado | I/O nunca no `@MainActor` |
| DataStore Preferences (`SettingsRepositoryImpl`, `ChatModule.kt:76`) | `UserDefaults` (configurações) e JSON `Codable` em `Application Support` (histórico de chat) | — |
| `customApiKey` (BYOK) em DataStore | **Keychain** | mais seguro que no Android |
| WorkManager (`ShoppingReminderScheduler.kt`) | `UNCalendarNotificationTrigger` diário (18:00 padrão) | não precisa de worker |
| Serviço `shortService` (`AiTurnService`) | `UIApplication.beginBackgroundTask` (cerca de 30 s) + notificação local | **turno longo em segundo plano pode ser cortado antes**; documentar como limitação |
| ML Kit Text Recognition | `VNRecognizeTextRequest` (Vision) e fallback Gemini Vision (`feat_ai_vision_fallback_enabled`) | — |
| Play Billing | StoreKit 2 | PRO local por Apple ID (ver §8) |
| Play In-App Review (`PlayReviewLauncher`) | `@Environment(\.requestReview)` | iOS limita a 3 pedidos por ano; as regras de marco (3ª compra, 14 dias, 120 dias) continuam valendo |
| Play App Update / force update | Remote Config + link da App Store | chave nova (§4.4) |
| Navigation3 `NavKey` (`MobileRoutes.kt:12-134`) | `enum Route: Hashable, Codable` + `NavigationPath` | — |
| `testTag` | `accessibilityIdentifier` com **o mesmo valor** | flows Maestro reaproveitáveis (memória `feedback_maestro_testtag`) |
| `strings.xml` (606 strings × 3 idiomas) | `Localizable.xcstrings` por target | converter `%1$s` → `%1$@` |

## 4. Contratos e Interfaces

### 4.1 Contrato de dados Firestore (crítico: os dois apps escrevem nos mesmos documentos)
O iOS precisa ler e escrever **exatamente** o mesmo formato que o Android. Nada de `Codable` automático do FirebaseFirestoreSwift: `toMap`/`fromMap` são escritos à mão, espelhando os modelos Kotlin.

- `shopping/{id}` (`feature/shopping/.../data/model/ShoppingModel.kt:8-35`): `id`, `title`, `description`, `price: Double`, `status: String` (nome do enum `NEW|IN_PROGRESS|FINISH`), `users: [String]`, `roles: [String: String]` (`OWNER|EDITOR`), `createdAt: Int64` em **millis** (não `Timestamp`), `isFavorite`, `isCategorized`, `shortCode?`, `budget?`, `position: Int`, `emoji` (padrão `"🛒"`, `Shopping.kt:32`), `establishment?` e `finishedAt?` em millis.
- `shopping/{id}/products/{pid}` (`feature/products/.../data/model/ProductModel.kt:8-41`): `id`, `name`, `quantity: Double` (padrão de leitura 1.0), `price` (padrão de leitura 0.0), `isPurchased`, `category` (padrão `"Outros"`), `barcode?`, `unit` (padrão `"un"`), **`total` = price × quantity, gravado** e `history: [{userId, action: ADDED|EDITED|PURCHASED, timestamp}]`.
- `shortCodes/{code}` (`ShoppingRepositoryImpl.kt`, `resolveShortCode`/`ensureShortCodeIndex`): o iOS cria o índice ao criar ou compartilhar a lista, como o Android. Ele **não** implementa o fallback legado por query em `shopping` (`architecture/02-regras-de-negocio.md:19`), porque essa query será negada pelo AD-009. Ver §9, pergunta 5.
- `users/{uid}`, `users/{uid}/preferences/budget` (`monthlyGoal`), `notifications/{id}` e `common-products/{id}`: mesmos campos dos mappers `UserProfileMapper.kt`, `NotificationMapper.kt`, `MonthlyGoalRepositoryImpl` e `CommonProductModel.kt`. O implementador transcreve cada um no início da fase correspondente.
- Teste de contrato obrigatório: fixtures JSON geradas a partir dos `toMap()` Kotlin (um teste JVM novo **não** é criado no Android; as fixtures são escritas à mão a partir do código citado), e o iOS valida o round-trip `fromMap(toMap(x)) == x` com elas.

### 4.2 Domínio (CoreDomain, `public`, porque é consumido por todas as features)
```swift
public struct Shopping: Equatable, Identifiable, Sendable { /* campos de 4.1 */ public enum Status: String { case new = "NEW", inProgress = "IN_PROGRESS", finish = "FINISH" } }
public struct Product: Equatable, Identifiable, Sendable { public var total: Double { (price ?? 0) * quantity }; var addedBy/lastEditedBy/purchasedBy: String? }
public struct ProductActivity { enum Action: String { case added = "ADDED", edited = "EDITED", purchased = "PURCHASED" } }
public enum SubscriptionStatus { case free, pro }
public struct AppSettings { /* mesmos defaults de AppSettings.kt:7-20 */ }
public protocol SubscriptionRepository: Sendable { func observeStatus() -> AsyncStream<SubscriptionStatus> }
public protocol ShoppingRepository: Sendable { func observeAll(uid:) -> AsyncThrowingStream<[Shopping], Error>; func resolveShortCode(_:) async throws -> String? /* ... */ }
```
- Use cases: um `struct` por use case Kotlin, com o mesmo nome (43 listados por `find ... -name "*UseCase*.kt"`), `internal` na feature e `public` só os de `core/domain` (`SortProductsUseCase`, `ShoppingClearPurchasedUseCase`, `ProductsUseCase`, `ShareShoppingUseCase`).

### 4.3 IA (CoreAI + FeatureAIAgent)
```swift
public protocol AgentAction { var id: String { get }; var requiresPro: Bool { get }; var requiresConfirmation: Bool { get }; var parametersSchema: JSONSchema { get } }
public protocol AgentActionUseCase: Sendable { var action: AgentAction { get }; func execute(args: [String: JSONValue]) async throws -> JSONValue }
public protocol AiSession: Sendable { var activeAction: AsyncStream<String?> { get }; func awaitApproval(_ r: ApprovalRequest) async -> ApprovalDecision }
protocol AiProviderClient { func send(history: [AiHistoryTurn], tools: [AgentAction]) async throws -> AiResponse }  // GeminiREST, OpenRouterREST
```
- Mesmos 15 `id` de ação (`add_common_products_to_cart`, `add_multiple_products_to_cart`, `add_recipe_ingredients`, `clear_purchased_products`, `create_shopping_list`, `delete_multi_shopping_list`, `delete_shopping_list`, `get_all_shopping_lists`, `get_shopping_list_details`, `open_shopping_by_id`, `reopen_shopping_list`, `save_product_to_cart`, `search_products`, `search_recipes`, `update_shopping_list`) e o mesmo `SystemPrompts.kt`, copiado como recurso. Gate PRO e gate de confirmação ficam em **um** ponto de dispatch (`BaseAgent`), com timeout de aprovação de 2 minutos (`04-integracoes-externas.md:61`).

### 4.4 Remote Config (mesmo projeto; additive)
- Chaves reutilizadas sem mudança: todas as de `RemoteConfigKeys.kt:19-358` que se aplicam ao celular.
- **Novas chaves (additive, só lidas pelo iOS):**
  - `ios_app_min_build` (Int, default 0). `app_min_version_code` (`RemoteConfigKeys.kt:311`) é o versionCode do Android e não serve para o iOS.
  - `ios_app_store_url` (String). Destino do botão de force update.
- **Defaults que mudam por plataforma via condição `Platform == iOS` no console:** `auth_apple_enabled` = **true** no iOS. A diretriz 4.8 da App Store exige Sign in with Apple quando há login com Google (`RemoteConfigKeys.kt:50-59`; no Android o default é desligado, `02-regras-de-negocio.md:50`). O default local no app iOS também é `true`.
- `paywall_multi_plans_enabled` (`:42`) passa a valer também para o iOS, com product IDs da App Store (§9, pergunta 3).

### 4.4.1 Assinatura (StoreKit 2, espelho do Play)
- Play: um produto `pro_monthly` com base plans `monthly`, `semiannual` e `annual` (`core/billing/.../BillingConstants.kt:14-18`), consultados em `PlayBillingSubscriptionRepository.kt:142-148`.
- App Store: não existe base plan. Cada duração vira um produto auto-renovável dentro de **um** grupo de assinatura `Cestou PRO`:

  | Base plan Play | Product ID App Store | Duração |
  |---|---|---|
  | `monthly` | `br.com.brunocarvalhs.howmuch.pro.monthly` | 1 mês |
  | `semiannual` | `br.com.brunocarvalhs.howmuch.pro.semiannual` | 6 meses |
  | `annual` | `br.com.brunocarvalhs.howmuch.pro.annual` | 1 ano |

- O `CoreBilling` traduz cada product ID para o mesmo `basePlanId` do Android (`monthly|semiannual|annual`). Telas, `PlanUi.id` (`PaywallScreen.kt:206-207`, com `annual` pré-selecionado) e parâmetros de Analytics usam esse id, então os funis do GA4 ficam iguais nas duas lojas.
- **Preço nunca vai no código:** a tela mostra `Product.displayPrice`, como o Android usa o preço vindo do `ProductDetails`. O `R$ 9,90` em `PaywallScreen.kt:206` é só preview. Os preços da App Store Connect são copiados dos valores atuais do Play Console na hora de cadastrar (janeiro).
- Até janeiro, tudo roda contra o arquivo local `Cestou.storekit`, com os três produtos e preços iguais aos do Play. O StoreKit Testing do Xcode funciona no simulador sem conta paga.

### 4.5 Analytics
- Mesmos nomes de evento, tela (`AnalyticsScreen`), elemento (`AnalyticsElements`) e user property (`AnalyticsUserProperties`). Sem eventos novos, para manter os funis do GA4 comparáveis (memória `reference_ga4_explorations_dashboard`). A plataforma já sai do `platform` nativo do GA4.
- `screen_view` manual por destino (`ScreenTracker.kt`), com o automático desligado (`FirebaseAutomaticScreenReportingEnabled = NO` no Info.plist), igual ao `AndroidManifest.xml`.

### 4.6 Navegação e deeplinks
- `enum Route`, com um case por `NavKey` de `MobileRoutes.kt:12-134`, exceto `PairingWear`, `WearPairing`, `LinkPhone` e `LinkWearDevice`.
- URL scheme `cestou`: `cestou://chat/<sessionId>` (`AiChatLaunch.kt:11`) e link de entrada em lista (`JoinList(token)`). Universal Links ficam fora; ver §9, pergunta 6.

## 5. Regras de Negócio Aplicáveis

| # | Regra atual | Comportamento após a mudança | Origem (`arquivo:linha`) |
|---|---|---|---|
| 1 | Lista nova: `NEW`, `price = 0.0`, criador `OWNER`, `shortCode` com 6 caracteres `A–Z0–9` | idêntico no iOS | `02-regras-de-negocio.md:9`; `ShoppingCreateUseCase.kt` |
| 2 | Título e descrição vazios recebem textos padrão | idêntico, com strings localizadas | `02-regras-de-negocio.md:10` |
| 3 | Reabrir `FINISH` → `IN_PROGRESS` | idêntico | `ShoppingReopenUseCase.kt` |
| 4 | Duplicar: novo id, sufixo de cópia, `NEW`, sem favorito, produtos com novo id e `isPurchased=false` | idêntico | `ShoppingDuplicateUseCase.kt` |
| 5 | Entrar por código: até 8 caracteres, maiúsculas, resolve pelo `shortCode` ou pelo id; notifica os membros com `list_joined` | idêntico, **sem** o fallback legado (§9, pergunta 5) | `ShoppingJoinUseCase.kt`; `02-regras-de-negocio.md:14,19` |
| 6 | Update da IA é parcial | idêntico | `ShoppingUpdateUseCase.kt` |
| 7 | Total do produto = price × quantity; categoria padrão "Outros" | idêntico, e `total` é gravado no Firestore | `Product.kt:13,17`; `ProductModel.kt:28` |
| 8 | Quem adicionou, editou e comprou vem do histórico | idêntico | `Product.kt:19-22` |
| 9 | Gates PRO em listas e carrinho; chat FREE com 1 mensagem (`AiTrialRepository`) | idêntico, com PRO vindo do StoreKit 2 local | `02-regras-de-negocio.md:38-41` |
| 10 | Ação de IA `requiresPro` não executa para FREE | idêntico | `GeminiAgent.kt` (~134), `OpenRouterAgent.kt` (~176) |
| 11 | Ação `requiresConfirmation`: card Aprovar/Recusar e timeout de 2 min | idêntico; o timeout também dispara se o app for para segundo plano e o `backgroundTask` expirar | `04-integracoes-externas.md:61` |
| 12 | Nome: mín. 2 letras; 30 por palavra; 3 palavras; 60 no total; rejeita sequência de teclado | idêntico (porte 1:1 do `PersonNameValidator`) | `02-regras-de-negocio.md:48` |
| 13 | Login por provedor via flag: Google e e-mail ligados, os demais desligados | Google, e-mail e **Apple** ligados no iOS | `02-regras-de-negocio.md:50`; §4.4 |
| 14 | Lembrete padrão 18:00, hora máx. 23 | idêntico, via `UNCalendarNotificationTrigger` | `02-regras-de-negocio.md:57` |
| 15 | Pedido de review: 3ª compra e 14 dias, intervalo de 120 dias, nunca após nota baixa em 30 dias | idêntico, limitado também pela cota do iOS | `04-integracoes-externas.md:97` |
| 16 | Opt-out de analytics desliga a coleta e limpa a identificação; e-mail e nome nunca vão para o Analytics | idêntico | `04-integracoes-externas.md:94-96` |
| 17 | Excluir conta e excluir dados são use cases separados | idêntico. Excluir conta é **obrigatório** na App Store (diretriz 5.1.1(v)), e o login com Apple também revoga o token (`revokeToken`) | `DeleteAccountUseCase.kt`, `DeleteAllDataUseCase.kt` |
| 18 | Meta mensal fica em `users/{uid}/preferences/budget`, nunca em `users/{uid}`; kill switch `feat_budget_alerts_enabled` | idêntico | `04-integracoes-externas.md:21,31` |
| 19 | Pareamento com relógio via `wear_login_enabled` | **não se aplica** ao iOS (fora do escopo) | `02-regras-de-negocio.md:51` |

## 6. Critérios de Aceitação

### 6.1 Por fase (cada fase vira um PR no `cestou-ios`, com sub-plano `sdd-061.N` se passar de cerca de 1.500 linhas)

| Fase | Entrega | Pronto quando |
|---|---|---|
| 0 Fundação | repo, `project.yml` com bundle ID `br.com.brunocarvalhs.howmuch` e `DEVELOPMENT_TEAM` vazio (o usuário preenche no Xcode), `CestouKit` com todos os targets vazios, app iOS registrado no Firebase, `DesignSystem`, `.xcstrings` convertidos, CI só de build e testes | `xcodebuild test` passa no iPhone e no iPad Simulator, o app abre e envia `app_open` ao DebugView |
| 1 Auth | e-mail, Google, Apple, Welcome, CompleteName, sessão, logout | e-mail e Google com uma conta existente do Android mostram as mesmas listas. Apple: código e testes unitários com fake agora; teste real em janeiro, porque a capability exige conta paga |
| 2 Núcleo | listas, produtos, carrinho, entrar e compartilhar, QR, histórico, insights, meta, notificações | edição simultânea Android ↔ iOS na mesma lista converge em até 2 s; o Android abre sem crash listas criadas no iOS |
| 3 Configurações | perfil, configurações, lembretes, excluir dados e conta, legal, licenças, novidades, force update | todas as telas de `feature/settings` e `feature/profile` presentes, exceto as de wear |
| 4 IA | chat, 15 ações, confirmação, histórico, configurações de IA, scan de foto | os mesmos prompts de teste geram as mesmas ações que no Android; FREE é bloqueado na 2ª mensagem |
| 5 Assinatura + Feedback | StoreKit 2 (§4.4.1), paywall, gerenciar assinatura, gates, NPS, CSAT, review | com `Cestou.storekit`: compra, restauração, expiração e revogação liberam ou bloqueiam os gates. Sandbox real da App Store em janeiro |
| 6 iPad e polimento | split view, teclado e ponteiro, acessibilidade, performance | checklist de acessibilidade aprovado no simulador |
| 7 Loja (janeiro/2027) | conta paga, capabilities Sign in with Apple e In-App Purchase, produtos na App Store Connect, chave Gemini restrita ao bundle, fastlane `beta`, TestFlight | login Apple em aparelho real, compra no sandbox, build interno no TestFlight |

### 6.1.1 Progresso
- [x] **Fase 0** (2026-11-26): repo `../cestou-ios`, XcodeGen, `CestouKit` com 21 targets, app iOS no Firebase (`1:801865394084:ios:eb93c20274c33f4d89c331`, stream GA4 `16423778709`), `DesignSystem`, 688 strings convertidas, CI. Lint e testes verdes no iPhone e no iPad.
- [~] **Fase 1** (2026-11-26): Welcome (Lottie, idioma no app, aviso legal), e-mail (entrar, criar conta, recuperar senha com reenvio em 30 s), Google, completar nome e gate de nome obrigatório. 46 testes no pacote + 5 no app. **Falta:** Sign in with Apple (Fase 7, exige conta paga) e teste manual de login real com Google e com e-mail.

- [~] **Fase 2** (2026-11-26), sub-etapas:
  - [x] 2.1 Dados: `FirestoreClient` (mesma semântica de `FirestoreClient.kt`), decodificador do Base64 legado (`Encryptor.kt`), mapeadores `ShoppingDocument`/`ProductDocument` com testes de contrato.
  - [x] 2.2 Home: abas (Listas/Histórico/Perfil), `ShoppingScreen` com busca, filtros, card, criar lista, finalizar/reabrir e excluir. Validado com dados reais.
  - [x] 2.3 Detalhe da lista (2026-11-26). No Android o detalhe é o `CartScreen` (`:feature:cart`, rota `CartFlow`) e o `ProductScreen` é só o formulário de adicionar, então o porte espelha os módulos: `FeatureCart` (detalhe, `CartStore`, editar, confirmar compra sem preço, limpar comprados, apagar por deslize/menu, categorias recolhíveis, trava de lista finalizada) e `FeatureProducts` (formulário com sugestão de categoria, aviso de duplicado, `product_added`/`first_product_added`/`product_add_abandoned`), ligados por closure no `MainTabView`. Use cases em `CoreDomain` (`ProductsUseCase` com `checkIsLocked`, `SortProductsUseCase`, `ShoppingClearPurchasedUseCase`, `Product.withActivity`); `ProductCategory`, `MoneyDigits` e `CategoryPicker` no `DesignSystem`; `FirstTimeEventTracker` no `CoreAnalytics`. 113 testes no pacote + 5 no app. Validado no iPhone 18 Pro com dados reais (adicionar, confirmar compra com preço). **Fica para a 2.5:** finalizar compra (a barra mostra só o total), orçamento/meta, compartilhar, editar a lista pelo menu, mover item, histórico do item e avatares dos membros (o aviso de duplicado sai sem o nome de quem adicionou).
  - [x] 2.4 Menu da home completo (editar só dono, duplicar, compartilhar, finalizar/reabrir, excluir), entrar por código, QR do convite, sino com contador de não lidas. QR com câmera (VisionKit `DataScanner`, aceita link de convite ou código puro, como `InviteLink.extractToken`). **Falta:** card da meta mensal.
  - [x] Perfil (antecipado da Fase 3): cabeçalho, card da assinatura (FREE), configurações em acordeão; tema, idioma, termos, privacidade e contato funcionando; demais itens abrem tela pendente.
  - [x] 2.5 Carrinho, histórico, insights, notificações (guia no `handoff.md` §4.1):
    - [x] 2.5a Notificações (2026-11-26): `AppNotification` e `UserProfileRepository` no `CoreDomain`; `observeNotifications`/`markAsRead`/`markAllAsRead` (lotes de 10) e `FirestoreUserProfileRepository` no `CoreDataLayer`; `NotificationsScreen`/`NotificationsStore` na `FeatureShopping` (filtro Todas/Listas, seções Hoje/Ontem/Antes, até 100, horário relativo atualizado por `TimelineView` a cada 60 s, avatar de quem enviou, marcar todas só nas visíveis, debounce de 1 s, abrir a lista pelo `shoppingId`), rota interna da home (a closure `notifications:` saiu do `ShoppingHomeView`). 125 testes no pacote. Build ok no iPhone 18 Pro; **falta conferir a tela no simulador** (o Maestro travou de novo).
    - [x] 2.5b Histórico e insights (2026-11-26): `HistoryView` público na `FeatureShopping` com pilha própria (compra → `CartView` por closure, "Ver análise" → insights). Domínio em `HistoryRules.swift`: `YearMonth` (`description` = `toString()` do Java), `GroupHistoryByMonthUseCase`, últimos 6 meses, `trendRatios`, `GetCategorySpendingUseCase` (só comprados, 4 leituras em paralelo, cache em `actor` por `id` + `finishedAt`) e `categoryShares` (top 5 + Outras, empate pela ordem do enum). Telas: carrossel de meses com linha de tendência, linhas de compra, gráfico de barras, ranking de categorias e aviso de divergência acima de 0,01. `FirstTimeEventTracker.trackFeatureFirstUsed` (`feature_first_used`) para `history` e `spending_insights`. Diferença: sem estado de erro dos meses, porque o `observeAll` do iOS emite lista vazia em erro; o erro das categorias existe. A aba Histórico deixou de ser `PendingScreen`, que foi removida. 136 testes no pacote, 5 no app. Build ok no iPhone 18 Pro; **falta conferir as telas no simulador** (o Maestro travou).
    - [x] 2.5c Restante do carrinho + card da meta mensal (2026-11-26):
      - `CoreDomain`: `BudgetProgress`/`BudgetLevel`/`MonthlySpendingCalculator`, `ShoppingRepository.finish` (escrita parcial de `status`, `price`, `establishment` e `finishedAt`), `ProductsUseCase.move` (destino antes da origem) e `UserDataRepository.observeMonthlyGoal` (escuta `users/{uid}/preferences/budget`).
      - `FeatureCart`: botão Finalizar com o total; sheet de finalizar (valor começa no total estimado, local); eventos `cart_finish_purchase_completed` (`amount`) e `first_purchase_completed`; aviso `list_finished` aos outros membros; fecha o carrinho ao concluir. Orçamento: linhas da lista e do mês (`computeCartBudget`) e aviso ao subir de faixa (`BudgetAlertTracker`, a primeira leitura é a base, `budget_alert_shown`), atrás de `feat_budget_alerts_enabled`. Item: "Mover para" (`product_moved`), "Histórico" (`cart_product_history_opened`, autores com avatar) e avatar de quem fez a última ação. Botão de compartilhar (`cart.share`) e "Editar lista" no menu.
      - `FeatureShopping`: `ShoppingShareOptionsView` (convidar membro com QR e link, `shortCode ?? id` como no Android, e compartilhar como texto) e `ShoppingEditSheetView`, entregues ao carrinho por closure; card da meta do mês na home (`MonthlyGoalCard`).
      - `DesignSystem`: `BudgetProgressLine` e `BudgetCaption`.
      - Corrigido o conversor de strings: `%%` seguido de " d" virava placeholder (`budget_caption_list_left` em pt-BR e es saía "%1$lld%% lldo orçamento").
      - **Diferenças de plataforma:** mover é um item do menu de contexto, não arrastar e soltar; "Editar lista" só aparece para o dono (mesma regra da home); o pedido de avaliação ao finalizar (`FeedbackMoment.PURCHASE_FINISHED`) fica para a Fase 5.
      - 147 testes no pacote, 5 no app. Build ok no iPhone 18 Pro; **falta conferir as telas no simulador** (sem Maestro). O aviso de duplicado com o nome de quem adicionou (`FeatureProducts`) continua sem o nome.

- [~] **Fase 3** (2026-11-26): `SettingsController` (preferências locais, defaults de `AppSettings.kt`), telas de Tema, Notificações (switch + horário), Compras (ordenação, lembretes, meta mensal em `users/{uid}/preferences/budget`), Dados (opt-out do Analytics, limpar cache, apagar dados mantendo a escolha de privacidade, excluir conta com login recente e a mesma ordem do `DeleteAccountUseCase.kt`), Termos/Privacidade (texto + site), Licenças (bibliotecas do iOS), Novidades; contato/bug/sugestão por e-mail com o mesmo assunto; avaliar via `requestReview`. Lembrete diário = notificação local reagendada com a contagem de listas abertas (diferença de plataforma: sem worker). **Falta:** force update (`ios_app_min_build`), Idioma e Moeda seguem placeholder como na develop, IA fica na Fase 4.

- [~] **Fase 4** (2026-11-26), sub-etapas no `handoff.md` §4.2. Decisões: gate PRO com stub até a Fase 5 (FREE em Release, PRO em Debug), chaves pelo Remote Config com fallback em `Config/Secrets.xcconfig`, e Gemini + OpenRouter com fallback.
  - [x] 4a.1 Motor (2026-11-26):
    - `CoreAI`: `JSONValue`, `AgentAction`/`AgentCallContext`, aprovação (`ApprovalRequest`/`ApprovalDecision`, timeout de 2 min, um pedido por vez), `AiContent` com o corte de 30 entradas, e `AgentSession` (`@Observable`, para o chat mostrar ação em andamento e card de aprovação).
    - `FeatureAIAgent`:
      - `AgentDispatcher`, o porte do `BaseAgent.executeAction`, com gate PRO, aprovação e telemetria `ai_tool_*`;
      - `GeminiAgent` (REST `generateContent`, tipos em maiúsculas, devolve a `thoughtSignature` no mesmo turno) e `OpenRouterAgent` (chat completions com tools, `max_tokens` 2048), ambos com no máximo 5 rodadas;
      - `FallbackAgent` (não troca de provedor depois de uma ação executada) e `AgentFactory` (BYOK e modelo só para o provedor escolhido, flags `ai_gemini_enabled`/`ai_openrouter_enabled`, provedor sem chave fica de fora);
      - `AgentOrchestrator` e `SystemPrompts`, com o texto idêntico ao do Kotlin (teste compara as linhas).
    - 11 ações de Firestore com os mesmos ids, descrições e parâmetros. Os resultados voltam ao modelo em JSON, e não no `toString()` do Kotlin.
    - `CoreDomain`: campos de IA no `AppSettings` com decodificação tolerante (preferências antigas não se perdem), `ShoppingCreateUseCase`/`ShortCode` movidos da `FeatureShopping`, `ShoppingRepository.updateFields` (`ShoppingField`) e `SubscriptionRepository`.
    - App: `AiConfiguration` (Remote Config → Info.plist ← xcconfig), `BuildSubscriptionStub` e `AppContainer.makeAgentOrchestrator(for:)`, que ainda não é usado (a tela chega na 4b).
    - 177 testes no pacote (30 novos, com HTTP roteirizado), 5 no app.
    - **Não validado contra as APIs reais:** falta preencher `Config/Secrets.xcconfig` ou o Remote Config e testar com a UI da 4b.
  - [x] 4a.2 (2026-11-29): `search_products` (OpenFoodFacts, categoria pelo nome do enum), `search_recipes`/`add_recipe_ingredients` (TheMealDB + tradução pelo `GeminiTextGenerator`, com o mesmo prompt; sem tradução fica em inglês), `add_common_products_to_cart` (`CommonProductRepository` em `users/{uid}/common-products`, com os 16 itens iniciais). Teste confere que o registro tem os 15 ids do Android.
  - [x] 4b Chat (2026-11-29): `FeatureChat` com `AiChatView` (sheet com pilha própria), `AiChatStore` (porte do `AiChatViewModel` + gate FREE de `ChatAiGateViewModel`: PRO ou mensagem grátis ainda não usada), bolhas com markdown, andamento por ação, card Aprovar/Recusar (fechar o chat = dispensado), chips de sugestão, "adicionar itens" lidos da resposta (`SuggestedItemsParser`), votos com motivo (desligados até o Feedback da Fase 5), banner de upgrade. Entrada: botão `home_ai_button` na home (`ai_chat_opened` com `source=shopping_list_fab`) e FAB `cart_ai_fab` no carrinho com a lista no contexto. O chat fala com o motor pelo protocolo `AiChatEngine` (`CoreAI`). **Validado no iPhone 17 com as chaves do Remote Config:** resposta com markdown e a ação `add_multiple_products_to_cart` adicionando leite e ovos na lista "Teste - iOS" da conta de teste. Diferenças: sem entrada por voz e sem aviso quando a resposta chega com o chat fechado (`AiNotifier`); o turno continua e fica salvo no histórico.
  - [x] 4c (2026-11-29): histórico de conversas local (`UserDefaultsChatHistoryRepository`: índice + uma chave por conversa, título até 30 caracteres, ordem pela última atualização), abrir restaura o contexto do agente, apagar com deslize, nova conversa. `AiSettingsScreen` em `FeatureSettings` (rota `.ai`): três níveis (específico e chave própria são PRO; sem PRO, abre o paywall pelo ambiente `openPaywall`), modelos grátis do OpenRouter (`OpenRouterModelRepository`), chave própria obrigatória no nível 3, criatividade, `settings_ai_changed`.
  - [ ] 4d Scan de foto.

### 6.2 Performance
- Listeners do Firestore: um por tela visível, removido no `onDisappear` e no cancelamento da `Task`. Nada de leitura duplicada da mesma lista entre Store e subtela: a lista é passada por id, e o snapshot é compartilhado por um `actor ShoppingCache` em memória durante a sessão.
- Cache offline: persistência padrão do Firestore iOS (`PersistentCacheSettings`), equivalente ao Android (`DataModule.kt:87`). Sem cache próprio em disco além disso.
- `@Observable` com `State` em `struct`: a View só relê as propriedades que acessa. Listas grandes usam `List`/`LazyVStack` com `id` estável (`Product.id`).
- Sem I/O no `@MainActor`: repositórios são `Sendable` e chamados com `await`, e o parsing de JSON da IA fica fora da main thread.
- Imagens do scan são reduzidas (máx. 1600 px) antes do OCR e do upload para o Gemini.
- Cold start abaixo de 1,5 s até o primeiro frame no iPhone 12: inicialização do Firebase síncrona e fetch do Remote Config assíncrono com `minimumFetchInterval = 3600` (`04-integracoes-externas.md:33`).

### 6.3 Feature toggles (reuso; nenhuma nova flag de feature)

| Toggle | Default | Fonte | OFF | ON |
|---|---|---|---|---|
| `auth_apple_enabled` | **true no iOS** | remote-config + condição de plataforma | botão Apple oculto (não usar em produção iOS) | botão Apple visível |
| `ai_gemini_enabled` / `ai_openrouter_enabled` | como no Android | remote-config | provedor indisponível → `AiProviderUnavailable` | provedor ativo |
| `paywall_multi_plans_enabled` | como no Android | remote-config | plano único | multi-planos |
| `feat_budget_alerts_enabled` | true | remote-config | sem cartão de meta nem alertas | ativos |
| `feat_analytics_ui_actions` | como no Android | remote-config | sem `ui_action` | com `ui_action` |
| `feat_ai_vision_fallback_enabled` | como no Android | remote-config | só OCR local | fallback Gemini Vision |
| `feat_feedback_nps` / `_csat` / `_sentiment`, `feedback_store_review_enabled` | como no Android | remote-config | pesquisa e review ocultos | ativos |

### 6.4 Observabilidade
- Mesmos eventos de `AnalyticsEvents.kt` (170 constantes) e mesmo sanitizer (`util/AnalyticsSanitizer.kt`). Teste unitário compara a lista de constantes Swift com um snapshot da lista Kotlin.
- Traces do Performance com os mesmos nomes dos traces Android (o implementador lista os traces de `core:analytics` na Fase 0).
- Crashlytics com upload de dSYM na build de release.

### 6.5 Compatibilidade
- iOS 17.0+, iPhone e iPad (`TARGETED_DEVICE_FAMILY = 1,2`), retrato e paisagem no iPad e retrato no iPhone.
- **Sem migração de dados**: o schema do Firestore não muda. O Android continua lendo tudo que o iOS grava (§4.1).
- Android e Wear OS: zero mudança.

## 7. Plano de Testes
- **Unitários (Swift Testing), por fase:**
  - Porte dos testes de use case Kotlin existentes (`feature/*/src/test`), com os mesmos cenários e nomes. Mínimo: as regras 1–18 da §5.
  - Round-trip de mapper com fixtures (§4.1), incluindo documento antigo sem `unit`/`emoji`/`position`, para validar os defaults de leitura (`ProductModel.kt:38-41`).
  - Negativos: falha de rede (`URLError.notConnectedToInternet`), Firestore `permissionDenied` em join, Remote Config sem fetch (usa defaults), provedor de IA desligado, flag OFF, transação StoreKit `revoked` ou expirada, timeout de aprovação.
  - Fakes manuais por protocolo (sem framework de mock), como os fakes já usados nos testes Kotlin.
- **Integração:** Firebase Emulator Suite (`firebase.json`, `firestore.rules` e `firestore-tests/` já existem) para os repositórios do `CoreData`, rodando as regras atuais.
- **StoreKit:** arquivo `Cestou.storekit` com os product IDs para testes locais e `SKTestSession` nos testes de `CoreBilling`.
- **UI:** XCUITest para os fluxos críticos (login por e-mail, criar lista, adicionar produto, marcar comprado, finalizar). Seletores **só** por `accessibilityIdentifier`, com o mesmo valor dos `testTag` Android, para reaproveitar os flows Maestro (memória `feedback_maestro_testtag`) com `appId` do iOS. Execução em `pt-BR` e em `en`.
- **Snapshot:** `#Preview` para cada `XContent` (estados vazio, carregando, erro e cheio), em iPhone e iPad.
- **Lint e cobertura:** `swiftlint --strict` sem `swiftlint:disable` (memória `feedback_no_suppress`), `xcodebuild test -enableCodeCoverage YES` com gate de 80% em Domain e Data via `xccov`. Comentários explicativos com `///` (equivalente ao KDoc, memória `feedback_kdoc_comments`).
- **CI:** GitHub Actions `macos-15` (ou o runner com Xcode 27): `xcodegen`, `swiftlint`, `xcodebuild test` no iPhone e no iPad, e fastlane `beta` para o TestFlight na `main`.

## 8. Dependências e Riscos

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| Divergência de schema Firestore entre os apps corrompe listas compartilhadas | média | alto | mappers manuais, fixtures de contrato (§4.1), teste cruzado Android ↔ iOS no critério da Fase 2 |
| Rejeição na App Store por falta de Sign in with Apple ou de exclusão de conta | alta se ignorado | alto | §4.4 e regra 17 fazem parte da Fase 1/3, não do polimento |
| PRO só local: quem assina no Android não tem PRO no iOS e paga de novo | certa (decisão do usuário) | médio (suporte, reviews) | texto no paywall iOS; revisar quando o sdd-058 levar o entitlement ao servidor |
| Chave de IA embutida no app iOS (decisão 4) | certa | alto (custo) | restringir a chave Gemini por bundle ID do iOS (header `X-Ios-Bundle-Identifier`) e limite de crédito no OpenRouter; chave **separada** do Android para revogar por plataforma |
| Turno de IA cortado em segundo plano (cerca de 30 s no iOS) | média | médio | `beginBackgroundTask`, notificação local "abra para continuar" e documentar a diferença em relação ao `AiTurnService` |
| Remote Config compartilhado: mudar um default para o iOS afeta o Android | média | médio | só condições `Platform == iOS`, chaves `ios_*` novas e checklist de revisão do console |
| Escopo grande (cerca de 47 mil linhas de Kotlin) estoura prazo | alta | médio | fases com PR próprio e critério de pronto; a Fase 2 já é um MVP lançável no TestFlight |
| `generative-ai-swift` descontinuado | — | baixo | REST direto via `URLSession` (§3.1) |
| Drift de paridade: o Android segue evoluindo durante o porte | alta | médio | congelar a referência na SHA `9ece9495` (develop atual); novas features Android entram como tasks iOS separadas |
| Sem conta Apple Developer paga até janeiro/2027 | certa | médio: sem teste real de Apple Sign-In e sandbox, sem TestFlight; em aparelho físico, perfil gratuito vale 7 dias | desenvolver e testar no simulador com fakes e `Cestou.storekit`; a Fase 7 concentra o que exige a conta |
| Bug de Sign in with Apple só aparece em janeiro (o login com Apple não roda sem a capability) | média | médio | isolar atrás de `protocol AppleSignInProvider` com testes de nonce e SHA-256 e do fluxo de credencial do Firebase; testar de ponta a ponta como primeira tarefa da Fase 7 |

## 9. Perguntas em Aberto
- [x] Conta Apple Developer: **só em janeiro/2027**. O Team ID será posto no Xcode pelo usuário (`DEVELOPMENT_TEAM` fica vazio no `project.yml`, sem commitar o ID). O que exige a conta foi movido para a Fase 7.
- [x] Bundle ID: `br.com.brunocarvalhs.howmuch`, igual ao `applicationId` do Android (`app/build.gradle.kts:46`).
- [x] Assinatura: espelha os base plans do Play (`monthly`, `semiannual`, `annual`), com os IDs e o mapeamento da §4.4.1. Preços copiados do Play Console ao cadastrar e exibidos via `displayPrice`.
- [ ] (não bloqueante) Gerar chaves Gemini e OpenRouter separadas para o iOS? Recomendado (§8).
- [ ] (não bloqueante) Confirmar que o iOS pode nascer **sem** o fallback legado de `shortCode` (`02-regras-de-negocio.md:19`). Listas antigas sem índice só seriam encontradas pelo iOS depois que o Android recriar o índice (`ensureShortCodeIndex`).
- [ ] (não bloqueante) Universal Links (`https://...`) para convite de lista: entram na Fase 2 ou ficam para depois? Exigem `apple-app-site-association` no domínio.
- [ ] (não bloqueante) Lacuna de documentação: `02-regras-de-negocio.md:61` registra que cache offline, orçamento e sincronização não estão documentados. O implementador cita o código diretamente em cada sub-plano.

## 10. Checklist de Conformidade
- [x] Decisões citam `arquivo:linha` (e `architecture/` quando existe).
- [x] Nenhum código de produção escrito (só assinaturas e pseudocódigo).
- [x] Seção 6 preenchida de forma substantiva.
- [x] Mudança em símbolo público: none no Android; additive no Remote Config (§4.4).
- [x] Novo remote-config: chaves `ios_*` definidas, sem flag de feature nova; observabilidade reaproveita os eventos existentes.
- [x] Novo cache justificado: Firestore offline (padrão), `UserDefaults` para configurações, arquivo para histórico de chat, Keychain para segredo, `actor` em memória para o snapshot da lista na sessão.
- [x] Perguntas bloqueantes respondidas. As que restam (chaves separadas, fallback de `shortCode`, Universal Links) não bloqueiam e têm default.
