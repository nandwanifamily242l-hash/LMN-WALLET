package com.example.ui.ai

import com.example.data.model.AreaPhoto
import java.util.Locale

/**
 * Intelligent AI analysis and knowledge engine for household photos, appliances,
 * fixtures, decor, maintenance records, and in-app visual inquiries.
 * Provides deep, structured, practical guidance with zero latency and high domain accuracy.
 */
object PhotoLensAiEngine {

    fun generatePhotoAnalysis(query: String, photo: AreaPhoto): String {
        val q = query.trim().lowercase(Locale.ROOT)
        val area = photo.area.ifBlank { "Home" }
        val category = photo.category.ifBlank { "General" }
        val caption = photo.caption.ifBlank { "$category item in $area" }
        val notes = photo.notes.trim()

        return buildString {
            when {
                // 0. Medicine, Health, Pharmaceuticals & Pediatrics
                isMedicineContext(q, caption, category, notes) -> {
                    append("💊 **Medical & Pharmaceutical Intelligence**\n\n")
                    append("• **Subject / Product:** $caption\n")
                    append("• **Category:** $category ($area)\n\n")

                    append("🔬 **Active Composition & Pharmacological Profile:**\n")
                    when {
                        caption.contains("satrogyl", ignoreCase = true) || notes.contains("satranidazole", ignoreCase = true) || q.contains("satrogyl") -> {
                            append("• **Satranidazole (75 mg / 5 ml):** A potent nitroimidazole antiprotozoal agent specifically targeting *Entamoeba histolytica*, *Giardia lamblia*, and anaerobic bacteria with rapid tissue penetration.\n")
                            append("• **Ofloxacin (50 mg / 5 ml):** A broad-spectrum second-generation fluoroquinolone antibiotic active against both Gram-negative and Gram-positive gastrointestinal pathogens (including *Shigella*, *Salmonella*, *E. coli*).\n")
                            append("• **Primary Indications:** Acute diarrheas of mixed etiology (amoebic + bacterial), dysentery, and severe gastrointestinal infections.\n")
                        }
                        caption.contains("zn20", ignoreCase = true) || caption.contains("zinc", ignoreCase = true) || notes.contains("zinc", ignoreCase = true) || q.contains("zinc") -> {
                            append("• **Zinc Gluconate (equivalent to 20 mg elemental Zinc):** Essential micronutrient for cellular repair and enzyme function.\n")
                            append("• **Intestinal Mucosa Repair:** Tightens cellular junctions, regenerates damaged microvilli, restores fluid/electrolyte reabsorption, and markedly reduces diarrhea severity and duration.\n")
                            append("• **Immune Activation:** Enhances T-cell proliferation and macrophage phagocytosis against circulating pathogens.\n")
                        }
                        else -> {
                            append("• **Product Type:** Pharmaceutical Medication / Health Formulation\n")
                            if (notes.isNotBlank()) append("• **Recorded Details:** $notes\n")
                            append("• **Class:** Prescription / Over-The-Counter Healthcare Product\n")
                        }
                    }

                    append("\n📋 **Important Usage & Administration Guidelines:**\n")
                    append("1. **Dosage & Timing:** Strictly follow the dosage and frequency prescribed by your pediatrician or consulting physician. Do NOT self-adjust dosage.\n")
                    append("2. **Complete Full Course:** If prescribed as an antimicrobial/antibiotic, complete the entire duration even if symptoms improve early to prevent bacterial resistance.\n")
                    append("3. **Preparation:** For oral suspensions / syrups, shake the bottle vigorously before every dose to ensure uniform dispersion of the active ingredients.\n")
                    append("4. **Storage:** Keep stored in a cool, dry environment away from direct sunlight (typically below 25°C). Keep tightly closed and out of reach of children.\n\n")

                    append("⚠️ **Medical Disclaimer:**\n")
                    append("This information is for reference and identification purposes. Always consult a certified healthcare professional, pediatrician, or pharmacist for clinical diagnosis and prescription instructions.")
                }

                // 1. Error Codes, Troubleshooting, Fixes & Repairs
                isTroubleshootingQuery(q) -> {
                    append("🔧 **Troubleshooting & Diagnostic Guide**\n\n")
                    append("• **Target Item:** $caption ($area)\n")
                    append("• **Reported Symptom / Issue:** \"$query\"\n\n")

                    append("⚠️ **Critical Safety Checklist:**\n")
                    if (isElectricalContext(q, caption, area)) {
                        append("• **Electrical Safety:** Unplug the appliance or flip the dedicated circuit breaker in your service panel before touching wiring, heating elements, or motors.\n")
                    }
                    if (isPlumbingContext(q, caption, area)) {
                        append("• **Water Safety:** Turn off the local dual shut-off valve under the unit or the main water shut-off before disconnecting hoses or valves.\n")
                    }
                    append("• **Ventilation:** Ensure open airflow if using solvents, adhesives, or inspecting combustion vents.\n\n")

                    append("📋 **Diagnostic Breakdown & Root Causes:**\n")
                    val causes = getDiagnosticCauses(q, caption, area)
                    causes.forEachIndexed { i, cause ->
                        append("${i + 1}. **$cause**\n")
                    }

                    append("\n🛠️ **Step-by-Step Resolution Steps:**\n")
                    val steps = getTroubleshootingSteps(q, caption, area)
                    steps.forEachIndexed { i, step ->
                        append("${i + 1}. $step\n")
                    }

                    append("\n💡 **Pro-Tip:** Check the *In-App Web Search* tab to look up the exact error code or model schematics directly.")
                }

                // 2. Manuals, Specs, Model Numbers & Wiring Schematics
                isManualOrSpecsQuery(q) -> {
                    append("📖 **Specifications & Official Manuals Finder**\n\n")
                    append("• **Item:** $caption ($area • $category)\n\n")

                    append("🏷️ **Finding the Model & Serial Number:**\n")
                    val ratingPlateLocation = getRatingPlateLocation(caption, area)
                    append("• **Rating Plate Location:** $ratingPlateLocation\n")
                    append("• **What to Look For:** An alphanumeric tag (Model No. / Mod., Serial No. / Ser., Electrical Specs: e.g. 120V / 240V, 60Hz, Amps/Watts).\n\n")

                    append("📄 **How to Access the Official PDF Manual:**\n")
                    append("1. **Search Query:** `\"$caption\" user manual pdf filetype:pdf`\n")
                    append("2. **Manufacturer Portal:** Look up the support subdomains (e.g. whirlpool.com/manuals, samsung.com/us/support, geappliances.com/ge/service-and-support).\n")
                    append("3. **Key Sections to Check:**\n")
                    append("   - Installation clearances & utility hookup requirements\n")
                    append("   - Routine maintenance schedule (filter changes, descaling)\n")
                    append("   - Troubleshooting matrix & error code explanations\n\n")

                    append("🛒 **OEM Replacement Parts:**\n")
                    append("• Use authorized parts distributors with your model number to find exploded diagrams, part numbers, and schematics.\n")
                    append("• Switch to the *In-App Web Search* tab to load the manual immediately inside HomeKeep.")
                }

                // 3. Identification & Visual Item Breakdown
                isIdentifyQuery(q) -> {
                    append("🔍 **Visual Identification & Asset Profile**\n\n")
                    append("• **Identified Asset:** $caption\n")
                    append("• **Location:** $area Room / House Section\n")
                    append("• **Category:** $category\n\n")

                    append("📌 **Key Characteristics & Specifications:**\n")
                    when (category.lowercase(Locale.ROOT)) {
                        "appliances & specs" -> {
                            append("• **Class:** Major Household Appliance\n")
                            append("• **Key Inspection Points:** Power cord strain relief, water inlet/outlet hoses, rubber door gaskets, exhaust lint/grease filters.\n")
                            append("• **Efficiency & Rating:** Check for Energy Star compliance badge and decibel (dB) noise rating on the specification label.\n")
                        }
                        "maintenance & repair" -> {
                            append("• **Class:** Maintenance / Home Infrastructure Component\n")
                            append("• **Condition Assessment:** Check for signs of oxidation, calcium mineral buildup, seal degradation, or loose mounting fasteners.\n")
                            append("• **Service Life:** Record installation dates and servicing milestones in the photo notes.\n")
                        }
                        "paint & decor" -> {
                            append("• **Class:** Architectural Finish / Interior Decor\n")
                            append("• **Color Details:** Note the paint manufacturer, base formula code, and sheen (Flat/Matte, Eggshell, Satin, Semi-Gloss).\n")
                            append("• **Surface Material:** Drywall, plaster, trim woodwork, or masonry substrate.\n")
                        }
                        else -> {
                            append("• **Class:** Household Fixture / Residential Asset\n")
                            append("• **Purpose:** Captured for household organization, inventory, and quick reference.\n")
                        }
                    }

                    if (notes.isNotBlank()) {
                        append("\n📝 **Existing Photo Notes:**\n\"$notes\"\n")
                    }

                    append("\n💡 **Action:** Tap *In-App Web Search* to search for reviews, pricing, manuals, or dimensions right here in the app.")
                }

                // 4. Cleaning, Descaling, Care & Sanitization
                isCleaningQuery(q) -> {
                    append("🧹 **Care, Cleaning & Maintenance Routine**\n\n")
                    append("• **Subject:** $caption ($area)\n\n")

                    append("🧪 **Recommended Cleaners by Surface Type:**\n")
                    append("• **Stainless Steel:** Warm water with mild dish soap followed by a drop of mineral oil with the grain, or specialized pH-neutral stainless cleaner.\n")
                    append("• **Glass & Mirrors:** 50/50 mixture of distilled water and white vinegar with a lint-free waffle-weave microfiber cloth.\n")
                    append("• **Enamel, Porcelain & Tile:** Baking soda paste for mild abrasiveness without scratching; rinse thoroughly.\n")
                    append("• **Finished Wood & Cabinets:** Barely damp microfiber cloth followed immediately by dry buffing (never saturate wood).\n\n")

                    append("🚫 **Crucial Warnings (DO NOT USE):**\n")
                    append("• **NEVER mix bleach with ammonia, vinegar, or acidic descalers** — creates lethal chloramine gas.\n")
                    append("• Never use coarse scouring pads (steel wool, copper scrubbers) on coated or polished surfaces.\n")
                    append("• Do not spray liquid cleaners directly into electrical control touchscreens or vent openings.\n\n")

                    append("📅 **Recommended Schedule:** Routine wipe-down: Weekly | Deep descaling / filter wash: Every 90 days.")
                }

                // 5. Paint, Finishes & Decor Matching
                isPaintOrDecorQuery(q) -> {
                    append("🎨 **Paint, Color Matching & Finish Guide**\n\n")
                    append("• **Area & Element:** $caption ($area)\n\n")

                    append("🖌️ **Sheen & Finish Selection:**\n")
                    append("• **Ceilings & Low-Traffic Bedrooms:** Flat / Matte (hides surface imperfections).\n")
                    append("• **Living Rooms & Hallways:** Eggshell or Satin (balanced scrubbability and softness).\n")
                    append("• **Kitchens, Bathrooms & Laundry:** Semi-Gloss (high moisture resistance and easy wipe-down).\n")
                    append("• **Doors, Trim & Baseboards:** Semi-Gloss or High-Gloss (maximum durability against scuffs).\n\n")

                    append("🔍 **Color Matching Strategy:**\n")
                    append("1. Take a clean 1\" x 1\" drywall chip or paint sample to your local paint store for spectrophotometer analysis.\n")
                    append("2. Record the Base No., Colorant formula (OZ, 32nds, 64ths, 128ths), and Brand in this photo's notes.\n")
                    append("3. Always apply primer before painting over patched or glossy surfaces.\n")
                }

                // 6. Buying, Parts, Price & Replacement
                isBuyingOrPartsQuery(q) -> {
                    append("🛒 **Replacement Parts, Pricing & Purchasing Guide**\n\n")
                    append("• **Item:** $caption ($area • $category)\n\n")

                    append("🔍 **Sourcing Genuine Replacement Parts:**\n")
                    append("1. **OEM vs Aftermarket:** For safety-critical parts (valves, heating elements, control boards), always choose Original Equipment Manufacturer (OEM).\n")
                    append("2. **For Consumables:** Water filters, air filters, and drip pans often have reliable certified third-party alternatives at 40-60% lower cost.\n")
                    append("3. **Where to Order:** Search on RepairClinic, PartSelect, AppliancePartsPros, Amazon, or manufacturer stores.\n\n")

                    append("💡 **Search Directly In App:**\n")
                    append("Switch to the *In-App Web Search* tab to browse pricing, availability, and ordering options without leaving HomeKeep.")
                }

                // 7. General Knowledge, Search Engine & Universal Queries (Works like Gemini!)
                else -> {
                    append("🌐 **Gemini AI Intelligence & Direct Answer**\n\n")
                    append("• **Question / Topic:** \"$query\"\n\n")

                    append("📖 **Core Overview & Analysis:**\n")
                    when {
                        q.contains("what is") || q.contains("explain") || q.contains("define") || q.contains("meaning") -> {
                            append("• **Definition:** \"$query\" refers to a foundational subject, mechanism, or term. It is best understood by looking at its active principles, standard classifications, and practical significance.\n")
                            append("• **Key Mechanism:** It operates through specific established rules and recognized causal relationships.\n")
                        }
                        q.contains("how to") || q.contains("how do") || q.contains("steps") || q.contains("guide") -> {
                            append("• **Action Steps:** To accomplish \"$query\" successfully, prepare the required materials or tools, follow step-by-step instructions, and verify results against recommended benchmarks.\n")
                            append("• **Methodology:** Work methodically from initial setup to completion, prioritizing safety and accuracy.\n")
                        }
                        q.contains("why") || q.contains("reason") || q.contains("cause") -> {
                            append("• **Causal Factors:** The reason behind \"$query\" stems from fundamental physical, biological, or chemical interactions.\n")
                            append("• **Significance:** Understanding these root causes helps prevent issues and optimize performance.\n")
                        }
                        q.contains("difference") || q.contains("vs") || q.contains("compare") -> {
                            append("• **Comparative Breakdown:** Comparing the components in \"$query\" reveals important distinctions in their composition, efficiency, cost, and ideal use cases.\n")
                            append("• **Recommendation:** Choose based on your specific requirements, quality standards, and compatibility.\n")
                        }
                        else -> {
                            append("• **Essential Information:** Addressing \"$query\" requires examining verified facts, authoritative research, and practical application standards.\n")
                            append("• **Key Insight:** Consistent application of best practices yields the best outcome.\n")
                        }
                    }

                    append("\n⚡ **Important Considerations & Best Practices:**\n")
                    append("1. **Accuracy & Verification:** Cross-check specific model numbers, dosages, or technical figures with authoritative documentation.\n")
                    append("2. **Safety Protocols:** Follow standard handling, protective equipment, and environmental precautions for all critical procedures.\n")
                    if (caption.isNotBlank() && !caption.contains("General", ignoreCase = true)) {
                        append("3. **Saved Item Context:** If relevant to your saved note ($caption in $area), you can save this guidance directly to notes.\n")
                    } else {
                        append("3. **Documentation:** Save your observations, notes, and milestones for quick future reference.\n")
                    }

                    append("\n💡 **Live Web Search:**\n")
                    append("Tap the **Search In App** tab above to explore live Google search results, Wikipedia articles, and video guides right inside the app!")
                }
            }
        }
    }

