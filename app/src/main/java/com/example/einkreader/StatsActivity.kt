package com.example.einkreader

import android.os.Bundle
import com.example.einkreader.data.Library
import com.example.einkreader.data.Prefs
import com.example.einkreader.databinding.ActivityStatsBinding

class StatsActivity : BaseActivity() {
    private lateinit var b: ActivityStatsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.btnBack.setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        val pages = Prefs.pagesRead(this)
        val sec = Prefs.secondsRead(this)
        b.tvPages.text = pages.toString()
        b.tvTime.text = fmt(sec)
        b.tvSpeed.text = if (sec >= 60) "${pages * 3600 / sec} / hour" else "—"
        b.tvBooks.text = Library.all(this).size.toString()
    }

    private fun fmt(sec: Long): String {
        val h = sec / 3600
        val m = (sec % 3600) / 60
        return if (h > 0) "${h}h ${m}m" else if (m > 0) "${m}m" else "${sec}s"
    }
}
