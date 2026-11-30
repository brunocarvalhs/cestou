# Task: Adicionar desfazer exclusão, lixeira por lista e leitura de foto por código de barras ou IA

- **Slug:** undo-lixeira-scan-barcode-ia
- **Autor do plano:** Code-Planner (SDD)
- **Data:** 2026-11-30
- **Status:** ready
- **Versão-alvo:** próxima minor (feature). `versionName` e `CHANGELOG` ficam com o processo de release e não entram no PR.
- **Tipo de mudança:** feature
- **Impacto público (módulo):** additive. São métodos novos em `ProductsUseCase` e `ShoppingRepository` (core/domain), sem quebra.

## 0. Decisões pós-revisão (prevalecem sobre as seções abaixo)

Decididas com o usuário em 2026-11-30, depois da revisão técnica:

1. **Análise de imagem fica como está.** O projeto não usa `firebase-ai` (usa Gemini e OpenRouter). O `ProductRepositoryImpl.analyzeImage` (OCR e depois Gemini, com a chave de hoje) não muda. O código de barras entra só como opção a mais, antes da foto. Saem da spec: a migração para Firebase AI (4.5, regra 12), a chave `vision_model_name` e o uso de `feat_ai_vision_fallback_enabled`. Motivo técnico extra: `firebase-ai` sobe o Ktor do app inteiro de 2.3.2 para 3.0.3 e quebra o SDK `generativeai` e o `HttpClient` do `core:data`.
2. **Lixeira só registra remoções feitas pelo usuário no carrinho.** O contrato ganhou `ProductsUseCase.remove(product, shoppingId)` (apaga e registra) e `restore`. O `delete(productId, shoppingId)` continua sendo o delete puro, usado pelo agente de IA, pelos AppFunctions e pelo `move`, sem leitura extra e sem lixeira. Isso substitui a sobrecarga `delete(product: Product, …)` da seção 4.2, que deixava `delete(any(), any())` ambíguo nos testes.
3. **Escritas sequenciais, sem batch.** O `NetworkService` não tem batch. O item é apagado primeiro; o registro na lixeira é feito no melhor esforço (falha só gera log). No Desfazer, o produto é recriado e depois o registro é removido.
4. **Regra do Firestore em `trash` permite `update`.** O app grava com `set`, então remover o mesmo item de novo sobrescreve o registro (o que é um update). Fica `allow create, update` com `id == productId`.
5. **Lixeira e catálogo têm repositórios próprios:** `ProductTrashRepository` e `ProductCatalogRepository` (implementação `OpenFoodFactsCatalogRepository`), para não estourar o `TooManyFunctions` do `ProductRepository`. A lixeira abre como bottom sheet (`TrashContent`), não como tela inteira.
6. **Sem traces de performance.** O projeto não tem Firebase Performance; adicionar a dependência fica fora do escopo. A observabilidade fica nos eventos de analytics.
7. **Desfazer sobrevive à rotação.** As listas pendentes ficam no `ShoppingListUiState.pendingDeletions` (não num evento de mão única); a tela mostra o snackbar da mais antiga e, ao ser recriada pela rotação, mostra de novo. Sair da tela de fato (abrir uma lista, por exemplo) confirma a exclusão; a rotação não (`isChangingConfigurations`).

## 1. Contexto e Motivação
- Hoje uma exclusão não pode ser desfeita. O item do carrinho é apagado na hora (`CartViewModel.kt:280-288`, `ProductRepositoryImpl.kt:117-130`). A lista é apagada junto com a subcoleção `products` (`ShoppingRepositoryImpl.kt:145-161`). Nenhuma das duas telas mostra um snackbar de exclusão (`CartScreen.kt:129-143`, `ShoppingScreen.kt:83-89`).
- Não fica registro de quais itens saíram de uma lista.
- A leitura por foto faz OCR da etiqueta e, se falhar, usa o Gemini Vision (`ProductRepositoryImpl.kt:220-266`). Ela não lê código de barras, embora o ML Kit Barcode já exista em `core/ui/.../BarcodeAnalyzer.kt`. O Gemini usa o SDK `com.google.ai.client.generativeai` com chave de API (`ProductRepositoryImpl.kt:53-61`), e essa chave falha em produção com `InvalidAPIKeyException`.
- Pedido do usuário: "snackbar da lista de compras com desfazer delete; lixeira nas compras; leitura de foto por código de barra ou identificação por IA (Gemini)".
- Respostas do usuário: (a) o undo vale para o item **e** para a lista; (b) a lixeira é **por carrinho e apenas registra** os itens removidos; (c) o código de barras usa **Open Food Facts** `GET https://world.openfoodfacts.org/api/v2/product/{gtin}.json`, no lugar da GS1; (d) o modo de leitura é **automático**: tenta o código de barras primeiro e cai para a IA.

