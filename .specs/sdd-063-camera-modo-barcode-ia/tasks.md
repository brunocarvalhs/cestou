# Task: Seletor de modo na câmera de produto (código de barras | foto IA)

- **Slug:** camera-modo-barcode-ia
- **Autor do plano:** Code-Planner (SDD)
- **Data:** 2026-11-30
- **Status:** ready
- **Versão-alvo:** minor (feature)
- **Tipo de mudança:** feature
- **Impacto público (módulo):** none (tudo `internal` em `feature:products`; só constantes novas em `core:analytics`)

## 0. Ajustes pedidos durante a implementação (2026-11-30)

1. **Quadro de enquadramento por modo.** O guia sobre o preview (`PriceTagScannerCanvas`) recebe a proporção: retângulo largo no modo Código de barras (`GUIDE_ASPECT_BARCODE = 0.32`) e quadrado no modo Foto IA (`GUIDE_ASPECT_PHOTO = 1`), com transição animada e altura limitada a 50% da tela.
2. **Regra de arquitetura.** O teste "every intent callback is tracked" passa a ler também os helpers do pacote `presentation.viewmodel` de cada feature, junto com cada ViewModel, porque `onCameraModeSelected` e `onBarcodeDetected` são rastreados pelo `BarcodeScanController`. `onBarcodeHintDismissed` entra na lista de isentos (confirmação de mensagem).
3. **Construtor do controller.** `BarcodeScanController` é `@Inject` (lookup, repositório, analytics) e recebe escopo, estado e lista por `attach(...)`, em vez dos 7 parâmetros do §4.

4. **Leitura só ao tocar no disparo** (pedido após ver a câmera ler sozinha). O modo Código de barras não lê mais continuamente: tem disparo (sem galeria), e o toque tira uma foto em memória que o ML Kit lê (`ProductBarcodeReader`, substitui `ProductBarcodeAnalyzer`/`StableReadTracker` e o `ImageAnalysis`). Sem código na foto → aviso `NO_BARCODE` ("Não achamos um código de barras na foto") com "Usar IA". Sai a dica de 8 s (`NOTHING_READ`) e a deduplicação do último código: cada toque é intencional e consulta de novo. Prevalece sobre o §2, a regra 6 da §5 e os critérios de disparo oculto e dica de 8 s da §6.

5. **Leitura ao vivo, busca só no disparo** (substitui o item 4 no que diz respeito à leitura). No modo Código de barras o visor lê o código continuamente (`ProductBarcodeReader.liveAnalyzer`, estável em 2 quadros via `StableReadTracker`), pinta a moldura de verde e mostra o número num chip verde (`photo_barcode_detected`) acima do seletor; o número muda se outro código entrar no quadro. **A consulta ao catálogo só acontece no toque do disparo**, com o número mostrado; sem número, o toque lê a foto em memória (`ProductBarcodeReader.read`) e, sem código, mostra `NO_BARCODE`. O guia é centralizado na faixa livre entre a instrução e o rodapé (não cobre o seletor), e o escurecimento ao redor usa camada offscreen para o recorte funcionar.

## 1. Contexto e Motivação
- Hoje (sdd-062) a câmera faz as duas coisas ao mesmo tempo: lê código de barras em segundo plano e, se o código não está no Open Food Facts, tira uma foto sozinha e manda para a IA. O usuário não escolhe e não entende por que a câmera "disparou".
- Pedido do usuário: "a câmera troca de código de barra para análise de IA, igual câmera Samsung ou iPhone, onde troco o tipo".
- Rastreabilidade:
  - `CameraCaptureView.kt:49-56` (parâmetros `barcodeEnabled`, `captureRequest`, `onBarcodeScan`), `:68-70` (analyzer criado por `remember(barcodeEnabled)`), `:112-146` (bind único no `factory` do `AndroidView`), `:100-107` (disparo automático por `captureRequest`), `:149-177` (overlay, instrução e `CaptureControls`).
  - `ProductPhotoViewModel.kt:48-59` (construtor), `:62-69` (estado inicial a partir do toggle), `:109-147` (`onBarcodeDetected`: Found → lista; NotFound/erro → `captureRequest + 1`).
  - `ProductPhotoUiState.kt:14-19`, `ProductPhotoIntent.kt:16`.
  - `ProductPhotoForm.kt:81-108` (ordem das telas: permissão → confirmação → câmera → preview).
  - `CaptureControls.kt:30-62` (galeria `capture_gallery_button`, disparo `capture_shutter_button`).
  - `ProductsGraph.kt:21-30` (a câmera vive num `CestouModalBottomSheet`, que fecha com arrasto vertical) e `ProductScreen.kt:97-104` (NavHost interno form ↔ foto).

