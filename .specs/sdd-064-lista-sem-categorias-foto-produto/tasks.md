# Task: Lista do carrinho sem categorias e com foto do produto

- **Slug:** lista-sem-categorias-foto-produto
- **Autor do plano:** Code-Planner (SDD)
- **Data:** 2026-11-30
- **Status:** ready
- **Versão-alvo:** minor (feature)
- **Tipo de mudança:** feature
- **Impacto público (módulo):** additive (`Product.imageUrl` novo em `core:domain`) + remoção de `Shopping.isCategorized` (ver §4, **BREAKING interno**)

## 0. Ajustes pedidos durante a implementação (2026-11-30)

Pedidos do usuário depois do plano; prevalecem sobre o texto abaixo.

1. **Categoria oculta ao criar item.** O formulário de produto não mostra mais o seletor de categoria (`ProductForm.kt`), e a rota do diálogo saiu de `ProductScreen.kt`. A categoria continua sendo sugerida pelo nome (`ProductFormViewModel`, `ProductCategory.suggestFromProductName`) e gravada; cai em "Outros" sem sugestão. A edição do item mantém o seletor. Substitui a regra 10 da §5 e o item "Remover a categoria do produto" da §2 só no que diz respeito ao formulário de criação.
2. **Meta ao criar a lista.** A tela de criar lista ganha o campo de orçamento (opcional, em centavos, mesma string e formato da edição; `create_list_budget_field`). `ShoppingCreateUseCase` recebe `budget: Double?` (zero ou negativo = sem meta) e `ShoppingListIntent.onCreateConfirmed` passa a ter 4 parâmetros. Criar com meta dispara `SHOPPING_BUDGET_SET` (`has_budget = true`).
3. **Cor dos itens do carrinho.** As linhas continuam em lista (largura total, com divisor), mas com fundo `surfaceContainer` em vez de `surface`, para se distinguirem do cabeçalho.

## 1. Contexto e Motivação
- O carrinho agrupa os produtos por categoria, com cabeçalhos que recolhem, e cada lista tem uma chave "agrupar por categoria" ligada por padrão. O usuário quer a lista corrida, sem categorias.
- Cada linha mostra só checkbox, nome e preço. O usuário quer ver a foto do produto quando houver. Hoje o `Product` não guarda imagem.
- Pedido: "quero que tire as categorias na lista e quero que a lista tem o ícone do produto se tiver foto".
- Rastreabilidade:
  - Agrupamento: `CartScreen.kt:116` (`collapsedCategories`), `:122-135` (`isCategorized` e `groupedProducts`), `:334-353` (cabeçalho `CestouCategoryHeader` e recolher), `:355-378` (itens).
  - Chave da lista: `Shopping.kt:16` (`isCategorized = true`), `ShoppingModel.kt:17,36`, `ShoppingMapper.kt:16,35`, `EditShoppingViewModel.kt:72`, `EditShoppingContent.kt:63,170-171,255`.
  - Produto: `Product.kt:7-15` (sem imagem), `ProductModel.kt:8-16,18-50` (`toMap`/`fromMap`), `ProductMapper.kt:8,19`.
  - Catálogo: `OpenFoodFactsParser.kt:23` (`FIELDS` sem imagem), `:36-42` (monta o `Product`).
  - Linha: `ProductListItem.kt:52-64` (parâmetros), `:102-110` (Row: checkbox primeiro). `coil.compose` já está em `feature/cart/build.gradle.kts:27`.

## 2. Escopo
- **Inclui:**
  - Carrinho em lista única, sem cabeçalhos nem recolher, mais recente no topo (mesma ordem de hoje dentro de cada grupo: `products.asReversed()`).
  - Remover a chave "agrupar por categoria" da edição da lista e o campo `isCategorized` do modelo. O app deixa de ler e de gravar esse campo. Documentos antigos mantêm o campo, que fica ignorado (sem migração nem limpeza).
  - Novo campo `imageUrl` no produto, preenchido pelo Open Food Facts quando o produto entra por código de barras.
  - Miniatura na linha do carrinho, entre o checkbox e o nome: a foto quando houver, senão um círculo com a inicial do nome.
