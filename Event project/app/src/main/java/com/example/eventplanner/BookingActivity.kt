package com.example.eventplanner

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*
import java.util.ArrayList
import java.util.Calendar

class BookingActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference

    private lateinit var eventNameInput: EditText
    private lateinit var eventDateInput: EditText
    private lateinit var eventLocationInput: EditText
    private lateinit var eventGuestsInput: EditText
    private lateinit var eventNotesInput: EditText
    private lateinit var budgetRangeSpinner: Spinner

    private lateinit var cbCatering: CheckBox
    private lateinit var cbDj: CheckBox
    private lateinit var cbDecoration: CheckBox
    private lateinit var cbSound: CheckBox
    private lateinit var cbLighting: CheckBox
    private lateinit var cbPhotography: CheckBox
    private lateinit var cbVideography: CheckBox
    private lateinit var cbStage: CheckBox
    private lateinit var cbEntertainment: CheckBox
    private lateinit var cbOther: CheckBox

    private lateinit var btnNextStep: Button

    private var txtBookingStatus: TextView? = null
    private var txtVendorAllocationList: TextView? = null
    private var btnProceedToPayment: Button? = null

    private var currentBookingId = ""
    private var totalCalculatedPrice = "0"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_booking)

        currentBookingId = intent.getStringExtra("BOOKING_ID") ?: ""
        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").reference

        eventNameInput = findViewById(R.id.eventNameInput)
        eventDateInput = findViewById(R.id.eventDateInput)
        eventLocationInput = findViewById(R.id.eventLocationInput)
        eventGuestsInput = findViewById(R.id.eventGuestsInput)
        eventNotesInput = findViewById(R.id.eventNotesInput)
        budgetRangeSpinner = findViewById(R.id.budgetRangeSpinner)

        cbCatering = findViewById(R.id.cbCatering)
        cbDj = findViewById(R.id.cbDj)
        cbDecoration = findViewById(R.id.cbDecoration)
        cbSound = findViewById(R.id.cbSound)
        cbLighting = findViewById(R.id.cbLighting)
        cbPhotography = findViewById(R.id.cbPhotography)
        cbVideography = findViewById(R.id.cbVideography)
        cbStage = findViewById(R.id.cbStage)
        cbEntertainment = findViewById(R.id.cbEntertainment)
        cbOther = findViewById(R.id.cbOther)

        btnNextStep = findViewById(R.id.btnSubmitBooking)

        txtBookingStatus = findViewById(resources.getIdentifier("txtBookingStatus", "id", packageName))
        txtVendorAllocationList = findViewById(resources.getIdentifier("txtVendorAllocationList", "id", packageName))
        btnProceedToPayment = findViewById(resources.getIdentifier("btnProceedToPayment", "id", packageName))

        val budgetOptions = arrayOf(
            "₹50,000 - ₹1,00,000",
            "₹1,00,000 - ₹3,00,000",
            "₹3,00,000 - ₹5,00,000",
            "₹5,00,000+"
        )
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, budgetOptions)
        budgetRangeSpinner.adapter = adapter

        if (currentBookingId.isNotEmpty()) {
            activateLiveStatusPaymentMode()
        } else {
            activateFreshFormCreationMode()
        }
    }

    private fun activateFreshFormCreationMode() {
        btnProceedToPayment?.visibility = View.GONE
        txtBookingStatus?.visibility = View.GONE
        txtVendorAllocationList?.visibility = View.GONE

        val calendar = Calendar.getInstance()
        eventDateInput.setOnClickListener {
            DatePickerDialog(this, { _, year, month, day ->
                eventDateInput.setText("$day/${month + 1}/$year")
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }

        btnNextStep.setOnClickListener {
            val name = eventNameInput.text.toString().trim()
            val date = eventDateInput.text.toString().trim()
            val location = eventLocationInput.text.toString().trim()
            val guests = eventGuestsInput.text.toString().trim()
            val notes = eventNotesInput.text.toString().trim()
            val selectedBudget = budgetRangeSpinner.selectedItem.toString()

            if (name.isEmpty() || date.isEmpty() || location.isEmpty()) {
                Toast.makeText(this, "Please fill in Name, Date, and Location", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val services = ArrayList<String>()
            if (cbCatering.isChecked) services.add("Catering")
            if (cbDj.isChecked) services.add("DJ / Music")
            if (cbDecoration.isChecked) services.add("Decoration")
            if (cbSound.isChecked) services.add("Sound System")
            if (cbLighting.isChecked) services.add("Lighting")
            if (cbPhotography.isChecked) services.add("Photography")
            if (cbVideography.isChecked) services.add("Videography")
            if (cbStage.isChecked) services.add("Stage & Setup")
            if (cbEntertainment.isChecked) services.add("Entertainment")
            if (cbOther.isChecked) services.add("Other")

            val sharedPreferences = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
            val currentUsername = sharedPreferences.getString("USER_NAME", "User") ?: "User"

            val requiresThemeSelection = cbDecoration.isChecked || cbEntertainment.isChecked

            if (requiresThemeSelection) {
                val intent = Intent(this, ThemeRequirementsActivity::class.java).apply {
                    putExtra("USER_NAME", currentUsername)
                    putExtra("EVENT_NAME", name)
                    putExtra("EVENT_DATE", date)
                    putExtra("EVENT_LOCATION", location)
                    putExtra("GUESTS", if (guests.isEmpty()) "Optional" else guests)
                    putExtra("BUDGET", selectedBudget)
                    putExtra("NOTES", if (notes.isEmpty()) "None" else notes)
                    putStringArrayListExtra("SERVICES", services)
                }
                startActivity(intent)
            } else {
                val intent = Intent(this, ContactDetailsActivity::class.java).apply {
                    putExtra("USER_NAME", currentUsername)
                    putExtra("EVENT_NAME", name)
                    putExtra("EVENT_DATE", date)
                    putExtra("EVENT_LOCATION", location)
                    putExtra("GUESTS", if (guests.isEmpty()) "Optional" else guests)
                    putExtra("BUDGET", selectedBudget)
                    putExtra("NOTES", if (notes.isEmpty()) "None" else notes)
                    putStringArrayListExtra("SERVICES", services)
                    putExtra("THEME_PREFERENCE", "None Selected")
                    putExtra("COLOR_PREFERENCE", "None Selected")
                    putExtra("THEME_REQUIREMENTS", "None")
                    putExtra("IMAGE_URI", "None Provided")
                }
                startActivity(intent)
            }
        }
    }

    private fun activateLiveStatusPaymentMode() {
        btnNextStep.visibility = View.GONE
        eventNameInput.isEnabled = false
        eventDateInput.isEnabled = false
        eventLocationInput.isEnabled = false
        eventGuestsInput.isEnabled = false
        eventNotesInput.isEnabled = false
        budgetRangeSpinner.isEnabled = false

        cbCatering.isEnabled = false
        cbDj.isEnabled = false
        cbDecoration.isEnabled = false
        cbSound.isEnabled = false
        cbLighting.isEnabled = false
        cbPhotography.isEnabled = false
        cbVideography.isEnabled = false
        cbStage.isEnabled = false
        cbEntertainment.isEnabled = false
        cbOther.isEnabled = false

        txtBookingStatus?.visibility = View.VISIBLE
        txtVendorAllocationList?.visibility = View.VISIBLE
        btnProceedToPayment?.visibility = View.GONE

        observeBookingAndVendorAcceptance()

        btnProceedToPayment?.setOnClickListener {
            val intent = Intent(this, PaymentActivity::class.java).apply {
                putExtra("BOOKING_ID", currentBookingId)
                putExtra("ADVANCE_CHARGE", totalCalculatedPrice)
            }
            startActivity(intent)
        }
    }

    private fun observeBookingAndVendorAcceptance() {
        databaseReference.child("bookings").child(currentBookingId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(bookingSnapshot: DataSnapshot) {
                    if (!bookingSnapshot.exists()) return

                    totalCalculatedPrice = bookingSnapshot.child("price").getValue()?.toString() ?: "0"

                    eventNameInput.setText(bookingSnapshot.child("eventName").getValue(String::class.java) ?: "")
                    eventDateInput.setText(bookingSnapshot.child("eventDate").getValue(String::class.java) ?: "")
                    eventLocationInput.setText(bookingSnapshot.child("eventLocation").getValue(String::class.java) ?: "")
                    eventGuestsInput.setText(bookingSnapshot.child("guests").getValue()?.toString() ?: "")
                    eventNotesInput.setText(bookingSnapshot.child("initialNotes").getValue(String::class.java) ?: "")

                    val allottedVendorsNode = bookingSnapshot.child("allottedVendors")
                    val expectedVendorsCount = allottedVendorsNode.childrenCount

                    if (expectedVendorsCount == 0L) {
                        txtBookingStatus?.text = "Awaiting Admin Assignment..."
                        txtVendorAllocationList?.text = "The manager is currently allocating vendor teams for your request."
                        btnProceedToPayment?.visibility = View.GONE
                        return
                    }

                    checkLiveVendorConfirmations(expectedVendorsCount, allottedVendorsNode)
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun checkLiveVendorConfirmations(expectedCount: Long, allottedVendors: DataSnapshot) {
        databaseReference.child("vendor_bookings").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(vendorBookingsSnapshot: DataSnapshot) {
                var actualAcceptedCount = 0
                val statusDisplayBuilder = StringBuilder()

                for (serviceChild in allottedVendors.children) {
                    val serviceName = serviceChild.key ?: ""
                    val assignedVendor = serviceChild.getValue(String::class.java) ?: ""

                    val uniqueTaskKey = "${currentBookingId}_${serviceName}"
                    val taskStatus = vendorBookingsSnapshot.child(assignedVendor)
                        .child(uniqueTaskKey)
                        .child("vendorAcceptanceStatus")
                        .getValue(String::class.java) ?: "pending"

                    if (taskStatus.lowercase().trim() == "accepted" || taskStatus.lowercase().trim() == "completed") {
                        actualAcceptedCount++
                        statusDisplayBuilder.append("✓ $serviceName: $assignedVendor (Confirmed)\n")
                    } else {
                        statusDisplayBuilder.append("⏳ $serviceName: $assignedVendor (Pending Acceptance)\n")
                    }
                }

                txtVendorAllocationList?.text = statusDisplayBuilder.toString().trim()

                // STRICT VALVE: Eliminates 0/0 auto-payment loopholes
                if (expectedCount > 0 && actualAcceptedCount >= expectedCount) {
                    txtBookingStatus?.text = "ALL PARTNERS READY — PAYMENT UNLOCKED"
                    txtBookingStatus?.setTextColor(Color.parseColor("#2E7D32"))
                    btnProceedToPayment?.visibility = View.VISIBLE
                } else {
                    txtBookingStatus?.text = "WAITING ON PARTNERS ($actualAcceptedCount / $expectedCount CONFIRMED)"
                    txtBookingStatus?.setTextColor(Color.parseColor("#E65100"))
                    btnProceedToPayment?.visibility = View.GONE
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
}