## 2. Escopo
- **Inclui:**
  - Seletor de modo em carrossel numa faixa logo acima do disparo: o modo ativo centralizado, o vizinho ao lado meio apagado. Troca por toque no rótulo ou por arrasto horizontal **dentro da faixa**, com encaixe (snap) no centro.
  - O preview da câmera não reage a arrasto (ver §3, "Gestos").
  - Resposta na troca: vibração leve no encaixe, instrução do topo com fade, disparo e galeria entrando/saindo com animação curta, preview sem piscar.
  - Modo **Código de barras**: só leitura automática (mira + instrução). Disparo e galeria ocultos.
  - Modo **Foto IA**: comportamento de foto atual (disparo, galeria, OCR → Gemini), sem análise de código rodando.
  - Saídas quando o código não ajuda, num aviso no rodapé com o botão **Usar IA** (troca para Foto IA, sem tirar foto):
    - código não encontrado ou falha na consulta: "Não achamos esse produto";
    - nenhum código lido em 8 s no modo Código de barras: "Não está lendo? Use a Foto IA".
  - A câmera abre no último modo usado (DataStore do aparelho); na primeira vez, Código de barras.
  - Lógica de código de barras extraída para `BarcodeScanController`.
  - Acessibilidade do seletor como abas.
  - Analytics da troca de modo e da dica de 8 s.
- **Exclui:**
  - Arrasto sobre o preview para trocar de modo.
  - Ler código de barras a partir de imagem da galeria.
  - Detectar código no modo Foto IA para sugerir a troca (exigiria o analyzer ligado no modo foto).
  - Outros modos (QR, nota fiscal).
  - Mudanças na análise por IA (OCR/Gemini continuam iguais, decisão do sdd-062 §0).
  - Sincronizar o modo entre aparelhos.

## 3. Impacto Arquitetural
- **Módulo:** `feature:products` (`domain`, `data`, `presentation`, `di`); `core:analytics` só ganha constantes.
- **Padrão:** Clean Arch + MVI (estado imutável no `ProductPhotoUiState`, ações no `ProductPhotoIntent`).
- **Novos arquivos:**
  - `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/domain/model/CameraMode.kt`
  - `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/domain/repository/CameraModeRepository.kt`
  - `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/data/repository/CameraModeRepositoryImpl.kt`
  - `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/presentation/viewmodel/BarcodeScanController.kt`
  - `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/presentation/components/scanner/CameraModeSelector.kt`
  - `feature/products/src/main/java/br/com/brunocarvalhs/howmuch/feature/products/presentation/components/scanner/BarcodeHintBanner.kt`
- **Alterados:** `CameraCaptureView.kt`, `CaptureControls.kt` (visibilidade animada), `ProductPhotoForm.kt`, `ProductPhotoUiState.kt`, `ProductPhotoIntent.kt`, `ProductPhotoViewModel.kt`, `ProductDataModule.kt`, strings (`values`, `values-pt-rBR`, `values-es`), `AnalyticsEvents.kt`/`AnalyticsParams.kt`, `.maestro/flows/06_products_flow.yaml`.

