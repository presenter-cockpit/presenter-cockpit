package it.presenter.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.presenter.app.R
import it.presenter.app.doc.DocSource
import it.presenter.app.remote.SshLink
import it.presenter.app.tabs.LinkStatus

/**
 * Connection bar above a remote PDF that is not connected to its server: the same bar as remote IDE and
 * terminal tabs (fingerprint, saved password, password, retry), with the reason why the tablet copy is in use
 * when there is nothing to unlock. [retry] tries the server again at once.
 */
@Composable
internal fun RemoteDocBanner(src: DocSource.Remote, auth: RemoteAuth, retry: () -> Unit) {
    val reason = src.offline ?: return
    val server = src.server
    // Computed again at every failure, also for the same reason (a wrong password). No "connecting" state here:
    // the checks retry by themselves every 30 s and would clear a password being typed.
    val status = remember(reason, src.failures) { linkStatusOf(reason, src.link) }
    if (status != null && server != null) {
        LinkBanner(status, server, auth, retry, usePassword = { password, fromStore, saveBlob ->
            src.usePassword(password, fromStore, saveBlob)
            retry()
        })
        return
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text(
                stringResource(R.string.remote_doc_offline, server?.label ?: "?", reason.describeShort(LocalContext.current)),
                modifier = Modifier.padding(start = 12.dp).weight(1f),
            )
            // A server no longer saved does not come back by retrying.
            if (src.connecting) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
                }
            } else if (reason != DocSource.Offline.NO_SERVER) {
                ActionIcon(Icons.Rounded.Refresh, stringResource(R.string.remote_retry), onClick = retry)
            }
        }
    }
}

/**
 * State of the connection bar for a remote PDF not connected because of [reason], as for the work tabs; null
 * when there is nothing to unlock or type (server not responding, server no longer saved). [link]: the
 * connection to the server, to tell a wrong password from a missing one.
 */
internal fun linkStatusOf(reason: DocSource.Offline, link: SshLink?): LinkStatus? = when (reason) {
    DocSource.Offline.KEY_LOCKED -> LinkStatus.Locked
    DocSource.Offline.PASSWORD_LOCKED -> LinkStatus.PasswordLocked
    DocSource.Offline.NEEDS_PASSWORD -> LinkStatus.NeedsPassword(wrong = link?.password != null, keyRejected = link?.keyRejected == true)
    DocSource.Offline.KEY_INVALID -> LinkStatus.KeyInvalid
    DocSource.Offline.HOST_KEY_CHANGED -> LinkStatus.HostKeyChanged
    DocSource.Offline.NETWORK, DocSource.Offline.NO_SERVER -> null
}