- **Exclui:**
  - Foto tirada pelo usuário (não há upload para Storage).
  - Remover a categoria do produto: ela continua existindo (formulário, IA, relatórios, seletor).
  - Imagem em outras telas (confirmação da câmera, histórico, Wear, iOS).
  - Buscar a foto de produtos antigos com código de barras (sem backfill).
  - Limpar `isCategorized` dos documentos no Firestore.

## 3. Impacto Arquitetural
- **Módulos:** `core:domain` (modelos), `feature:products` (data: modelo, mapper, parser), `feature:cart` (presentation), `feature:shopping` (data e presentation da edição da lista).
- **Padrão:** Clean Arch + MVI; sem novos use cases nem repositórios.
- **Novo arquivo:**
  - `feature/cart/src/main/java/br/com/brunocarvalhs/howmuch/feature/cart/presentation/components/ProductThumbnail.kt`
- **Alterados:** `Product.kt`, `Shopping.kt`, `ProductModel.kt`, `ProductMapper.kt`, `OpenFoodFactsParser.kt`, `ShoppingModel.kt`, `ShoppingMapper.kt`, `EditShoppingViewModel.kt`, `EditShoppingContent.kt`, `CartScreen.kt`, `ProductListItem.kt`, strings da chave removida (3 locales), testes afetados.

```
 Open Food Facts ──(fields += image_front_small_url,image_small_url)──▶ OpenFoodFactsParser
                                                                          └─ Product(imageUrl = …)
 ProductSaveUseCase ─▶ ProductRepository ─▶ ProductModel.toMap()  ("imageUrl")
                                                   │
 Firestore shopping/{id}/products/{id} ◀──────────┘
          │ observe
          ▼
 CartViewModel ─▶ CartScreen: LazyColumn(products.asReversed()) ─▶ ProductListItem
                                                                     └─ ProductThumbnail(imageUrl, name)
                                                                          ├─ AsyncImage (Coil)
                                                                          └─ inicial do nome (sem foto ou erro)
```

- **Imagem:** URL pública do Open Food Facts gravada no produto. O Coil faz cache em memória e disco; sem armazenamento próprio. A miniatura pede a imagem no tamanho da miniatura (40dp) para não decodificar a foto inteira.
- **Regras do Firestore:** `shopping/{id}/products/{id}` não restringe campos (`firestore.rules`, bloco `products`), então `imageUrl` não exige deploy de regra.

## 4. Contratos e Interfaces

```kotlin
// core/domain/model/Product.kt — public (já é)
@Serializable
data class Product(
    ...
    val barcode: String? = null,
    val imageUrl: String? = null,   // NOVO: foto do catálogo (Open Food Facts), https
    ...
)

// core/domain/model/Shopping.kt — public (já é)
//  - val isCategorized: Boolean = true      REMOVIDO

// feature/products/data/model/ProductModel.kt — internal
//  + val imageUrl: String? = null; toMap() += "imageUrl"; fromMap() lê "imageUrl" as? String

// feature/cart/presentation/components/ProductThumbnail.kt — internal
@Composable
internal fun ProductThumbnail(
    name: String,
    imageUrl: String?,
    dimmed: Boolean,              // produto comprado: miniatura esmaecida, como o texto riscado
    modifier: Modifier = Modifier,
)
```

