# Handoff: sdd-061 (Cestou iOS)

Ponto de retomada da implementação. O plano completo é o `tasks.md` desta pasta; o progresso detalhado fica na §6.1.1 dele.
Atualizado em: 2026-11-26.

## 1. Onde está

| O quê | Onde |
|---|---|
| App iOS | `/Users/bruno/Developers/cestou-ios` (git próprio, branch `develop`, **nada commitado ainda**) |
| App Android (referência) | `/Users/bruno/Developers/How-Much` |
| App iOS no Firebase | projeto `how-much-2a72e`, app `1:801865394084:ios:eb93c20274c33f4d89c331`, stream GA4 `16423778709` |
| `GoogleService-Info.plist` | `cestou-ios/Cestou/` (ignorado pelo git; baixe de novo pelo Firebase se faltar) |
| Conta de teste logada | simulador **iPhone 17** (`8D1800FE-1D93-4229-8D67-F4612F8FAE93`). O iPhone 18 Pro (`C2E10547…`) sumiu depois da atualização do Xcode em 2026-11-29 |

## 2. Como rodar

Sempre a partir da **raiz** `cestou-ios`. Rodado de dentro de `CestouKit/`, o SwiftLint não acha o `.swiftlint.yml` e usa o limite padrão de 120.

```sh
cd /Users/bruno/Developers/cestou-ios
xcodegen generate -q                         # após criar/mover arquivos do target Cestou
swiftlint lint --strict --quiet              # zero findings; swiftlint:disable é proibido
xcodebuild -project Cestou.xcodeproj -scheme Cestou -destination 'platform=iOS Simulator,name=iPhone 17' -derivedDataPath build/DerivedData build
(cd CestouKit && xcodebuild test -scheme CestouKit-Package -destination 'platform=iOS Simulator,name=iPhone 17' -derivedDataPath ../build/DerivedDataKit)
xcodebuild -project Cestou.xcodeproj -scheme Cestou -destination 'platform=iOS Simulator,name=iPhone 17' -derivedDataPath build/DerivedData test
```

Para ver na tela da conta de teste:

```sh
D=8D1800FE-1D93-4229-8D67-F4612F8FAE93
xcodebuild ... -destination "id=$D" -derivedDataPath build/DerivedData18 build
xcrun simctl install $D build/DerivedData18/Build/Products/Debug-iphonesimulator/Cestou.app && xcrun simctl launch $D br.com.brunocarvalhs.howmuch
xcrun simctl io $D screenshot /tmp/x.png
```

Estado verde na última execução: 177 testes no pacote, 5 no app, lint limpo. O Maestro funcionou no iPhone 18 Pro na Fase 2.3 (tocar por `id`); vale tentar antes de desistir.

## 3. Estado por fase

| Fase | Estado | Falta |
|---|---|---|
| 0 Fundação | ✅ | — |
| 1 Login | ✅ quase | Sign in with Apple (jan/2027, conta paga). O botão fica escondido por `AuthMethod.isAvailableOnIOS` |
| 2.1 Dados Firestore | ✅ | — |
| 2.2 Home de listas | ✅ | — |
| 2.3 Detalhe da lista (produtos) | ✅ | finalizar compra, orçamento, compartilhar, mover, histórico do item e membros foram para a 2.5 |
| 2.4 Menu da home, entrar, QR, sino | ✅ | — (card da meta entrou na 2.5c) |
| 2.5 Notificações, histórico, insights e **restante do carrinho** | ✅ | falta conferir no simulador as telas novas (notificações, histórico, insights, finalizar, orçamento, compartilhar, mover, histórico do item); teste cruzado Android ↔ iOS do critério da Fase 2 |
| 3 Configurações + Perfil | ✅ quase | force update (`ios_app_min_build` + `ForceUpdateViewModel.kt`) |
| 4 IA (chat, 15 ações, histórico de conversas, scan de foto, `AiSettings`) | 🚧 | 4a, 4b e 4c ✅; falta 4d scan de foto (§4.2) |
| 5 Assinatura (StoreKit 2 + `Cestou.storekit`) + Feedback | ❌ | tudo; o Perfil mostra sempre FREE (`isPro: false`) |
| 6 iPad e polimento | ❌ | split view, acessibilidade, performance (cold start) |
| 7 Loja (jan/2027) | ⏳ | conta Apple paga |

## 4. Guia das próximas fases

A Fase 2.3 terminou em 2026-11-26: o detalhe ficou em `FeatureCart/CartView.swift` (porte do `CartScreen`) e o formulário em `FeatureProducts/ProductFormView.swift`.

