package com.mineways.stats

import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.platform.ComposeView
import com.mineways.ui.MwReportScreen
import com.mineways.ui.MwTokens

/**
 * 创作足迹（年度报告）宿主页。
 *
 * 用 ComposeView 承载（与 MwHost / 玻璃导航栏同一条已验证的路子），
 * 不手动设 owner —— ComposeView 沿父链找宿主，避免 API 30 以下 ViewTreeLifecycleOwner 崩溃。
 * 云控总闸 report_on 由入口侧（MainActivity）把关，这里再拦一次防止深链绕过。
 */
class ReportActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!ReportFlags.on()) {
            finish()
            return
        }

        title = "创作足迹"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val activity = this
        val root = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        val compose = ComposeView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setContent {
                val spec = MwTokens.spec(activity)
                MwReportScreen(activity, spec)
            }
        }
        root.addView(compose)
        setContentView(root)
        com.mineways.ui.MwSecondaryPageShell.install(
                this,
                com.mineways.ui.MwSecondaryPageShell.Kind.DETAIL,
                "创作足迹",
                "本机创作活动汇总")
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
