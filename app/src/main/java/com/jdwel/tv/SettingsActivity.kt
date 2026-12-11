package com.jdwel.tv

import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val themeGroup = listOf(
            "dark"   to findViewById<Button>(R.id.btnThemeDark),
            "darker" to findViewById<Button>(R.id.btnThemeDarker),
            "system" to findViewById<Button>(R.id.btnThemeSystem)
        )
        themeGroup.forEach { (value, btn) ->
            btn.setOnClickListener {
                setExclusive(themeGroup.map { it.second }, btn)
                Prefs.setTheme(this, value)
            }
        }
        highlight(themeGroup.map { it.second },
            themeGroup.firstOrNull { it.first == Prefs.getTheme(this) }?.second)

        val textGroup = listOf(
            100 to findViewById<Button>(R.id.btnTextNormal),
            115 to findViewById<Button>(R.id.btnTextLarge),
            130 to findViewById<Button>(R.id.btnTextXLarge)
        )
        textGroup.forEach { (value, btn) ->
            btn.setOnClickListener {
                setExclusive(textGroup.map { it.second }, btn)
                Prefs.setTextZoom(this, value)
            }
        }
        highlight(textGroup.map { it.second },
            textGroup.firstOrNull { it.first == Prefs.getTextZoom(this) }?.second)

        val langGroup = listOf(
            "ar" to findViewById<Button>(R.id.btnLangAr),
            "en" to findViewById<Button>(R.id.btnLangEn)
        )
        langGroup.forEach { (value, btn) ->
            btn.setOnClickListener {
                setExclusive(langGroup.map { it.second }, btn)
                Prefs.setLang(this, value)
            }
        }
        highlight(langGroup.map { it.second },
            langGroup.firstOrNull { it.first == Prefs.getLang(this) }?.second)

        val adsBtn = findViewById<Button>(R.id.btnToggleAds)
        updateToggle(adsBtn, Prefs.getBlockAds(this))
        adsBtn.setOnClickListener {
            val v = !Prefs.getBlockAds(this)
            Prefs.setBlockAds(this, v)
            updateToggle(adsBtn, v)
        }

        val notifBtn = findViewById<Button>(R.id.btnToggleNotif)
        updateToggle(notifBtn, Prefs.getNotif(this))
        notifBtn.setOnClickListener {
            val v = !Prefs.getNotif(this)
            Prefs.setNotif(this, v)
            updateToggle(notifBtn, v)
        }

        val refreshGroup = listOf(
            0   to findViewById<Button>(R.id.btnRefreshOff),
            60  to findViewById<Button>(R.id.btnRefresh1m),
            300 to findViewById<Button>(R.id.btnRefresh5m)
        )
        refreshGroup.forEach { (value, btn) ->
            btn.setOnClickListener {
                setExclusive(refreshGroup.map { it.second }, btn)
                Prefs.setRefresh(this, value)
            }
        }
        highlight(refreshGroup.map { it.second },
            refreshGroup.firstOrNull { it.first == Prefs.getRefresh(this) }?.second)

        findViewById<Button>(R.id.btnReset).setOnClickListener {
            Prefs.resetAll(this)
            recreate()
        }

        findViewById<Button>(R.id.btnDone).setOnClickListener { finish() }
    }

    private fun setExclusive(all: List<View>, selected: View) {
        all.forEach { it.isSelected = (it == selected) }
    }

    private fun highlight(all: List<View>, selected: View?) {
        all.forEach { it.isSelected = (it == selected) }
    }

    private fun updateToggle(btn: Button, on: Boolean) {
        btn.isSelected = on
        btn.text = if (on) "● مفعّل" else "○ معطّل"
    }
}
