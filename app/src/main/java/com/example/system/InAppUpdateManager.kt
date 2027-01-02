package com.example.system

import android.app.Activity
import android.content.Context
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

class InAppUpdateManager(private val context: Context) {

    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context)
    private var updateListener: InstallStateUpdatedListener? = null

    fun checkForUpdate(
        activity: Activity,
        updateType: Int = AppUpdateType.FLEXIBLE,
        requestCode: Int = 1001,
        onUpdateAvailable: () -> Unit = {}
    ) {
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo

        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                appUpdateInfo.isUpdateTypeAllowed(updateType)
            ) {
                onUpdateAvailable()
                try {
                    @Suppress("DEPRECATION")
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        activity,
                        AppUpdateOptions.defaultOptions(updateType),
                        requestCode
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    fun registerFlexibleUpdateListener(onDownloaded: () -> Unit) {
        updateListener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                onDownloaded()
            }
        }
        updateListener?.let {
            appUpdateManager.registerListener(it)
        }
    }

    fun completeFlexibleUpdate() {
        appUpdateManager.completeUpdate()
    }

    fun unregisterListener() {
        updateListener?.let {
            appUpdateManager.unregisterListener(it)
        }
    }

    fun checkStaleUpdates(onStaleDetected: () -> Unit) {
        appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.clientVersionStalenessDays() != null &&
                (appUpdateInfo.clientVersionStalenessDays() ?: 0) >= 14
            ) {
                onStaleDetected()
            }
        }
    }
}
