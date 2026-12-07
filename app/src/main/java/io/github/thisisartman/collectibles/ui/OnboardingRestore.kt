package io.github.thisisartman.collectibles.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.thisisartman.collectibles.R
import io.github.thisisartman.collectibles.data.BackupError
import io.github.thisisartman.collectibles.data.BackupInfo
import io.github.thisisartman.collectibles.data.BackupRestore
import io.github.thisisartman.collectibles.data.DataJob
import io.github.thisisartman.collectibles.data.DataStep

/**
 * The onboarding's "I have a Meguri backup" (owner, 2026-12-02, in place of "I have a catalogue file", which stays in
 * Settings › Catalogue): pick a backup and bring the collection back, as Settings' "Replace everything" does, with the
 * same checks, the same question (what the backup holds against what is here) and the same safety copy. A backup
 * carries its catalogue, so when the app restarts afterwards the onboarding is over. Returns what the button runs.
 */
@Composable
internal fun rememberOnboardingRestore(vm: MoreViewModel): () -> Unit {
    val app = LocalContext.current.applicationContext
    var pending by remember { mutableStateOf<PendingRestore?>(null) }
    val busyText = stringResource(R.string.job_busy)
    val restoreDone = stringResource(R.string.more_restore_done)
    val restoreFailed = stringResource(R.string.more_restore_failed)
    val notBackup = stringResource(R.string.more_restore_not_backup)
    val newer = stringResource(R.string.more_restore_newer)
    val damaged = stringResource(R.string.more_restore_damaged)
    val changedMeanwhile = stringResource(R.string.more_restore_changed)
    val noSpace = stringResource(R.string.more_restore_no_space)
    fun failed() = vm.jobs.finish(DataResult(DataJob.RESTORE, false, System.currentTimeMillis()))

    fun runRestore(info: BackupInfo) {
        if (!vm.jobs.start(DataJob.RESTORE)) { vm.restore.discard(info); vm.work.say(busyText); return }
        vm.run {
            runCatching { vm.restore.restore(info, vm.jobs::report) }
                .onSuccess {
                    vm.jobs.finish(DataResult(DataJob.RESTORE, true, System.currentTimeMillis(), it.finds, it.photos))
                    Toast.makeText(app, restoreDone.format(countsText(app.resources, it.finds, it.items)), Toast.LENGTH_LONG).show()
                    // As Settings does: a fresh start, so no screen points at a row that is gone
                    app.packageManager.getLaunchIntentForPackage(app.packageName)?.let { launch ->
                        app.startActivity(Intent.makeRestartActivityTask(launch.component))
                    }
                }
                .onFailure {
                    vm.log.e("Restore", "Restore from the onboarding failed", it)
                    failed()
                    vm.work.say(
                        when (it) {
                            is BackupError.ChangedMeanwhile -> changedMeanwhile
                            is BackupError.NoSpace -> noSpace
                            else -> restoreFailed
                        },
                    )
                }
        }
    }
    val askPhotos = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pending?.let { p -> pending = null; runRestore(p.info) }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!vm.jobs.start(DataJob.RESTORE, DataStep.READING)) { vm.work.say(busyText); return@rememberLauncherForActivityResult }
        vm.run {
            runCatching { PendingRestore(vm.restore.inspect(uri), vm.restore.currentCounts()) }
                .onSuccess { vm.jobs.pause(); pending = it }
                .onFailure {
                    vm.log.w("Restore", "Backup refused in the onboarding: ${it.message}", it)
                    failed()
                    vm.work.say(
                        when (it) {
                            is BackupError.NewerVersion -> newer
                            is BackupError.NotABackup -> notBackup
                            is BackupError.Damaged -> damaged
                            is BackupError.NoSpace -> noSpace
                            else -> restoreFailed
                        },
                    )
                }
        }
    }
    pending?.let { p ->
        RestoreDialog(
            p,
            onCancel = { vm.restore.discard(p.info); pending = null },
            onConfirm = {
                if (p.info.photos > 0 && !vm.restore.hasPhotoAccess()) {
                    askPhotos.launch(BackupRestore.photoPermission())
                } else {
                    pending = null
                    runRestore(p.info)
                }
            },
        )
    }
    return { open.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
}
