# Task: Levar para o iOS os cards do carrinho, o desfazer com lixeira e a câmera com código de barras

- **Slug:** ios-paridade-carrinho-camera
- **Autor do plano:** Code-Planner (SDD)
- **Data:** 2026-12-01
- **Status:** ready
- **Versão-alvo:** minor do `cestou-ios` (feature). O app ainda não está na loja (Fase 7 do sdd-061), então não há release a coordenar.
- **Tipo de mudança:** feature
- **Impacto público (módulo):** additive. Tipos e protocolos novos em `CoreDomain` e `CoreDataLayer`, que já são `public` porque as features os consomem. Nenhuma assinatura existente muda.

## Progresso (2026-12-04)

Entregas 0, A, B e C implementadas no working tree do `cestou-ios`, na branch `feature/lista-sem-categorias-foto-produto` (sem commit). Lint zerado, 262 testes do pacote e 7 do app passando, app compilando.

Desvios do plano, decididos na implementação:
- **Strings:** regenerar os `.xcstrings` apagava chaves extraídas pelo Xcode e chaves que o iOS ainda usa (`shopping_list_move_to`). As chaves novas entraram por um merge que preserva o formato de cada arquivo. O plural `cart_progress_items` do Android escolhe a forma pelo 1º argumento ("1 de 3 item"); no iOS ele vive em `FeatureCart/Resources/IOS.xcstrings`, com substituição ligada ao total.
- **Lixeira:** `remove`, `restore` e `observeTrash` ficaram no `ProductsUseCase` (que recebe `trash:` opcional), como o `ProductsUseCase` do Android, em vez de dois use cases separados.
- **Catálogo:** `OpenFoodFactsCatalogRepository` e `ProductCatalogRepository` ficaram em `FeatureProducts` (como no Android), não no `CoreNetwork`, que está vazio.
- **Câmera:** sem UPC-E, igual ao `GtinValidator.kt`. A confirmação segue o Android: sem "adicionar um", só "Adicionar N itens" e tirar outra foto.
- **Regra 2 do sdd-062 (quantidade 0 apaga):** o iOS não tem o controle de quantidade na lista, então não se aplica.
- Fora do escopo, mas corrigido para o lint ficar zerado: 5 findings que já estavam na `develop` (`FeedbackCoordinator`, `FirebaseAnalyticsTracker`).

Pendente:
- Conferir no simulador o carrinho (cards, resumo, busca, desfazer, lixeira): o Maestro não conectou ao iPhone 17 em 2026-12-04.
- A leitura real de código de barras só pode ser testada em aparelho físico.
- Fluxos do Maestro (`05_lists_flow`, `06_products_flow`) ainda não foram portados.
- Teste cruzado Android ↔ iOS (foto do item e lixeira).

## 0. Ordem de execução

Três entregas independentes, cada uma em sua branch `feature/*` a partir de `develop`, com merge `--no-ff` (git flow feito à mão, ver memória `feedback_ios_git_flow`):

| # | Entrega | Referência Android | Tamanho |
|---|---|---|---|
| 0 | **Pré-requisito:** fechar a branch atual `feature/lista-sem-categorias-foto-produto` (27 arquivos sem commit: lista sem categorias, `Product.imageUrl`, `ProductThumbnail`) | sdd-064 | já feito, falta revisar e commitar |
| A | Itens em cards com foto, card de resumo ("3 de 8 itens" + orçamento) e busca na lista | f206d09b, #329 | P |
| B | Desfazer exclusão de item e de lista, lixeira por lista com **Recuperar** | sdd-062, #329 | M |
| C | Câmera própria com seletor Código de barras / Foto IA, consulta no Open Food Facts, chip do código lido e card de confirmação com foto e busca | sdd-062, sdd-063, 44466b71, 7c49a388 | G |

A entrega A depende da 0 (`ProductThumbnail` e `imageUrl`). B e C não dependem de A, mas mexem no `CartScreen` e no `ProductRow`; fazê-las depois de A evita conflito.