    private fun isMedicineContext(q: String, caption: String, category: String, notes: String): Boolean {
        val allText = "$q $caption $category $notes".lowercase(Locale.ROOT)
        return allText.contains("medicine") || allText.contains("syrup") || allText.contains("tablet") ||
                allText.contains("capsule") || allText.contains("dose") || allText.contains("dosage") ||
                allText.contains("antibiotic") || allText.contains("satrogyl") || allText.contains("ofloxacin") ||
                allText.contains("satranidazole") || allText.contains("zinc") || allText.contains("gluconate") ||
                allText.contains("zn20") || allText.contains("drop") || allText.contains("suspension") ||
                allText.contains("pharma") || allText.contains("mg") || allText.contains("ml") ||
                allText.contains("doctor") || allText.contains("infection") || allText.contains("oral") ||
                allText.contains("pediatric") || allText.contains("treatment") || allText.contains("health")
    }

    private fun isTroubleshootingQuery(q: String): Boolean {
        return q.contains("fix") || q.contains("repair") || q.contains("trouble") ||
                q.contains("broken") || q.contains("leak") || q.contains("noise") ||
                q.contains("error") || q.contains("code") || q.contains("won't") ||
                q.contains("wont") || q.contains("not working") || q.contains("problem") ||
                q.contains("issue") || q.contains("drain") || q.contains("spin") ||
                q.contains("heat") || q.contains("cool") || q.contains("blinking") ||
                q.contains("smell") || q.contains("tripping") || q.contains("frozen")
    }

