package com.cloudphonemanager

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.net.URL

class MainActivity : Activity() {
    private lateinit var store: SecureAccountStore
    private var accounts = mutableListOf<CloudAccount>()
    private var page = 0
    private val pageCount = 20
    private lateinit var root: LinearLayout
    private lateinit var pageLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SecureAccountStore(this)
        accounts = store.load().toMutableList()
        render()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun text(value: String, size: Float = 15f, bold: Boolean = false): TextView =
        TextView(this@MainActivity).apply {
            text = value
            textSize = size
            setTextColor(0xFF182230.toInt())
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(4), dp(5), dp(4), dp(5))
        }

    private fun button(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            setTextColor(0xFFF4F7FC.toInt())
            backgroundTintList = null
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF263957.toInt())
                cornerRadius = dp(12).toFloat()
            }
            minHeight = dp(44)
            minimumHeight = dp(44)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            elevation = dp(2).toFloat()
            setOnClickListener { action() }
        }

    private fun render() {
        val bg = 0xFF0B1220.toInt()
        val surface = 0xFF151F31.toInt()
        val muted = 0xFF9AA9BE.toInt()
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(button("☰", { showAppMenu() }), LinearLayout.LayoutParams(dp(52), dp(48)))
        val heading = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        heading.addView(TextView(this@MainActivity).apply { text = "Cloud Phone Manager"; textSize = 21f; setTextColor(0xFFF4F7FC.toInt()); setTypeface(typeface, Typeface.BOLD) })
        heading.addView(TextView(this@MainActivity).apply { text = "QUẢN LÝ CLOUD PHONE"; textSize = 10f; setTextColor(muted) })
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(button("⋮", { showAppMenu() }))
        root.addView(header)
        val connected = accounts.count { it.padCode.isNotBlank() }
        val summary = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(surface)
        }
        summary.addView(statBlock("80", "Ô tài khoản"), LinearLayout.LayoutParams(0, -2, 1f))
        summary.addView(statBlock(accounts.size.toString(), "Đã lưu"), LinearLayout.LayoutParams(0, -2, 1f))
        summary.addView(statBlock(connected.toString(), "Có mã máy"), LinearLayout.LayoutParams(0, -2, 1f))
        val summaryParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14); bottomMargin = dp(12) }
        root.addView(summary, summaryParams)
        val pageBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        pageBar.addView(button("‹", { page = (page - 1).coerceAtLeast(0); render() }))
        pageLabel = TextView(this@MainActivity).apply { text = "Trang ${page + 1} / $pageCount"; textSize = 16f; setTextColor(0xFFF4F7FC.toInt()); gravity = Gravity.CENTER; setTypeface(typeface, Typeface.BOLD) }
        pageBar.addView(pageLabel, LinearLayout.LayoutParams(0, -2, 1f))
        pageBar.addView(button("›", { page = (page + 1).coerceAtMost(pageCount - 1); render() }))
        root.addView(pageBar)
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (slot in page * 4 until page * 4 + 4) {
            val account = accounts.firstOrNull { it.slot == slot }
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                setBackgroundColor(surface)
                elevation = dp(2).toFloat()
            }
            val titleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            titleRow.addView(TextView(this@MainActivity).apply { text = "THIẾT BỊ ${slot + 1}"; textSize = 12f; setTextColor(muted); setTypeface(typeface, Typeface.BOLD) }, LinearLayout.LayoutParams(0, -2, 1f))
            titleRow.addView(TextView(this@MainActivity).apply {
                text = if (account == null) "TRỐNG" else if (account.padCode.isNotBlank()) "ĐÃ LIÊN KẾT" else "ĐÃ LƯU"
                textSize = 10f; setTextColor(if (account == null) muted else 0xFF65D6A6.toInt())
            })
            card.addView(titleRow)
            if (account == null) {
                card.addView(TextView(this@MainActivity).apply { text = "Chưa thêm cloud phone"; textSize = 15f; setTextColor(0xFFE8EEF7.toInt()); setPadding(0, dp(10), 0, dp(8)) })
                card.addView(button("＋ Thêm thiết bị", { editAccount(slot, null) }))
            } else {
                card.addView(TextView(this@MainActivity).apply { text = account.username; textSize = 18f; setTextColor(0xFFF4F7FC.toInt()); setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(8), 0, dp(2)) })
                card.addView(TextView(this@MainActivity).apply { text = ProviderRegistry.byId(account.providerId).title + if (account.padCode.isNotBlank()) " • Mã máy đã lưu" else " • Chưa liên kết API"; textSize = 12f; setTextColor(muted) })
                val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                actions.addView(button("MỞ CLOUD", { openPortal(account) }), LinearLayout.LayoutParams(0, dp(48), 1f))
                actions.addView(button("SỬA", { editAccount(slot, account) }))
                actions.addView(button("⋯", {
                    AlertDialog.Builder(this@MainActivity).setItems(arrayOf("Mở cloud", "Sửa thiết bị", "Xóa thiết bị")) { _, which ->
                        when (which) { 0 -> openPortal(account); 1 -> editAccount(slot, account); 2 -> deleteAccount(account) }
                    }.show()
                }))
                card.addView(actions)
            }
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8); bottomMargin = dp(8) })
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this@MainActivity).apply { text = "VMOS  •  VSPHONE  •  UGPHONE  •  OTHER"; textSize = 10f; gravity = Gravity.CENTER; setTextColor(muted); setPadding(0, dp(10), 0, dp(2)) })
        setContentView(root)
    }

    private fun statBlock(value: String, label: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(TextView(this@MainActivity).apply { text = value; textSize = 22f; setTextColor(0xFF83AFFF.toInt()); setTypeface(typeface, Typeface.BOLD) })
        addView(TextView(this@MainActivity).apply { text = label; textSize = 10f; setTextColor(0xFF9AA9BE.toInt()) })
    }

    private fun showAppMenu() {
        val items = arrayOf(
            "Tổng quan / thiết bị",
            "Cài APK vào cloud phone",
            "Nhóm đồng bộ theo nhà cung cấp",
            "Cấu hình API VMOS",
            "Lấy danh sách thiết bị VMOS",
            "Cấu hình API VSPhone",
            "Lấy danh sách thiết bị VSPhone",
            "Điều khiển / đồng bộ VMOS",
            "Điều khiển / đồng bộ VSPhone"
        )
        AlertDialog.Builder(this).setTitle("☰  MENU QUẢN LÝ").setItems(items) { _, which ->
            when (which) {
                0 -> render()
                1 -> installHelp()
                2 -> syncSettings()
                3 -> apiSettings()
                4 -> importVmosDevices()
                5 -> vsphoneApiSettings()
                6 -> importVsphoneDevices()
                7 -> vmosTouchControl()
                8 -> vsphoneTouchControl()
            }
        }.setNegativeButton("Đóng", null).show()
    }
    private fun editAccount(slot: Int, existing: CloudAccount?) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val provider = Spinner(this)
        val providerNames = ProviderRegistry.all.map { it.title }
        provider.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, providerNames)
        provider.setSelection(ProviderRegistry.all.indexOfFirst { it.id == existing?.providerId }.coerceAtLeast(0))
        val user = EditText(this).apply { hint = "Tài khoản / email"; setText(existing?.username ?: "") }
        val pass = EditText(this).apply {
            hint = "Mật khẩu"
            inputType = 0x00000081
            setText(existing?.password ?: "")
        }
        val portal = EditText(this).apply { hint = "Website riêng (nếu chọn Other)"; setText(existing?.customPortal ?: "") }
        val padCode = EditText(this).apply { hint = "padCode / mã thiết bị cloud phone (nếu có)"; setText(existing?.padCode ?: "") }
        layout.addView(text("Nhà cung cấp"))
        layout.addView(provider)
        layout.addView(user)
        layout.addView(pass)
        layout.addView(portal)
        layout.addView(padCode)
        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Thêm tài khoản • ô ${slot + 1}" else "Sửa tài khoản • ô ${slot + 1}")
            .setView(layout)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val username = user.text.toString().trim()
                        val password = pass.text.toString()
                        val selected = ProviderRegistry.all[provider.selectedItemPosition]
                        if (username.isBlank() || (password.isBlank() && !(selected.id in listOf("vmos", "vsphone") && padCode.text.toString().isNotBlank()))) {
                            Toast.makeText(this, "Nhập tên tài khoản; mật khẩu có thể bỏ trống nếu dùng VMOS padCode/API", Toast.LENGTH_LONG).show()
                            return@setOnClickListener
                        }
                        val newAccount = CloudAccount(
                            id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                            slot = slot,
                            providerId = selected.id,
                            username = username,
                            password = password,
                            customPortal = portal.text.toString().trim(),
                            padCode = padCode.text.toString().trim()
                        )
                        accounts.removeAll { it.slot == slot }
                        accounts.add(newAccount)
                        persist()
                        dialog.dismiss()
                        render()
                    }
                }
                dialog.show()
            }
    }

    private fun deleteAccount(account: CloudAccount) {
        AlertDialog.Builder(this).setTitle("Xóa tài khoản?")
            .setMessage("Xóa dữ liệu đã lưu ở ô ${account.slot + 1}?")
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xóa") { _, _ ->
                accounts.removeAll { it.id == account.id }
                persist()
                render()
            }.show()
    }

    private fun persist() {
        store.save(accounts)
        Toast.makeText(this, "Đã lưu an toàn trên thiết bị", Toast.LENGTH_SHORT).show()
    }

    private fun openPortal(account: CloudAccount) {
        if (account.providerId == "vsphone" && account.padCode.isNotBlank() && ApiCredentialStore(this).load("vsphone") != null) {
            val prefs = SyncPreferences(this)
            val group = accounts.filter { it.providerId == "vsphone" && it.padCode.isNotBlank() }
            val masterId = prefs.master("vsphone")
            val ordered = if (prefs.enabled("vsphone")) group.sortedBy { if (it.id == masterId) 0 else 1 }
                else listOf(account)
            val padCodes = ordered.map { it.padCode }.distinct()
            withVsphoneApi { api ->
                val token = if (prefs.enabled("vsphone") && padCodes.size > 1) api.getSdkToken()
                    else api.getSdkToken(account.padCode)
                runOnUiThread {
                    startActivity(Intent(this, VmosViewerActivity::class.java)
                        .putExtra("sdk_token", token)
                        .putExtra("pad_code", padCodes.first())
                        .putExtra("provider_label", "VSPhone")
                        .putStringArrayListExtra("pad_codes", ArrayList(padCodes)))
                }
            }
            return
        }
        if (account.providerId == "vmos" && account.padCode.isNotBlank() && ApiCredentialStore(this).load() != null) {
            val prefs = SyncPreferences(this)
            val group = accounts.filter { it.providerId == "vmos" && it.padCode.isNotBlank() }
            val masterId = prefs.master("vmos")
            val ordered = if (prefs.enabled("vmos")) {
                group.sortedBy { if (it.id == masterId) 0 else 1 }
            } else listOf(account)
            val padCodes = ordered.map { it.padCode }.distinct()
            withVmosApi { api ->
                val token = if (prefs.enabled("vmos") && padCodes.size > 1) api.getSessionToken()
                    else api.getSdkToken(account.padCode)
                runOnUiThread {
                    startActivity(Intent(this, VmosViewerActivity::class.java)
                        .putExtra("sdk_token", token)
                        .putExtra("pad_code", padCodes.first())
                        .putExtra("provider_label", "VMOS")
                        .putStringArrayListExtra("pad_codes", ArrayList(padCodes)))
                }
            }
            return
        }
        val info = ProviderRegistry.byId(account.providerId)
        val target = if (account.providerId == "other") account.customPortal else info.portal.orEmpty()
        if (target.isBlank()) {
            Toast.makeText(this, "Chưa có website cho nhà cung cấp này", Toast.LENGTH_LONG).show()
            return
        }
        try {
            val uri = Uri.parse(target)
            if (uri.scheme != "https") throw IllegalArgumentException()
            startActivity(Intent(this, CloudPortalActivity::class.java).putExtra("portal_url", uri.toString()))
        } catch (_: Exception) {
            Toast.makeText(this, "Địa chỉ website không hợp lệ (cần HTTPS)", Toast.LENGTH_LONG).show()
        }
    }

    private fun withVsphoneApi(action: (VsphoneApiClient) -> Unit) {
        val credentials = ApiCredentialStore(this).load("vsphone")
        if (credentials == null) {
            Toast.makeText(this, "Cần cấu hình AK/SK VSPhone trước", Toast.LENGTH_LONG).show()
            vsphoneApiSettings()
            return
        }
        Thread {
            try { action(VsphoneApiClient(credentials)) }
            catch (error: Exception) {
                runOnUiThread { Toast.makeText(this, "VSPhone API: ${error.message ?: "lỗi kết nối"}", Toast.LENGTH_LONG).show() }
            }
        }.start()
    }

    private fun vsphoneApiSettings() {
        val current = ApiCredentialStore(this).load("vsphone")
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), dp(8)) }
        val ak = EditText(this).apply { hint = "VSPhone AccessKeyID (AK)"; setText(current?.accessKey ?: "") }
        val sk = EditText(this).apply { hint = "VSPhone SecretAccessKey (SK)"; inputType = 0x00000081; setText(current?.secretKey ?: "") }
        panel.addView(text("Lấy AK/SK trong VSPhone → Developer → API."))
        panel.addView(ak); panel.addView(sk)
        panel.addView(text("Khóa được mã hóa bằng Android Keystore. Tài liệu hãng khuyên không nhúng SK trong ứng dụng client; dùng khóa riêng, ít quyền và proxy server cho môi trường production."))
        AlertDialog.Builder(this).setTitle("Kết nối VSPhone OpenAPI").setView(panel)
            .setNegativeButton("Đóng", null).setNeutralButton("Xóa khóa", null).setPositiveButton("Lưu", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                        ApiCredentialStore(this).clear("vsphone"); ak.setText(""); sk.setText("")
                    }
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val access = ak.text.toString().trim()
                        val secret = sk.text.toString().trim()
                        if (access.isBlank() || secret.isBlank()) {
                            Toast.makeText(this, "Nhập đủ AK và SK", Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }
                        ApiCredentialStore(this).save(ApiCredentials(access, secret), "vsphone")
                        dialog.dismiss()
                        Toast.makeText(this, "Đã lưu khóa API VSPhone mã hóa", Toast.LENGTH_LONG).show()
                    }
                }
                dialog.show()
            }
    }

    private fun importVsphoneDevices() {
        withVsphoneApi { api ->
            val devices = api.listDevices()
            runOnUiThread {
                if (devices.isEmpty()) {
                    Toast.makeText(this, "VSPhone API không trả về thiết bị nào", Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                val labels = devices.map { "${it.name} • ${it.padCode} • trạng thái ${it.status}" }.toTypedArray()
                AlertDialog.Builder(this).setTitle("Chọn thiết bị VSPhone").setItems(labels) { _, index ->
                    val device = devices[index]
                    val slots = (0 until 80).map { slot ->
                        val existing = accounts.firstOrNull { it.slot == slot }
                        if (existing == null) "Ô ${slot + 1} • trống"
                        else "Ô ${slot + 1} • ${ProviderRegistry.byId(existing.providerId).title} • ${existing.username}"
                    }.toTypedArray()
                    AlertDialog.Builder(this).setTitle("Gán ${device.name} vào ô nào?").setItems(slots) { _, slot ->
                        val existing = accounts.firstOrNull { it.slot == slot }
                        val updated = if (existing == null) CloudAccount(slot = slot, providerId = "vsphone", username = device.name, password = "", padCode = device.padCode)
                            else existing.copy(padCode = device.padCode, providerId = "vsphone")
                        accounts.removeAll { it.slot == slot }; accounts.add(updated); persist(); render()
                    }.show()
                }.setNegativeButton("Hủy", null).show()
            }
        }
    }

    private fun vsphoneTouchControl() {
        val members = accounts.filter { it.providerId == "vsphone" && it.padCode.isNotBlank() }.sortedBy { it.slot }
        if (members.isEmpty()) {
            Toast.makeText(this, "Nhập padCode VSPhone hoặc đồng bộ danh sách thiết bị trước", Toast.LENGTH_LONG).show()
            return
        }
        val prefs = SyncPreferences(this)
        val savedMaster = prefs.master("vsphone")
        val master = members.firstOrNull { it.id == savedMaster } ?: members.first()
        val targets = if (prefs.enabled("vsphone")) members else listOf(master)
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), dp(8)) }
        val x = EditText(this).apply { hint = "X"; inputType = 2; setText("540") }
        val y = EditText(this).apply { hint = "Y"; inputType = 2; setText("960") }
        val width = EditText(this).apply { hint = "Chiều rộng"; inputType = 2; setText("1080") }
        val height = EditText(this).apply { hint = "Chiều cao"; inputType = 2; setText("1920") }
        panel.addView(text("Master ô ${master.slot + 1} • ${targets.size} thiết bị VSPhone cùng nhóm"))
        panel.addView(x); panel.addView(y); panel.addView(width); panel.addView(height)
        val textInput = EditText(this).apply { hint = "Nội dung cần gõ trên cloud phone" }
        panel.addView(textInput)
        panel.addView(button("Gõ nội dung tới nhóm VSPhone", {
            val value = textInput.text.toString()
            if (value.isBlank()) Toast.makeText(this, "Nhập nội dung trước", Toast.LENGTH_SHORT).show()
            else withVsphoneApi { api ->
                api.inputText(targets.map { it.padCode }, value)
                runOnUiThread { Toast.makeText(this, "Đã gửi nội dung tới ${targets.size} máy VSPhone", Toast.LENGTH_LONG).show() }
            }
        }))
        panel.addView(button("Vuốt xuống nhóm VSPhone", {
            val w = width.text.toString().toIntOrNull() ?: 1080
            val h = height.text.toString().toIntOrNull() ?: 1920
            val px = x.text.toString().toIntOrNull() ?: 0
            val py = y.text.toString().toIntOrNull() ?: 0
            if (w !in 1..10000 || h !in 1..10000 || px !in 0 until w || py !in 0 until h) {
                Toast.makeText(this, "Tọa độ hoặc kích thước không hợp lệ", Toast.LENGTH_SHORT).show()
            } else {
                val endY = (py + h / 3).coerceAtMost(h - 1)
                val positions = org.json.JSONArray()
                    .put(org.json.JSONObject().put("actionType", 0).put("x", px).put("y", py).put("nextPositionWaitTime", 20))
                    .put(org.json.JSONObject().put("actionType", 2).put("x", px).put("y", endY).put("nextPositionWaitTime", 80))
                    .put(org.json.JSONObject().put("actionType", 1).put("x", px).put("y", endY))
                withVsphoneApi { api ->
                    api.simulateTouch(targets.map { it.padCode }, w, h, positions)
                    runOnUiThread { Toast.makeText(this, "Đã gửi vuốt tới ${targets.size} máy VSPhone", Toast.LENGTH_LONG).show() }
                }
            }
        }))
        AlertDialog.Builder(this).setTitle("Điều khiển VSPhone").setView(panel)
            .setNegativeButton("Đóng", null).setPositiveButton("Chạm") { _, _ ->
                val w = width.text.toString().toIntOrNull() ?: 1080
                val h = height.text.toString().toIntOrNull() ?: 1920
                val px = x.text.toString().toIntOrNull() ?: 0
                val py = y.text.toString().toIntOrNull() ?: 0
                if (w !in 1..10000 || h !in 1..10000 || px !in 0 until w || py !in 0 until h) {
                    Toast.makeText(this, "Tọa độ hoặc kích thước không hợp lệ", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val positions = org.json.JSONArray()
                    .put(org.json.JSONObject().put("actionType", 0).put("x", px).put("y", py).put("nextPositionWaitTime", 20))
                    .put(org.json.JSONObject().put("actionType", 1).put("x", px).put("y", py))
                withVsphoneApi { api ->
                    api.simulateTouch(targets.map { it.padCode }, w, h, positions)
                    runOnUiThread { Toast.makeText(this, "Đã gửi chạm tới ${targets.size} máy VSPhone", Toast.LENGTH_LONG).show() }
                }
            }.show()
    }

    private fun importVmosDevices() {
        withVmosApi { api ->
            val devices = api.listDevices()
            runOnUiThread {
                if (devices.isEmpty()) {
                    Toast.makeText(this, "VMOS API không trả về thiết bị nào", Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                val labels = devices.map { "${it.name} • ${it.padCode} • trạng thái ${it.status}" }.toTypedArray()
                AlertDialog.Builder(this).setTitle("Chọn thiết bị VMOS")
                    .setItems(labels) { _, selectedIndex ->
                        val device = devices[selectedIndex]
                        val slots = (0 until 80).map { slot ->
                            val existing = accounts.firstOrNull { it.slot == slot }
                            if (existing == null) "Ô ${slot + 1} • trống"
                            else "Ô ${slot + 1} • ${ProviderRegistry.byId(existing.providerId).title} • ${existing.username}"
                        }.toTypedArray()
                        AlertDialog.Builder(this).setTitle("Gán ${device.name} vào ô nào?")
                            .setItems(slots) { _, slot ->
                                val existing = accounts.firstOrNull { it.slot == slot }
                                val updated = if (existing == null) {
                                    CloudAccount(slot = slot, providerId = "vmos", username = device.name, password = "", padCode = device.padCode)
                                } else existing.copy(padCode = device.padCode, providerId = "vmos")
                                accounts.removeAll { it.slot == slot }
                                accounts.add(updated)
                                persist()
                                render()
                            }.show()
                    }.setNegativeButton("Hủy", null).show()
            }
        }
    }

    private fun apiSettings() {
        val current = ApiCredentialStore(this).load()
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val ak = EditText(this).apply { hint = "VMOS AccessKeyID (AK)"; setText(current?.accessKey ?: "") }
        val sk = EditText(this).apply { hint = "VMOS SecretAccessKey (SK)"; inputType = 0x00000081; setText(current?.secretKey ?: "") }
        panel.addView(text("Lấy AK/SK trong VMOS Cloud Console → Developer → API."))
        panel.addView(ak)
        panel.addView(sk)
        panel.addView(text("Cảnh báo bảo mật: tài liệu VMOS khuyên không nhúng SK vào ứng dụng client. Khóa được mã hóa bằng Android Keystore nhưng vẫn có thể lộ khi thiết bị/root bị xâm nhập. Chỉ dùng khóa API riêng, ít quyền; môi trường production nên dùng proxy ký request ở server."))
        AlertDialog.Builder(this).setTitle("Kết nối VMOS OpenAPI")
            .setView(panel)
            .setNegativeButton("Đóng", null)
            .setNeutralButton("Xóa khóa", null)
            .setPositiveButton("Lưu", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                        ApiCredentialStore(this).clear()
                        ak.setText("")
                        sk.setText("")
                        Toast.makeText(this, "Đã xóa khóa API đã lưu", Toast.LENGTH_SHORT).show()
                    }
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val access = ak.text.toString().trim()
                        val secret = sk.text.toString().trim()
                        if (access.isBlank() || secret.isBlank()) {
                            Toast.makeText(this, "Nhập đủ AK và SK", Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }
                        ApiCredentialStore(this).save(ApiCredentials(access, secret))
                        dialog.dismiss()
                        Toast.makeText(this, "Đã lưu khóa API VMOS mã hóa", Toast.LENGTH_LONG).show()
                    }
                }
                dialog.show()
            }
    }

    private fun withVmosApi(action: (VmosApiClient) -> Unit) {
        val credentials = ApiCredentialStore(this).load()
        if (credentials == null) {
            Toast.makeText(this, "Cần cấu hình AK/SK VMOS trước", Toast.LENGTH_LONG).show()
            apiSettings()
            return
        }
        Thread {
            try {
                action(VmosApiClient(credentials))
            } catch (error: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "VMOS API: ${error.message ?: "lỗi kết nối"}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun vmosTouchControl() {
        val members = accounts.filter { it.providerId == "vmos" && it.padCode.isNotBlank() }.sortedBy { it.slot }
        if (members.isEmpty()) {
            Toast.makeText(this, "Thêm tài khoản VMOS và nhập padCode trong phần Sửa ô trước", Toast.LENGTH_LONG).show()
            return
        }
        val prefs = SyncPreferences(this)
        val savedMaster = prefs.master("vmos")
        val master = members.firstOrNull { it.id == savedMaster } ?: members.first()
        val targets = if (prefs.enabled("vmos")) {
            members.filter { it.id != master.id }.plus(master)
        } else listOf(master)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val x = EditText(this).apply { hint = "X (0–1079)"; inputType = 2; setText("540") }
        val y = EditText(this).apply { hint = "Y (0–1919)"; inputType = 2; setText("960") }
        val width = EditText(this).apply { hint = "Chiều rộng thiết bị"; inputType = 2; setText("1080") }
        val height = EditText(this).apply { hint = "Chiều cao thiết bị"; inputType = 2; setText("1920") }
        panel.addView(text("Master: ô ${master.slot + 1}. Đích: ${targets.size} máy VMOS cùng nhóm."))
        panel.addView(x); panel.addView(y); panel.addView(width); panel.addView(height)
        val textInput = EditText(this).apply { hint = "Nội dung cần gõ trên cloud phone" }
        panel.addView(textInput)
        panel.addView(button("Gõ nội dung tới nhóm VMOS", {
            val value = textInput.text.toString()
            if (value.isBlank()) Toast.makeText(this, "Nhập nội dung trước", Toast.LENGTH_SHORT).show()
            else withVmosApi { api ->
                api.inputText(targets.map { it.padCode }, value)
                runOnUiThread { Toast.makeText(this, "Đã gửi nội dung tới ${targets.size} máy VMOS", Toast.LENGTH_LONG).show() }
            }
        }))
        val dialog = AlertDialog.Builder(this).setTitle("Điều khiển VMOS")
            .setView(panel).setNegativeButton("Đóng", null).setPositiveButton("Chạm", null)
            .setNeutralButton("Vuốt xuống", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                sendVmosTouch(targets, width, height, x.text.toString(), y.text.toString(), false)
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                sendVmosTouch(targets, width, height, x.text.toString(), y.text.toString(), true)
            }
        }
        dialog.show()
    }

    private fun sendVmosTouch(
        targets: List<CloudAccount>, widthField: EditText, heightField: EditText,
        xField: String, yField: String, swipe: Boolean
    ) {
        val w = widthField.text.toString().toIntOrNull() ?: 1080
        val h = heightField.text.toString().toIntOrNull() ?: 1920
        val x = xField.toIntOrNull() ?: 0
        val y = yField.toIntOrNull() ?: 0
        if (w !in 1..10000 || h !in 1..10000 || x !in 0 until w || y !in 0 until h) {
            Toast.makeText(this, "Tọa độ hoặc kích thước không hợp lệ", Toast.LENGTH_SHORT).show()
            return
        }
        val positions = org.json.JSONArray()
        if (swipe) {
            positions.put(org.json.JSONObject().put("actionType", 0).put("x", x).put("y", y).put("nextPositionWaitTime", 20))
            positions.put(org.json.JSONObject().put("actionType", 2).put("x", x).put("y", (y + h / 3).coerceAtMost(h - 1)).put("nextPositionWaitTime", 80))
            positions.put(org.json.JSONObject().put("actionType", 1).put("x", x).put("y", (y + h / 3).coerceAtMost(h - 1)))
        } else {
            positions.put(org.json.JSONObject().put("actionType", 0).put("x", x).put("y", y).put("nextPositionWaitTime", 20))
            positions.put(org.json.JSONObject().put("actionType", 1).put("x", x).put("y", y))
        }
        withVmosApi { api ->
            api.simulateTouch(targets.map { it.padCode }, w, h, positions)
            runOnUiThread {
                Toast.makeText(this, "Đã gửi thao tác ${if (swipe) "vuốt" else "chạm"} tới ${targets.size} máy VMOS", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun installHelp() {
        if (accounts.isEmpty()) {
            Toast.makeText(this, "Thêm tài khoản cloud phone trước", Toast.LENGTH_SHORT).show()
            return
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val target = Spinner(this)
        target.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            accounts.sortedBy { it.slot }.map { "Ô ${it.slot + 1} • ${ProviderRegistry.byId(it.providerId).title} • ${it.username}" }
        )
        val url = EditText(this).apply { hint = "https://.../application.apk" }
        panel.addView(text("Thiết bị đích"))
        panel.addView(target)
        panel.addView(url)
        panel.addView(button("Cài trực tiếp qua VSPhone API", {
            val selected = accounts.sortedBy { it.slot }.getOrNull(target.selectedItemPosition)
            val link = url.text.toString().trim()
            if (selected == null || selected.providerId != "vsphone" || selected.padCode.isBlank()) {
                Toast.makeText(this, "Chọn tài khoản VSPhone có padCode", Toast.LENGTH_LONG).show()
            } else {
                val packageField = EditText(this).apply { hint = "Tên gói, ví dụ com.example.app" }
                AlertDialog.Builder(this).setTitle("Tên gói APK").setView(packageField)
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Cài") { _, _ ->
                        withVsphoneApi { api ->
                            api.installApk(listOf(selected.padCode), link, packageField.text.toString().trim())
                            runOnUiThread { Toast.makeText(this, "VSPhone đã nhận lệnh cài APK cho ô ${selected.slot + 1}", Toast.LENGTH_LONG).show() }
                        }
                    }.show()
            }
        }))
        panel.addView(button("Cài trực tiếp qua VMOS API", {
            val selected = accounts.sortedBy { it.slot }.getOrNull(target.selectedItemPosition)
            val link = url.text.toString().trim()
            if (selected == null || selected.providerId != "vmos" || selected.padCode.isBlank()) {
                Toast.makeText(this, "Chọn tài khoản VMOS có padCode", Toast.LENGTH_LONG).show()
            } else {
                val packageField = EditText(this).apply { hint = "Tên gói, ví dụ com.example.app" }
                AlertDialog.Builder(this).setTitle("Tên gói APK").setView(packageField)
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Cài") { _, _ ->
                        withVmosApi { api ->
                            api.installApk(listOf(selected.padCode), link, packageField.text.toString().trim())
                            runOnUiThread { Toast.makeText(this, "VMOS đã nhận lệnh cài APK cho ô ${selected.slot + 1}", Toast.LENGTH_LONG).show() }
                        }
                    }.show()
            }
        }))
        AlertDialog.Builder(this).setTitle("Gửi link APK")
            .setMessage("Chọn cloud phone và nhập link HTTPS trực tiếp tới file APK. Link được sao chép để bạn dán vào trình duyệt/công cụ cài đặt bên trong cloud phone. Chưa có API cài từ xa thống nhất giữa các hãng.")
            .setView(panel)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Sao chép link") { _, _ ->
                val value = url.text.toString().trim()
                try {
                    val parsed = URL(value)
                    require(parsed.protocol == "https")
                    val selected = accounts.sortedBy { it.slot }[target.selectedItemPosition]
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("APK URL", value))
                    Toast.makeText(this, "Đã sao chép link cho ô ${selected.slot + 1}. Mở cloud phone để cài.", Toast.LENGTH_LONG).show()
                } catch (_: Exception) {
                    Toast.makeText(this, "Link không hợp lệ; cần URL HTTPS trực tiếp", Toast.LENGTH_LONG).show()
                }
            }.show()
    }

    private fun syncSettings() {
        val provider = ProviderRegistry.all
        val providerSpinner = Spinner(this)
        providerSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, provider.map { it.title })
        val enabled = CheckBox(this).apply {
            text = "Bật nhóm đồng bộ"
            isChecked = SyncPreferences(this@MainActivity).enabled(provider.first().id)
        }
        providerSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                enabled.isChecked = SyncPreferences(this@MainActivity).enabled(provider[position].id)
            }
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
            addView(text("Chọn nhà cung cấp"))
            addView(providerSpinner)
            addView(enabled)
            addView(text("Chọn một tài khoản làm master. VMOS và VSPhone dùng H5 group-control; mỗi nhóm chỉ gồm thiết bị cùng hãng. UGPhone dùng group-control trong ứng dụng chính hãng."))
        }
        AlertDialog.Builder(this).setTitle("Nhóm đồng bộ theo hãng")
            .setView(panel)
            .setNegativeButton("Đóng", null)
            .setPositiveButton("Chọn master") { _, _ ->
                val selectedProvider = provider[providerSpinner.selectedItemPosition]
                val members = accounts.filter { it.providerId == selectedProvider.id }
                if (members.isEmpty()) {
                    Toast.makeText(this, "Chưa có tài khoản thuộc nhóm này", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val savedMaster = SyncPreferences(this).master(selectedProvider.id)
                val labels = members.map { "Ô ${it.slot + 1}: ${it.username}" }.toTypedArray()
                var masterIndex = members.indexOfFirst { it.id == savedMaster }.coerceAtLeast(0)
                AlertDialog.Builder(this).setTitle("Master • ${selectedProvider.title}")
                    .setSingleChoiceItems(labels, masterIndex) { _, which -> masterIndex = which }
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Lưu") { _, _ ->
                        SyncPreferences(this).save(selectedProvider.id, members[masterIndex].id, enabled.isChecked)
                        val status = if (enabled.isChecked) "đã bật cấu hình" else "đã lưu master, đang tắt"
                        Toast.makeText(this, "Nhóm ${selectedProvider.title}: $status", Toast.LENGTH_LONG).show()
                    }.show()
            }.show()
    }
}