## 1. Contexto e Motivação
- O Android ganhou seis features no carrinho e na câmera depois do port (tabela do pedido do usuário). O iOS não tem nenhuma delas: o carrinho apaga sem desfazer (`cestou-ios/CestouKit/Sources/FeatureCart/Presentation/CartStore.swift:201-208`), a home apaga a lista na hora (`FeatureShopping/Presentation/ShoppingListStore.swift:178-185`) e a câmera de produto é o `UIImagePickerController` (`FeatureProducts/PhotoScan/CameraPicker.swift:6-18`), que não lê código de barras.
- Item adicionado pelo iOS não tem `barcode` nem `imageUrl`, então aparece sem foto nos dois apps. A entrega C resolve isso.
- Pedido do usuário: "Quero que monte um plano para ios fazer igual do android", com a ordem sugerida f206d09b → sdd-062 (desfazer + lixeira) → barcode e câmera.
- Specs de origem: `.specs/sdd-062-undo-lixeira-scan-barcode-ia/tasks.md` (decisões da §0 prevalecem), `.specs/sdd-063-camera-modo-barcode-ia/tasks.md` (itens 1 a 5 da §0 prevalecem; o item 5 vale sobre o 4).

## 2. Escopo
- **Inclui:**
  - **A.** `CartSummaryCard` (progresso de itens + linhas de orçamento num card só); item em card com `ProductThumbnail`, "qtd × preço unitário" e botão de editar; lupa no cabeçalho (aparece com a lista não vazia, como na `develop`) que abre um campo de busca sem acento e sem caixa; estado "Nenhum item com …".
  - **B.** Snackbar "<item> removido · Desfazer" no carrinho (swipe e quantidade 0); snackbar "Lista excluída · Desfazer" na home; lixeira em sheet aberta pelo menu do carrinho, com nome, quantidade, quem removeu, quando e botão **Recuperar**; exclusão da lista apaga também `trash`.
  - **C.** Câmera em `AVCaptureSession` com dois modos e seletor em carrossel; leitura ao vivo do código no modo Código de barras (moldura verde + chip com o número); consulta ao Open Food Facts só no toque do disparo; aviso com **Usar IA** quando não acha; Foto IA = fluxo atual (OCR → Gemini); último modo lembrado; card de confirmação com foto, busca nos itens, nome editável, categoria e quantidade afastados; produto salvo com `barcode` e `imageUrl`.
  - Toggles, analytics, `accessibilityIdentifier` iguais aos `testTag` do Android, `#Preview` em toda view nova, testes.
- **Exclui:**
  - Mudanças no Android, nas regras do Firestore (a regra de `trash` já está em produção, `firestore.rules:221-230`) ou no Remote Config (as chaves já existem).
  - Undo para "Limpar comprados" e "Mover"; lixeira de listas inteiras; purga automática da lixeira.
  - Ler código de barras de imagem da galeria; outros modos de câmera (QR, nota fiscal).
  - Pendências antigas do sdd-061 (Sign in with Apple, force update, StoreKit, iPad). Elas seguem no `handoff.md`.

## 3. Impacto Arquitetural

| Módulo SPM | Mudança |
|---|---|
| `CoreCommon` | `String.matchesSearch(_:)` (porte de `SearchExtensions.kt`) |
| `CoreDomain` | `TrashedProduct`; protocolos `ProductTrashRepository` e `ProductCatalogRepository`; `ProductLookupResult`; use cases `ProductRemoveUseCase` e `ProductRestoreUseCase`; `Preview*` correspondentes |
| `CoreDataLayer` | `TrashedProductDocument`; `FirestoreProductTrashRepository`; `FirestoreShoppingRepository.delete` apaga `products` **e** `trash` |
| `CoreNetwork` | `OpenFoodFactsCatalogRepository` (URLSession) + cache LRU (actor) |
| `CoreAnalytics` / `CoreRemoteConfig` | constantes novas (§4.6, §4.7) |
| `DesignSystem` | `SnackbarBanner` ganha ação opcional ("Desfazer") se ainda não tiver |
| `FeatureCart` | `CartSummaryCard`, `CartSearchField`, `ProductRow` em card, undo no `CartStore`, `TrashSheet` + `TrashStore` |
| `FeatureShopping` | exclusão adiada com undo no `ShoppingListStore` |
| `FeatureProducts` | `PhotoScan/` passa a ter câmera própria: `CameraSession`, `CameraCaptureView`, `CameraModeSelector`, `DetectedBarcodeChip`, `BarcodeHintBanner`, `ScannerGuideOverlay`, `BarcodeScanController`, `GtinValidator`, `CameraModeStore` (UserDefaults); `ProductAnalysisConfirmation` refeito em card |
| `Cestou/App/AppContainer.swift` | injeta trash, catálogo e flags nas `Feature<X>Dependencies` |

