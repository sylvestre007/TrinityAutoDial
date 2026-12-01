package com.trinityproperties.dialer

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

private data class Lead(
    var name: String,
    var phone: String,
    var city: String = "",
    var enquiry: String = "",
    var outcome: String = "Pending",
    var notes: String = ""
)

class MainActivity : Activity() {
    private val leads = mutableListOf<Lead>()
    private var current = 0
    private var autoAdvance = false
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var leadCard: TextView
    private lateinit var progress: TextView
    private lateinit var delayInput: EditText
    private val prefs by lazy { getSharedPreferences("trinity_dialer", MODE_PRIVATE) }
    private val importCode = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadLeads()
        showHome()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun text(value: String, size: Float = 15f, color: Int = Color.rgb(32, 43, 40)): TextView =
        TextView(this).apply { text = value; textSize = size; setTextColor(color); setPadding(dp(2), dp(5), dp(2), dp(5)) }

    private fun button(label: String, action: () -> Unit, filled: Boolean = false): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        if (filled) { setBackgroundColor(Color.rgb(23,107,91)); setTextColor(Color.WHITE) }
        setOnClickListener { action() }
    }

    private fun base(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            setBackgroundColor(Color.rgb(246, 248, 247))
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0,0,0,dp(14)) }
        header.addView(text("TRINITY PROPERTIES", 12f, Color.rgb(23,107,91)))
        header.addView(text(title, 26f, Color.rgb(20,54,47)))
        root.addView(header)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun showHome() {
        base("Lead Dialer")
        root.addView(text("Manage calling lists, work through leads and keep every follow-up in one place."))
        val total = leads.size
        val done = leads.count { it.outcome != "Pending" }
        val stats = TextView(this).apply {
            text = "$total leads   •   $done completed   •   ${total-done} pending"
            textSize = 15f; setTextColor(Color.rgb(23,107,91)); setPadding(dp(12),dp(14),dp(12),dp(14))
            setBackgroundColor(Color.WHITE)
        }
        root.addView(stats)
        root.addView(button("Import contacts from CSV", { importCsv() }, true), params())
        root.addView(button("Add a contact manually", { showAddLead() }, false), params())
        root.addView(button("Open calling campaign", { showCampaign() }, false), params())
        root.addView(button("View all leads", { showLeads() }, false), params())
        root.addView(text("Calling modes", 18f, Color.rgb(20,54,47)))
        root.addView(text("Manual: open each number in your phone dialler.\nQueue mode: after you save an outcome, automatically move to the next lead after your chosen delay. You confirm every call in the phone app."))
        root.addView(text("Privacy: contacts and campaign data are stored locally on this device in this starter version." ,12f, Color.GRAY))
    }

    private fun params(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    private fun importCsv() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "text/*" }
        startActivityForResult(i, importCode)
    }

    @Deprecated("Legacy activity result kept for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == importCode && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                val input = contentResolver.openInputStream(uri) ?: return
                val rows = BufferedReader(InputStreamReader(input)).readLines()
                var added = 0
                rows.drop(1).forEach { line ->
                    val cols = parseCsvLine(line)
                    if (cols.size >= 2 && cols[1].isNotBlank()) {
                        leads.add(Lead(cols[0].ifBlank { "Unknown" }, cols[1], cols.getOrElse(2){""}, cols.getOrElse(4){""})); added++
                    }
                }
                saveLeads(); showHome(); toast("Imported $added contacts")
            } catch (e: Exception) { toast("Could not read that CSV file") }
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val out = mutableListOf<String>(); val cell = StringBuilder(); var quoted = false; var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '"') { if (quoted && i+1 < line.length && line[i+1] == '"') { cell.append('"'); i++ } else quoted = !quoted }
            else if (c == ',' && !quoted) { out.add(cell.toString().trim()); cell.setLength(0) }
            else cell.append(c)
            i++
        }
        out.add(cell.toString().trim()); return out
    }

    private fun showAddLead() {
        base("Add contact")
        val name = field("Contact / company name")
        val phone = field("Phone number")
        val city = field("City (optional)")
        val enquiry = field("Enquiry / context (optional)")
        listOf(name,phone,city,enquiry).forEach { root.addView(it, params()) }
        root.addView(button("Save contact", {
            if (name.text.isBlank() || phone.text.isBlank()) { toast("Enter a name and phone number"); return@button }
            leads.add(Lead(name.text.toString().trim(), phone.text.toString().trim(), city.text.toString(), enquiry.text.toString()))
            saveLeads(); showHome()
        }, true), params())
        root.addView(button("Cancel", { showHome() }), params())
    }

    private fun field(hintText: String) = EditText(this).apply { hint = hintText; textSize = 15f; setSingleLine(true); setPadding(dp(12),dp(10),dp(12),dp(10)); setBackgroundColor(Color.WHITE) }

    private fun showLeads() {
        base("All leads")
        if (leads.isEmpty()) root.addView(text("No contacts yet. Import a CSV or add a contact."))
        leads.forEachIndexed { index, lead ->
            val item = TextView(this).apply {
                text = "${lead.name}\n${lead.phone}  •  ${lead.outcome}"; textSize=15f; setTextColor(Color.DKGRAY)
                setPadding(dp(12),dp(12),dp(12),dp(12)); setBackgroundColor(Color.WHITE)
            }
            root.addView(item, params()); item.setOnClickListener { current=index; showLeadDetail() }
        }
        root.addView(button("Back", { showHome() }), params())
    }

    private fun showCampaign() {
        base("Calling campaign")
        if (leads.isEmpty()) { root.addView(text("Import or add contacts to start a campaign.")); root.addView(button("Back",{showHome()})); return }
        val pending = leads.count { it.outcome == "Pending" }
        root.addView(text("$pending pending of ${leads.size} total contacts"))
        val mode = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        val manual = RadioButton(this).apply { text = "Manual calling — open the phone dialler for each lead"; id=1; isChecked=!autoAdvance }
        val queue = RadioButton(this).apply { text = "Queue mode — auto-advance after saving an outcome"; id=2; isChecked=autoAdvance }
        mode.addView(manual); mode.addView(queue); root.addView(mode)
        delayInput = field("Delay after outcome in seconds (default 3)").apply { setText("3"); inputType=2 }
        root.addView(delayInput, params())
        root.addView(button("Start / resume campaign", {
            autoAdvance = mode.checkedRadioButtonId == 2
            current = leads.indexOfFirst { it.outcome == "Pending" }.let { if (it < 0) 0 else it }
            showLeadDetail()
        }, true), params())
        root.addView(button("Back", { showHome() }), params())
    }

    private fun showLeadDetail() {
        if (leads.isEmpty()) { showHome(); return }
        if (current !in leads.indices) current = 0
        val lead = leads[current]
        base("Campaign in progress")
        progress = text("Lead ${current+1} of ${leads.size}   •   ${leads.count{it.outcome!="Pending"}} completed", 13f, Color.rgb(23,107,91))
        root.addView(progress)
        leadCard = text("${lead.name}\n${lead.phone}\n${lead.city}\n\n${lead.enquiry}\n\nStatus: ${lead.outcome}", 18f, Color.rgb(20,54,47))
        leadCard.setPadding(dp(14),dp(16),dp(14),dp(16)); leadCard.setBackgroundColor(Color.WHITE); root.addView(leadCard, params())
        root.addView(button("Open phone dialler", { dial(lead.phone) }, true), params())
        root.addView(text("Save call outcome", 17f, Color.rgb(20,54,47)))
        val outcomes = listOf("Interested", "No Answer", "Busy", "Call Back", "Not Interested", "Wrong Number")
        outcomes.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
            pair.forEach { outcome -> row.addView(button(outcome, { markOutcome(outcome) }, outcome=="Interested"), LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(4) }) }
            root.addView(row, params())
        }
        val note = field("Add a note for this lead").apply { setText(lead.notes) }
        root.addView(note, params())
        root.addView(button("Save note", { lead.notes=note.text.toString(); saveLeads(); toast("Note saved") }), params())
        val nav = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        nav.addView(button("Previous", { if(current>0) current--; showLeadDetail() }), LinearLayout.LayoutParams(0,-2,1f))
        nav.addView(button("Next lead", { nextLead() }), LinearLayout.LayoutParams(0,-2,1f))
        root.addView(nav, params())
        root.addView(button("End campaign", { showHome() }), params())
    }

    private fun dial(number: String) {
        try { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}"))) }
        catch (_: Exception) { toast("No phone dialler is available") }
    }

    private fun markOutcome(value: String) {
        leads[current].outcome=value; saveLeads(); toast("Saved: $value")
        if (autoAdvance) {
            val delay = (delayInput.text.toString().toLongOrNull() ?: 3L).coerceIn(0,60)
            android.os.Handler(mainLooper).postDelayed({ nextLead() }, delay*1000)
        } else showLeadDetail()
    }

    private fun nextLead() {
        val next = (current+1 until leads.size).firstOrNull { leads[it].outcome=="Pending" }
        current = next ?: leads.indexOfFirst { it.outcome=="Pending" }.let { if(it>=0) it else current }
        if (leads.all { it.outcome!="Pending" }) toast("All leads have an outcome")
        showLeadDetail()
    }

    private fun showLeadDetailRefresh() = showLeadDetail()
    private fun toast(s: String) = Toast.makeText(this,s,Toast.LENGTH_SHORT).show()

    private fun saveLeads() {
        val arr=JSONArray(); leads.forEach { l -> arr.put(JSONObject().put("name",l.name).put("phone",l.phone).put("city",l.city).put("enquiry",l.enquiry).put("outcome",l.outcome).put("notes",l.notes)) }
        prefs.edit().putString("leads",arr.toString()).apply()
    }
    private fun loadLeads() {
        try { val arr=JSONArray(prefs.getString("leads","[]")); for(i in 0 until arr.length()) { val o=arr.getJSONObject(i); leads.add(Lead(o.optString("name"),o.optString("phone"),o.optString("city"),o.optString("enquiry"),o.optString("outcome","Pending"),o.optString("notes"))) } } catch (_:Exception) {}
    }
}
