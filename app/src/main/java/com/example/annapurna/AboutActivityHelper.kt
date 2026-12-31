package com.example.annapurna

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy

object AboutActivityHelper {
    @JvmStatic
    fun setupComposeView(
        composeView: ComposeView,
        onBackClick: Runnable,
        onViewLicenseClick: Runnable,
        onViewSourceCodeClick: Runnable,
        onCreatorCreditClick: Runnable
    ) {
        composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        composeView.setContent {
            MaterialTheme {
                AboutScreen(
                    onBackClick = { onBackClick.run() },
                    onViewLicenseClick = { onViewLicenseClick.run() },
                    onViewSourceCodeClick = { onViewSourceCodeClick.run() },
                    onCreatorCreditClick = { onCreatorCreditClick.run() }
                )
            }
        }
    }
}
