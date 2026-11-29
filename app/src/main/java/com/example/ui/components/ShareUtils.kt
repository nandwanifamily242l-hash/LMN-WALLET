package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.model.HouseholdTask

object ShareUtils {

    fun formatChoreMessage(task: HouseholdTask): String {
        return buildString {
            append("🏠 *Household Task Assignment - HomeKeep*\n\n")
            append("📌 *Task:* ${task.title}\n")
            append("📍 *Area:* ${task.area}\n")
            append("⚡ *Priority:* ${task.priority}\n")
            if (task.dueDate.isNotBlank()) {
                append("📅 *Due Date:* ${task.dueDate}\n")
            }
            if (task.assignedToName.isNotBlank()) {
                append("👤 *Assigned To:* ${task.assignedToName}\n")
            }
            if (task.tags.isNotEmpty()) {
                append("🏷️ *Tags:* ${task.tags.joinToString(" ") { if (it.startsWith("#")) it else "#$it" }}\n")
            }
            if (task.description.isNotBlank()) {
                append("\n📝 *Details:* ${task.description}\n")
            }
            append("\n_Sent via HomeKeep App_")
        }
    }

    fun formatReminderMessage(task: HouseholdTask): String {
        if (task.reminderMessage.isNotBlank()) {
            return task.reminderMessage
        }
        return buildString {
            append("⏰ *Task Reminder - HomeKeep*\n\n")
            append("📌 *Task:* ${task.title}\n")
            append("📍 *Area:* ${task.area}\n")
            append("⚡ *Priority:* ${task.priority}\n")
            if (task.dueDate.isNotBlank()) {
                append("📅 *Due Date:* ${task.dueDate}\n")
            }
            if (task.assignedToName.isNotBlank()) {
                append("👤 *Assigned To:* ${task.assignedToName}\n")
            }
            if (task.description.isNotBlank()) {
                append("\n📝 *Details:* ${task.description}\n")
            }
            append("\nPlease confirm when complete! Thank you.\n")
            append("_Sent via HomeKeep App_")
        }
    }

    fun sendSmsToNumbers(context: Context, numbers: List<String>, message: String) {
        val validNumbers = numbers.map { it.trim() }.filter { it.isNotBlank() }.take(4)
        val joinedSemicolon = validNumbers.joinToString(";")

        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = if (joinedSemicolon.isNotBlank()) Uri.parse("smsto:$joinedSemicolon") else Uri.parse("smsto:")
                putExtra("sms_body", message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback: comma separated for other SMS apps
            try {
                val joinedComma = validNumbers.joinToString(",")
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("smsto:$joinedComma")
                    putExtra("sms_body", message)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (e2: Exception) {
                shareGeneric(context, message, "Task Reminder")
            }
        }
    }

    fun shareViaSms(context: Context, task: HouseholdTask) {
        val message = if (task.reminderMessage.isNotBlank()) task.reminderMessage else formatChoreMessage(task)
        val allNumbers = task.getAllPhoneNumbers()
        sendSmsToNumbers(context, allNumbers, message)
    }

    fun shareViaWhatsApp(context: Context, task: HouseholdTask) {
        val message = formatChoreMessage(task)
        val rawPhone = task.assignedToPhone.trim().replace(Regex("[^0-9+]"), "")

        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                if (rawPhone.isNotBlank()) {
                    val phoneParam = if (rawPhone.startsWith("+")) rawPhone.substring(1) else rawPhone
                    data = Uri.parse("https://api.whatsapp.com/send?phone=$phoneParam&text=${Uri.encode(message)}")
                } else {
                    data = Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(message)}")
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    `package` = "com.whatsapp"
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(shareIntent)
            } catch (fallbackError: Exception) {
                shareGeneric(context, message, "Assign Task: ${task.title}")
            }
        }
    }

