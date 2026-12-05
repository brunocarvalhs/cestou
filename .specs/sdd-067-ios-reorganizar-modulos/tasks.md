# Task: Reorganizar o CestouKit em 5 módulos com as features separadas por pasta

- **Slug:** ios-reorganizar-modulos
- **Autor do plano:** Code-Planner (SDD)
- **Data:** 2026-12-04
- **Status:** ready
- **Versão-alvo:** nenhuma (o app iOS ainda não está na loja; refatoração interna)
- **Tipo de mudança:** refactor
- **Impacto público (módulo):** breaking (nomes de módulo mudam: `import FeatureCart` vira `import Features`). O único consumidor é o target `Cestou` do próprio repositório.

## 1. Contexto e Motivação
- O `CestouKit` copia os módulos Gradle do Android: são 21 targets SPM (`cestou-ios/CestouKit/Package.swift:23-51`), vários com 1 a 4 arquivos (`AppNavigation` 1, `CoreNetwork` 1 e vazio, `CoreAuth` 3, `CoreCommon` 4, `FeatureProfile` 4). Para quem não conhece Android, a estrutura não diz onde as coisas ficam.
- O objetivo do produto é chegar a iPad, relógio, widget e Mac. O pacote continua necessário: é ele que deixa um target novo (widget, relógio) reaproveitar domínio e design system sem copiar código, e é ele que mantém as telas sem Firebase, o que faz os `#Preview` funcionarem (memória `project_ios_previews_no_firebase`).
- Pedido do usuário: "opção 1": manter o pacote com cerca de 5 módulos e as features separadas por pasta.

## 2. Escopo
- **Inclui:**
  - Trocar os 21 targets por 5: `Domain`, `Data`, `DesignSystem`, `AI`, `Features`; cada feature vira uma pasta dentro de `Features/`.
  - Firebase só no `Data` (e no app). `Domain`, `DesignSystem`, `AI` e `Features` não ligam nenhum SDK do Firebase.
  - Um catálogo de strings por target (as features passam a dividir um só).
  - Testes em 5 targets, com os fakes repetidos num lugar só.
  - Conversor de strings mesclando em vez de sobrescrever, e ciente da nova divisão.
  - Atualizar `handoff.md` (§5, convenções) e os comentários que citam os módulos antigos.
- **Exclui:**
  - Qualquer mudança de comportamento, de tela ou de dados. Os testes têm de passar sem mudar asserções.
  - iPad, relógio, widget e Mac: este plano só deixa a estrutura pronta para eles.
  - Trocar o padrão MVI (`State`/`Store`/`View`) ou a injeção por `Feature<X>Dependencies`.

## 3. Impacto Arquitetural

### 3.1 Estrutura nova

```
CestouKit/Sources/
  Domain/            regras e modelos, sem SDK de terceiros
    Common/          ← CoreCommon (LocalizedBundle, InviteLink, String+Search)
    Model/  Repository/  UseCase/  Preview/   ← CoreDomain
    Analytics/       ← CoreAnalytics (protocolo, eventos, parâmetros, PreviewAnalyticsTracker)
    Navigation/      ← AppNavigation
    Config/          ← FeatureFlagKeys, RemoteVariableKeys, FeatureFlagService, RemoteVariableService,
                       PreviewFeatureFlags (hoje em CoreRemoteConfig, sem o Firebase)
    Billing/         ← BillingService, PlanOffer, PurchaseOutcome, SubscriptionState, BillingConstants
  Data/              tudo que fala com Firebase, Google ou StoreKit
    Firestore/       ← CoreDataLayer
    Auth/            ← CoreAuth + FeatureAuth/Data/FirebaseEmailAuthRepository.swift
    RemoteConfig/    ← FirebaseFeatureFlagService e a implementação do RemoteVariableService
    Billing/         ← StoreKitBillingService
  DesignSystem/      igual a hoje
  AI/                ← CoreAI + FeatureAIAgent (motor do agente: Gemini, OpenRouter, ações)
  Features/
    Auth/  Shopping/  Cart/  Products/  Settings/  Profile/  Chat/  Subscription/  Feedback/
    Resources/       Localizable.xcstrings e IOS.xcstrings de todas as features
CestouKit/Tests/
  DomainTests/  DataTests/  DesignSystemTests/  AITests/
  FeaturesTests/<Feature>/ + FeaturesTests/Support/ (fakes compartilhados)
```

```
 Cestou (app) ──► Features ──► AI ──► Domain
      │               │         └────► DesignSystem ──► Domain
      │               └──────────────► DesignSystem
      └─────────► Data ──► Domain   (Firebase, GoogleSignIn, StoreKit só aqui)
 Futuro: CestouWidget / CestouWatch ──► Domain + DesignSystem (+ Data, se precisar)
```