### 4.1 Fase 2.5: notificações, histórico, insights e o restante do carrinho

Dividida em três sub-etapas, nesta ordem. As strings de todas já estão nos `.xcstrings` (`notifications_*`, `history_*`, `insights_*`).

**2.5a Notificações** (no Android fica em `:feature:shopping`, então vai para `FeatureShopping`)
- **Referência Android** (`feature/shopping/src/main/java/br/com/brunocarvalhs/howmuch/feature/shopping/`):
  - `presentation/viewmodel/NotificationsViewModel.kt` e `presentation/screen/NotificationsScreen.kt`;
  - `presentation/components/notifications/` (`NotificationRow`, `NotificationFilterChips`, `NotificationsEmptyState`);
  - use cases `GroupNotificationsUseCase` (filtro Todas/Listas, no máximo 100, seções Hoje/Ontem/Antes), `FormatNotificationTimeUseCase` (agora, há N min, há N h, data média) e `MarkAllNotificationsReadUseCase`;
  - repositório `core/data/.../repository/NotificationRepositoryImpl.kt`.
- **Falta no iOS:** `Notification` no `CoreDomain`; `observeNotifications`, `markAsRead` e `markAllAsRead` no `NotificationRepository`; um `UserProfileRepository` (`users/{id}`: `name`, `email`, `photoUrl`) para o avatar de quem enviou. Esse repositório é reaproveitado nos avatares dos membros da 2.5c.
- **Regras:**
  - tocar marca como lida e abre a lista por `shoppingId` (com debounce de 1 s); lista inacessível mostra `notifications_error_list_unavailable`;
  - "Marcar todas como lidas" atua só nas visíveis no filtro;
  - os horários relativos se atualizam a cada 60 s.
- **Analytics:** `notifications_opened`, `notification_clicked` (`notification_type`), `notifications_mark_all_read` (`items_count`), `ui_action` `notifications.filter`.
- **Feito:** a tela é uma rota interna de `ShoppingHomeView` (`.notifications`), sem closure no `MainTabView`. O modelo se chama `AppNotification` porque `Notification` colide com o `Foundation`.

**2.5b Histórico e insights** (`FeatureShopping`)
- **Referência Android** (`feature/shopping/src/main/java/br/com/brunocarvalhs/howmuch/feature/shopping/`):
  - `HistoryViewModel.kt`, `HistoryScreen.kt` e `components/history/` (carrossel de meses com linha de tendência, linha da compra);
  - `SpendingInsightsViewModel.kt`, `SpendingInsightsScreen.kt` e `components/insights/` (gráfico de barras por mês, ranking de categorias);
  - use cases `GroupHistoryByMonthUseCase` (listas `FINISH`, data = `finishedAt ?? createdAt`, total = `price`, pessoas = `max(users.count, 1)`), `ObserveMonthlySpendingUseCase` (últimos 6 meses) e `GetCategorySpendingUseCase` (só os comprados, até 4 leituras em paralelo, cache por `id` + `finishedAt`);
  - mapper `CategorySpendingUiMapper.kt`: top 5 mais "Outras". O aviso de divergência aparece quando a soma das categorias difere do total do mês em mais de 0,01.
- **Analytics:** `history_viewed`, `history_month_selected`, `history_purchase_opened`, `ui_action` `history.see_analysis`, `spending_insights_viewed`, `spending_insights_month_selected` e `spending_insights_list_opened`; primeiro uso de `history` e de `spending_insights` (`FirstTimeEventTracker`).
- **Feito:** `HistoryView` recebe o detalhe por closure; no `MainTabView`, a home e o histórico usam o mesmo `cartDetail(_:)`.

**2.5c Restante do carrinho** (`FeatureCart`)
- **Referência Android** (`feature/cart/src/main/java/br/com/brunocarvalhs/howmuch/feature/cart/presentation/`):
  - finalizar compra: `viewmodel/FinishPurchaseViewModel.kt` e `components/FinishPurchaseContent.kt`;
  - orçamento e alerta: `helper/CartBudget.kt`, `helper/BudgetAlertTracker.kt` e `components/CartBudgetLines.kt`;
  - compartilhar: `viewmodel/ShareOptionsViewModel.kt` e `feature/products/.../data/services/ShareShoppingUseCaseImpl.kt`;
  - mover item para outra lista: `components/MoveToBar.kt`;
  - histórico do item: `components/ProductHistoryContent.kt`;
  - avatares dos membros: `UserAvatars` em `core/ui`;
  - também falta editar a lista pelo menu do carrinho.