    fun shareGeneric(context: Context, message: String, title: String) {
        try {
            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, message)
                putExtra(Intent.EXTRA_SUBJECT, title)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, "Send message via...")
            shareIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(shareIntent)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open sharing options", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildChecklistWebLink(shareCode: String): String {
        return "https://gen-lang-client-0080616262.web.app/?checklist=${shareCode.trim()}"
    }

    fun buildChecklistAppLink(shareCode: String): String {
        return "homekeep://checklist/${shareCode.trim()}"
    }

    fun formatChecklistShareMessage(
        title: String,
        shareCode: String,
        itemCount: Int,
        allowMark: Boolean,
        allowAddEdit: Boolean
    ): String {
        val appLink = buildChecklistAppLink(shareCode)
        val accessText = when {
            allowAddEdit && allowMark -> "Public Board • View, mark & add photos together"
            allowMark -> "Public Board • View & mark items done"
            else -> "Public Board • View checklist photos"
        }
        return buildString {
            append("📋 *Shared Checklist: $title* ($itemCount ${if (itemCount == 1) "photo" else "photos"})\n")
            append("🌐 $accessText\n\n")
            append("🔑 *Share Code:* $shareCode\n")
            append("📲 *HomeKeep App Link:* $appLink\n\n")
            append("👉 To open in HomeKeep:\n")
            append("1. Open HomeKeep app → *Checklist* tab\n")
            append("2. Tap *+ Open Link / Code*\n")
            append("3. Paste code *$shareCode*\n\n")
            append("_(Tip: For recipients without the app, use \"Send Web Checklist (.html)\" in HomeKeep to open directly in any browser.)_")
        }
    }

    fun extractChecklistShareCode(input: String?): String? {
        if (input.isNullOrBlank()) return null
        val trimmed = input.trim()

        // Try ?checklist=<code> or &checklist=<code>
        val queryParamRegex = Regex("""[?&]checklist=([A-Za-z0-9_-]{4,64})""", RegexOption.IGNORE_CASE)
        queryParamRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }

        // Try URI parsing for homekeep://checklist/<code> or https://.../checklist/<code>
        val urlRegex = Regex("""(?:homekeep://checklist/|https?://[^/\s]+/checklist/)([A-Za-z0-9_-]{4,64})""", RegexOption.IGNORE_CASE)
        urlRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }

        // Try "Share Code: HK..."
        val codeLineRegex = Regex("""Share\s*Code\s*:\s*([A-Za-z0-9_-]{4,64})""", RegexOption.IGNORE_CASE)
        codeLineRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }

        // Try raw alphanumeric code
        if (trimmed.matches(Regex("^[A-Za-z0-9_-]{4,64}$"))) {
            return trimmed
        }

        // Try finding an HK... token anywhere in pasted text
        val hkTokenRegex = Regex("""\b(HK[A-Z0-9]{6,20})\b""", RegexOption.IGNORE_CASE)
        return hkTokenRegex.find(trimmed)?.groupValues?.getOrNull(1)?.uppercase()
    }

    fun shareChecklistViaWhatsApp(context: Context, message: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(message)}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            shareGeneric(context, message, "Shared Checklist Link")
        }
    }

    private fun buildAndWriteChecklistHtmlFile(
        context: Context,
        title: String,
        shareCode: String,
        items: List<com.example.data.model.ChecklistItem>
    ): java.io.File {
        val safeFileBase = title.replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').ifBlank { "Checklist" }.take(32)
        val cacheDir = java.io.File(context.cacheDir, "checklists").apply { mkdirs() }
        val htmlFile = java.io.File(cacheDir, "HomeKeep_${safeFileBase}_${shareCode}.html")

        fun esc(s: String): String = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

        val grouped = items.groupBy { it.category.ifBlank { "General" } }
        val filterButtonsHtml = buildString {
            append("<button type='button' class='cat-pill active' onclick='filterCategory(\"ALL\", this)'>All (${items.size})</button>")
            grouped.forEach { (category, catItems) ->
                val catEsc = esc(category)
                append("<button type='button' class='cat-pill' data-filter='$catEsc' onclick='filterCategory(this.dataset.filter, this)'>$catEsc (${catItems.size})</button>")
            }
        }

        val sectionsHtml = buildString {
            if (grouped.isEmpty()) {
                append("<p style='text-align:center;color:#94a3b8;padding:32px;'>No photos in this checklist yet.</p>")
            } else {
                grouped.forEach { (category, catItems) ->
                    val catEsc = esc(category)
                    append("<section class='cat-section' data-cat='$catEsc'>")
                    append("<div class='cat-header' onclick='toggleCat(this)'><span>▼ $catEsc</span><span class='cat-count'>${catItems.size}</span></div>")
                    append("<div class='grid'>")
                    catItems.forEach { item ->
                        val capEsc = esc(item.caption)
                        val idEsc = esc(item.id.ifBlank { item.hashCode().toString() })
                        val checkedClass = if (item.checked) " checked" else ""
                        if (item.imageBase64.isBlank()) {
                            append(
                                """
                                <div class='tile text-tile$checkedClass' data-id='$idEsc' data-caption='$capEsc' data-checked='${item.checked}' onclick='if(!event.target.classList.contains("chk-btn"))openModal("", this.dataset.caption)'>
                                  <button type='button' class='chk-btn' onclick='toggleTile(this.parentElement)' aria-label='Mark item'>✓</button>
                                  <div class='txt-body'>$capEsc</div>
                                </div>
                                """.trimIndent()
                            )
                        } else {
                            val imgSrc = if (item.imageBase64.startsWith("data:")) item.imageBase64 else "data:image/jpeg;base64,${item.imageBase64}"
                            append(
                                """
                                <div class='tile$checkedClass' data-id='$idEsc' data-caption='$capEsc' data-checked='${item.checked}'>
                                  <img src='$imgSrc' alt='$capEsc' onclick='openModal(this.src, this.parentElement.dataset.caption)' />
                                  <button type='button' class='chk-btn' onclick='toggleTile(this.parentElement)' aria-label='Mark item'>✓</button>
                                  ${if (item.caption.isNotBlank()) "<div class='cap'>$capEsc</div>" else ""}
                                </div>
                                """.trimIndent()
                            )
                        }
                    }
                    append("</div></section>")
                }
            }
        }

        val appDeepLink = buildChecklistAppLink(shareCode)
        val html = """
            <!DOCTYPE html>
            <html lang='en'>
            <head>
              <meta charset='UTF-8' />
              <meta name='viewport' content='width=device-width,initial-scale=1' />
              <title>${esc(title)} • HomeKeep Checklist</title>
              <style>
                body{margin:0;font-family:system-ui,-apple-system,sans-serif;background:#0f172a;color:#f8fafc;padding:14px;max-width:920px;margin-inline:auto}
                header{background:#1e293b;padding:16px;border-radius:16px;margin-bottom:14px;border:1px solid #334155}
                h1{margin:0 0 6px;font-size:20px;display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap}
                .progress-badge{font-size:12px;background:#16a34a22;color:#4ade80;border:1px solid #16a34a55;padding:4px 10px;border-radius:999px}
                .sub{font-size:13px;color:#94a3b8;line-height:1.45}
                .hdr-actions{display:flex;gap:8px;flex-wrap:wrap;margin-top:10px}
                .hdr-btn{display:inline-flex;align-items:center;gap:6px;padding:8px 12px;border-radius:10px;font-size:12px;font-weight:700;text-decoration:none;border:none;cursor:pointer}
                .hdr-btn-primary{background:#0ea5e9;color:#fff}
                .hdr-btn-secondary{background:#334155;color:#e2e8f0}
                .cat-filters{display:flex;gap:6px;overflow-x:auto;padding-bottom:8px;margin-bottom:10px}
                .cat-pill{border:1px solid #334155;background:#1e293b;color:#cbd5e1;padding:6px 12px;border-radius:999px;font-size:12px;font-weight:600;white-space:nowrap;cursor:pointer}
                .cat-pill.active{background:#0ea5e9;border-color:#0ea5e9;color:#fff}
                .cat-section{margin-bottom:18px}
                .cat-header{display:flex;justify-content:space-between;align-items:center;background:#1e293b;padding:10px 14px;border-radius:12px;font-weight:700;cursor:pointer;margin-bottom:8px}
                .cat-count{background:#0ea5e933;color:#38bdf8;padding:2px 8px;border-radius:999px;font-size:12px}
                .grid{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}
                @media (min-width:640px){.grid{grid-template-columns:repeat(4,1fr);gap:10px}}
                .tile{position:relative;aspect-ratio:1;border-radius:12px;overflow:hidden;background:#1e293b;border:1px solid #334155}
                .tile img{width:100%;height:100%;object-fit:cover;display:block;cursor:pointer}
                .tile.text-tile{background:linear-gradient(145deg,#1e293b,#172554);padding:38px 8px 8px;box-sizing:border-box;display:flex;align-items:flex-start;cursor:pointer}
                .tile.text-tile .txt-body{font-size:12px;line-height:1.35;color:#f1f5f9;overflow:hidden;display:-webkit-box;-webkit-line-clamp:4;-webkit-box-orient:vertical;word-break:break-word}
                .tile.text-tile.checked .txt-body{text-decoration:line-through;color:#94a3b8}
                .tile.checked{opacity:.52}
                .chk-btn{position:absolute;top:6px;left:6px;width:30px;height:30px;border-radius:50%;border:2px solid #fff;background:#00000077;color:transparent;font-weight:900;cursor:pointer;display:flex;align-items:center;justify-content:center}
                .tile.checked .chk-btn{background:#16a34a;border-color:#16a34a;color:#fff}
                .cap{position:absolute;left:0;right:0;bottom:0;background:linear-gradient(transparent,#000000cc);padding:14px 6px 5px;font-size:11px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
                .modal{display:none;position:fixed;inset:0;background:#000e;z-index:50;align-items:center;justify-content:center;flex-direction:column;padding:16px}
                .modal.open{display:flex}
                .modal img{max-width:100%;max-height:80vh;border-radius:12px}
                .modal p{color:#e2e8f0;margin-top:12px;text-align:center;max-width:520px;font-size:16px;line-height:1.5;white-space:pre-wrap}
              </style>
            </head>
            <body>
              <header>
                <h1>
                  <span>📋 ${esc(title)}</span>
                  <span class='progress-badge' id='progressBadge'>0 / ${items.size} done</span>
                </h1>
                <div class='sub'>Share Code: <strong id='shareCodeTxt'>${esc(shareCode)}</strong> • Tap top-left circle to mark/unmark (marked items move to bottom)</div>
                <div class='hdr-actions'>
                  <a class='hdr-btn hdr-btn-primary' href='${esc(appDeepLink)}'>📲 Open Live in HomeKeep App</a>
                  <button type='button' class='hdr-btn hdr-btn-secondary' onclick='copyCode()'>🔑 Copy Share Code</button>
                </div>
              </header>
              <div class='cat-filters'>$filterButtonsHtml</div>
              $sectionsHtml
              <div class='modal' id='imgModal' onclick='this.classList.remove("open")'>
                <img id='modalImg' src='' />
                <p id='modalCap'></p>
              </div>
              <script>
                const KEY='hk_web_chk_${esc(shareCode)}';
                const saved=JSON.parse(localStorage.getItem(KEY)||'{}');
                document.querySelectorAll('.tile').forEach(t=>{
                  const id=t.dataset.id;
                  if(id in saved){t.classList.toggle('checked',!!saved[id]);}
                  sortGrid(t.parentElement);
                });
                updateCounts();
                function sortGrid(grid){
                  const kids=Array.from(grid.children);
                  kids.sort((a,b)=>(a.classList.contains('checked')?1:0)-(b.classList.contains('checked')?1:0));
                  kids.forEach(k=>grid.appendChild(k));
                }
                function updateCounts(){
                  const all=document.querySelectorAll('.tile');
                  const done=document.querySelectorAll('.tile.checked');
                  document.getElementById('progressBadge').textContent=done.length+' / '+all.length+' done';
                  document.querySelectorAll('.cat-section').forEach(sec=>{
                    const total=sec.querySelectorAll('.tile').length;
                    const c=sec.querySelectorAll('.tile.checked').length;
                    sec.querySelector('.cat-count').textContent=(total-c)+' left / '+total;
                  });
                }
                function toggleTile(tile){
                  tile.classList.toggle('checked');
                  saved[tile.dataset.id]=tile.classList.contains('checked');
                  localStorage.setItem(KEY,JSON.stringify(saved));
                  sortGrid(tile.parentElement);
                  updateCounts();
                }
                function filterCategory(cat, btn){
                  document.querySelectorAll('.cat-pill').forEach(p=>p.classList.remove('active'));
                  btn.classList.add('active');
                  document.querySelectorAll('.cat-section').forEach(sec=>{
                    sec.style.display=(cat==='ALL'||sec.dataset.cat===cat)?'block':'none';
                  });
                }
                function toggleCat(hdr){
                  const grid=hdr.nextElementSibling;
                  grid.style.display=grid.style.display==='none'?'grid':'none';
                }
                function openModal(src,cap){
                  const img=document.getElementById('modalImg');
                  if(src){img.src=src;img.style.display='block';}else{img.removeAttribute('src');img.style.display='none';}
                  document.getElementById('modalCap').textContent=cap||'';
                  document.getElementById('imgModal').classList.add('open');
                }
                function copyCode(){
                  const code=document.getElementById('shareCodeTxt').textContent;
                  if(navigator.clipboard){navigator.clipboard.writeText(code).then(()=>alert('Copied Share Code: '+code));}
                  else{prompt('Copy Share Code:', code);}
                }
              </script>
            </body>
            </html>
        """.trimIndent()

        htmlFile.writeText(html, Charsets.UTF_8)
        return htmlFile
    }

    fun shareChecklistAsInteractiveHtml(
        context: Context,
        title: String,
        shareCode: String,
        items: List<com.example.data.model.ChecklistItem>
    ) {
        try {
            val htmlFile = buildAndWriteChecklistHtmlFile(context, title, shareCode, items)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                htmlFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Shared Checklist: $title")
                putExtra(Intent.EXTRA_TEXT, "Open this HomeKeep Checklist file in any browser to view & mark photos (Share Code: $shareCode).")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Send Web Checklist (.html)").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not export web checklist: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun openChecklistHtmlInBrowser(
        context: Context,
        title: String,
        shareCode: String,
        items: List<com.example.data.model.ChecklistItem>
    ) {
        try {
            val htmlFile = buildAndWriteChecklistHtmlFile(context, title, shareCode, items)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                htmlFile
            )
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/html")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
        } catch (e: Exception) {
            shareChecklistAsInteractiveHtml(context, title, shareCode, items)
        }
    }

    private const val PREFS_NAME = "homekeep_share_prefs"
    private const val KEY_GITHUB_PAGES_URL = "github_pages_base_url"

    fun getGitHubPagesBaseUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_GITHUB_PAGES_URL, "")?.trim()?.trimEnd('/') ?: ""
    }

    fun saveGitHubPagesBaseUrl(context: Context, rawUrl: String): String {
        val normalized = normalizeGitHubPagesBaseUrl(rawUrl)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_GITHUB_PAGES_URL, normalized).apply()
        return normalized
    }

    fun normalizeGitHubPagesBaseUrl(rawUrl: String?): String {
        val trimmed = rawUrl?.trim()?.trimEnd('/').orEmpty()
        if (trimmed.isBlank()) return ""
        val withoutQuery = trimmed.substringBefore("?").substringBefore("#").trimEnd('/')
        return if (withoutQuery.startsWith("http://", ignoreCase = true) || withoutQuery.startsWith("https://", ignoreCase = true)) {
            withoutQuery
        } else {
            "https://$withoutQuery"
        }
    }

    fun buildLmnWalletAppLink(shareCode: String): String {
        return "homekeep://lmnwallet/${shareCode.trim()}"
    }

    fun buildLmnWalletWebLink(shareCode: String, gitHubPagesBaseUrl: String? = null): String {
        val normalizedBase = normalizeGitHubPagesBaseUrl(gitHubPagesBaseUrl)
        return if (normalizedBase.isNotBlank()) {
            "$normalizedBase/?lmnwallet=${shareCode.trim()}"
        } else {
            "https://gen-lang-client-0080616262.web.app/?lmnwallet=${shareCode.trim()}"
        }
    }

    fun extractLmnWalletShareCode(input: String?): String? {
        if (input.isNullOrBlank()) return null
        val trimmed = input.trim()

        val queryParamRegex = Regex("""[?&#](?:lmnwallet|wallet)=([A-Za-z0-9_-]{4,64})""", RegexOption.IGNORE_CASE)
        queryParamRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }

        val urlRegex = Regex("""(?:homekeep://lmnwallet/|https?://[^\s]+/lmnwallet/)([A-Za-z0-9_-]{4,64})""", RegexOption.IGNORE_CASE)
        urlRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }

        val codeLineRegex = Regex("""Wallet\s*Code\s*:\s*([A-Za-z0-9_-]{4,64})""", RegexOption.IGNORE_CASE)
        codeLineRegex.find(trimmed)?.groupValues?.getOrNull(1)?.let { return it }

        if (trimmed.matches(Regex("^[A-Za-z0-9_-]{4,64}$"))) {
            return trimmed
        }

        val lmnTokenRegex = Regex("""\b(LMN[A-Z0-9]{5,20})\b""", RegexOption.IGNORE_CASE)
        return lmnTokenRegex.find(trimmed)?.groupValues?.getOrNull(1)?.uppercase()
    }

    fun formatLmnWalletShareMessage(
        title: String,
        ownerName: String,
        partnerName: String,
        shareCode: String,
        gitHubPagesBaseUrl: String? = null
    ): String {
        val cleanBase = normalizeGitHubPagesBaseUrl(gitHubPagesBaseUrl)
        val pagesLink = if (cleanBase.isNotBlank()) {
            "$cleanBase/?lmnwallet=${shareCode.trim()}"
        } else {
            buildLmnWalletWebLink(shareCode)
        }
        return buildString {
            append("💑 *$title* ($ownerName & $partnerName)\n")
            append("Tap this public link to view & add/delete entries live:\n")
            append(pagesLink)
        }
    }

    fun shareLmnWalletAsInteractiveHtml(
        context: Context,
        wallet: com.example.data.model.LmnWallet,
        entries: List<com.example.data.model.LmnWalletEntry>,
        currentUid: String
    ) {
        try {
            val safeBase = wallet.title.replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').ifBlank { "LMN_Wallet" }.take(28)
            val cacheDir = java.io.File(context.cacheDir, "lmn_wallet").apply { mkdirs() }
            val htmlFile = java.io.File(cacheDir, "${safeBase}.html")

            fun esc(s: String): String = s
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")

            val sym = wallet.currencySymbol.ifBlank { "₹" }
            val amIOwner = currentUid == wallet.ownerId
            val myRole = if (amIOwner) com.example.data.model.LmnWalletEntry.ROLE_OWNER else com.example.data.model.LmnWalletEntry.ROLE_PARTNER
            val myName = if (amIOwner) wallet.ownerName else wallet.partnerName
            val otherName = if (amIOwner) wallet.partnerName else wallet.ownerName

            var ownerTotal = 0.0
            var partnerTotal = 0.0
            entries.forEach { entry ->
                if (entry.payerRole == com.example.data.model.LmnWalletEntry.ROLE_PARTNER) {
                    partnerTotal += entry.amount
                } else {
                    ownerTotal += entry.amount
                }
            }
            val fmt = java.text.DecimalFormat("#,##0.##")
            val netDiff = ownerTotal - partnerTotal
            val netText = when {
                kotlin.math.abs(netDiff) < 0.01 -> "All Settled ✓"
                netDiff > 0 -> "${wallet.ownerName} gave $sym${fmt.format(netDiff)} more"
                else -> "${wallet.partnerName} gave $sym${fmt.format(-netDiff)} more"
            }

            val intentLink = "intent://lmnwallet/${wallet.shareCode}#Intent;scheme=homekeep;package=${context.packageName};end"
            val appLink = buildLmnWalletAppLink(wallet.shareCode)
            val initialEntriesJson = entries.joinToString(",") { e ->
                val safeNote = e.note.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
                val safeId = e.id.replace("\\", "\\\\").replace("\"", "\\\"")
                """{"id":"$safeId","payerRole":"${e.payerRole}","amount":${e.amount},"note":"$safeNote","entryTimeMillis":${e.entryTimeMillis}}"""
            }

            val bubblesHtml = if (entries.isEmpty()) {
                "<p style='text-align:center;color:#64748B;padding:24px;'>No entries yet. Add your first entry below!</p>"
            } else {
                entries.joinToString("\n") { e ->
                    val isRight = e.payerRole == myRole
                    val who = if (e.payerRole == com.example.data.model.LmnWalletEntry.ROLE_OWNER) wallet.ownerName else wallet.partnerName
                    val dateStr = if (e.entryTimeMillis > 0L) {
                        java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(e.entryTimeMillis))
                    } else ""
                    val noteHtml = if (e.note.isNotBlank()) "<div class='note'>${esc(e.note)}</div>" else ""
                    """
                    <div class='row ${if (isRight) "right" else "left"}'>
                      <div class='bubble'>
                        <div class='who'>${esc(who)} Gave</div>
                        <div class='amt'>${esc(sym)}${fmt.format(e.amount)}</div>
                        $noteHtml
                        <div class='time'>${esc(dateStr)}</div>
                      </div>
                    </div>
                    """.trimIndent()
                }
            }

            val html = """
                <!DOCTYPE html>
                <html lang='en'>
                <head>
                  <meta charset='UTF-8' />
                  <meta name='viewport' content='width=device-width,initial-scale=1' />
                  <title>${esc(wallet.title)} • LMN Wallet</title>
                  <style>
                    *{box-sizing:border-box;margin:0;padding:0}
                    body{font-family:system-ui,-apple-system,sans-serif;background:#EFEAE2;color:#111B21;max-width:520px;margin:0 auto;min-height:100vh;display:flex;flex-direction:column}
                    header{background:#075E54;color:#fff;padding:12px 14px;display:flex;justify-content:space-between;align-items:center;gap:8px}
                    h1{font-size:16px;font-weight:800}
                    .sub{font-size:12px;opacity:.85;margin-top:2px}
                    .app-pill{background:#25D366;color:#052E16;padding:7px 11px;border-radius:999px;font-weight:800;font-size:11px;text-decoration:none;white-space:nowrap}
                    .card{background:#fff;margin:10px 12px 6px;border-radius:14px;padding:12px;box-shadow:0 2px 6px rgba(0,0,0,.07)}
                    .grid{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-bottom:8px}
                    .box{padding:8px 10px;border-radius:10px}
                    .b1{background:#ECFDF5}.b2{background:#EFF6FF}
                    .lbl{font-size:11px;color:#54656F;font-weight:600}.val{font-size:18px;font-weight:800}
                    .net{background:#F1F5F9;color:#075E54;text-align:center;font-weight:800;font-size:13px;padding:8px;border-radius:10px}
                    .stream{flex:1;padding:8px 12px 16px;display:flex;flex-direction:column;gap:8px}
                    .row{display:flex}.row.right{justify-content:flex-end}.row.left{justify-content:flex-start}
                    .bubble{max-width:82%;padding:9px 12px;border-radius:14px;box-shadow:0 1px 2px rgba(0,0,0,.08)}
                    .row.right .bubble{background:#D9FDD3;border-top-right-radius:4px}
                    .row.left .bubble{background:#fff;border-top-left-radius:4px}
                    .who{font-size:11px;font-weight:800;color:#128C7E}.row.left .who{color:#2563EB}
                    .amt{font-size:18px;font-weight:800;margin-top:2px}
                    .note{font-size:13px;margin-top:2px}
                    .meta{display:flex;justify-content:space-between;align-items:center;gap:10px;margin-top:4px;font-size:10px;color:#64748B}
                    .del{background:none;border:none;color:#DC2626;font-size:11px;font-weight:700;cursor:pointer}
                    .composer{background:#fff;padding:10px 12px;border-top:1px solid #CBD5E1;display:flex;flex-direction:column;gap:8px;position:sticky;bottom:0}
                    .inps{display:flex;gap:8px}
                    input{padding:10px;border-radius:10px;border:1px solid #CBD5E1;font-size:14px}
                    .btns{display:flex;gap:8px}
                    .b{flex:1;padding:10px;border-radius:10px;font-weight:700;font-size:13px;border:none;cursor:pointer}
                    .b-out{background:#fff;border:1px solid #CBD5E1;color:#075E54}
                    .b-go{background:#128C7E;color:#fff}
                  </style>
                </head>
                <body>
                  <header>
                    <div>
                      <h1>💑 ${esc(wallet.title)}</h1>
                      <div class='sub'>${esc(wallet.ownerName)} & ${esc(wallet.partnerName)}</div>
                    </div>
                    <a class='app-pill' href='${esc(intentLink)}' onclick="setTimeout(function(){window.location.href='${esc(appLink)}';},350);">Open App</a>
                  </header>
                  <div class='card'>
                    <div class='grid'>
                      <div class='box b1'><div class='lbl' id='lblMine'>I Gave (${esc(otherName)})</div><div class='val' id='valMine'>${esc(sym)}${fmt.format(partnerTotal)}</div></div>
                      <div class='box b2'><div class='lbl' id='lblOther'>${esc(wallet.ownerName)} Gave</div><div class='val' id='valOther'>${esc(sym)}${fmt.format(ownerTotal)}</div></div>
                    </div>
                    <div class='net' id='netTxt'>${esc(netText)}</div>
                  </div>
                  <div class='stream' id='stream'>$bubblesHtml</div>
                  <div class='composer'>
                    <div class='inps'>
                      <input id='amt' type='number' step='any' min='0' placeholder='Amount' style='width:38%;font-weight:700' />
                      <input id='note' type='text' placeholder='Note (optional)...' style='width:62%' />
                    </div>
                    <div class='btns'>
                      <button type='button' class='b b-out' onclick='addEntry(false)'>↓ ${esc(wallet.ownerName)} Gave</button>
                      <button type='button' class='b b-go' onclick='addEntry(true)'>I Gave →</button>
                    </div>
                  </div>
                  <script>
                    var DB_BASE='https://firestore.googleapis.com/v1/projects/gen-lang-client-0080616262/databases/ai-studio-android-homekeep-8502e84b-2339-4853-b108-eaf44e3bbe94/documents';
                    var WID='${esc(wallet.shareCode)}';
                    var OID='${esc(wallet.ownerId)}';
                    var ONAME='${esc(wallet.ownerName)}';
                    var PNAME='${esc(wallet.partnerName)}';
                    var SYM='${esc(sym)}';
                    var entries=[$initialEntriesJson];

                    function escHtml(s){return String(s||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');}
                    function fmtNum(n){return SYM+Math.abs(Number(n)||0).toLocaleString(undefined,{maximumFractionDigits:2});}
                    function render(){
                      var mine=0,other=0,html='';
                      entries.sort(function(a,b){return (a.entryTimeMillis||0)-(b.entryTimeMillis||0);});
                      entries.forEach(function(e){
                        var isMine=(e.payerRole==='PARTNER');
                        var amt=Number(e.amount)||0;
                        if(isMine)mine+=amt;else other+=amt;
                        var who=isMine?('I Gave ('+PNAME+')'):(ONAME+' Gave');
                        var dt=e.entryTimeMillis?new Date(e.entryTimeMillis).toLocaleString([],{month:'short',day:'numeric',hour:'2-digit',minute:'2-digit'}):'';
                        html+='<div class="row '+(isMine?'right':'left')+'"><div class="bubble">'
                          +'<div class="who">'+escHtml(who)+'</div>'
                          +'<div class="amt">'+escHtml(fmtNum(amt))+'</div>'
                          +(e.note?'<div class="note">'+escHtml(e.note)+'</div>':'')
                          +'<div class="meta"><span>'+escHtml(dt)+'</span>'
                          +(e.id?'<button class="del" onclick="delEntry(\''+escHtml(e.id)+'\')">Delete</button>':'')
                          +'</div></div></div>';
                      });
                      document.getElementById('stream').innerHTML=html||'<p style="text-align:center;color:#64748B;padding:24px;">No entries yet.</p>';
                      document.getElementById('valMine').textContent=fmtNum(mine);
                      document.getElementById('valOther').textContent=fmtNum(other);
                      var diff=mine-other;
                      document.getElementById('netTxt').textContent=Math.abs(diff)<0.01?'All Settled ✓':(diff>0?'You gave '+fmtNum(diff)+' more':ONAME+' gave '+fmtNum(-diff)+' more');
                    }
                    function parseDoc(d){
                      var f=d.fields||{};
                      var id=d.name.split('/').pop();
                      var amt=f.amount?(f.amount.doubleValue!==undefined?Number(f.amount.doubleValue):Number(f.amount.integerValue||0)):0;
                      return {
                        id:id,
                        payerRole:(f.payerRole&&f.payerRole.stringValue)||'OWNER',
                        amount:amt,
                        note:(f.note&&f.note.stringValue)||'',
                        entryTimeMillis:f.entryTimeMillis?Number(f.entryTimeMillis.integerValue||f.entryTimeMillis.doubleValue||0):0
                      };
                    }
                    function syncLive(){
                      fetch(DB_BASE+'/lmn_wallets/'+encodeURIComponent(WID)+'/entries?pageSize=200')
                        .then(function(r){return r.ok?r.json():null;})
                        .then(function(data){
                          if(data && Array.isArray(data.documents)){
                            entries=data.documents.map(parseDoc);
                            render();
                          }
                        }).catch(function(){});
                    }
                    function addEntry(asMe){
                      var amtEl=document.getElementById('amt'), noteEl=document.getElementById('note');
                      var amt=parseFloat(amtEl.value);
                      if(!amt||amt<=0){alert('Enter amount > 0');return;}
                      var role=asMe?'PARTNER':'OWNER';
                      var now=new Date().toISOString();
                      var body={fields:{
                        walletId:{stringValue:WID},
                        ownerId:{stringValue:OID},
                        createdByUid:{stringValue:'public_link'},
                        createdByName:{stringValue:asMe?PNAME:ONAME},
                        payerRole:{stringValue:role},
                        amount:{doubleValue:amt},
                        note:{stringValue:noteEl.value.trim()},
                        entryTimeMillis:{integerValue:String(Date.now())},
                        allowLinkView:{booleanValue:true},
                        createdAt:{timestampValue:now},
                        updatedAt:{timestampValue:now}
                      }};
                      fetch(DB_BASE+'/lmn_wallets/'+encodeURIComponent(WID)+'/entries',{
                        method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)
                      }).then(function(r){
                        if(!r.ok)throw new Error('HTTP '+r.status);
                        amtEl.value='';noteEl.value='';syncLive();
                      }).catch(function(err){alert('Could not save: '+err.message);});
                    }
                    function delEntry(id){
                      if(!confirm('Delete this entry?'))return;
                      fetch(DB_BASE+'/lmn_wallets/'+encodeURIComponent(WID)+'/entries/'+encodeURIComponent(id),{method:'DELETE'})
                        .then(function(r){if(r.ok)syncLive();});
                    }
                    syncLive();
                    setInterval(syncLive, 5000);
                  </script>
                </body>
                </html>
            """.trimIndent()

            htmlFile.writeText(html, Charsets.UTF_8)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                htmlFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "LMN Wallet: ${wallet.title}")
                putExtra(Intent.EXTRA_TEXT, "Open this file to view & add/delete entries in our LMN Wallet.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Send Live LMN Wallet").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not share LMN Wallet: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareTextViaWhatsApp(context: Context, message: String, chooserTitle: String = "Share via WhatsApp") {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(message)}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    `package` = "com.whatsapp"
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(shareIntent)
            } catch (_: Exception) {
                shareGeneric(context, message, chooserTitle)
            }
        }
    }
}