**Novos arquivos** (um tipo por arquivo, regra do handoff §5):
- `CestouKit/Sources/CoreCommon/String+Search.swift`
- `CestouKit/Sources/CoreDomain/Model/TrashedProduct.swift`, `CoreDomain/Model/ProductLookupResult.swift`
- `CestouKit/Sources/CoreDomain/Repository/ProductTrashRepository.swift`, `CoreDomain/Repository/ProductCatalogRepository.swift`
- `CestouKit/Sources/CoreDomain/UseCase/ProductRemoveUseCase.swift`, `CoreDomain/UseCase/ProductRestoreUseCase.swift`
- `CestouKit/Sources/CoreDomain/Preview/PreviewProductTrashRepository.swift`, `PreviewProductCatalogRepository.swift`
- `CestouKit/Sources/CoreDataLayer/Documents/TrashedProductDocument.swift`, `CoreDataLayer/Repositories/FirestoreProductTrashRepository.swift`
- `CestouKit/Sources/CoreNetwork/OpenFoodFacts/OpenFoodFactsCatalogRepository.swift`, `OpenFoodFactsProductResponse.swift`, `ProductLookupCache.swift`
- `CestouKit/Sources/FeatureCart/Presentation/CartSummaryCard.swift`, `CartItemsProgress.swift`, `CartSearchField.swift`
- `CestouKit/Sources/FeatureCart/Presentation/Trash/TrashSheet.swift`, `TrashRow.swift`, `TrashState.swift`, `TrashStore.swift`
- `CestouKit/Sources/FeatureProducts/PhotoScan/Camera/CameraSession.swift`, `CameraPreviewView.swift`, `CameraCaptureView.swift`, `CameraMode.swift`, `CameraModeStore.swift`, `CameraModeSelector.swift`, `ScannerGuideOverlay.swift`, `DetectedBarcodeChip.swift`, `BarcodeHintBanner.swift`, `BarcodeHint.swift`, `StillBarcodeReader.swift`
- `CestouKit/Sources/FeatureProducts/PhotoScan/BarcodeScanController.swift`, `GtinValidator.swift`, `ProductAnalysisConfirmation.swift`, `ConfirmationItemCard.swift`
- Testes: `Tests/CoreCommonTests/StringSearchTests.swift`, `Tests/CoreDataLayerTests/TrashContractTests.swift`, `Tests/CoreNetworkTests/OpenFoodFactsParserTests.swift`, `Tests/FeatureCartTests/CartUndoTests.swift`, `Tests/FeatureCartTests/TrashStoreTests.swift`, `Tests/FeatureShoppingTests/ShoppingUndoTests.swift`, `Tests/FeatureProductsTests/GtinValidatorTests.swift`, `Tests/FeatureProductsTests/BarcodeScanControllerTests.swift`

**Removido:** `FeatureProducts/PhotoScan/CameraPicker.swift` (substituído pela câmera própria; a galeria continua com `PhotosPicker`).

**Fluxo B1, item (compensação, igual ao Android §0.3 do sdd-062):**
```
swipe / qty=0 ─▶ CartStore.remove(p)
                   ProductRemoveUseCase: products.delete(p.id) ─▶ trash.set(TrashedProduct) [melhor esforço, só log]
                   state.undoQueue.append(p) ─▶ SnackbarBanner("p removido", ação "Desfazer", 4 s)
   Desfazer ─▶ ProductRestoreUseCase: products.save(p) ─▶ trash.delete(p.id)
```
**Fluxo B2, lista (exclusão adiada, sdd-062 §0.7):**
```
excluir (só OWNER) ─▶ state.pendingDeletions.append(s)  (lista some só na UI, nada é escrito)
   Desfazer ─▶ remove de pendingDeletions
   snackbar expira | scenePhase != .active | onDisappear da home ─▶ commit: repository.delete(s)
```
**Fluxo C, câmera (sdd-063 §0.5):**
```
CameraCaptureView ── CameraSession (1 AVCaptureSession por abertura)
   ├ AVCaptureMetadataOutput [.ean8, .ean13, .upce]  ── ligado só em BARCODE (metadataObjectTypes = [] em PHOTO)
   │     código estável em 2 leituras + GtinValidator ─▶ controller.onLiveCode(gtin) ─▶ chip verde + moldura verde
   └ AVCapturePhotoOutput
disparo em BARCODE: com chip ─▶ catalog.lookup(gtin)
                    sem chip  ─▶ foto em memória ─▶ StillBarcodeReader (VNDetectBarcodesRequest) ─▶ lookup | aviso NO_BARCODE
   Found(product, imageUrl) ─▶ ProductAnalysisConfirmation (barcode + imageUrl preenchidos)
   NotFound | erro          ─▶ BarcodeHintBanner("Não achamos esse produto", "Usar IA" ─▶ modo PHOTO)
disparo em PHOTO: fluxo atual do PhotoScanService (OCR no aparelho ─▶ Gemini Vision)
```