```
 ProductPhotoForm
   └─ CameraCaptureView(mode, hint, isLookingUp, …)
        ├─ PreviewView  ── Preview + ImageCapture + ImageAnalysis  (bind UMA vez por abertura)
        │                   mode == BARCODE → imageAnalysis.setAnalyzer(executor, analyzer)
        │                   mode == PHOTO   → imageAnalysis.clearAnalyzer()
        │                   (sem gesto de arrasto: só foco por toque, se houver)
        ├─ instrução por modo (AnimatedContent / crossfade)
        ├─ BarcodeHintBanner(hint)  ── "Usar IA" → onModeChange(PHOTO, source = not_found | hint)
        ├─ CaptureControls          (AnimatedVisibility, só em PHOTO)
        └─ CameraModeSelector       (faixa: toque ou arrasto com snap → onModeChange; haptic no encaixe)

 ProductPhotoViewModel                          BarcodeScanController (classe simples, sem Hilt)
   intent.onCameraModeSelected ───────────────▶ selectMode(mode, source)
   intent.onBarcodeDetected    ───────────────▶ onCode(code)
   intent.onBarcodeHintDismissed ─────────────▶ dismissHint()
   init ──────────────────────────────────────▶ start()  (lê modo salvo, liga o timer se BARCODE)
                                                 │ usa: barcodeLookupUseCase, cameraModeRepository,
                                                 │      analyticsTracker, scope, state (MutableStateFlow)
                                                 └ escreve em ProductPhotoUiState.cameraMode / barcodeHint /
                                                   isLookingUpBarcode / analysisResult
```

- **Gestos:** o preview fica dentro de um `ModalBottomSheet` (`ProductsGraph.kt:25-28`) que fecha com arrasto vertical, e o Android usa a borda da tela como gesto de voltar. Arrasto horizontal no preview brigaria com os dois e trocaria o modo enquanto o usuário mira com a mão tremendo. Por isso o arrasto fica restrito à faixa do seletor (altura ~48dp), longe das bordas laterais (padding horizontal), e só reage a deslocamento predominantemente horizontal acima de um limiar.
- **Troca sem reabrir a câmera:** hoje o analyzer entra no `UseCaseGroup` dentro do `factory` (`CameraCaptureView.kt:121-131`), que roda uma vez; trocar ali exigiria `unbindAll` + novo bind (tela preta). O plano liga `ImageAnalysis` sempre que o toggle está ON e alterna o analyzer com `setAnalyzer`/`clearAnalyzer` num `LaunchedEffect(mode)`. Sem analyzer o CameraX não entrega frames, então o modo Foto não gasta CPU com ML Kit.
- **`BarcodeScanController`:** classe `internal` comum (não é Hilt nem ViewModel), criada pelo `ProductPhotoViewModel` com as dependências que ele já recebe mais `CameraModeRepository`. Concentra consulta ao catálogo, "não encontrado", timer da dica, deduplicação do último código e troca/persistência de modo. Motivos: o `ProductPhotoViewModel` já está no limite de `TooManyFunctions` (11), e essa lógica fica testável sem `Context`/`SavedStateHandle`. O ViewModel só repassa os intents.
- **Timer da dica (8 s):** `Job` no `viewModelScope` (via controller), iniciado ao entrar em BARCODE e reiniciado a cada código lido; cancelado ao sair do modo, ao achar produto ou ao abrir a confirmação. Só aparece uma vez por abertura da câmera.
- **Persistência:** DataStore próprio do módulo com qualifier (padrão de `ShoppingDataModule.kt:58-62`): arquivo `product_camera_prefs`, `DataStoreStorageService`, chave `camera_mode`. Memória não serve (a escolha precisa sobreviver ao fechar o app); Firestore não faz sentido (preferência do aparelho).
- **Hilt:** `@Binds CameraModeRepositoryImpl → CameraModeRepository` e `@Provides @CameraModeDataStore` em `ProductDataModule`.

## 4. Contratos e Interfaces