### 3.2 Regras
- **Dependências** (`Package.swift`): `Domain` não depende de ninguém; `DesignSystem` → `Domain`; `AI` → `Domain`, `DesignSystem`; `Features` → `Domain`, `DesignSystem`, `AI`, Lottie; `Data` → `Domain`, Firebase, GoogleSignIn. Só o app junta `Features` com `Data` (pelo `AppContainer`, como hoje).
- **Fronteira entre features:** dentro de `Features`, uma feature passa a enxergar os tipos `internal` de outra. A regra vira convenção: uma feature só usa outra pelo que hoje é `public` (dependências, views de entrada, closures). Ver risco R3.
- **Firebase fora das telas:** hoje `FeatureAuth` liga `FirebaseAuth` (`FeatureAuth/Data/FirebaseEmailAuthRepository.swift`) e importa `CoreRemoteConfig`, que importa `FirebaseRemoteConfig` até no arquivo das chaves (`CoreRemoteConfig/FeatureFlagKeys.swift:1`). Os dois saem para o `Data`; as chaves e os protocolos vão para `Domain/Config` sem o import.
- **Bundles:** os 9 `Feature<X>.bundle` (28 usos, ex.: `FeatureCart/FeatureCart.swift:6`) viram `Features.bundle`. Os enums `FeatureCart`, `FeatureShopping` etc. somem; quem precisa do bundle usa `Features.bundle`.
- **Strings:** as 20 chaves repetidas entre features têm o mesmo texto, então cabem num `Localizable.xcstrings` só. A exceção é `cart_progress_items`, que vive no `IOS.xcstrings` (sdd-066): o `IOS.xcstrings` das features fica separado do `IOS.xcstrings` do `DesignSystem` porque cada target tem o seu bundle.
- **Histórico do git:** toda mudança de lugar com `git mv`, num commit sem edição de conteúdo, para o `git log --follow` continuar funcionando.

## 4. Contratos e Interfaces
- **BREAKING (só dentro do repositório):** nomes de módulo. Mapa de imports:

  | Antes | Depois |
  |---|---|
  | `CoreCommon`, `CoreDomain`, `CoreAnalytics`, `AppNavigation` | `Domain` |
  | `CoreRemoteConfig` (chaves e protocolos), `CoreBilling` (protocolos) | `Domain` |
  | `CoreDataLayer`, `CoreAuth`, `FirebaseFeatureFlagService`, `StoreKitBillingService` | `Data` |
  | `CoreAI`, `FeatureAIAgent` | `AI` |
  | `FeatureAuth`, `FeatureShopping`, `FeatureCart`, `FeatureProducts`, `FeatureSettings`, `FeatureProfile`, `FeatureChat`, `FeatureSubscription`, `FeatureFeedback` | `Features` |
  | `CoreNetwork` (vazio) | apagado |

- Nenhum tipo muda de nome, assinatura ou visibilidade, salvo:
  - os enums de bundle `Feature<X>` → `Features`;
  - tipos `public` que só eram públicos para outra feature podem virar `internal` (opcional, depois da Fase 4).
- Sem mudança em Firestore, analytics, remote config ou `accessibilityIdentifier`.

## 5. Regras de Negócio Aplicáveis

| # | Regra atual | Comportamento após a mudança | Origem |
|---|---|---|---|
| 1 | Telas não ligam Firebase (previews funcionam) | Garantido pelo `Package.swift`: `Features` não declara nenhum produto do Firebase | memória `project_ios_previews_no_firebase`, `Package.swift:37-43` |
| 2 | Cada módulo tem o seu catálogo de strings, gerado do Android | Um catálogo por target; o conversor mescla vários módulos Android no mesmo catálogo | `scripts/convert_android_strings.py:22-35` |
| 3 | Nenhuma | Comportamento, dados e telas idênticos: os testes passam sem mudar asserções | — |

## 6. Critérios de Aceitação
- `Package.swift` com 5 targets de código e 5 de teste; `CoreNetwork` apagado.
- `grep -rl 'import Firebase\|import GoogleSignIn' CestouKit/Sources` só encontra arquivos em `Data/`.
- Mesmos testes de antes (262 do pacote e 7 do app no fim do sdd-066), todos passando; nenhum teste apagado, só movido.
- `swiftlint lint --strict --quiet` zerado.
- App compila; previews abrem no Xcode em pelo menos: `CartScreen`, `ProductPhotoScanView`, `AuthFlowView`, `ShoppingScreen`.
- Screenshot no simulador iPhone 17 da home, do carrinho e do perfil sem diferença visível em relação a antes.
- **Performance de build:** medir antes e depois (1) build limpo do pacote e (2) build incremental depois de mudar uma linha em `Features/Cart/Presentation/CartState.swift`. Aceitável: o incremental até 2× o de hoje. Se passar disso, ver R1.
- **Observabilidade:** sem mudança (nomes de evento iguais).

