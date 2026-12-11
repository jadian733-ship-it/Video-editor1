package com.example.core.model

import kotlinx.serialization.Serializable

sealed interface KairoRoute {
    @Serializable
    data object Home : KairoRoute

    @Serializable
    data class Studio(
        val projectId: String = "",
        val workspace: String = StudioWorkspace.EDIT.name,
        val amvMode: Boolean = false,
        val openAiDirector: Boolean = false,
        val initialViralEffectId: String? = null,
    ) : KairoRoute

    @Serializable
    data object AmvStudio : KairoRoute

    @Serializable
    data object KairoLab : KairoRoute

    @Serializable
    data object Library : KairoRoute

    @Serializable
    data object Me : KairoRoute

    @Serializable
    data object Effects : KairoRoute

    @Serializable
    data object Templates : KairoRoute

    @Serializable
    data object Discover : KairoRoute

    @Serializable
    data object Community : KairoRoute

    @Serializable
    data object Teams : KairoRoute

    @Serializable
    data object Plugins : KairoRoute

    @Serializable
    data object Notifications : KairoRoute

    @Serializable
    data object Profile : KairoRoute

    @Serializable
    data class Settings(val initialSection: String = "GENERAL") : KairoRoute

    @Serializable
    data object WhatsNew : KairoRoute

    @Serializable
    data object ArtistMusic : KairoRoute

    @Serializable
    data object Legal : KairoRoute

    @Serializable
    data object ViralHub : KairoRoute

    @Serializable
    data class ShortsFeed(val initialPostId: String? = null) : KairoRoute

    @Serializable
    data object AiAndVault : KairoRoute
}