**Decisão de API de câmera:** `AVCaptureSession` com `AVCaptureMetadataOutput` + `AVCapturePhotoOutput`, e Vision só para a foto parada.
- O `DataScannerViewController` (VisionKit) exige A12+, não deixa controlar a moldura nem trocar de modo sem recriar o scanner, e não entrega a foto para o Gemini do jeito que o fluxo de Foto IA precisa.
- O `AVCaptureMetadataOutput` já é usado no `QRScannerView` (`FeatureShopping/Presentation/QRScannerView.swift`), lê ao vivo sem custo de CPU no app e é ligado/desligado trocando `metadataObjectTypes`, sem reconfigurar a sessão (a mesma ideia do `setAnalyzer`/`clearAnalyzer` do Android, sdd-063 §3).
- `rectOfInterest` = área do guia, para não ler código fora da moldura.
- UPC-A chega como EAN-13 com `0` na frente; o `GtinValidator` normaliza antes do lookup e do cache.

**Injeção:** novos repositórios entram em `AppDataSources` (Firestore no app, em memória no preview) e chegam às features por `FeatureCartDependencies`, `FeatureShoppingDependencies` e `FeatureProductsDependencies`. Nenhuma view instancia repositório.

## 4. Contratos e Interfaces

### 4.1 CoreDomain (`public`, consumido por FeatureCart e FeatureProducts)
```swift
public struct TrashedProduct: Sendable, Equatable, Identifiable {
    public var id: String { product.id }
    public let product: Product
    public let deletedAt: Int64       // ms, como o resto do modelo
    public let deletedBy: String?
}

public protocol ProductTrashRepository: Sendable {
    func moveToTrash(_ product: Product, shoppingId: String, userId: String?) async throws
    func removeFromTrash(productId: String, shoppingId: String) async throws
    func observeTrash(shoppingId: String) -> AsyncStream<[TrashedProduct]>
}

public enum ProductLookupResult: Sendable, Equatable {
    case found(Product, imageUrl: String?)
    case notFound
}

public protocol ProductCatalogRepository: Sendable {
    func lookup(gtin: String) async throws -> ProductLookupResult
}

/// Apaga e registra na lixeira (registro no melhor esforço, sdd-062 §0.2 e §0.3).
public struct ProductRemoveUseCase { func callAsFunction(_ p: Product, shoppingId: String, userId: String?) async throws }
/// Recria o produto (save idempotente, mesmo id) e depois tira da lixeira.
public struct ProductRestoreUseCase { func callAsFunction(_ p: Product, shoppingId: String) async throws }
```
`ProductRepository.delete(productId:shoppingId:)` (`CoreDomain/Repository/ProductRepository.swift:12`) **não muda**: continua o delete puro usado pelas ações de IA e pelo mover.

### 4.2 Firestore
- `shopping/{shoppingId}/trash/{productId}`, formato idêntico ao `TrashedProductModel.kt`: `{ id, product: <mapa do ProductDocument>, deletedAt: Int64, deletedBy: String? }`. `id == productId` (a regra exige, `firestore.rules:229-230`).
- `deletedBy` nulo: o Android grava `null`. A regra não fixa o conjunto de chaves aqui, então gravar `NSNull()` como o Android é seguro. Conferir no `DataContractTests`.
- `FirestoreShoppingRepository.delete` (`CoreDataLayer/Repositories/FirestoreShoppingRepository.swift:112`) apaga também `trash` (uma chamada a mais de `deleteSubcollection`).