## 7. Plano de Testes
- Sem testes novos de comportamento. Os testes existentes mudam só de lugar e de `@testable import`.
- `FeaturesTests/Support/` concentra os fakes que hoje se repetem (todos nomes iguais e implementações parecidas):
  - `FakeProductRepository`, em Cart, Products e Shopping;
  - `FakeShoppingRepository`, `FakeNotificationRepository`, `NoGoal` e `NoProfiles`, em Cart e Shopping;
  - `RecordingAnalytics`, em AIAgent, Cart, Chat, Products e Subscription.

  Onde os fakes divergem (ex.: o `FakeShoppingRepository` do Cart tem `failFinish`), a versão compartilhada fica com a união das capacidades, sem mudar nenhum teste.
- Um teste de arquitetura simples em `DomainTests`, que lê o `Package.swift` e falha se `Domain`, `DesignSystem`, `AI` ou `Features` declararem um produto do Firebase.
- Comandos (raiz `cestou-ios`): `xcodegen generate -q`, `swiftlint lint --strict --quiet`, testes do pacote, testes do app e screenshots (handoff §2).

## 8. Execução em fases (uma branch `feature/reorganiza-modulos`, um commit por fase, cada commit compilando e com testes verdes)

| Fase | O que muda | Commit |
|---|---|---|
| 1 | `Domain`: junta `CoreCommon`, `CoreDomain`, `CoreAnalytics`, `AppNavigation`; traz chaves e protocolos de `CoreRemoteConfig` e `CoreBilling`; troca os imports em todo o pacote e no app | `refactor: junta o domínio no módulo Domain` |
| 2 | `Data`: junta `CoreDataLayer`, `CoreAuth`, as implementações Firebase/StoreKit e o `FirebaseEmailAuthRepository`; apaga `CoreNetwork` | `refactor: concentra Firebase e StoreKit no módulo Data` |
| 3 | `AI`: junta `CoreAI` e `FeatureAIAgent` | `refactor: junta o motor de IA no módulo AI` |
| 4 | `Features`: `git mv` das 9 features para `Features/<Nome>/`, catálogos mesclados, `Features.bundle`, testes em `FeaturesTests/<Nome>/` com `Support/` | `refactor: junta as features num módulo com uma pasta por feature` |
| 5 | Conversor de strings com merge e novo mapa; `handoff.md` §5; teste de arquitetura; medição de build | `chore: conversor de strings e documentação da nova estrutura` |

Em cada fase, o `git mv` vai num commit e os ajustes de import no seguinte, ou juntos se o build exigir. O critério de cada commit é compilar e passar nos testes.

## 9. Dependências e Riscos

| # | Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|---|
| R1 | `Features` grande deixa o build incremental e o preview mais lentos | média | médio | Medir (§6). Se piorar mais que 2×, manter as pastas e voltar a um target por feature com `path: "Sources/Features/Cart"`: a mesma organização de pastas, com módulos separados |
| R2 | Mesclar catálogos de strings perder chave usada só pelo iOS | média | médio | Usar o merge do sdd-066 (mantém chaves antigas) e um teste que procura no código toda chave usada em `strings("...")` |
| R3 | Sem fronteira de módulo, uma feature passar a usar tipo `internal` de outra | média | baixo | Convenção no `handoff.md` e checagem no `code-reviewer`; a alternativa da R1 recupera a fronteira |
| R4 | Fakes compartilhados mudarem o comportamento de algum teste | baixa | baixo | Unir só capacidades; rodar a suíte antes e depois e comparar a contagem |
| R5 | Conflito com trabalho em andamento | baixa | alto | Começar só depois do merge das entregas do sdd-066 na `develop`; nenhuma outra branch aberta |

## 10. Perguntas em Aberto
Nenhuma bloqueante.
- [x] Nomes dos módulos em inglês (`Domain`, `Data`, `Features`), como o resto do código.
- [ ] (não bloqueante) Se a R1 acontecer, decidir com o usuário entre aceitar o build mais lento e voltar a um target por feature mantendo as pastas.

## 11. Checklist de Conformidade
- [x] Decisões citam arquivo e linha do `cestou-ios`.
- [x] Nenhum código de produção escrito.
- [x] Seção 6 preenchida de forma substantiva.
- [x] Mudança de nome de módulo marcada como breaking; único consumidor é o app do repositório.
- [x] Sem endpoint, remote config ou cache novos.
- [x] Perguntas em aberto exauridas.