## 2. Escopo
- **Inclui:**
  - Snackbar "Item removido" com **Desfazer** no `CartScreen`, para swipe e para quantidade 0.
  - Snackbar "Lista excluída" com **Desfazer** no `ShoppingScreen`.
  - Lixeira por lista: subcoleção `shopping/{id}/trash/{productId}` com um retrato do produto, `deletedAt` e `deletedBy`. Uma tela só de leitura é aberta pelo menu do `CartDetailHeader`.
  - Fluxo de foto: a câmera ao vivo procura o código de barras (EAN-8, EAN-13, UPC-A, UPC-E). Se encontrar, consulta o Open Food Facts. Se não encontrar, ou se o usuário tocar no obturador, o Gemini identifica o produto pela imagem.
  - O Gemini Vision passa a usar o Firebase AI Logic (`libs.firebase.ai`, já no catálogo em `gradle/libs.versions.toml:171`), sem chave no cliente.
  - Toggles, analytics e testes.
- **Exclui:**
  - Restaurar a partir da lixeira e purga automática. O usuário pediu "só registrar".
  - Lixeira de listas inteiras. Para a lista existe só o undo do snackbar.
  - GS1 Brasil, preço vindo de API e Wear OS. O watch continua apagando sem undo.
  - Undo para "Limpar comprados" (`CartViewModel.kt:247`) e para "Mover" (`ProductsUseCaseImpl.move`), que não é exclusão.
  - Migrar o SDK de IA do chat e do agente (`feature/ai-agent`) e de `getSuggestions`/`getQuestionSuggestions`. Por enquanto só a visão migra.

## 3. Impacto Arquitetural

| Módulo | Camada | Mudança |
|---|---|---|
| core/domain | domain | `ProductsUseCase` ganha `restore` e `observeTrash`. Novo modelo `TrashedProduct`. `ShoppingRepository.delete` passa a apagar também a subcoleção `trash`. Novo `ProductLookupResult`. |
| feature/products | domain/data | `ProductRepository` ganha `moveToTrash`, `restoreFromTrash`, `observeTrash` e `lookupByBarcode`. Novo `ProductBarcodeLookupUseCase`. `analyzeImage` passa a usar o Firebase AI. |
| feature/products | presentation | `ProductPhotoViewModel` ganha o caminho por barcode. `CameraCaptureView` ganha um analisador de barcode no `ImageAnalysis`. |
| feature/cart | presentation/navigation | Evento de undo no `CartViewModel`, snackbar com ação, `TrashRoute` com `TrashScreen` e `TrashViewModel`. |
| feature/shopping | presentation | Exclusão adiada da lista com undo. |
| core/ui | presentation | `BarcodeAnalyzer` ganha filtro de formatos (é `internal`, ver 4.6). |
| core/analytics, core/remote-config | — | Eventos e toggles novos. |
| firestore.rules | — | Regra de `trash` dentro de `/shopping/{id}`. |

**Novos arquivos**
- `core/domain/src/main/java/br/com/brunocarvalhs/howmuch/core/domain/model/TrashedProduct.kt`
- `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/data/model/TrashedProductModel.kt`
- `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/data/model/OpenFoodFactsProductResponse.kt`
- `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/domain/model/ProductLookupResult.kt`
- `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/domain/usecase/ProductBarcodeLookupUseCase.kt`
- `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/data/services/GtinValidator.kt`
- `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/presentation/components/scanner/ProductBarcodeAnalyzer.kt`
- `feature/cart/src/main/java/br/com/brunocarvalhs/howmuch/feature/cart/presentation/screen/TrashScreen.kt`
- `feature/cart/src/main/java/br/com/brunocarvalhs/howmuch/feature/cart/presentation/viewmodel/TrashViewModel.kt`
- `feature/cart/src/main/java/br/com/brunocarvalhs/howmuch/feature/cart/presentation/state/TrashUiState.kt`
- `feature/cart/src/main/java/br/com/brunocarvalhs/howmuch/feature/cart/presentation/state/CartEvent.kt`
- `feature/shopping/src/main/java/br/com/brunocarvalhs/howmuch/feature/shopping/presentation/state/ShoppingListEvent.kt`