### 4.3 Open Food Facts
- `GET https://world.openfoodfacts.org/api/v2/product/{gtin}.json?fields=code,product_name,product_name_pt,brands,categories_tags,image_front_small_url,quantity`
- `status == 1` → found; `status == 0` ou HTTP 404 com corpo → `notFound` (não é erro).
- `name = product_name_pt ?? product_name` + marca quando não estiver no nome; categoria por `ProductCategory` a partir de `categories_tags.first`; `barcode = gtin`; `price = nil`; `imageUrl` só se começar com `https`.
- `User-Agent: Cestou-iOS/<CFBundleShortVersionString>`, sem dado do usuário. Timeout 5 s.
- Cache: `actor ProductLookupCache` em memória, LRU de 50, chave = GTIN normalizado. Só guarda `found` e `notFound`, nunca erro.
- Reaproveitar o parser do `FeatureAIAgent/Data/ProductSearchService.swift` se o formato bater; senão, ficam separados (o de IA usa `cgi/search.pl`).

### 4.4 FeatureCart
```swift
// CartState
var searchQuery: String = ""
var isSearchOpen = false
var undoQueue: [Product] = []          // snackbar mostra o primeiro
var isTrashVisible = false
var visibleProducts: [Product] { products.filter { $0.name.matchesSearch(searchQuery) } }

// CartStore
func remove(_ product: Product) async       // substitui delete(_:) nas ações de UI
func undoRemove(_ product: Product) async
func undoDismissed(_ product: Product)       // tira da fila sem escrever
func openTrash()

// Trash
struct TrashState { var items: [TrashedProduct] = []; var isLoading = true; var restoringIds: Set<String> = []; var hasRestoreError = false }
@MainActor @Observable final class TrashStore { func start() async; func restore(_ item: TrashedProduct) async }
```
### 4.5 FeatureProducts
```swift
enum CameraMode: String { case barcode, photo }
enum ModeChangeSource: String { case tap, swipe, notFound = "not_found", hint }
enum BarcodeHint { case notFound, noBarcode }

/// Porte do BarcodeScanController.kt; @MainActor, sem UI.
@MainActor @Observable final class BarcodeScanController {
    var mode: CameraMode; var detectedCode: String?; var hint: BarcodeHint?; var isLookingUp: Bool
    func start(enabled: Bool)
    func selectMode(_ mode: CameraMode, source: ModeChangeSource)
    func onLiveCode(_ gtin: String)
    func onShutter(photo: Data?) async -> ProductLookupResult?
    func dismissHint()
}

struct CameraModeStore { func get() -> CameraMode?; func save(_ mode: CameraMode) }   // UserDefaults "camera_mode"
enum GtinValidator { static func normalized(_ raw: String) -> String? }              // nil = ignorar
```
### 4.6 Analytics (constantes em `CoreAnalytics`, nomes iguais ao Android)
`cart_product_delete_undone`, `cart_trash_opened`, `cart_trash_product_restored`, `shopping_list_delete_undone`, `product_barcode_scanned` (`found`, `source=off`), `product_barcode_lookup_failed`, `product_camera_mode_changed` (`mode`, `source`), `product_barcode_hint_shown` (`reason`: `not_found` | `no_barcode`). `product_photo_scan_performed` ganha `source` = `barcode` | `ocr` | `ai`. Param novo `mode`.

### 4.7 Remote Config (chaves já existem no Android, `RemoteConfigKeys.kt:151-157`)
`feat_undo_delete_enabled`, `feat_cart_trash_enabled`, `feat_barcode_scan_enabled` em `FeatureFlagKeys.swift`, default `true` no plist de defaults.

### 4.8 accessibilityIdentifier (iguais ao Android)
`cart_summary`, `cart_progress`, `cart_search_button`, `cart_search`, `cart_search_empty`, `cart_trash_*` (copiar de `TrashContent.kt`), `camera_mode_selector`, `camera_mode_barcode`, `camera_mode_photo`, `photo_barcode_detected`, `capture_shutter_button`, `capture_gallery_button`, `photo_confirm_list`, `photo_confirm_search`, `photo_confirm_search_empty`, `photo_confirm_all`, `photo_retake`, `photo_item_*`.

## 5. Regras de Negócio Aplicáveis