- **Pendente da 2.4:** card da meta mensal (`MonthlyGoalCard.kt`).
- **Feito (2.5c):** ver `tasks.md` §6.1.1. Editar e compartilhar a lista são sheets públicas da `FeatureShopping` entregues ao `CartView` pela closure `shoppingSheet:` (`CartShoppingSheet.edit`/`.share`); o `CartView` agora recebe `user:` (o nome entra no aviso `list_finished`).

### 4.2 Fase 4: agente de IA

**Decisões (2026-11-26):**
- **Gate PRO:** igual ao Android (FREE manda 1 mensagem; ações `requiresPro` bloqueadas), lendo um `SubscriptionRepository`. Até a Fase 5 é um stub: FREE em Release, PRO em Debug.
- **Chaves:** Remote Config (`gemini_api_key`, `open_router_api_key`, `gemini_agent_model`, `open_router_model`, `ai_system_prompt`), com fallback em `Config/Secrets.xcconfig`, ignorado pelo git (o `local.properties`/`.env` do Android). Sem proxy no servidor (decisão 4).
- **Provedores:** Gemini e OpenRouter, com o `FallbackAgent` entre eles, como no Android. Flags `ai_gemini_enabled`/`ai_openrouter_enabled`.

**Sub-etapas:**
- **4a.1 Motor** (`CoreAI` + `FeatureAIAgent`): contrato `AgentAction`, sessão com aprovação (timeout de 2 min, um pedido por vez), dispatch único (gate PRO, aprovação, telemetria; `BaseAgent.kt`), Gemini REST e OpenRouter REST com function calling (no máximo 5 rodadas), `FallbackAgent` (não troca de provedor se uma ação já rodou no turno), histórico de 30 entradas, `SystemPrompts.kt` e as 11 ações de Firestore (`get_all_shopping_lists`, `get_shopping_list_details`, `open_shopping_by_id`, `create_shopping_list`, `update_shopping_list` (parcial; papéis só pelo dono), `reopen_shopping_list`, `delete_shopping_list`, `delete_multi_shopping_list` (só o dono), `clear_purchased_products`, `save_product_to_cart` (com aviso de duplicado), `add_multiple_products_to_cart`).
- **4a.2 Ações com dados externos:** `search_products` (OpenFoodFacts), `search_recipes` e `add_recipe_ingredients` (TheMealDB com tradução pelo Gemini) e `add_common_products_to_cart` (`users/{uid}/common-products`, com os itens iniciais).
- **4b Chat:** `AiChatScreen` (bolhas, card Aprovar/Recusar, chips de sugestão, banner de upgrade), FAB na home e assistente no carrinho.
- **4c:** histórico de conversas (`AiHistoryScreen`, `ChatHistoryRepository`) e `AiSettingsScreen` (provedor, modelo, chave própria).
- **4d:** scan de foto (OCR no aparelho + Gemini Vision, `VisionExtractionPrompt`).

**Referência Android:** `core/ai` (contratos), `feature/ai-agent/src/main/java/br/com/brunocarvalhs/howmuch/feature/ai_agent/` (`BaseAgent`, `GeminiAgent`, `OpenRouterAgent`, `FallbackAgent`, `AgentFactoryImpl`, `HistoryMessages`, `SystemPrompts`) e as ações anotadas com `@AiAgentAction` em `feature/shopping` e `feature/products`.

**Observação para o Android:** as ações leem o id da lista do contexto em `metadata["shopping"]`, mas o carrinho envia `shopping_id`. Só o texto do prompt (`contextSuffix`) chega ao modelo. O iOS lê as duas chaves.

## 5. Convenções e armadilhas já descobertas

- **Arquitetura:**
  - um target SPM por módulo Gradle em `CestouKit/Package.swift` (lista `modules`); `hasTests: true` exige a pasta `Tests/<Target>Tests` com pelo menos um teste;
  - MVI: `struct State`, `@MainActor @Observable final class Store` e View com `@State private var store` criado no `init`;
  - as dependências chegam por `Feature<X>Dependencies`, montadas no `Cestou/App/AppContainer.swift`;
  - o `CoreData` foi renomeado para **`CoreDataLayer`**, porque colide com o framework da Apple.
- **Paridade de dados com o Android:**
  - `FirestoreClient` replica o `FirestoreClient.kt`: `put` faz update parcial, `users`/`roles`/`products` viram `arrayUnion`, e a consulta em `users` usa `arrayContains`;
  - toda leitura passa pelo `LegacyValueDecoder`, porque o Android decodifica Base64 legado em qualquer string;
  - ids são `UUID().uuidString.lowercased()`, como o Java;
  - datas são `Int64` em milissegundos, não `Timestamp`;
  - as regras do Firestore fixam o conjunto de chaves: notificação **omite** nulos, e `preferences/budget` aceita só `id` e `monthlyGoal`.
