package br.com.brunocarvalhs.howmuch.core.domain.model

import kotlinx.serialization.Serializable

/**
 * Registro de um item removido de uma lista (lixeira da lista). Só leitura: guarda o retrato do
 * produto no momento da exclusão, quando e por quem, para o membro ver o que saiu do carrinho.
 */
@Serializable
data class TrashedProduct(
    val product: Product,
    val deletedAt: Long,
    val deletedBy: String?
)
