package com.example.eventadmin

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.database.*
import java.util.ArrayList

class AdminActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference
    private lateinit var masterBookingsContainer: LinearLayout
    private val globalCloudServices = ArrayList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootAdminDetailsLayout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        masterBookingsContainer = findViewById(R.id.masterBookingsContainer)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<View>(R.id.btnOpenCompleted).setOnClickListener {
            val intent = Intent(this, CompletedActivity::class.java).apply {
                putStringArrayListExtra("CLOUD_SERVICES", globalCloudServices)
            }
            startActivity(intent)
        }

        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").reference

        fetchGlobalServicesNode()
        streamActiveBookingsOnly()
    }

    private fun fetchGlobalServicesNode() {
        databaseReference.child("services").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                globalCloudServices.clear()
                if (snapshot.exists()) {
                    for (child in snapshot.children) {
                        child.getValue(String::class.java)?.let { globalCloudServices.add(it) }
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun streamActiveBookingsOnly() {
        databaseReference.child("bookings").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                masterBookingsContainer.removeAllViews()

                if (snapshot.exists() && snapshot.hasChildren()) {
                    val inflater = LayoutInflater.from(this@AdminActivity)

                    for (bookingSnapshot in snapshot.children) {
                        val status = bookingSnapshot.child("status").getValue(String::class.java) ?: "pending"

                        if (status.lowercase() == "vendor_accepted" || status.lowercase() == "approved" || status.lowercase() == "completed") {
                            continue
                        }

                        val bookingId = bookingSnapshot.key ?: continue
                        val eventName = bookingSnapshot.child("eventName").getValue(String::class.java) ?: "Event"
                        val clientUser = bookingSnapshot.child("username").getValue(String::class.java) ?: "-"
                        val totalPrice = bookingSnapshot.child("price").getValue()?.toString() ?: "0"
                        val date = bookingSnapshot.child("eventDate").getValue(String::class.java) ?: "-"
                        val location = bookingSnapshot.child("eventLocation").getValue(String::class.java) ?: "-"
                        val guests = bookingSnapshot.child("expectedGuests").getValue()?.toString() ?: bookingSnapshot.child("guests").getValue()?.toString() ?: "-"
                        val budget = bookingSnapshot.child("budgetRange").getValue(String::class.java) ?: "-"
                        val phone = bookingSnapshot.child("clientPhone").getValue()?.toString() ?: "-"
                        val email = bookingSnapshot.child("clientEmail").getValue(String::class.java) ?: "—"
                        val theme = bookingSnapshot.child("themeChoice").getValue(String::class.java) ?: "-"

                        val viewItem = inflater.inflate(R.layout.item_booking_card, masterBookingsContainer, false)

                        val txtEventName = viewItem.findViewById<TextView>(R.id.cardEventName)
                        val txtHeaderStatus = viewItem.findViewById<TextView>(R.id.cardHeaderStatus)
                        val txtBookingId = viewItem.findViewById<TextView>(R.id.cardBookingId)
                        val txtClientUsername = viewItem.findViewById<TextView>(R.id.cardClientUsername)
                        val txtEventDate = viewItem.findViewById<TextView>(R.id.cardEventDate)
                        val txtEventLocation = viewItem.findViewById<TextView>(R.id.cardEventLocation)
                        val txtGuests = viewItem.findViewById<TextView>(R.id.cardGuests)
                        val txtBudget = viewItem.findViewById<TextView>(R.id.cardBudget)
                        val txtPhone = viewItem.findViewById<TextView>(R.id.cardPhone)
                        val txtEmail = viewItem.findViewById<TextView>(R.id.cardEmail)
                        val txtTheme = viewItem.findViewById<TextView>(R.id.cardTheme)
                        val txtTotalPrice = viewItem.findViewById<TextView>(R.id.cardTotalPrice)
                        val cardServicesContainer = viewItem.findViewById<LinearLayout>(R.id.cardServicesContainer)
                        val cardStatusBadge = viewItem.findViewById<CardView>(R.id.cardStatusBadge)
                        val cardBtnAction = viewItem.findViewById<View>(R.id.cardBtnAction)

                        txtEventName.text = eventName.uppercase()
                        txtBookingId.text = bookingId
                        txtClientUsername.text = clientUser
                        txtEventDate.text = date
                        txtEventLocation.text = location
                        txtGuests.text = guests
                        txtBudget.text = budget
                        txtPhone.text = "Phone: $phone"
                        txtEmail.text = "Email: $email"
                        txtTheme.text = "Theme: $theme"
                        txtTotalPrice.text = "Total: ₹$totalPrice"

                        txtHeaderStatus.text = status.uppercase()
                        txtHeaderStatus.setTextColor(Color.parseColor("#E65100"))
                        cardStatusBadge.setCardBackgroundColor(Color.parseColor("#FFF3E0"))

                        cardServicesContainer.removeAllViews()
                        val clientSelectedServicesNode = bookingSnapshot.child("services")

                        if (clientSelectedServicesNode.exists() && clientSelectedServicesNode.hasChildren()) {
                            var currentRowLayout: LinearLayout? = null
                            var index = 0
                            for (serviceChild in clientSelectedServicesNode.children) {
                                val serviceItemText = serviceChild.getValue(String::class.java) ?: continue
                                if (index % 2 == 0) {
                                    currentRowLayout = LinearLayout(this@AdminActivity).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 4, 0, 4) } }
                                    cardServicesContainer.addView(currentRowLayout)
                                }
                                val cellItem = LinearLayout(this@AdminActivity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
                                val iconDot = ImageView(this@AdminActivity).apply { layoutParams = LinearLayout.LayoutParams(24, 24); setColorFilter(Color.parseColor("#6200EE")); setImageResource(android.R.drawable.radiobutton_off_background) }
                                val txtServiceLabel = TextView(this@AdminActivity).apply { text = " $serviceItemText"; textSize = 12f; setTextColor(Color.parseColor("#424242")); setPadding(6, 0, 0, 0) }
                                cellItem.addView(iconDot); cellItem.addView(txtServiceLabel); currentRowLayout?.addView(cellItem)
                                index++
                            }
                        }

                        cardBtnAction.setOnClickListener {
                            val intent = Intent(this@AdminActivity, AllotmentActivity::class.java).apply {
                                putExtra("BOOKING_ID", bookingId)
                                putStringArrayListExtra("CLOUD_SERVICES", globalCloudServices)
                            }
                            startActivity(intent)
                        }
                        masterBookingsContainer.addView(viewItem)
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
}