package com.smartstore.app.security

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.smartstore.app.util.findFragmentActivity

/** عنصر في مدير كلمات السر: حساب مستخدم ضمن نشاط. */
data class VaultEntry(
    val activityName: String,
    val username: String,
    val encryptedPassword: String
)

/**
 * مدير كلمات السر: قائمة الحسابات مع أنشطتها.
 * الفك يتم فقط بعد تأكيد البصمة، ولا تُعرض كلمة السر إلا مؤقتاً.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordVaultScreen(entries: List<VaultEntry>, onBack: () -> Unit) {
    val activity = LocalContext.current.findFragmentActivity()
    val clipboard = LocalClipboardManager.current
    var revealed by remember { mutableStateOf<Pair<VaultEntry, String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun request(entry: VaultEntry) {
        error = null
        val cipher = SecretVault.newDecryptCipher(entry.encryptedPassword)
        if (activity == null) { error = "تعذّر فتح الشاشة"; return }
        if (cipher == null) {
            error = "تعذّر فتح المفتاح. تأكد من تسجيل بصمة على الجهاز."
            return
        }
        SecretVault.authenticate(
            activity, cipher, "عرض كلمة السر",
            onSuccess = { c ->
                revealed = entry to SecretVault.decrypt(c, entry.encryptedPassword)
            },
            onError = { error = it }
        )
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("مدير كلمات السر") },
            navigationIcon = { TextButton(onClick = onBack) { Text("رجوع") } })
    }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            items(entries) { e ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(e.username, style = MaterialTheme.typography.titleMedium)
                            Text(e.activityName, style = MaterialTheme.typography.bodySmall)
                            Text("••••••••")
                        }
                        TextButton(onClick = { request(e) }) { Text("عرض") }
                    }
                }
            }
        }
    }

    revealed?.let { (entry, pass) ->
        AlertDialog(
            onDismissRequest = { revealed = null },
            title = { Text(entry.username) },
            text = { Text(pass, style = MaterialTheme.typography.titleLarge) },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(pass))
                }) { Text("نسخ") }
            },
            dismissButton = { TextButton(onClick = { revealed = null }) { Text("إغلاق") } }
        )
    }
}