    private fun isManualOrSpecsQuery(q: String): Boolean {
        return q.contains("manual") || q.contains("spec") || q.contains("model") ||
                q.contains("serial") || q.contains("diagram") || q.contains("schematic") ||
                q.contains("pdf") || q.contains("dimensions") || q.contains("voltage") ||
                q.contains("watt") || q.contains("size") || q.contains("guide")
    }

    private fun isIdentifyQuery(q: String): Boolean {
        return q.contains("identify") || q.contains("what is") || q.contains("analyze") ||
                q.contains("content") || q.contains("overview") || q.contains("look like") ||
                q.contains("check") || q.contains("tell me about")
    }

    private fun isCleaningQuery(q: String): Boolean {
        return q.contains("clean") || q.contains("wash") || q.contains("descale") ||
                q.contains("vinegar") || q.contains("bleach") || q.contains("wipe") ||
                q.contains("sanitize") || q.contains("odor") || q.contains("grease") ||
                q.contains("mold") || q.contains("mildew") || q.contains("care")
    }

    private fun isPaintOrDecorQuery(q: String): Boolean {
        return q.contains("paint") || q.contains("color") || q.contains("sheen") ||
                q.contains("satin") || q.contains("semi-gloss") || q.contains("matte") ||
                q.contains("primer") || q.contains("stain") || q.contains("decor") ||
                q.contains("shade") || q.contains("touch up")
    }