- `Product.imageUrl` é `public` porque `Product` já é o modelo compartilhado em `core:domain`. Mudança aditiva com default `null`: leitores antigos (Wear, AppFunctions) ignoram o campo. O JSON do app usa `ignoreUnknownKeys` (`NetworkServiceImpl.kt:25`, `DataStoreStorageService.kt:34`).
- **BREAKING interno:** remover `Shopping.isCategorized` quebra a compilação de quem o usa. Consumidores, todos ajustados nesta tarefa: `ShoppingModel`, `ShoppingMapper`, `EditShoppingViewModel`, `EditShoppingContent`, `CartScreen` e os testes desses arquivos. Não há consumidor fora do repo.
- **Open Food Facts:** `FIELDS` passa a pedir `image_front_small_url,image_small_url`. O parser usa a primeira não vazia e só aceita `https://`.
- **Analytics:** nenhum evento novo.
- **Remote config:** nenhum toggle (ver §6).

## 5. Regras de Negócio Aplicáveis

| # | Regra atual | Comportamento após a mudança | Origem (`arquivo:linha`) |
|---|---|---|---|
| 1 | Carrinho agrupa por categoria quando `isCategorized` (padrão ligado) | Sempre lista única, sem cabeçalhos | `CartScreen.kt:122-135,334-353` |
| 2 | Categorias recolhíveis | Não existe mais recolher | `CartScreen.kt:116,335,353` |
| 3 | Ordem: mais recente no topo dentro de cada categoria | Mais recente no topo na lista toda | `CartScreen.kt:131,133` |
| 4 | Chave "agrupar por categoria" na edição da lista | Removida | `EditShoppingContent.kt:170-171` |
| 5 | `isCategorized` gravado em toda lista | Não é mais gravado nem lido; o valor antigo fica no documento, ignorado | `ShoppingModel.kt:36`, `EditShoppingViewModel.kt:72` |
| 6 | Produto não tem imagem | Produto do catálogo (código de barras) guarda `imageUrl` | `OpenFoodFactsParser.kt:36-42` |
| 7 | Linha: checkbox + nome | Checkbox + miniatura + nome; sem foto, a inicial do nome | `ProductListItem.kt:102-110` |
| 8 | Editar o produto | Mantém `imageUrl` (o formulário de edição não mexe nele) | `EditItemContent.kt` |
| 9 | Mover/duplicar produto entre listas | Leva o `imageUrl` junto (passa pelo `toMap`) | `ProductModel.kt:18-30` |
| 10 | Categoria do produto | Sem mudança: continua no formulário, IA e relatórios | `Product.kt:13` |

## 6. Critérios de Aceitação
- O carrinho não mostra cabeçalhos de categoria em nenhuma lista, inclusive nas antigas com `isCategorized = true` no Firestore.
- A edição da lista não tem mais a chave de agrupar.
- Produto adicionado por código de barras com foto no Open Food Facts aparece com a foto na lista; o mesmo produto reaberto em outro aparelho também (vem do Firestore).
- Produto sem foto (manual, IA, chat, cesta básica) mostra a inicial do nome no mesmo tamanho, mantendo as linhas alinhadas.
- Falha ou demora ao carregar a foto mostra a inicial (placeholder e fallback), nunca um espaço vazio ou ícone quebrado.
- Produto comprado: miniatura esmaecida, coerente com o nome riscado.
- **Performance:**
  - Lista única com `key = product.id` (sem os itens de cabeçalho), menos itens e menos recomposição que hoje.
  - `CartSummary` deixa de montar o `groupBy`: só `asReversed()` dentro do `remember` existente.
  - Miniatura com tamanho fixo (40dp) e `size` no `ImageRequest` do Coil; cache em memória e disco do Coil; nenhuma requisição repetida ao rolar.
  - Nenhuma chamada nova ao Open Food Facts: a URL vem na mesma consulta do código de barras.
- **Feature toggle:** nenhum. A remoção das categorias é uma decisão de produto, não um experimento; a foto só aparece quando o dado existe.
- **Observabilidade:** sem eventos novos.
- **Acessibilidade:** a miniatura é decorativa (`contentDescription = null`), o nome já é lido na linha; a inicial também não é anunciada.
- **Compatibilidade:** minSdk 28 sem impacto. Wear e AppFunctions continuam lendo `Product` sem o campo novo. Documentos antigos sem `imageUrl` leem `null`. Nenhuma migração.
- **Privacidade:** a imagem vem dos servidores do Open Food Facts (o aparelho faz a requisição direto). Não sai dado do usuário além do IP, como em qualquer imagem remota.

