package com.example.eventplanner

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class AllCategoriesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_categories)

        val loggedInUser = intent.getStringExtra("USER_NAME") ?: ""

        // Maps all 10 custom service boxes directly to click intent triggers
        setupClickRouting(R.id.boxPhotography, "Photography", loggedInUser)
        setupClickRouting(R.id.boxCatering, "Catering", loggedInUser)
        setupClickRouting(R.id.boxDecoration, "Decoration", loggedInUser)
        setupClickRouting(R.id.boxLighting, "Lighting", loggedInUser)
        setupClickRouting(R.id.boxVideography, "Videography", loggedInUser)
        setupClickRouting(R.id.boxEntertainment, "Entertainment", loggedInUser)
        setupClickRouting(R.id.boxDJMusic, "DJ / Music", loggedInUser)
        setupClickRouting(R.id.boxSoundSystem, "Sound System", loggedInUser)
        setupClickRouting(R.id.boxStageSetup, "Stage & Setup", loggedInUser)
        setupClickRouting(R.id.boxOtherServices, "Other Services", loggedInUser)
    }

    private fun setupClickRouting(viewId: Int, serviceName: String, username: String) {
        findViewById<LinearLayout>(viewId).setOnClickListener {
            val intent = Intent(this, BookingActivity::class.java).apply {
                putExtra("USER_NAME", username)
                putExtra("PRESELECTED_SERVICE", serviceName)
            }
            startActivity(intent)
        }
    }
}