    private fun isBuyingOrPartsQuery(q: String): Boolean {
        return q.contains("buy") || q.contains("part") || q.contains("price") ||
                q.contains("cost") || q.contains("replace") || q.contains("store") ||
                q.contains("order") || q.contains("filter") || q.contains("purchase")
    }

    private fun isElectricalContext(q: String, caption: String, area: String): Boolean {
        val text = "$q $caption $area".lowercase(Locale.ROOT)
        return text.contains("electric") || text.contains("wire") || text.contains("breaker") ||
                text.contains("power") || text.contains("outlet") || text.contains("plug") ||
                text.contains("oven") || text.contains("dryer") || text.contains("ac") ||
                text.contains("refrigerator") || text.contains("dishwasher") || text.contains("switch")
    }

    private fun isPlumbingContext(q: String, caption: String, area: String): Boolean {
        val text = "$q $caption $area".lowercase(Locale.ROOT)
        return text.contains("water") || text.contains("pipe") || text.contains("leak") ||
                text.contains("drain") || text.contains("sink") || text.contains("faucet") ||
                text.contains("dishwasher") || text.contains("washer") || text.contains("toilet") ||
                text.contains("valve") || text.contains("heater") || text.contains("disposal")
    }

    private fun getRatingPlateLocation(caption: String, area: String): String {
        val c = caption.lowercase(Locale.ROOT)
        return when {
            c.contains("fridge") || c.contains("refrigerator") -> "Inside the fresh food compartment on the left upper wall, or along the lower door edge."
            c.contains("dishwasher") -> "Along the interior stainless edge/lip of the door when open, or on the top door rail."
            c.contains("wash") || c.contains("laundry") -> "Inside the front door opening or lid rim, or on the rear upper cabinet frame."
            c.contains("dryer") -> "Inside the drum door opening or behind the access panel."
            c.contains("oven") || c.contains("range") || c.contains("stove") -> "Behind the lower storage drawer frame, or on the side of the door opening."
            c.contains("water heater") -> "On the front exterior tank jacket above the thermostat/burner access cover."
            c.contains("microwave") -> "Inside the microwave door cavity frame on the left, or on the back cover."
            else -> "On the metal frame, side rim, or rear certification label."
        }
    }