## 7. Plano de Testes
- **Unitários:**
  - `OpenFoodFactsParserTest`: pega `image_front_small_url`; cai em `image_small_url`; ignora URL vazia ou sem `https`; sem imagem → `imageUrl = null`.
  - `ProductModel`/`ProductMapper`: ida e volta com `imageUrl`; mapa antigo sem a chave → `null`.
  - `ShoppingModel`/`ShoppingMapper`: `toMap()` não tem mais `isCategorized`; mapa antigo com `isCategorized` não quebra a leitura.
  - `EditShoppingViewModelTest`: o update não envia `isCategorized`.
  - Testes existentes de `isCategorized` removidos.
- **UI (Robolectric / Compose):**
  - `CartComponentsTest`: `ProductListItem` com `imageUrl` renderiza a miniatura (`cart_product_thumbnail`); sem `imageUrl` renderiza a inicial (`cart_product_initial`).
  - Lista com produtos de categorias diferentes não renderiza `CestouCategoryHeader`.
- **Maestro (`06_products_flow.yaml`):** depois de adicionar o produto, conferir `cart_product_initial` (produto manual, sem foto) e ausência de cabeçalho de categoria.
- **Gates:** `./gradlew lintDebug`, `./gradlew detekt`, `./gradlew testDebug`, `./gradlew koverVerify koverVerifyLayout`.

## 8. Dependências e Riscos

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| Usuário que gostava do agrupamento perde a opção | média | reclamação | decisão do usuário (remover de vez); o campo antigo fica no Firestore, então dá para voltar sem perder a preferência de quem tinha |
| Foto do Open Food Facts inadequada ou de outro produto (conteúdo colaborativo) | baixa | imagem errada na lista | só `image_front_*`; miniatura pequena; o usuário pode remover e adicionar sem código |
| URL do Open Food Facts muda ou expira | baixa | foto some | fallback para a inicial; nada quebra |
| Remover `isCategorized` quebra algo fora do Android (iOS port, web) | baixa | compilação ou leitura | iOS port é outro repo e lê com default; nada no Android depende do campo depois desta tarefa |
| Lista longa com muitas fotos consome dados | baixa | uso de rede | `image_front_small_url` (~200px) e cache em disco do Coil |
| `sdd-063` (seletor de modo da câmera) mexe em arquivos vizinhos do `feature:products` | média | conflito de merge | arquivos diferentes (parser e modelo vs. câmera); implementar uma de cada vez |

## 9. Perguntas em Aberto (bloqueantes)
- [x] Origem da foto: Open Food Facts, só para produtos por código de barras. (usuário, 2026-11-30)
- [x] Sem foto: círculo com a inicial do nome. (usuário, 2026-11-30)
- [x] Ordem: mais recente no topo. (usuário, 2026-11-30)
- [x] Categorias: remover de vez (agrupamento e chave da lista). (usuário, 2026-11-30)

Sem itens bloqueantes.

## 10. Checklist de Conformidade
- [x] Decisões citam `arquivo:linha`.
- [x] Nenhum código de produção escrito (apenas assinaturas e pseudocódigo).
- [x] Seção 6 preenchida de forma substantiva.
- [x] Mudança em símbolo público refletida: `Product.imageUrl` aditivo; remoção de `Shopping.isCategorized` destacada com consumidores.
- [x] Sem endpoint novo (só campos a mais no Open Food Facts); sem toggle, com justificativa.
- [x] Cache: o do Coil (memória e disco), sem armazenamento próprio.
- [x] Perguntas em aberto exauridas.