```kotlin
// domain/model/CameraMode.kt — internal
internal enum class CameraMode { BARCODE, PHOTO }

// domain/repository/CameraModeRepository.kt — internal
internal interface CameraModeRepository {
    /** Último modo escolhido no aparelho, ou null se nunca escolheu. */
    suspend fun get(): CameraMode?
    suspend fun save(mode: CameraMode)
}

// presentation/viewmodel/BarcodeScanController.kt — internal
internal class BarcodeScanController(
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<ProductPhotoUiState>,
    private val lookup: ProductBarcodeLookupUseCase,
    private val modeRepository: CameraModeRepository,
    private val analytics: AnalyticsTracker,
    private val hintDelayMillis: Long = 8_000,
) {
    fun start(enabled: Boolean)
    fun selectMode(mode: CameraMode, source: ModeChangeSource)
    fun onCode(code: String)
    fun dismissHint()
}

internal enum class ModeChangeSource { TAP, SWIPE, NOT_FOUND, HINT }

// presentation/state/ProductPhotoUiState.kt — internal (alterado)
//  + val cameraMode: CameraMode = CameraMode.PHOTO
//  + val barcodeHint: BarcodeHint? = null
//  - val captureRequest: Int            (removido: não há mais foto automática)
//    barcodeEnabled passa a significar "seletor visível"
internal enum class BarcodeHint { NOT_FOUND, NOTHING_READ }

// presentation/intent/ProductPhotoIntent.kt — internal (alterado)
//  + val onCameraModeSelected: (CameraMode, ModeChangeSource) -> Unit = { _, _ -> }
//  + val onBarcodeHintDismissed: () -> Unit = {}

// CameraCaptureView — internal (alterado)
internal fun CameraCaptureView(
    onImageCaptured: (Uri) -> Unit,
    onGalleryClick: () -> Unit,
    modeSelectorEnabled: Boolean = false,
    mode: CameraMode = CameraMode.PHOTO,
    isLookingUp: Boolean = false,
    hint: BarcodeHint? = null,
    onModeChange: (CameraMode, ModeChangeSource) -> Unit = { _, _ -> },
    onBarcodeScan: (String) -> Unit = {},
    onHintDismiss: () -> Unit = {},
)

// CameraModeSelector — internal
internal fun CameraModeSelector(
    selected: CameraMode,
    onSelect: (CameraMode, ModeChangeSource) -> Unit,
    modifier: Modifier = Modifier,
)
```

- **Analytics** (`core:analytics`, `public` porque o módulo já expõe essas constantes a todas as features):
  - `AnalyticsEvents.PRODUCT_CAMERA_MODE_CHANGED = "product_camera_mode_changed"` com `AnalyticsParams.MODE` (`"barcode"` | `"photo"`) e `AnalyticsParams.SOURCE` (`"tap"` | `"swipe"` | `"not_found"` | `"hint"`).
  - `AnalyticsEvents.PRODUCT_BARCODE_HINT_SHOWN = "product_barcode_hint_shown"` com `AnalyticsParams.REASON` (`"not_found"` | `"nothing_read"`). Mede quantos clientes travam no código de barras.
  - `PRODUCT_BARCODE_SCANNED` e `PRODUCT_BARCODE_LOOKUP_FAILED` continuam como estão.
- **Remote config:** reaproveita `feat_barcode_scan_enabled` (sem toggle novo).
- **Sem endpoints nem coleções Firestore novas.**

## 5. Regras de Negócio Aplicáveis