**Fluxo A: undo do item (apaga na hora e compensa no Desfazer)**
```
Swipe / qty=0
  -> CartViewModel.deleteProduct(p)
       -> ProductsUseCase.delete(p.id, sid)      // products/{id} DELETE + trash/{id} SET (batch)
       -> _events.send(CartEvent.ProductDeleted(p))
  CartScreen: LaunchedEffect(events) -> showSnackbar(msg, action="Desfazer", Short)
       ActionPerformed -> intent.onUndoDelete(p)
           -> ProductsUseCase.restore(p, sid)    // products/{id} SET + trash/{id} DELETE (batch)
```
O item usa compensação, e não exclusão adiada, porque o produto inteiro fica no evento e no retrato da lixeira. Assim o restore é só um `SET` idempotente, e a lista compartilhada reflete a exclusão na hora para os outros membros.

**Fluxo B: undo da lista (exclusão adiada)**
```
onDelete(id) [owner]
  -> pendingDeletion = id ; filteredList esconde id (só no estado de UI)
  -> _events.send(ShoppingListEvent.ListDeleted(id, title))
  ShoppingScreen: showSnackbar(action="Desfazer", Short)
     ActionPerformed -> intent.onUndoDelete(id) -> pendingDeletion = null (nada foi escrito)
     Dismissed       -> intent.onCommitDelete(id) -> ShoppingDeleteUseCase(id)
  ShoppingListViewModel.onCleared / ON_STOP -> commit do pending (NonCancellable)
```
A lista usa exclusão adiada porque `ShoppingRepositoryImpl.delete` (`:145-161`) apaga o índice de short code e as subcoleções. Recriar tudo isso é caro e pode perder dados. Nenhuma escrita acontece antes de o snackbar expirar.

**Fluxo C: foto em modo automático**
```
CameraCaptureView (Preview + ImageCapture + ImageAnalysis[ProductBarcodeAnalyzer])
  barcode detectado (estável em 2 frames, GTIN válido)
     -> ProductPhotoViewModel.onBarcodeDetected(gtin)
        -> ProductBarcodeLookupUseCase(gtin)
             -> ProductRepository.lookupByBarcode(gtin)  // OFF v2, cache em memória LRU
        Found    -> analysisResult = [Product(name, category, barcode=gtin)] -> ProductAnalysisConfirmation
        NotFound -> captura automática do frame -> analyzeImage(uri)   // Gemini
        Error    -> snackbar com "Tentar com IA"
  obturador manual -> analyzeImage(uri): OCR etiqueta -> Gemini (Firebase AI)
```

**Hilt:** os use cases novos usam `@Inject constructor`. `ProductsUseCaseImpl` continua ligado em `ProductsModule`. Nenhum módulo novo é necessário. O `GenerativeModel` do Firebase AI fica num provider `@Singleton` em `ProductDataModule`.

## 4. Contratos e Interfaces

### 4.1 core/domain (`public`, porque é consumido por feature/cart)
```kotlin
// core/domain/model/TrashedProduct.kt
@Serializable
data class TrashedProduct(
    val product: Product,
    val deletedAt: Long,
    val deletedBy: String?
)

// core/domain/usecase/ProductsUseCase.kt  (additive)
interface ProductsUseCase {
    // ...existentes...
    /** Apaga o item e registra na lixeira da lista (batch). */
    suspend fun delete(productId: String, shoppingId: String): Result<Unit>   // semântica muda (ver Regra 3)
    /** Desfaz [delete]: recria o item e remove da lixeira. Idempotente. */
    suspend fun restore(product: Product, shoppingId: String): Result<Unit>
    /** Lixeira da lista, mais recente primeiro. */
    fun observeTrash(shoppingId: String): Flow<List<TrashedProduct>>
}
```
`move` precisa continuar apagando sem passar pela lixeira, por isso `ProductsUseCaseImpl.move` (`ProductsUseCaseImpl.kt:24-31`) passa a chamar um delete interno sem registro.

