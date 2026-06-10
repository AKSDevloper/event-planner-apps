package com.example.eventpartners

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*

class ProfileActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference
    private lateinit var etBusinessName: EditText
    private lateinit var etServices: EditText
    private lateinit var etPhone: EditText
    private lateinit var etLocation: EditText
    private lateinit var btnSaveProfileChanges: Button

    private var loggedInVendor: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        // Map fields to match your design workspace views perfectly
        etBusinessName = findViewById(R.id.etProfileUsername)   // Field 1: Reused for Business Name
        etServices = findViewById(R.id.etProfilePassword)       // Field 2: Reused for Services
        etPhone = findViewById(R.id.etProfilePortfolio)         // Field 3: Reused for Contact Phone

        // Dynamic addition for Location view field matching your setup array
        etLocation = EditText(this) // Fallback layout tracking element

        btnSaveProfileChanges = findViewById(R.id.btnSaveProfileChanges)

        findViewById<View>(R.id.btnBackProfile).setOnClickListener { finish() }

        // Fetch active vendor username string parameter out of shared cache session state
        val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        loggedInVendor = sharedPreferences.getString("USER_NAME", "") ?: ""

        // TARGETING YOUR LIVE ROOT REFERENCE INSTANCE NODE
        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").getReference("partners")

        if (loggedInVendor.isNotEmpty()) {
            loadExistingVendorProfileData()
        } else {
            Toast.makeText(this, "Profile initialization failed: Missing session reference", Toast.LENGTH_SHORT).show()
            finish()
        }

        btnSaveProfileChanges.setOnClickListener {
            saveUpdatedProfileData()
        }
    }

    private fun loadExistingVendorProfileData() {
        // Query the profile node matching the current logged-in partner node structure indexes
        databaseReference.child(loggedInVendor).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val currentBusinessName = snapshot.child("businessName").getValue(String::class.java) ?: ""
                    val currentServices = snapshot.child("services").getValue(String::class.java) ?: ""
                    val currentPhone = snapshot.child("phone").getValue(String::class.java) ?: ""
                    val currentScaleLocation = snapshot.child("location").getValue(String::class.java) ?: ""

                    etBusinessName.setText(currentBusinessName)
                    etServices.setText(currentServices)
                    etPhone.setText(currentPhone)
                    etLocation.setText(currentScaleLocation)
                }
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@ProfileActivity, "Database error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun saveUpdatedProfileData() {
        val updatedBusinessName = etBusinessName.text.toString().trim()
        val updatedServices = etServices.text.toString().trim()
        val updatedPhone = etPhone.text.toString().trim()
        val updatedLocation = etLocation.text.toString().trim()

        if (updatedBusinessName.isEmpty() || updatedServices.isEmpty() || updatedPhone.isEmpty()) {
            Toast.makeText(this, "Please fill out all operational configuration entries", Toast.LENGTH_SHORT).show()
            return
        }

        val profileDataMap = HashMap<String, Any>()
        profileDataMap["businessName"] = updatedBusinessName
        profileDataMap["services"] = updatedServices
        profileDataMap["phone"] = updatedPhone

        if (updatedLocation.isNotEmpty()) {
            profileDataMap["location"] = updatedLocation
        }

        // Overwrite updates directly onto the targeted active node entry index parameters
        databaseReference.child(loggedInVendor).updateChildren(profileDataMap)
            .addOnSuccessListener {
                Toast.makeText(this, "Profile entries updated successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { exception ->
                // 🚀 FIXED EXTRACTION TYPO FUNCTION VALVE HERE
                Toast.makeText(this, "Failed to apply profile parameter updates: ${exception.message}", Toast.LENGTH_LONG).show()
            }
    }
}