package com.example.otpverification

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.example.otpverification.data.PharmacyRepository
import kotlinx.coroutines.launch

class AboutActivity : AppCompatActivity() {

    private val repository by lazy { PharmacyRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        val toolbar = findViewById<Toolbar>(R.id.aboutToolbar)
        val pharmacyNameText = findViewById<TextView>(R.id.aboutPharmacyNameText)

        toolbar.setNavigationOnClickListener { finish() }

        lifecycleScope.launch {
            pharmacyNameText.text = repository.getSettings().pharmacyName
        }
    }
}