### 4.2 feature/products (`internal` onde for possível)
```kotlin
interface ProductRepository : ProductReader {
    // ...existentes...
    suspend fun moveToTrash(product: Product, shoppingId: String, userId: String?): Result<Unit>
    suspend fun restoreFromTrash(product: Product, shoppingId: String): Result<Unit>
    fun observeTrash(shoppingId: String): Flow<List<TrashedProduct>>
    suspend fun lookupByBarcode(gtin: String): Result<ProductLookupResult>
}

internal sealed interface ProductLookupResult {
    data class Found(val product: Product, val imageUrl: String?) : ProductLookupResult
    data object NotFound : ProductLookupResult
}

internal class ProductBarcodeLookupUseCase @Inject constructor(repo: ProductRepository) {
    suspend operator fun invoke(gtin: String): Result<ProductLookupResult>
}
```
`moveToTrash` precisa do produto completo para gravar o retrato. Por isso `ProductsUseCaseImpl.delete(productId, shoppingId)` busca o produto antes. Se não for possível mudar o contrato, a alternativa é passar o `Product` direto. **Decisão:** acrescentar a sobrecarga `delete(product: Product, shoppingId: String)` em `ProductsUseCase`, usada pelo cart, e manter a versão por id (usada pelo agente de IA e pelos AppFunctions) buscando o produto por `getById`.

### 4.3 Firestore
- Nova subcoleção `shopping/{shoppingId}/trash/{productId}`, no formato `TrashedProductModel { product: ProductModel map, deletedAt: Long, deletedBy: String? }`.
- `firestore.rules`, dentro de `match /shopping/{shoppingId}` (perto de `:202`):
  ```
  match /trash/{productId} {
    allow read, create, delete: if isMember(parentList());
    allow update: if false;
  }
  ```
- `ShoppingRepositoryImpl.delete` (`:160`) precisa apagar também `trash`: `deleteDocumentWithSubCollections(path, "products", "trash")` ou uma chamada extra, conforme a assinatura do `NetworkService`. Sem isso ficam documentos órfãos que nenhuma regra deixa ler.
- Atualizar o mapa de caminhos no cabeçalho de `firestore.rules:24` e adicionar o teste em `firestore-tests/`.

### 4.4 Open Food Facts
- `GET https://world.openfoodfacts.org/api/v2/product/{gtin}.json?fields=code,product_name,product_name_pt,brands,categories_tags,image_front_small_url,quantity`
- Resposta: `status == 1` significa encontrado; `status == 0` significa NotFound (o HTTP pode vir 404 com corpo, e isso também é NotFound, não erro).
- Mapeamento: `name = product_name_pt ?: product_name`, com a marca acrescentada quando ela ainda não está no nome. `category = ProductCategory.fromString(categories_tags.first())`, que já existe em `ProductRepositoryImpl.kt:170-174`. `barcode = gtin`. `price = null`, para o usuário informar.
- Header `User-Agent: Cestou-Android/<versionName>` como exige a política do OFF, **sem e-mail ou dado pessoal**.
- Chamada via `cloudNetwork`, como em `searchProducts` (`ProductRepositoryImpl.kt:150`).

### 4.5 Gemini Vision
- `analyzeImageWithGemini` (`ProductRepositoryImpl.kt:242-266`) passa a usar `Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(modelName)`, com o `modelName` vindo do Remote Config. Prompt e pós-filtro continuam iguais (`VisionExtractionPrompt`).
- Saída esperada: JSON `[{name, quantity, category}]`. Se o modelo não identificar nada, a lista vem vazia e a UI mostra "Não reconhecemos o produto".

