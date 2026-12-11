package com.example.domain

data class UssdShortcut(
    val id: String,
    val carrier: PakCarrier,
    val title: String,
    val code: String,
    val description: String
)

data class EmergencyService(
    val id: String,
    val title: String,
    val number: String,
    val category: String,
    val description: String
)

object PakServiceCatalog {

    val emergencyServices: List<EmergencyService> = listOf(
        EmergencyService(
            id = "police",
            title = "Police Helpline",
            number = "15",
            category = "Law Enforcement",
            description = "24/7 Police rapid emergency response across Pakistan"
        ),
        EmergencyService(
            id = "rescue1122",
            title = "Rescue 1122",
            number = "1122",
            category = "Ambulance & Fire",
            description = "Emergency ambulance, fire rescue, and disaster response"
        ),
        EmergencyService(
            id = "edhi",
            title = "Edhi Ambulance",
            number = "115",
            category = "Medical",
            description = "Nationwide emergency ambulance and humanitarian aid"
        ),
        EmergencyService(
            id = "motorway",
            title = "Motorway Police",
            number = "130",
            category = "Highway Safety",
            description = "National Highways & Motorway roadside assistance"
        ),
        EmergencyService(
            id = "fire",
            title = "Fire Brigade",
            number = "16",
            category = "Fire Emergency",
            description = "Municipal fire & hazard emergency dispatch"
        ),
        EmergencyService(
            id = "cyber",
            title = "FIA Cyber Crime",
            number = "1991",
            category = "Cyber Wing",
            description = "Report online fraud, harassment, or cyber incidents"
        ),
        EmergencyService(
            id = "human_rights",
            title = "Human Rights",
            number = "1099",
            category = "Helpline",
            description = "Ministry of Human Rights legal & protection helpline"
        )
    )

    val ussdShortcuts: List<UssdShortcut> = listOf(
        // Jazz
        UssdShortcut("jazz_bal", PakCarrier.JAZZ, "Balance Check", "*101#", "Check remaining prepaid Jazz balance"),
        UssdShortcut("jazz_num", PakCarrier.JAZZ, "Check My Number", "*99#", "Display your active Jazz SIM number"),
        UssdShortcut("jazz_mb", PakCarrier.JAZZ, "Remaining Data MBs", "*117*47*2#", "Check active Jazz internet MBs"),
        UssdShortcut("jazz_adv", PakCarrier.JAZZ, "Jazz Advance Loan", "*112#", "Request instant Jazz emergency balance"),
        UssdShortcut("jazz_pkg", PakCarrier.JAZZ, "Jazz Packages Menu", "*444#", "Browse calls, SMS & internet bundles"),

        // Telenor
        UssdShortcut("telenor_bal", PakCarrier.TELENOR, "Balance Check", "*444#", "Check remaining Telenor account balance"),
        UssdShortcut("telenor_mb", PakCarrier.TELENOR, "Internet MB Check", "*999#", "View remaining Telenor 4G data MBs"),
        UssdShortcut("telenor_min", PakCarrier.TELENOR, "Minutes Check", "*222#", "Check free on-net & off-net minutes"),
        UssdShortcut("telenor_num", PakCarrier.TELENOR, "Check My Number", "*7421#", "Verify your Telenor SIM phone number"),
        UssdShortcut("telenor_adv", PakCarrier.TELENOR, "Telenor Smart Loan", "*0#", "Request Telenor emergency advance"),

        // Zong
        UssdShortcut("zong_bal", PakCarrier.ZONG, "Balance Check", "*222#", "Check current Zong 4G prepaid balance"),
        UssdShortcut("zong_num", PakCarrier.ZONG, "Check My Number", "*8#", "Instantly view your Zong SIM number"),
        UssdShortcut("zong_mb", PakCarrier.ZONG, "Data & Minutes", "*102#", "Check remaining Zong MBs, mins & SMS"),
        UssdShortcut("zong_loan", PakCarrier.ZONG, "Yaari Advance Loan", "*911#", "Get instant Zong emergency balance"),
        UssdShortcut("zong_pkg", PakCarrier.ZONG, "Zong Bundles Menu", "*6464#", "Subscribe to Zong 4G internet bundles"),

        // Ufone
        UssdShortcut("ufone_bal", PakCarrier.UFONE, "Balance / Data Check", "*706#", "Check Ufone remaining balance & resources"),
        UssdShortcut("ufone_min", PakCarrier.UFONE, "Minutes & SMS", "*707#", "Check free Ufone minutes and SMS"),
        UssdShortcut("ufone_num", PakCarrier.UFONE, "Check My Number", "*780*3#", "View your active Ufone SIM number"),
        UssdShortcut("ufone_adv", PakCarrier.UFONE, "UAdvance Loan", "*456#", "Get Ufone emergency balance loan"),
        UssdShortcut("ufone_pkg", PakCarrier.UFONE, "Super Card & Offers", "*3#", "Explore Ufone Super Cards & bundles"),

        // SCOM & PTCL
        UssdShortcut("scom_bal", PakCarrier.SCOM, "SCOM Balance Check", "*125#", "Check SCOM prepaid balance in AJK & GB"),
        UssdShortcut("scom_mb", PakCarrier.SCOM, "SCOM Data Check", "*726*4#", "Check remaining SCOM 4G internet MBs"),
        UssdShortcut("ptcl_help", PakCarrier.PTCL, "PTCL Customer Care", "1218", "Official PTCL landline & broadband support")
    )
}
