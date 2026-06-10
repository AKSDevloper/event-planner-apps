package com.example.eventplanner

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class ThemeRequirementsActivity : AppCompatActivity() {

    private var selectedImageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_theme_requirements)

        val themePreferenceSpinner = findViewById<Spinner>(R.id.themePreferenceSpinner)
        val colorRadioGroup = findViewById<RadioGroup>(R.id.colorRadioGroup)
        val inspirationPreviewImage = findViewById<ImageView>(R.id.inspirationPreviewImage)
        val btnChooseImage = findViewById<Button>(R.id.btnChooseImage)
        val themeSpecialRequirementsInput = findViewById<EditText>(R.id.themeSpecialRequirementsInput)
        val btnNextToContact = findViewById<Button>(R.id.btnFinalSubmit)

        // Force button text to read Next explicitly
        btnNextToContact.text = "Next"

        val themeOptions = arrayOf(
            "Royal / Traditional",
            "Minimalist Modern",
            "Vintage / Rustic",
            "Bollywood / Cinematic",
            "Neon Night / Party"
        )
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, themeOptions)
        themePreferenceSpinner.adapter = adapter

        val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                selectedImageUri = uri
                inspirationPreviewImage.setImageURI(uri)
            }
        }

        btnChooseImage.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        // Receive preceding multi-screen lifecycle tracking parameters
        val username = intent.getStringExtra("USER_NAME") ?: "User"
        val eventName = intent.getStringExtra("EVENT_NAME") ?: ""
        val eventDate = intent.getStringExtra("EVENT_DATE") ?: ""
        val eventLocation = intent.getStringExtra("EVENT_LOCATION") ?: ""
        val guests = intent.getStringExtra("GUESTS") ?: "Optional"
        val budget = intent.getStringExtra("BUDGET") ?: ""
        val notes = intent.getStringExtra("NOTES") ?: ""
        val services = intent.getStringArrayListExtra("SERVICES") ?: ArrayList()

        btnNextToContact.setOnClickListener {
            val selectedTheme = themePreferenceSpinner.selectedItem.toString()
            val extraRequirements = themeSpecialRequirementsInput.text.toString().trim()

            val selectedColorId = colorRadioGroup.checkedRadioButtonId
            val colorPreference = when (selectedColorId) {
                R.id.rbPink -> "Pink"
                R.id.rbGold -> "Gold"
                R.id.rbPurple -> "Purple"
                else -> "Red"
            }

            // Route forward straight into Contact Form processing screen
            val intent = Intent(this, ContactDetailsActivity::class.java).apply {
                putExtra("USER_NAME", username)
                putExtra("EVENT_NAME", eventName)
                putExtra("EVENT_DATE", eventDate)
                putExtra("EVENT_LOCATION", eventLocation)
                putExtra("GUESTS", guests)
                putExtra("BUDGET", budget)
                putExtra("NOTES", notes)
                putStringArrayListExtra("SERVICES", services)

                // Pass along Theme configurations
                putExtra("THEME_PREFERENCE", selectedTheme)
                putExtra("COLOR_PREFERENCE", colorPreference)
                putExtra("THEME_NOTES", if (extraRequirements.isEmpty()) "None Selected" else extraRequirements)
                putExtra("IMAGE_URI", selectedImageUri?.toString() ?: "None Provided")
            }
            startActivity(intent)
        }
    }
}