### 4.6 UI e navegação
```kotlin
// feature/cart
internal sealed interface CartEvent { data class ProductDeleted(val product: Product) : CartEvent }
internal data class CartIntent(/*...*/ val onUndoDelete: (Product) -> Unit = {}, val onOpenTrash: () -> Unit = {})
@Serializable internal data object TrashRoute : NavKey
internal data class TrashUiState(val items: StableList<TrashedProduct> = StableList(), val isLoading: Boolean = true)

// feature/shopping
internal sealed interface ShoppingListEvent { data class ListDeleted(val id: String, val title: String) : ShoppingListEvent }
internal data class ShoppingListIntent(/*...*/ val onUndoDelete: (String) -> Unit = {}, val onCommitDelete: (String) -> Unit = {})

// feature/products
internal data class ProductPhotoUiState(/*...*/ val detectedBarcode: String? = null, val source: ScanSource? = null)
internal enum class ScanSource { BARCODE, OCR, AI }
internal data class ProductPhotoIntent(/*...*/ val onBarcodeDetected: (String) -> Unit = {})
```
- Eventos únicos vão por `Channel<…>(Channel.BUFFERED).receiveAsFlow()`, coletados em `LaunchedEffect(Unit)` com `repeatOnLifecycle(STARTED)`. Eles não vão no `UiState`, para o snackbar não reaparecer depois de uma recomposição ou de girar a tela.
- O `BarcodeAnalyzer` do core/ui é `internal` e está preso a `CameraPreview`. Por isso `feature/products` ganha um `ProductBarcodeAnalyzer` próprio, com `BarcodeScannerOptions` (EAN_13, EAN_8, UPC_A, UPC_E) e throttle. A alternativa seria tornar público o analisador do core/ui, mas isso aumenta a API pública sem ganho.
- `feature/products/build.gradle.kts:30-31` ganha `libs.google.mlkit.barcode.scanning` e `libs.firebase.ai`.

### 4.7 Remote Config (em `RemoteConfigKeys.kt`)

| Chave | Default |
|---|---|
| `feat_undo_delete_enabled` | true |
| `feat_cart_trash_enabled` | true |
| `feat_barcode_scan_enabled` | true |

`feat_ai_vision_fallback_enabled` (`RemoteConfigKeys.kt:197`) já existe e continua sendo o toggle do Gemini.

### 4.8 Analytics (em `AnalyticsEvents.kt`)
`cart_product_delete_undone`, `shopping_list_delete_undone`, `cart_trash_opened`, `product_barcode_scanned` (params: `found: Boolean`, `source = off`), `product_barcode_lookup_failed`. `product_photo_scan_performed` (`AnalyticsEvents.kt:31`) ganha o param `source = barcode|ocr|ai`.

## 5. Regras de Negócio Aplicáveis

| # | Regra atual | Comportamento após a mudança | Origem (`arquivo:linha`) |
|---|---|---|---|
| 1 | Swipe apaga o item sem feedback | Apaga, grava na lixeira e mostra snackbar com Desfazer (Short, cerca de 4 s) | `CartViewModel.kt:280-288`, `ProductListItem.kt:66-78` |
| 2 | Quantidade ≤ 0 apaga o item | Mesmo fluxo da regra 1 | `CartViewModel.kt:297-300` |
| 3 | `ProductsUseCase.delete` faz DELETE simples | DELETE do produto e SET em `trash/{id}` no mesmo batch. `move` continua sem lixeira | `ProductRepositoryImpl.kt:117-130`, `ProductsUseCaseImpl.kt:24-31` |
| 4 | Lista finalizada (FINISH) não aceita delete de item | Continua igual. O `restore` também respeita `checkIsLocked` | `ProductRepositoryImpl.kt:271-278` |
| 5 | Só o OWNER exclui a lista | Continua igual. A checagem acontece **antes** de esconder a lista e mostrar o snackbar | `ShoppingListViewModel.kt:232-248` |
| 6 | Exclusão de lista é imediata | Fica adiada até o snackbar expirar. Desfazer não faz nenhuma escrita. Se o app sair (ON_STOP ou onCleared), a exclusão pendente é confirmada | `ShoppingListViewModel.kt:229-240` |
| 7 | Excluir a lista apaga `products` | Apaga `products` **e** `trash` | `ShoppingRepositoryImpl.kt:160` |
| 8 | Não existe lixeira | Lixeira por lista, só leitura, mais recente primeiro, sem prazo. Um item restaurado pelo Desfazer sai da lixeira | novo |
| 9 | Exclusões seguidas | Cada exclusão gera seu próprio snackbar. O `SnackbarHostState` enfileira, e o Desfazer age sobre o item daquele snackbar (o produto vai no evento) | novo |
| 10 | Foto: OCR e depois Gemini | Primeiro o barcode ao vivo. Se achou e o OFF conhece o produto, vai para a confirmação. Se o OFF não conhece ou não houve barcode, o obturador segue com OCR e depois Gemini | `ProductRepositoryImpl.kt:220-240` |
| 11 | O produto da foto não guarda o barcode | Quando o produto veio por barcode, `Product.barcode = gtin` | `Product.kt:13` |
| 12 | O Gemini usa chave de API do cliente | Passa a usar Firebase AI Logic, sem chave. Se `feat_ai_vision_fallback_enabled = OFF`, não chama a IA e mostra a mensagem de não identificado | `ProductRepositoryImpl.kt:53-61`, `RemoteConfigKeys.kt:197` |
| 13 | — | GTIN inválido (dígito verificador errado, tamanho fora de 8/12/13) é ignorado sem consultar o OFF. Um GTIN que começa com `2` (peso variável, uso interno de loja) também é ignorado | novo, `GtinValidator` |