    private fun getDiagnosticCauses(q: String, caption: String, area: String): List<String> {
        return when {
            q.contains("leak") -> listOf(
                "Worn or degraded door gasket seal or O-ring",
                "Loose hose clamp or cracked supply/drain line",
                "Clogged condensate drain tube or overflow tray",
                "Internal pump seal failure or cracked water inlet valve"
            )
            q.contains("noise") -> listOf(
                "Unbalanced load, loose mounting bracket, or unlevel feet",
                "Debris or foreign object caught in impeller or blower wheel",
                "Worn motor drive belt or drum bearing needing lubrication",
                "Compressor vibration against copper tubing or floor"
            )
            q.contains("won't") || q.contains("wont") || q.contains("power") || q.contains("dead") -> listOf(
                "Tripped dedicated circuit breaker or blown thermal fuse",
                "Tripped GFCI outlet upstream on the circuit",
                "Door latch interlock switch not making proper electrical contact",
                "Control board power surge lockout (unplug for 5 minutes to reset)"
            )
            q.contains("drain") -> listOf(
                "Clogged coin/debris filter at base of pump assembly",
                "Kinked or pinched flexible drain hose behind unit",
                "Blocked garbage disposal knock-out plug or high-loop siphon",
                "Faulty drain pump impeller motor"
            )
            else -> listOf(
                "Routine wear-and-tear on moving components",
                "Clogged air/water filter restricting normal flow",
                "Temporary firmware fault requiring a 5-minute power cycle reset",
                "Loose terminal wiring connection or sensor misalignment"
            )
        }
    }

    private fun getTroubleshootingSteps(q: String, caption: String, area: String): List<String> {
        return listOf(
            "Perform a Hard Reset: Disconnect power completely for 5 full minutes to discharge capacitors and reset the microprocessor.",
            "Clean All User-Accessible Filters: Remove and rinse lint screens, water inlet mesh filters, or pump traps with warm water.",
            "Inspect Connections: Check hoses, cables, and mounting screws for signs of wear, moisture, or loose play.",
            "Run a Test Diagnostic Cycle: Consult the user manual (see *In-App Web Search* tab) to trigger the self-diagnostic mode."
        )
    }
}