| # | Regra atual | Comportamento após a mudança | Origem (`arquivo:linha`) |
|---|---|---|---|
| 1 | Com o toggle ON, a câmera lê código de barras e aceita foto ao mesmo tempo | Um modo por vez, escolhido no seletor | `CameraCaptureView.kt:68-70,121-131` |
| 2 | Código não encontrado → foto automática → IA | Aviso "Não achamos esse produto" + "Usar IA" (troca o modo); nenhuma foto automática | `ProductPhotoViewModel.kt:142-144`, `CameraCaptureView.kt:100-107` |
| 3 | Falha na consulta do catálogo → foto automática | Mesmo aviso da regra 2; continua registrando `PRODUCT_BARCODE_LOOKUP_FAILED` | `ProductPhotoViewModel.kt:118-123` |
| 4 | Código encontrado → lista de confirmação | Sem mudança | `ProductPhotoViewModel.kt:140-141`, `ProductPhotoForm.kt:83-84` |
| 5 | Mesmo código não é consultado de novo enquanto fica no quadro | Mantém; trocar de modo zera o último código e o aviso | `ProductPhotoViewModel.kt:73,113` |
| 6 | Disparo e galeria sempre visíveis | Visíveis só no modo Foto IA, com animação de entrada/saída | `CameraCaptureView.kt:173-177` |
| 7 | Modo inicial implícito | Último modo salvo no aparelho; primeira vez = Código de barras | novo (`CameraModeRepository`) |
| 8 | Toggle OFF: câmera só de foto | Sem mudança: seletor oculto, modo Foto fixo, nada é lido do DataStore, sem timer | `ProductPhotoViewModel.kt:64-67` |
| 9 | Refazer foto (`retake`) volta para a câmera | Volta no modo Foto IA (é de onde a foto veio) | `ProductPhotoViewModel.kt:98-101` |
| 10 | — | Sem código lido em 8 s no modo Código de barras → dica "Não está lendo? Use a Foto IA", no máximo uma vez por abertura | novo (`BarcodeScanController`) |
| 11 | — | O aviso some ao trocar de modo, ao tocar em fechar ou quando outro código é lido | novo |

## 6. Critérios de Aceitação
- Tocar em `FOTO IA` ou `CÓDIGO DE BARRAS`, ou arrastar a faixa do seletor, troca o modo sem tela preta nem novo `bindToLifecycle` (um único bind por abertura, verificável por log).
- Arrastar sobre o preview não troca o modo nem fecha o sheet; o gesto de voltar do sistema na borda continua funcionando.
- No encaixe do modo há vibração leve (`HapticFeedbackType.SegmentFrequentTick` ou equivalente disponível; sem vibração se o sistema desativou).
- No modo Código de barras, `capture_shutter_button` e `capture_gallery_button` não existem na árvore.
- Código não encontrado ou 8 s sem leitura mostram `photo_barcode_hint`; tocar em `photo_barcode_use_ai` troca para Foto IA, mostra o disparo e não tira foto.
- Ao fechar e reabrir a câmera, ela volta no último modo.
- **Performance:**
  - Um único `ImageAnalysis` ligado por sessão; no modo Foto o analyzer fica desligado (`clearAnalyzer`).
  - Leitura do DataStore uma vez na abertura; escrita só na troca de modo.
  - O modo salvo é lido antes de mostrar a câmera, para não abrir num modo e pular para outro.
  - Timer da dica é um único `Job` cancelável; nada roda com a câmera fechada.
  - O seletor recompõe só quando `cameraMode` muda (parâmetros estáveis, lambdas lembradas).
- **Feature toggle:**

  | Toggle | Default | Fonte | OFF | ON |
  |---|---|---|---|---|
  | `feat_barcode_scan_enabled` | atual de `RemoteConfigDefaults` | remote-config | Câmera só de foto, sem seletor nem dica | Seletor com os dois modos |

- **Observabilidade:** `product_camera_mode_changed` (mode, source) e `product_barcode_hint_shown` (reason). Sem traces novos.
- **Acessibilidade:** seletor com `selectableGroup`, cada modo com `Role.Tab` e `selected` (TalkBack lê "Código de barras, selecionado, aba 1 de 2"); troca por toque sempre disponível; área de toque ≥ 48dp; aviso anunciado como região viva (`liveRegion = Polite`).
- **Compatibilidade:** minSdk 28 sem impacto; Wear OS não usa essa tela; nenhuma migração de dados.