## 6. Critérios de Aceitação
- **Funcionais**
  - Remover um item mostra o snackbar "<nome> removido · Desfazer". Tocar em Desfazer traz o item de volta com a mesma posição, quantidade, preço e `history`, e o tira da lixeira.
  - Excluir uma lista (sendo owner) faz ela sumir na hora. Desfazer devolve a lista sem nenhuma escrita no Firestore. Se o snackbar expirar, a exclusão é confirmada.
  - O menu do carrinho tem "Lixeira", que lista os itens removidos com nome, quantidade, quem removeu e quando. Lixeira vazia mostra um empty state.
  - Apontar a câmera para um EAN conhecido pelo OFF preenche a confirmação com nome, categoria e barcode, sem tocar no obturador.
  - Um EAN desconhecido, ou uma foto sem código, identifica o produto via Gemini.
- **Performance**
  - O analisador de barcode roda no executor da câmera, com `STRATEGY_KEEP_ONLY_LATEST`. A consulta só sai depois de 2 frames iguais. Depois do primeiro código aceito, o analisador para até o usuário refazer a captura, para não disparar vários lookups.
  - Cache LRU em memória (cerca de 50 entradas, `@Singleton`) de GTIN para resultado do OFF. Não persiste, porque o dado do OFF muda e o volume é baixo. Isso evita I/O duplicado ao reescanear.
  - Timeout do lookup de 5 s, usando o retry de rede de sdd-053. Se estourar, vai para a IA.
  - O lookup e o Gemini usam `Dispatchers.IO`, injetado. Bitmap: reaproveitar `UriBitmapLoader` (já existe, com downscale).
  - Os eventos de snackbar não ficam no `UiState`, o que evita recomposições extras. As listas continuam `StableList`.
  - Commit e restore usam batch, uma única ida ao Firestore.
- **Feature toggles**

  | Toggle | Default | Fonte | OFF | ON |
  |---|---|---|---|---|
  | `feat_undo_delete_enabled` | true | remote-config | Exclusão imediata, sem snackbar (como hoje) | Snackbar com Desfazer |
  | `feat_cart_trash_enabled` | true | remote-config | Não grava na lixeira e esconde o menu | Grava e mostra |
  | `feat_barcode_scan_enabled` | true | remote-config | Câmera sem analisador (fluxo atual) | Barcode ao vivo |
  | `feat_ai_vision_fallback_enabled` | true | remote-config (existente) | Sem chamada à IA | Gemini via Firebase AI |

- **Observabilidade:** eventos da seção 4.8. Trace do Performance `product_barcode_lookup` (com o atributo `found`) e `product_vision_ai`. Falhas vão para o Timber, que já reporta ao Crashlytics como não fatal.
- **Compatibilidade:** minSdk 28 (ML Kit Barcode e Firebase AI funcionam). Wear OS sem mudança: a exclusão pelo watch não passa pela lixeira, porque usa outro caminho. Documentar isso. Não há migração de dados: a subcoleção `trash` nasce vazia. As regras do Firestore precisam ir para produção **antes** do app; sem isso o batch falha e o delete inteiro falha.
- **Privacidade:** o User-Agent do OFF não leva dado do usuário. A imagem enviada ao Gemini é a mesma de hoje.

