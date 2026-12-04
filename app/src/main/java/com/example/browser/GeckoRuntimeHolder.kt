package com.example.browser

import android.content.Context
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController

object GeckoRuntimeHolder {
    @Volatile
    private var instance: GeckoRuntime? = null

    fun getOrCreate(context: Context): GeckoRuntime {
        return instance ?: synchronized(this) {
            instance ?: GeckoRuntime.getDefault(context.applicationContext).also { runtime ->
                runtime.webExtensionController.promptDelegate =
                    object : WebExtensionController.PromptDelegate {
                        override fun onInstallPromptRequest(
                            extension: WebExtension,
                            permissions: Array<out String>,
                            origins: Array<out String>,
                            dataCollectionPermissions: Array<out String>,
                        ): GeckoResult<WebExtension.PermissionPromptResponse> {
                            return GeckoResult.fromValue(
                                WebExtension.PermissionPromptResponse(true, true, false),
                            )
                        }

                        override fun onUpdatePrompt(
                            extension: WebExtension,
                            newPermissions: Array<out String>,
                            newOrigins: Array<out String>,
                            newDataCollectionPermissions: Array<out String>,
                        ): GeckoResult<AllowOrDeny> = GeckoResult.fromValue(AllowOrDeny.ALLOW)

                        override fun onOptionalPrompt(
                            extension: WebExtension,
                            permissions: Array<out String>,
                            origins: Array<out String>,
                            dataCollectionPermissions: Array<out String>,
                        ): GeckoResult<AllowOrDeny> = GeckoResult.fromValue(AllowOrDeny.ALLOW)
                    }
                instance = runtime
            }
        }
    }
}