| # | Regra atual no iOS | Comportamento após a mudança | Origem |
|---|---|---|---|
| 1 | Item em linha agrupada | Item em card com foto (`imageUrl`) ou inicial do nome, "qtd × preço" | `ProductListItem.kt` (#329), `FeatureCart/Presentation/ProductRow.swift` |
| 2 | Sem resumo de progresso | Card "X de Y itens" com barra animada + orçamento da lista e meta do mês sob divisor; sem itens e sem orçamento, o card some | `CartListHeader.kt` (`CartSummaryCard`) |
| 3 | Sem busca | Lupa com lista não vazia; filtro ignora caixa e acento ("FEIJAO" acha "Feijão"); X limpa, X com texto vazio fecha. A `develop` do Android mostra a lupa sempre que há itens (o limite de 8 do f206d09b foi trocado no #329) | `CartScreen.kt:144-154,234-238`, `SearchExtensions.kt` |
| 4 | Swipe/qtd 0 apaga sem feedback | Apaga, registra na lixeira, snackbar com Desfazer (~4 s); vários removidos entram em fila | sdd-062 regras 1, 2, 9; `CartStore.swift:201` |
| 5 | Lista FINISH não aceita delete | Continua; restore também é bloqueado | sdd-062 regra 4 |
| 6 | Exclusão de lista imediata | Adiada até o snackbar expirar; Desfazer não escreve nada; sair da home ou ir para background confirma | sdd-062 regra 6, §0.7; `ShoppingListStore.swift:178` |
| 7 | Só OWNER exclui lista | Checagem **antes** de esconder e mostrar o snackbar | sdd-062 regra 5 |
| 8 | Excluir lista apaga `products` | Apaga `products` e `trash` | `FirestoreShoppingRepository.swift:112` |
| 9 | Sem lixeira | Sheet por lista, mais recente primeiro; **Recuperar** recoloca o item (mesmo id, toque duplo não duplica) e ele some da lixeira sozinho pelo observer | `TrashViewModel.kt` |
| 10 | Câmera só tira foto | Dois modos; primeira abertura em Código de barras, depois o último usado; toggle OFF = só Foto, sem seletor | sdd-063 regras 1, 7, 8 |
| 11 | — | Código lido ao vivo vira chip verde; a busca no catálogo só acontece no disparo | sdd-063 §0.5 |
| 12 | — | Não achou / erro → aviso "Não achamos esse produto" + Usar IA; foto sem código → "Não achamos um código de barras na foto" + Usar IA; nenhuma foto automática | sdd-063 regras 2, 3, §0.4 |
| 13 | — | GTIN com dígito verificador errado, tamanho fora de 8/12/13 ou começando com `2` é ignorado sem consulta | sdd-062 regra 13 |
| 14 | Produto da foto sem `barcode`/`imageUrl` | Produto vindo do código grava `barcode` e `imageUrl`; a foto aparece no Android também | sdd-062 regra 11, sdd-064 |
| 15 | Refazer foto | Volta no modo Foto IA | sdd-063 regra 9 |

## 6. Critérios de Aceitação
- **Funcionais:** cada linha da §5 verificável no simulador iPhone 17 com a conta de teste; teste cruzado: item adicionado pelo iOS via código aparece com foto no Android, item removido no Android aparece na lixeira do iOS e é recuperável dos dois lados.
- **Performance:**
  - filtro da busca recalculado só quando `products` ou `searchQuery` mudam (propriedade derivada no `State`, sem trabalho no `body`);
  - `ForEach` por `product.id`; thumbnails por `AsyncImage` com tamanho fixo, sem decodificar imagem grande;
  - sessão de câmera configurada e iniciada fora da main thread (fila serial própria), parada no `onDisappear`; troca de modo não reinicia a sessão;
  - lookup com timeout de 5 s e cache LRU; leitura ao vivo estável em 2 leituras para não piscar o chip;
  - `AsyncStream` da lixeira cancelado ao fechar a sheet;
  - Swift 6: o stream de `[String: Any]` nasce dentro da `Task` (handoff §5).
- **Feature toggles:**

  | Toggle | Default | Fonte | OFF | ON |
  |---|---|---|---|---|
  | `feat_undo_delete_enabled` | true | remote-config | exclusão imediata, sem snackbar | snackbar com Desfazer |
  | `feat_cart_trash_enabled` | true | remote-config | não grava na lixeira, menu oculto | grava e mostra |
  | `feat_barcode_scan_enabled` | true | remote-config | câmera só Foto, sem seletor | dois modos |

- **Observabilidade:** eventos da §4.6, com os mesmos nomes do Android, para o GA4 somar as duas plataformas.
- **Compatibilidade:** iOS 17 (`project.yml:5`). `sensoryFeedback` e `AVCaptureMetadataOutput` existem no 17. `NSCameraUsageDescription` já existe (`project.yml:90`). Sem migração: `trash` já é usada pelo Android.

## 7. Plano de Testes
- **Unitários (Swift Testing, `CestouKit`):**
  - `matchesSearch`: caixa, acento, vazio, espaços;
  - `TrashedProductDocument` ida e volta e paridade de chaves com o Android (`DataContractTests`);
  - `ProductRemoveUseCase`: falha no registro da lixeira não falha a remoção; `ProductRestoreUseCase`: save antes do delete do registro;
  - `CartStore`: fila de undo, Desfazer, expiração, toggles OFF;
  - `ShoppingListStore`: Desfazer sem escrita, commit na expiração e no background, não OWNER não esconde a lista;
  - `TrashStore`: ordenação, `restoringIds` evita toque duplo, erro de restore;
  - `GtinValidator`: EAN-8/13, UPC-A com 0, UPC-E, dígito errado, prefixo 2;
  - parser do OFF: `status` 1/0, 404 com corpo, `product_name_pt` ausente, marca no nome, `imageUrl` sem https;
  - `BarcodeScanController`: modo inicial salvo, `selectMode` salva e dispara evento com `source`, chip troca com outro código, disparo sem código → `NO_BARCODE`, not found → aviso, Usar IA → PHOTO, toggle OFF.
- **UI / Maestro** (por `id`, nunca por texto; memória `feedback_maestro_testtag`): portar os trechos novos de `.maestro/flows/05_lists_flow.yaml` e `06_products_flow.yaml` (busca, lixeira e Recuperar, seletor de modo). A câmera não funciona no simulador: o teste do seletor confere só os ids; leitura real de código vai num roteiro manual em aparelho.
- **Previews:** toda view nova com `#Preview` em `#if DEBUG` e `Feature<X>Dependencies.preview` (memória `feedback_ios_previews`); a câmera tem preview com fundo estático no lugar da sessão.
- **Comandos** (raiz `cestou-ios`, handoff §2): `xcodegen generate -q`, `swiftlint lint --strict --quiet`, testes do pacote, testes do app e screenshot no iPhone 17.

## 8. Dependências e Riscos

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| Branch atual com 27 arquivos sem commit conflita com A | alta | médio | Entrega 0 primeiro: revisar, testar e fazer merge antes de abrir A |
| Conversor de strings não trata `<plurals>` (`cart_progress_items`) | média | baixo | Conferir o `.xcstrings` gerado; se faltar, estender `scripts/convert_android_strings.py` para variações de plural |
| Câmera não roda no simulador | certa | médio | `CameraSession` atrás de protocolo, fake nos testes e previews; validação em aparelho físico (conta de desenvolvedor gratuita basta) |
| Commit da lista adiada perdido se o app for encerrado à força | média | baixo | Commit em `scenePhase` `.background`; a perda é só a exclusão, nunca dado |
| Cobertura do OFF para produtos brasileiros | alta | médio | Aviso com Usar IA; medir `found` no analytics |
| Gemini Vision do iOS com chave inválida (no Android já falha em produção, memória `project_photo_scan_gemini_key_broken`) | média | alto | Testar o modo Foto IA no aparelho antes do merge; o barcode não depende do Gemini |
| `deletedBy` nulo divergir do Android | baixa | baixo | Teste de contrato com o mapa gravado pelo Android |

## 9. Perguntas em Aberto
Nenhuma bloqueante. Premissas, revisáveis no PR:
- [x] O plano segue a `develop` do Android: lupa sempre que há itens (não o limite de 8 do f206d09b) e leitura ao vivo com busca só no disparo (sdd-063 §0.5).
- [x] Diferença de plataforma aceita: sem arrasto horizontal sobre o preview, igual ao Android; o arrasto fica na faixa do seletor.
- [ ] (não bloqueante) Registrar no `handoff.md` do sdd-061 as fases novas (A, B, C) e as diferenças de plataforma que surgirem.

## 10. Checklist de Conformidade
- [x] Decisões citam `arquivo:linha` do iOS e do Android.
- [x] Nenhum código de produção escrito (só assinaturas e diagramas).
- [x] Seção 6 preenchida de forma substantiva.
- [x] Símbolos públicos novos são additive; nenhum existente muda.
- [x] Endpoint OFF com timeout, cache e analytics; toggles existentes reaproveitados.
- [x] Cache novo em memória (LRU 50), justificado: dado volátil, baixo volume, sem necessidade offline. Preferência de modo em `UserDefaults` (preferência do aparelho, não da conta).
- [x] Perguntas em aberto exauridas.