- **Swift 6:** stream de `[String: Any]` (não `Sendable`) é criado **dentro** da `Task` do `AsyncStream`. Grupos de tarefas capturam só valores imutáveis.
- **Strings:**
  - os `.xcstrings` são gerados por `python3 -I scripts/convert_android_strings.py ../How-Much .`;
  - nas telas, use `Strings(bundle: <Target>.bundle, language: language)` com `@Environment(\.appLanguage)`;
  - strings genéricas (`action_*`, `nav_*`, `notification_*`, `error_state_title`) ficam no bundle `DesignSystem`;
  - chave que só existe em inglês cai no inglês automaticamente.
- **UI:**
  - `accessibilityIdentifier` igual ao `testTag` do Android;
  - na raiz, sem `.animation` na troca de tela, porque isso deixava uma camada branca presa;
  - ação disparada de dentro de uma sheet roda no `onDismiss` dela.
- **Previews (regra do usuário, 2026-11-29):** toda tela e componente tem `#Preview`, envolvido em `#if DEBUG` (o corpo do `#Preview` compila também em Release). Dados de exemplo em `CoreDomain/Preview` (`PreviewData`, `Preview*Repository`, `PreviewAuthService`); cada módulo tem `Preview/PreviewSupport.swift` com `Feature<X>Dependencies.preview`; o app usa `AppContainer.preview()` com `AppDataSources.preview()`. Tela nova sem preview não entra.
- **Estrutura (refatoração de 2026-11-29, skill `swiftui-pro`):**
  - um tipo por arquivo, com o nome do tipo (359 → ~400 arquivos); extensões vão no arquivo do tipo ou em `Tipo+Assunto.swift`;
  - nada de função ou propriedade `-> some View` montando pedaços do `body`: cada pedaço é uma `View` própria com preview (ex.: `Home/`, `Welcome/`, `Share/`, `Insights/`); a lógica de botão sai do `body` para métodos;
  - bindings de sheet e campo vêm do Store (`$store.editing`), com propriedades graváveis cujo setter chama o mesmo método de antes; `Binding(get:set:)` só para conversão (dinheiro, data do lembrete, `ProductFormContent` movido por intents, toggle do Analytics);
  - o `AppContainer` recebe os repositórios por `AppDataSources` (Firestore no app, em memória no preview); nada de `Firestore*Repository()` direto em view.
- **SwiftUI (skill `swiftui-pro`):** botão e menu só com ícone levam texto (`Button(título, systemImage:)`, `.labelStyle(.iconOnly)` quando o visual é só ícone); nada de `onTapGesture` para ações (avisos usam `SnackbarBanner`); `ForEach` identificado pelo elemento, nunca por `\.offset`; `.scrollIndicators(.hidden)`; `@Entry` para chaves de ambiente. O alvo é iOS 17: `Tab`, `toolbarVisibility` e afins (iOS 18+) ficam para quando o alvo subir.
- **Comentários:** explicativos com `///`; nunca use `@Suppress` nem `swiftlint:disable`; corrija a causa.
- **Ferramentas:**
  - o Maestro voltou a funcionar no iPhone 17 depois da atualização do Xcode (2026-11-29); identificador na raiz de uma tela sobrescreve os de dentro do `safeAreaInset`, então ponha o da tela no conteúdo;
  - o Xcode 27.2 tem os simuladores iPhone 17 e 18 Pro e iPad Pro 11" (M5).
- **Diferenças de plataforma aceitas** (registradas no `tasks.md`):
  - lembrete diário por notificação local reagendada, sem worker;
  - Idioma no app por diálogo;
  - Licenças listam as bibliotecas iOS;
  - selos de status em português fixo, como na develop;
  - orçamento formatado sempre em BRL até portar a moeda;
  - mover item por menu de contexto, não por arrastar e soltar;
  - "Editar lista" no carrinho só para o dono.

## 6. Como retomar

1. Leia este arquivo e a §6.1.1 do `tasks.md`.
2. Rode `/code-implementer sdd-061 fase 2.5` (ou a fase desejada), seguindo o guia da §4.
3. Ao terminar cada sub-etapa, rode lint, testes do pacote, testes do app e um screenshot no iPhone 18 Pro, e marque o progresso na §6.1.1.
4. Não commite sem pedido explícito. Quando for commitar, o repositório `cestou-ios` ainda não tem nenhum commit; o primeiro deve conter tudo.
