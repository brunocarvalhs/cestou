package br.com.brunocarvalhs.howmuch.core.ui.modifiers

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Modifier

/** Cabeçalho no topo da tela: só a barra de status; a barra de navegação fica por conta do conteúdo. */
fun Modifier.topBarEdgePadding(): Modifier = statusBarsPadding()
