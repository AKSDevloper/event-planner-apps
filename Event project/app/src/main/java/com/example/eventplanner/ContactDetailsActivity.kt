package com.example.eventplanner

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.FirebaseDatabase

class ContactDetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contact_details)

        // FIXED: Initializing elements using your exact layout XML resource IDs
        val etPhone = findViewById<EditText>(R.id.contactPhoneInput)
        val etEmail = findViewById<EditText>(R.id.contactEmailInput)
        val etAltPhone = findViewById<EditText>(R.id.contactAlternativeInput)
        val timeRadioGroup = findViewById<RadioGroup>(R.id.timePreferenceRadioGroup)
        val btnSubmit = findViewById<Button>(R.id.btnFinalBookingSubmit)

        // Establish the active live database reference target path
        val databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").getReference("bookings")

        btnSubmit.setOnClickListener {
            val phone = etPhone.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val altPhone = etAltPhone.text.toString().trim()

            // Basic validation check for empty inputs
            if (phone.isEmpty() || email.isEmpty()) {
                Toast.makeText(this, "Please fill in Phone and Email fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Read selected Consultation RadioButton text value dynamically
            val selectedTimeId = timeRadioGroup.checkedRadioButtonId
            val preferredContactTime = when (selectedTimeId) {
                R.id.rbMorning -> "Morning"
                R.id.rbAfternoon -> "Afternoon"
                R.id.rbEvening -> "Evening"
                else -> "Morning"
            }

            // Generate a secure unique push node string token identifier key
            val structuralBookingId = databaseReference.push().key ?: ""

            // Gather values passed from preceding event creation pages via Intents
            val username = intent.getStringExtra("USER_NAME") ?: "User"
            val eventName = intent.getStringExtra("EVENT_NAME") ?: "Event Order"
            val eventDate = intent.getStringExtra("EVENT_DATE") ?: "Not Set"
            val eventLocation = intent.getStringExtra("EVENT_LOCATION") ?: "Not Set"
            val guests = intent.getStringExtra("GUESTS") ?: "Not Set"
            val budget = intent.getStringExtra("BUDGET") ?: "Not Set"
            val notes = intent.getStringExtra("NOTES") ?: "No Notes"
            val services = intent.getStringArrayListExtra("SERVICES") ?: ArrayList()

            // Extract Theme Requirements Screen intents parameters
            val themePreference = intent.getStringExtra("THEME_PREFERENCE") ?: "Not Set"
            val colorPreference = intent.getStringExtra("COLOR_PREFERENCE") ?: "Not Set"
            val themeSpecialRequirements = intent.getStringExtra("THEME_NOTES") ?: "None"
            val inspirationImageUri = intent.getStringExtra("IMAGE_URI") ?: "None Provided"

            // Construct the consolidated data tree map payload
            val bookingPayload = HashMap<String, Any>().apply {
                put("bookingId", structuralBookingId)
                put("username", username)
                put("eventName", eventName)
                put("eventDate", eventDate)
                put("eventLocation", eventLocation)
                put("guests", guests)
                put("budgetRange", budget)
                put("initialNotes", notes)
                put("services", services)

                // Theme parameters segment values
                put("themePreference", themePreference)
                put("colorPreference", colorPreference)
                put("themeSpecialRequirements", themeSpecialRequirements)
                put("inspirationImageUri", inspirationImageUri)

                // Current layout data variables map
                put("clientPhone", phone)
                put("clientEmail", email)
                put("clientAlternativePhone", if (altPhone.isEmpty()) "None" else altPhone)
                put("preferredContactTime", preferredContactTime)

                // Admin/Vendor system management initializers
                put("allottedVendor", "Unassigned")
                put("status", "pending")
            }

            // Transmit entire layout bundle directly up to the Firebase console database node tree
            databaseReference.child(structuralBookingId).setValue(bookingPayload)
                .addOnSuccessListener {
                    Toast.makeText(this, "Booking request sent successfully to Admin! 🎉", Toast.LENGTH_LONG).show()

                    // Wipe forward navigation trail and direct back to core home activity cleanly
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener { exception ->
                    Toast.makeText(this, "Upload failed: ${exception.message}", Toast.LENGTH_LONG).show()
                }
        }
    }
}