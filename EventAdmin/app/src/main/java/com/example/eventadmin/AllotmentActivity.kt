package com.example.eventadmin

import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*
import java.util.ArrayList
import java.util.HashMap

class AllotmentActivity : AppCompatActivity() {

    private lateinit var databaseReference: DatabaseReference
    private lateinit var servicesContainer: LinearLayout

    // 🚀 FIXED MASTER LIST: Contains every single service option from your customer selection layout sheet
    private var availableServices = arrayOf(
        "Catering",
        "DJ / Music",
        "Decoration",
        "Sound System",
        "Lighting",
        "Photography",
        "Videography",
        "Stage & Setup",
        "Entertainment",
        "Other Services"
    )

    private val serviceUiMap = HashMap<String, Triple<CheckBox, Spinner, EditText>>()
    private val globalVendorList = mutableListOf<HashMap<String, Any>>()

    private var clientEventName = ""
    private var clientEventDate = ""
    private var clientEventLocation = ""
    private var preSelectedServicesList: ArrayList<String>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_allotment)

        val bookingId = intent.getStringExtra("BOOKING_ID") ?: ""
        preSelectedServicesList = intent.getStringArrayListExtra("CLOUD_SERVICES")

        // Only override if the passed list contains items, otherwise use our solid master array fallback
        if (preSelectedServicesList != null && preSelectedServicesList!!.isNotEmpty()) {
            availableServices = preSelectedServicesList!!.toTypedArray()
        }

        databaseReference = FirebaseDatabase.getInstance("https://event-plannerog-default-rtdb.firebaseio.com/").reference
        servicesContainer = findViewById(R.id.servicesContainer)

        databaseReference.child("partners").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(partnersSnapshot: DataSnapshot) {
                globalVendorList.clear()
                val vendorNames = mutableListOf<String>().apply { add("Select Vendor...") }

                if (partnersSnapshot.exists()) {
                    for (vendorSnapshot in partnersSnapshot.children) {
                        val name = vendorSnapshot.child("username").getValue(String::class.java) ?: "Unknown"
                        val dataMap = HashMap<String, Any>().apply {
                            put("name", name)
                            put("phone", vendorSnapshot.child("phone").getValue()?.toString() ?: "")
                            put("rating", vendorSnapshot.child("rating").getValue()?.toString() ?: "5.0")
                            put("price", vendorSnapshot.child("price").getValue()?.toString() ?: "0")
                        }
                        globalVendorList.add(dataMap)
                        vendorNames.add(name)
                    }
                }
                buildServiceFormRows(vendorNames, bookingId)
            }
            override fun onCancelled(error: DatabaseError) {}
        })

        findViewById<Button>(R.id.btnConfirmAllotment).setOnClickListener { saveAllotmentData(bookingId) }
    }

    private fun buildServiceFormRows(vendorNames: List<String>, bookingId: String) {
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, vendorNames)

        for (service in availableServices) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 16, 0, 16)
                gravity = android.view.Gravity.CENTER_VERTICAL
            }

            val checkBox = CheckBox(this).apply {
                text = service
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val priceInput = EditText(this).apply {
                hint = "Price"
                inputType = InputType.TYPE_CLASS_NUMBER
                visibility = View.GONE
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f)
            }

            val spinner = Spinner(this).apply {
                this.adapter = spinnerAdapter
                visibility = View.GONE
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.1f)
            }

            checkBox.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    spinner.visibility = View.VISIBLE
                    priceInput.visibility = View.VISIBLE
                } else {
                    spinner.visibility = View.GONE
                    priceInput.visibility = View.GONE
                }
            }

            rowLayout.addView(checkBox)
            rowLayout.addView(priceInput)
            rowLayout.addView(spinner)
            servicesContainer.addView(rowLayout)
            serviceUiMap[service] = Triple(checkBox, spinner, priceInput)
        }
        preFillExistingAllotments(bookingId)
    }

    private fun preFillExistingAllotments(bookingId: String) {
        databaseReference.child("bookings").child(bookingId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    clientEventName = snapshot.child("eventName").getValue(String::class.java) ?: "Event"
                    clientEventDate = snapshot.child("eventDate").getValue(String::class.java) ?: ""
                    clientEventLocation = snapshot.child("eventLocation").getValue(String::class.java) ?: ""

                    val allottedVendors = snapshot.child("allottedVendors")
                    val allottedPrices = snapshot.child("allottedPrices")

                    for (serviceChild in allottedVendors.children) {
                        val serviceName = serviceChild.key ?: ""
                        val assignedVendor = serviceChild.getValue(String::class.java) ?: ""
                        val uiTriple = serviceUiMap[serviceName] ?: continue

                        uiTriple.first.isChecked = true
                        uiTriple.third.setText(allottedPrices.child(serviceName).getValue()?.toString() ?: "")
                        for (i in 0 until uiTriple.second.adapter.count) {
                            if (uiTriple.second.adapter.getItem(i).toString() == assignedVendor) {
                                uiTriple.second.setSelection(i)
                                break
                            }
                        }
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun saveAllotmentData(bookingId: String) {
        val updateMap = HashMap<String, Any>()
        val allottedVendorsMap = HashMap<String, String>()
        val allottedPricesMap = HashMap<String, String>()
        var totalEventCost = 0

        val vendorNotificationQueue = mutableListOf<Triple<String, String, HashMap<String, Any>>>()

        for ((serviceName, uiTriple) in serviceUiMap) {
            if (uiTriple.first.isChecked) {
                val selectedVendorName = uiTriple.second.selectedItem.toString()
                val specificPrice = uiTriple.third.text.toString().trim()

                if (uiTriple.second.selectedItemPosition == 0 || specificPrice.isEmpty()) {
                    Toast.makeText(this, "Complete fields for $serviceName", Toast.LENGTH_SHORT).show()
                    return
                }

                allottedVendorsMap[serviceName] = selectedVendorName
                allottedPricesMap[serviceName] = specificPrice
                totalEventCost += specificPrice.toInt()

                val vendorData = globalVendorList.find { it["name"] == selectedVendorName }
                if (vendorData != null) {
                    val nestedPoolMap = HashMap<String, Any>().apply {
                        put("name", selectedVendorName)
                        put("phone", vendorData["phone"].toString())
                        put("price", specificPrice)
                        put("package", "Admin Assigned: $serviceName Field")
                    }
                    updateMap["suggestedVendorsPool/$selectedVendorName"] = nestedPoolMap

                    val vendorInvitationMap = HashMap<String, Any>().apply {
                        put("bookingId", bookingId)
                        put("eventName", clientEventName)
                        put("eventDate", clientEventDate)
                        put("eventLocation", clientEventLocation)
                        put("assignedService", serviceName)
                        put("allocatedPrice", specificPrice)
                        put("vendorAcceptanceStatus", "pending")
                        put("timestamp", ServerValue.TIMESTAMP)
                    }
                    vendorNotificationQueue.add(Triple(selectedVendorName, serviceName, vendorInvitationMap))
                }
            }
        }

        updateMap["allottedVendor"] = "Multi-Allotted Plan"
        updateMap["allottedVendors"] = allottedVendorsMap
        updateMap["allottedPrices"] = allottedPricesMap
        updateMap["price"] = totalEventCost.toString()
        updateMap["status"] = "approved"

        databaseReference.child("bookings").child(bookingId).updateChildren(updateMap).addOnSuccessListener {
            for (queueItem in vendorNotificationQueue) {
                val uniqueTaskKey = "${bookingId}_${queueItem.second}"
                databaseReference.child("vendor_bookings").child(queueItem.first).child(uniqueTaskKey).setValue(queueItem.third)
            }
            Toast.makeText(this, "Saved Allotments Flawlessly!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}