## 7. Plano de Testes
- **Unitários (`BarcodeScanControllerTest`, com `TestScope` e tempo virtual):**
  - `start(enabled = true)` sem modo salvo → BARCODE; com modo salvo → esse modo; `start(false)` → PHOTO e não lê o repositório.
  - `selectMode` atualiza o estado, salva e dispara `product_camera_mode_changed` com o `source` certo.
  - NotFound → `barcodeHint = NOT_FOUND`, sem foto; falha de rede → mesmo aviso + `PRODUCT_BARCODE_LOOKUP_FAILED`.
  - Found → `analysisResult` preenchido e timer cancelado.
  - 8 s sem código em BARCODE → `NOTHING_READ` + `product_barcode_hint_shown`; código lido aos 7 s reinicia a contagem; a dica não volta depois de fechada na mesma abertura.
  - Código recebido em PHOTO é ignorado.
  - Trocar de modo limpa a dica e o último código (o mesmo código pode ser consultado de novo).
- **Unitários (`ProductPhotoViewModelTest`):** repasse dos intents ao controller; `retake` volta para PHOTO; testes de barcode existentes migram para o controller.
- **Unitários (`CameraModeRepositoryImplTest`):** salva e lê; valor inválido salvo → null (cai no default).
- **UI / Maestro (`06_products_flow.yaml`), por `testTag`:** abre a câmera, confere `camera_mode_barcode` selecionado e ausência de `capture_shutter_button`; toca em `camera_mode_photo`, confere `capture_shutter_button`; reabre e confere que lembrou Foto IA. Tags: `camera_mode_selector`, `camera_mode_barcode`, `camera_mode_photo`, `photo_barcode_hint`, `photo_barcode_use_ai`, `photo_barcode_hint_close`.
- **Manual em aparelho:** arrastar a faixa troca o modo; arrastar o preview não troca nem fecha o sheet; voltar pela borda funciona; vibração no encaixe.
- **Gates:** `./gradlew lintDebug`, `./gradlew detekt`, `./gradlew testDebug`, `./gradlew koverVerify koverVerifyLayout`.

## 8. Dependências e Riscos

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| Arrasto da faixa conflita com o sheet ou com o voltar do sistema | baixa | troca acidental ou sheet fecha | arrasto só na faixa (~48dp), com padding lateral e limiar de deslocamento horizontal; teste manual em aparelho com navegação por gestos |
| Dica de 8 s incomoda quem está só demorando para mirar | média | ruído na tela | uma vez por abertura, fecha com X, não bloqueia a leitura; medir com `product_barcode_hint_shown` e ajustar o tempo |
| `clearAnalyzer` com frame em processamento | baixa | código chega depois da troca de modo | controller ignora código fora de BARCODE (teste) |
| Usuário acostumado com a câmera de foto abre em Código de barras na primeira vez | baixa | estranhamento | decisão do usuário (regra 7); seletor visível e escolha lembrada |
| Vibração indisponível ou desativada | baixa | sem feedback tátil | troca continua com o feedback visual |

## 9. Perguntas em Aberto (bloqueantes)
- [x] Código não encontrado: avisa e sugere IA, sem foto automática. (usuário, 2026-11-30)
- [x] Modo inicial: último usado; primeira vez Código de barras. (usuário, 2026-11-30)
- [x] Controles no modo Código de barras: disparo e galeria ocultos. (usuário, 2026-11-30)
- [x] Gesto: arrasto só na faixa do seletor, não no preview; dica de 8 s; lógica em `BarcodeScanController`. (usuário, 2026-11-30)

Sem itens bloqueantes.

## 10. Checklist de Conformidade
- [x] Decisões citam `arquivo:linha`.
- [x] Nenhum código de produção escrito (apenas assinaturas e pseudocódigo).
- [x] Seção 6 preenchida de forma substantiva.
- [x] Sem mudança em símbolo público além de constantes de analytics (aditivo).
- [x] Sem endpoint novo; toggle existente reaproveitado; observabilidade planejada.
- [x] Novo armazenamento justificado (DataStore local, não memória nem Firestore).
- [x] Perguntas em aberto exauridas.