## 7. Plano de Testes
- **Unitários**
  - `CartViewModelTest`: delete emite `ProductDeleted`; undo chama `restore`; toggle OFF não emite evento; erro no delete não emite evento e mostra mensagem.
  - `ShoppingListViewModelTest`: delete pelo owner esconde a lista e não chama o use case; undo restaura sem escrita; commit chama `ShoppingDeleteUseCase`; `onCleared` com exclusão pendente confirma; quem não é owner recebe erro e a lista não some.
  - `ProductsUseCaseImplTest`: delete grava produto e lixeira no mesmo batch; `move` não grava lixeira; `restore` é idempotente; lista FINISH rejeita delete e restore.
  - `ProductRepositoryImplTest` (fake `NetworkService`): OFF com `status=1` mapeia nome, marca e categoria; `status=0` ou 404 vira NotFound; timeout ou falha de rede vira Result.failure; cache acertado não chama a rede de novo.
  - `GtinValidatorTest`: EAN-13 e EAN-8 válidos e inválidos, prefixo `2`, UPC-A e UPC-E.
  - `ProductPhotoViewModelTest`: barcode Found vai para analysisResult com `barcode` preenchido; NotFound vai para analyzeImage; toggle de barcode OFF ignora `onBarcodeDetected`; IA OFF com NotFound mostra mensagem.
  - `TrashViewModelTest`: ordena por `deletedAt` desc; lista vazia mostra empty state.
- **Regras:** `firestore-tests/`: membro lê e cria em `trash`; quem não é membro é negado; `update` é negado.
- **Instrumentados / UI (Maestro, só com `testTag`):** `cart_snackbar_undo_button`, `shopping_snackbar_undo_button`, `cart_menu_trash`, `trash_list`, `trash_item_<id>`, `trash_empty_state`, `photo_barcode_overlay`. Flow: adicionar item, remover, Desfazer, conferir que o item voltou. Remover de novo e conferir que ele aparece na Lixeira.
- **Lint/Detekt/Cobertura:** `./gradlew lintDebug detekt testDebug koverVerify koverVerifyLayout`. Corrigir os achados sem `@Suppress`. Comentários de "porquê" em KDoc.

## 8. Dependências e Riscos

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| App publicado antes das regras de `trash` faz o delete falhar | média | alto | Publicar as regras antes; toggle `feat_cart_trash_enabled` |
| Processo morto com a exclusão da lista pendente: a lista "volta" | média | baixo | Commit em ON_STOP e `onCleared`; a perda é só a exclusão, nunca dado |
| Cobertura do OFF para produtos brasileiros é incompleta | alta | médio | NotFound cai automaticamente para o Gemini; medir `found` no analytics |
| OFF limita a taxa (cerca de 100 req/min por IP) ou fica fora do ar | baixa | baixo | Cache LRU, debounce de 2 frames, timeout de 5 s indo para a IA |
| Firebase AI Logic não habilitado no projeto Firebase ou sem cota | média | alto | Habilitar a API no console antes do release; toggle `feat_ai_vision_fallback_enabled` |
| Custo do Gemini sobe porque o NotFound é frequente | média | médio | Captura automática só depois do NotFound; usar modelo flash; acompanhar `source=ai` |
| Contrato de `ProductsUseCase.delete` muda e afeta o agente de IA e os AppFunctions | baixa | médio | Sobrecarga additive; a versão por id busca o produto; cobrir `remove_product` dos AppFunctions nos testes |
| Mesmo produto apagado várias vezes sobrescreve `trash/{productId}` | baixa | baixo | Aceitável: o registro mostra a última exclusão. Documentar |

## 9. Perguntas em Aberto
Nenhuma bloqueante. Premissas assumidas, que podem ser revistas na revisão do PR:
- [x] A lixeira é só leitura, sem prazo e sem botão de restaurar ("só registrar").
- [x] O undo da lista não registra nada na lixeira. A lixeira é só de itens.
- [x] GS1 Brasil está fora; o Open Food Facts a substitui.
- [ ] (não bloqueante) O Firebase AI Logic (Gemini Developer API) precisa estar habilitado no projeto Firebase. Confirmar no console antes do release.
- [ ] (não bloqueante) `architecture/` não documenta o padrão de evento único (Channel) para snackbar. Registrar em `architecture/` depois da implementação.

## 10. Checklist de Conformidade
- [x] Decisões citam `arquivo:linha`.
- [x] Nenhum código de produção escrito (apenas assinaturas e pseudocódigo).
- [x] Seção 6 preenchida de forma substantiva.
- [x] Mudança em símbolo público está marcada como additive (sobrecargas e métodos novos em core/domain).
- [x] Novo endpoint (OFF) e novos remote-configs: toggles definidos e observabilidade planejada.
- [x] Novo cache: LRU em memória, justificado (dado volátil, baixo volume, sem necessidade de offline).
- [x] Perguntas em aberto exauridas (restam só itens não bloqueantes).
