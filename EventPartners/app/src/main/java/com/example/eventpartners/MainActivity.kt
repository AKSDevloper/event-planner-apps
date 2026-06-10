package com.example.eventpartners

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.firebase.database.*
import java.util.HashMap

class MainActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference
    private lateinit var vendorOrdersContainer: LinearLayout
    private lateinit var txtVendorHeaderName: TextView
    private lateinit var txtVendorCardTitle: TextView
    private var loggedInVendor: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // FIXED SHARED PREFERENCES KEY: Reverted to your original file name to stop login errors
        val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        loggedInVendor = intent.getStringExtra("USER_NAME") ?: sharedPreferences.getString("USER_NAME", "") ?: ""

        Toast.makeText(this, "Logged in as Vendor: '$loggedInVendor'", Toast.LENGTH_LONG).show()

        vendorOrdersContainer = findViewById(R.id.vendorOrdersContainer)
        txtVendorHeaderName = findViewById(R.id.txtVendorHeaderName)
        txtVendorCardTitle = findViewById(R.id.txtVendorCardTitle)
        val layoutEditProfile = findViewById<LinearLayout>(R.id.layoutEditProfile)

        if (loggedInVendor.isNotEmpty()) {
            txtVendorHeaderName.text = loggedInVendor
            txtVendorCardTitle.text = loggedInVendor
        }

        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").reference

        layoutEditProfile.setOnClickListener {
            val editor = sharedPreferences.edit()
            editor.putBoolean("IS_LOGGED_IN", false)
            editor.putString("USER_NAME", "")
            editor.apply()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        // 🔗 BOTTOM NAVIGATION ROUTE: HISTORY ARCHIVE
        findViewById<LinearLayout>(R.id.navHistoryButton).setOnClickListener {
            val intent = Intent(this, CompletedActivity::class.java).apply {
                putExtra("USER_NAME", loggedInVendor)
            }
            startActivity(intent)
        }

        // 🔗 BOTTOM NAVIGATION ROUTE: VENDOR PROFILE SETTINGS
        findViewById<LinearLayout>(R.id.navProfileButton).setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java)
            startActivity(intent)
        }

        if (loggedInVendor.isNotEmpty()) {
            fetchIncomingOrders()
        }
    }

    private fun fetchIncomingOrders() {
        databaseReference.child("vendor_bookings").child(loggedInVendor)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    vendorOrdersContainer.removeAllViews()
                    val layoutContext = vendorOrdersContainer.context

                    if (snapshot.exists() && snapshot.hasChildren()) {
                        for (orderSnapshot in snapshot.children) {
                            val acceptanceStatus = orderSnapshot.child("vendorAcceptanceStatus").getValue(String::class.java) ?: "pending"

                            // 🚀 SHIELD FILTER: Hide completed tasks instantly from active workspace dashboard stream
                            if (acceptanceStatus.lowercase().trim() == "completed") continue

                            val uniqueTaskKey = orderSnapshot.key ?: ""
                            val bookingId = orderSnapshot.child("bookingId").getValue(String::class.java) ?: ""

                            val eventName = orderSnapshot.child("eventName").getValue(String::class.java) ?: "Event"
                            val eventDate = orderSnapshot.child("eventDate").getValue(String::class.java) ?: "Not Set"
                            val eventLocation = orderSnapshot.child("eventLocation").getValue(String::class.java) ?: "Not Set"
                            val assignedService = orderSnapshot.child("assignedService").getValue(String::class.java) ?: "Service"
                            val allocatedPrice = orderSnapshot.child("allocatedPrice").getValue()?.toString() ?: "0"

                            val cardView = CardView(layoutContext).apply {
                                radius = 16f
                                cardElevation = 4f
                                setCardBackgroundColor(Color.WHITE)
                                layoutParams = LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                                ).apply { setMargins(0, 0, 0, 20) }
                            }

                            val innerLayout = LinearLayout(layoutContext).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(24, 24, 24, 24)
                            }

                            val titleView = TextView(layoutContext).apply {
                                text = "APPOINTMENT: ${eventName.uppercase()}"
                                textSize = 15f
                                setTextColor(Color.parseColor("#3F51B5"))
                                setTypeface(null, Typeface.BOLD)
                            }

                            val detailsView = TextView(layoutContext).apply {
                                text = """
                                    Assigned Service: $assignedService
                                    Allocated Pay: INR $allocatedPrice
                                    Scheduled Date: $eventDate
                                    Venue Destination: $eventLocation
                                """.trimIndent()
                                textSize = 13f
                                setTextColor(Color.parseColor("#424242"))
                                setPadding(0, 12, 0, 16)
                                setLineSpacing(0f, 1.3f)
                            }

                            val buttonRow = LinearLayout(layoutContext).apply {
                                orientation = LinearLayout.HORIZONTAL
                                gravity = Gravity.END
                            }

                            val btnDecline = Button(layoutContext).apply {
                                text = "Decline"
                                setBackgroundColor(Color.parseColor("#EF5350"))
                                setTextColor(Color.WHITE)
                                setTypeface(null, Typeface.BOLD)
                                layoutParams = LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.WRAP_CONTENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                                ).apply { setMargins(0, 0, 12, 0) }

                                setOnClickListener {
                                    processJobResponse(bookingId, uniqueTaskKey, assignedService, false)
                                }
                            }

                            val btnAccept = Button(layoutContext).apply {
                                text = "Accept Job"
                                setBackgroundColor(Color.parseColor("#4CAF50"))
                                setTextColor(Color.WHITE)
                                setTypeface(null, Typeface.BOLD)
                            }

                            // DYNAMIC WORKFLOW STATE CONTROLLER BLOCK
                            when (acceptanceStatus.lowercase().trim()) {
                                "accepted" -> {
                                    // Switch target button into an active completion controller inline
                                    btnAccept.text = "MARK EVENT COMPLETED ✓"
                                    btnAccept.setBackgroundColor(Color.parseColor("#2E7D32")) // Success Emerald Green
                                    btnAccept.isEnabled = true
                                    btnDecline.visibility = View.GONE

                                    btnAccept.setOnClickListener {
                                        markTaskAsFullyCompleted(bookingId, uniqueTaskKey)
                                    }
                                }
                                else -> {
                                    // Standard initial state: Pending confirmation
                                    btnAccept.text = "Accept Job"
                                    btnAccept.setBackgroundColor(Color.parseColor("#4CAF50"))
                                    btnAccept.isEnabled = true
                                    btnDecline.visibility = View.VISIBLE

                                    btnAccept.setOnClickListener {
                                        processJobResponse(bookingId, uniqueTaskKey, assignedService, true)
                                    }
                                }
                            }

                            buttonRow.addView(btnDecline)
                            buttonRow.addView(btnAccept)
                            innerLayout.addView(titleView)
                            innerLayout.addView(detailsView)
                            innerLayout.addView(buttonRow)
                            cardView.addView(innerLayout)
                            vendorOrdersContainer.addView(cardView)
                        }
                    } else {
                        showEmptyStateConsole(layoutContext)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@MainActivity, "Database Failure: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun showEmptyStateConsole(context: Context) {
        val emptyBaseLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 48, 24, 48)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val clipboardIcon = ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(100, 100).apply { setMargins(0, 0, 0, 16) }
            setImageResource(android.R.drawable.ic_menu_agenda)
            setColorFilter(Color.parseColor("#9FA8DA"))
        }

        val emptyTitle = TextView(context).apply {
            text = "No Active Bookings"
            textSize = 15f
            setTextColor(Color.BLACK)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 6)
        }

        val emptyDesc = TextView(context).apply {
            text = "You will receive booking requests here.\nAccept to confirm and manage your assignments."
            textSize = 13f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.2f)
        }

        emptyBaseLayout.addView(clipboardIcon)
        emptyBaseLayout.addView(emptyTitle)
        emptyBaseLayout.addView(emptyDesc)
        vendorOrdersContainer.addView(emptyBaseLayout)
    }

    private fun processJobResponse(bookingId: String, uniqueTaskKey: String, serviceField: String, isAccepted: Boolean) {
        if (bookingId.isEmpty() || uniqueTaskKey.isEmpty()) return

        val operationalMap = HashMap<String, Any?>()

        if (isAccepted) {
            operationalMap["vendor_bookings/$loggedInVendor/$uniqueTaskKey/vendorAcceptanceStatus"] = "accepted"
            operationalMap["bookings/$bookingId/status"] = "vendor_accepted"

            databaseReference.updateChildren(operationalMap).addOnSuccessListener {
                Toast.makeText(this, "Job assignment accepted.", Toast.LENGTH_SHORT).show()
            }
        } else {
            operationalMap["vendor_bookings/$loggedInVendor/$uniqueTaskKey"] = null
            operationalMap["bookings/$bookingId/allottedVendors/$serviceField"] = null
            operationalMap["bookings/$bookingId/allottedPrices/$serviceField"] = null
            operationalMap["bookings/$bookingId/status"] = "pending"

            databaseReference.updateChildren(operationalMap).addOnSuccessListener {
                Toast.makeText(this, "Job assignment declined.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun markTaskAsFullyCompleted(bookingId: String, uniqueTaskKey: String) {
        if (bookingId.isEmpty() || uniqueTaskKey.isEmpty()) return

        val completionUpdates = HashMap<String, Any?>()

        // 1. Set individual task status to completed inside vendor_bookings path node
        completionUpdates["vendor_bookings/$loggedInVendor/$uniqueTaskKey/vendorAcceptanceStatus"] = "completed"

        // 2. Push overall customer status to completed to move it to history
        completionUpdates["bookings/$bookingId/status"] = "completed"

        databaseReference.updateChildren(completionUpdates).addOnSuccessListener {
            Toast.makeText(this, "Success! Task marked completed.", Toast.LENGTH_SHORT).show()
        }.addOnFailureListener { error ->
            Toast.makeText(this, "Failed to update: ${error.message}", Toast.LENGTH_SHORT).show()
        }
    }
}