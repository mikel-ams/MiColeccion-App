package com.example

import com.example.domain.logic.WhatsAppMessageComposer
import com.example.domain.model.SubscriptionDateParser
import com.example.domain.model.SubscriptionEntry
import com.example.domain.model.SubscriptionKind
import com.example.domain.model.SubscriptionPricing
import com.example.domain.model.SubscriptionSheetParser
import com.example.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClientsSubscriptionTest {

    @Test
    fun sheetParser_splitsActiveFormerAndPersonalBlocksByBlankRows() {
        val json = """
            {
              "startRow": 1,
              "rows": [
                ["Cliente", "Teléfono", "Servicio", "Fecha de inicio", "Fecha de vencimiento", "Monto en USD", "Duración en meses", "Usuario / Correo"],
                ["Pavel", "55551234", "Netflix", "01/12/2026", "31/12/2026", "5", "1", "pavel@mail.test"],
                ["Ana Pérez", "5355559876", "Spotify", "10/12/2026", "09/01/2027", "3.50", "1", "ana@mail.test"],
                ["", "", "", "", "", "", "", ""],
                ["", "", "", "", "", "", "", ""],
                ["Luis Antiguo", "54443322", "Disney+", "01/10/2026", "31/10/2026", "4", "1", "luis@mail.test"],
                ["", "", "", "", "", "", "", ""],
                ["Mi OleadaTV", "", "OleadaTV", "05/12/2026", "04/01/2027", "4", "1", "propio@mail.test"],
                ["Mi Gemini Pro", "", "Gemini Pro", "12/12/2026", "11/01/2027", "20", "1", "propio2@mail.test"],
                ["Mi ChatGPT", "", "ChatGPT", "15/12/2026", "14/01/2027", "20", "1", "propio3@mail.test"]
              ]
            }
        """.trimIndent()

        val entries = SubscriptionSheetParser.parseResponse(json).getOrThrow()
        val activeClients = entries.filter { it.kind == SubscriptionKind.CLIENT }
        val formerClients = entries.filter { it.kind == SubscriptionKind.FORMER_CLIENT }
        val personal = entries.filter { it.kind == SubscriptionKind.PERSONAL }

        assertEquals(2, activeClients.size)
        assertEquals(2, activeClients[0].sheetRowNumber)
        assertEquals("Pavel", activeClients[0].clientName)
        assertEquals(3, activeClients[1].sheetRowNumber)
        assertEquals(3.5, activeClients[1].amountUsd!!, 0.001)

        // Consecutive blank rows must count as a single separator so block 2 is FORMER_CLIENT
        assertEquals(1, formerClients.size)
        assertEquals(6, formerClients[0].sheetRowNumber)
        assertEquals("Luis Antiguo", formerClients[0].clientName)

        assertEquals(3, personal.size)
        assertEquals(8, personal[0].sheetRowNumber)
        assertEquals(listOf("Mi OleadaTV", "Mi Gemini Pro", "Mi ChatGPT"), personal.map { it.clientName })
    }

    @Test
    fun sheetParser_supportsCsvFallbackPreservingBlankSeparator() {
        val csv = """
            Cliente,Teléfono,Servicio,Fecha de inicio,Fecha de vencimiento,Monto en USD,Duración en meses,Usuario / Correo
            Carlos,51112233,Max,01/12/2026,31/12/2026,4,1,carlos@mail.test
            ,,,,,,,
            Marta Antigua,52223344,Spotify,01/11/2026,30/11/2026,3,1,marta@mail.test
            ,,,,,,,
            Mi OleadaTV,,OleadaTV,01/12/2026,31/12/2026,4,1,mi@mail.test
        """.trimIndent()

        val entries = SubscriptionSheetParser.parseResponse(csv).getOrThrow()
        assertEquals(1, entries.count { it.kind == SubscriptionKind.CLIENT })
        assertEquals(1, entries.count { it.kind == SubscriptionKind.FORMER_CLIENT })
        assertEquals(1, entries.count { it.kind == SubscriptionKind.PERSONAL })
    }

    @Test
    fun pricing_appliesEditableSurchargeToClientsAndExactBaseToPersonal() {
        assertEquals(370.0, SubscriptionPricing.applicableRateCup(SubscriptionKind.CLIENT, 350.0)!!, 0.001)
        assertEquals(385.0, SubscriptionPricing.applicableRateCup(SubscriptionKind.CLIENT, 350.0, 35.0)!!, 0.001)
        assertEquals(370.0, SubscriptionPricing.applicableRateCup(SubscriptionKind.FORMER_CLIENT, 350.0)!!, 0.001)
        assertEquals(350.0, SubscriptionPricing.applicableRateCup(SubscriptionKind.PERSONAL, 350.0, 35.0)!!, 0.001)
        assertEquals(1850.0, SubscriptionPricing.totalCup(5.0, SubscriptionKind.CLIENT, 350.0)!!, 0.001)
        assertEquals(1750.0, SubscriptionPricing.totalCup(5.0, SubscriptionKind.PERSONAL, 350.0)!!, 0.001)
        assertEquals("7 920 CUP", SubscriptionPricing.formatCupSpaceSeparated(7920.0))
        assertNull(SubscriptionPricing.totalCup(5.0, SubscriptionKind.CLIENT, null))
        assertNull(SubscriptionPricing.parseFlexibleNumber("-10"))
        assertNull(SubscriptionPricing.parseFlexibleNumber("0"))
    }

    @Test
    fun dateParser_classifiesStatusesAndAlertWindowsAndValidatesStrictDdMmYyyy() {
        assertTrue(SubscriptionDateParser.isValidDdMmYyyy("27/12/2026"))
        assertFalse(SubscriptionDateParser.isValidDdMmYyyy("31/02/2026"))
        assertFalse(SubscriptionDateParser.isValidDdMmYyyy("2026-12-27"))

        val today = LocalDate.of(2026, 12, 27)
        val dueToday = SubscriptionEntry(2, "A", "51112233", "S", "27/11/2026", "27/12/2026", 5.0, 1, "", SubscriptionKind.CLIENT)
        val dueInTwo = SubscriptionEntry(3, "B", "51112233", "S", "29/11/2026", "29/12/2026", 5.0, 1, "", SubscriptionKind.CLIENT)
        val dueInFour = SubscriptionEntry(4, "C", "51112233", "S", "01/12/2026", "31/12/2026", 5.0, 1, "", SubscriptionKind.CLIENT)
        val active = SubscriptionEntry(5, "D", "51112233", "S", "10/12/2026", "09/01/2027", 5.0, 1, "", SubscriptionKind.CLIENT)

        assertEquals(SubscriptionStatus.OVERDUE_OR_TODAY, dueToday.status(today))
        assertEquals(SubscriptionStatus.DUE_SOON, dueInTwo.status(today))
        assertTrue(dueInTwo.isInvoiceDueWindow(today))
        assertFalse(dueInTwo.isAdvanceNoticeWindow(today))

        assertEquals(SubscriptionStatus.DUE_SOON, dueInFour.status(today))
        assertTrue(dueInFour.isAdvanceNoticeWindow(today))
        assertFalse(dueInFour.isInvoiceDueWindow(today))

        assertEquals(SubscriptionStatus.ACTIVE, active.status(today))
    }

    @Test
    fun whatsAppComposer_usesNewFormatHidesAccountEmailAndToqueAndSupportsEditableSurcharge() {
        val today = LocalDate.of(2026, 12, 23) // Wednesday
        val pavel = SubscriptionEntry(
            sheetRowNumber = 2,
            clientName = "Pavel",
            phone = "5555-1234",
            service = "Netflix",
            startDateRaw = "27/11/2026",
            dueDateRaw = "27/12/2026",
            amountUsd = 5.0,
            durationMonths = 1,
            accountEmail = "secreto-pavel@mail.test",
            kind = SubscriptionKind.CLIENT
        )
        val msg1 = WhatsAppMessageComposer.composeReminder(pavel, 350.0, "", "", greetingVariantIndex = 0, today = today)
        val msg2 = WhatsAppMessageComposer.composeReminder(pavel, 350.0, "", "", greetingVariantIndex = 1, today = today)

        assertNotEquals(msg1.lineSequence().first(), msg2.lineSequence().first())
        assertTrue(msg1.contains("socio", ignoreCase = true) || msg1.contains("hermano", ignoreCase = true))
        assertTrue(msg1.contains("miércoles", ignoreCase = true))
        assertTrue(msg1.contains("• *Servicio:* Netflix"))
        assertTrue(msg1.contains("• *Monto:* ```$5 USD```"))
        assertTrue(msg1.contains("• *Cambio:* ```370 CUP```"))
        assertTrue(msg1.contains("• *Cálculo:* 5 × 370 = *1 850 CUP*"))
        assertTrue(msg1.contains("_Siempre enviar captura de la transferencia._"))
        assertFalse("Must never include account email", msg1.contains("secreto-pavel@mail.test"))
        assertFalse("Must never mention El Toque", msg1.contains("toque", ignoreCase = true))
        assertFalse("Must never mention +20 surcharge", msg1.contains("+20"))
        assertFalse("Should omit payment section when placeholders empty", msg1.contains("*Datos de pago:*"))

        val angel = pavel.copy(
            clientName = "Angel Daniel",
            service = "Gemini Pro",
            amountUsd = 8.0,
            dueDateRaw = "26/12/2026",
            accountEmail = "privado@mail.test"
        )
        val advanceMsg = WhatsAppMessageComposer.composeReminder(
            entry = angel,
            baseRateCup = 970.0,
            paymentCardNumber = "1111 2222 3333 4444",
            paymentPhoneNumber = "50000000",
            greetingVariantIndex = 0,
            today = today,
            clientSurchargeCup = 20.0,
            reminderKind = WhatsAppMessageComposer.ReminderKind.ADVANCE_4D
        )
        assertTrue(advanceMsg.contains("Angel"))
        assertFalse(advanceMsg.contains("socio", ignoreCase = true))
        assertTrue(advanceMsg.contains("recordarte con tiempo"))
        assertTrue(advanceMsg.contains("• *Cambio:* ```990 CUP```"))
        assertTrue(advanceMsg.contains("• *Cálculo:* 8 × 990 = *7 920 CUP*"))
        assertTrue(advanceMsg.contains("*Datos de pago:*"))
        assertTrue(advanceMsg.contains("💳: ```1111 2222 3333 4444```"))
        assertTrue(advanceMsg.contains("📞: ```50000000```"))
        assertFalse("Must never include account email", advanceMsg.contains("privado@mail.test"))

        val invoiceMsg = WhatsAppMessageComposer.composeReminder(
            entry = angel,
            baseRateCup = 970.0,
            paymentCardNumber = "1111 2222 3333 4444",
            paymentPhoneNumber = "50000000",
            greetingVariantIndex = 0,
            today = today,
            clientSurchargeCup = 30.0,
            reminderKind = WhatsAppMessageComposer.ReminderKind.INVOICE_2D
        )
        assertTrue(invoiceMsg.contains("detalle de pago para renovar"))
        assertTrue(invoiceMsg.contains("• *Cambio:* ```1,000 CUP```"))
        assertTrue(invoiceMsg.contains("• *Cálculo:* 8 × 1,000 = *8 000 CUP*"))
        assertFalse("Must never include account email", invoiceMsg.contains("privado@mail.test"))

        val waUri = WhatsAppMessageComposer.buildWhatsAppUriString("+53 5555-1234", "Hola mundo")!!
        assertTrue(waUri.startsWith("https://wa.me/5355551234?text="))
        assertTrue(waUri.contains("Hola%20mundo"))
    }

    @Test
    fun insertRowFinder_placesNewClientBeforeFirstBlankSeparator() {
        val withSeparator = listOf(
            listOf("Cliente", "Teléfono", "Servicio", "Fecha de inicio", "Fecha de vencimiento", "Monto en USD", "Duración en meses", "Usuario / Correo"),
            listOf("Pavel", "55551234", "Netflix", "01/12/2026", "31/12/2026", "5", "1", "pavel@mail.test"),
            listOf("Ana", "55559876", "Spotify", "10/12/2026", "09/01/2027", "3", "1", "ana@mail.test"),
            listOf("", "", "", "", "", "", "", ""),
            listOf("Mi OleadaTV", "", "OleadaTV", "05/12/2026", "04/01/2027", "4", "1", "mi@mail.test")
        )
        assertEquals(
            4,
            com.example.domain.model.SheetFormulaHelper.findClientInsertRowNumber(withSeparator)
        )

        val withoutSeparator = withSeparator.take(3)
        assertEquals(
            4,
            com.example.domain.model.SheetFormulaHelper.findClientInsertRowNumber(withoutSeparator)
        )

        assertEquals(
            2,
            com.example.domain.model.SheetFormulaHelper.findClientInsertRowNumber(emptyList())
        )
    }

    @Test
    fun expiryFormulaBuilder_preservesLocaleSeparatorsAndSkipsConstants() {
        val esFormula = "=IF(OR(D3=\"\";G3=\"\");\"\";D3+(G3*30))"
        assertEquals(
            "=IF(OR(D4=\"\";G4=\"\");\"\";D4+(G4*30))",
            com.example.domain.model.SheetFormulaHelper.buildExpiryFormula(4, esFormula, 3)
        )

        val usFormula = "=IF(OR(D12=\"\",G12=\"\"),\"\",D12+(G12*30))"
        assertEquals(
            "=IF(OR(D13=\"\",G13=\"\"),\"\",D13+(G13*30))",
            com.example.domain.model.SheetFormulaHelper.buildExpiryFormula(13, usFormula, 12)
        )

        assertEquals(
            "=IF(OR(D2=\"\",G2=\"\"),\"\",D2+(G2*30))",
            com.example.domain.model.SheetFormulaHelper.buildExpiryFormula(2, null, null)
        )
    }

    @Test
    fun dateParser_convertsStrictDdMmYyyyToIso() {
        assertEquals("2026-12-27", SubscriptionDateParser.ddMmYyyyToIso("27/12/2026"))
        assertNull(SubscriptionDateParser.ddMmYyyyToIso("31/02/2026"))
        assertNull(SubscriptionDateParser.ddMmYyyyToIso("2026-12-27"))
    }

    @Test
    fun offlineCacheCodec_roundTripsAndRejectsCorruptJson() {
        val original = listOf(
            SubscriptionEntry(2, "Pavel", "55551234", "Netflix", "01/12/2026", "31/12/2026", 5.0, 1, "p@mail.test", SubscriptionKind.CLIENT),
            SubscriptionEntry(5, "Mi OleadaTV", "", "OleadaTV", "05/12/2026", "04/01/2027", 4.0, 1, "m@mail.test", SubscriptionKind.PERSONAL)
        )
        val encoded = com.example.domain.model.SubscriptionCacheCodec.encode(original, 1_766_850_000_000L)
        val decoded = com.example.domain.model.SubscriptionCacheCodec.decode(encoded)!!

        assertEquals(1_766_850_000_000L, decoded.second)
        assertEquals(2, decoded.first.size)
        assertEquals(SubscriptionKind.CLIENT, decoded.first[0].kind)
        assertEquals(SubscriptionKind.PERSONAL, decoded.first[1].kind)
        assertEquals(5.0, decoded.first[0].amountUsd!!, 0.001)
        assertNull(com.example.domain.model.SubscriptionCacheCodec.decode("{invalid"))
        assertNull(com.example.domain.model.SubscriptionCacheCodec.decode(""))
    }

    @Test
    fun sheetsHttpError_classifiesAll403ReasonsAndSanitizesUrls() {
        val apiDisabledJson = """
            {
              "error": {
                "code": 403,
                "message": "Google Sheets API has not been used in project 123456 before or it is disabled. Enable it by visiting https://console.developers.google.com/apis/api/sheets.googleapis.com/overview?project=123456",
                "status": "PERMISSION_DENIED",
                "details": [{"@type": "type.googleapis.com/google.rpc.ErrorInfo", "reason": "SERVICE_DISABLED"}]
              }
            }
        """.trimIndent()
        val disabledMsg = com.example.data.remote.GestionSheetsClient.describeHttpError(
            403, apiDisabledJson, "Subscriptores", "Fallback"
        )
        assertTrue(disabledMsg.contains("deshabilitada", ignoreCase = true))
        assertFalse(disabledMsg.contains("https://"))

        val scopeJson = """
            {
              "error": {
                "code": 403,
                "message": "Request had insufficient authentication scopes.",
                "status": "PERMISSION_DENIED",
                "details": [{"reason": "ACCESS_TOKEN_SCOPE_INSUFFICIENT"}]
              }
            }
        """.trimIndent()
        val scopeMsg = com.example.data.remote.GestionSheetsClient.describeHttpError(
            403, scopeJson, "Subscriptores", "Fallback"
        )
        assertTrue(scopeMsg.contains("permiso OAuth", ignoreCase = true))

        val permissionJson = """
            {
              "error": {
                "code": 403,
                "message": "The caller does not have permission",
                "status": "PERMISSION_DENIED"
              }
            }
        """.trimIndent()
        val permMsg = com.example.data.remote.GestionSheetsClient.describeHttpError(
            403, permissionJson, "Subscriptores", "Fallback"
        )
        assertTrue(permMsg.contains("permiso de Editor", ignoreCase = true))
        assertTrue(permMsg.contains("caller does not have permission", ignoreCase = true))

        val plainMsg = com.example.data.remote.GestionSheetsClient.describeHttpError(
            403, "", "Subscriptores", "Fallback"
        )
        assertTrue(plainMsg.contains("HTTP 403"))
    }

    @Test
    fun whatsAppGreetings_hasAtLeast150UniqueAndValidEntries() {
        val allStandard = WhatsAppMessageComposer.morningGreetings +
            WhatsAppMessageComposer.afternoonGreetings +
            WhatsAppMessageComposer.eveningGreetings +
            WhatsAppMessageComposer.timelessGreetings

        assertTrue(
            "Expected at least 150 unique greetings, got ${WhatsAppMessageComposer.totalUniqueStandardGreetings}",
            WhatsAppMessageComposer.totalUniqueStandardGreetings >= 150
        )
        assertEquals(allStandard.size, allStandard.distinct().size)
        assertTrue(allStandard.all { it.isNotBlank() && it.contains("%s") })
        assertTrue(allStandard.none { it.contains("toque", ignoreCase = true) || it.contains("+20") })
        assertTrue(WhatsAppMessageComposer.pavelGreetings.all { it.isNotBlank() })
        assertEquals(
            WhatsAppMessageComposer.pavelGreetings.size,
            WhatsAppMessageComposer.pavelGreetings.distinct().size
        )
    }

    @Test
    fun whatsAppGreetings_routesByTimeOfDayAndNeverRepeatsConsecutively() {
        assertEquals(
            WhatsAppMessageComposer.GreetingPeriod.MORNING,
            WhatsAppMessageComposer.greetingPeriodFor(java.time.LocalTime.of(8, 0))
        )
        assertEquals(
            WhatsAppMessageComposer.GreetingPeriod.AFTERNOON,
            WhatsAppMessageComposer.greetingPeriodFor(java.time.LocalTime.of(15, 30))
        )
        assertEquals(
            WhatsAppMessageComposer.GreetingPeriod.EVENING,
            WhatsAppMessageComposer.greetingPeriodFor(java.time.LocalTime.of(21, 15))
        )
        assertEquals(
            WhatsAppMessageComposer.GreetingPeriod.EVENING,
            WhatsAppMessageComposer.greetingPeriodFor(java.time.LocalTime.of(2, 0))
        )

        val rng = kotlin.random.Random(42)
        var prev: Int? = null
        repeat(60) {
            val next = WhatsAppMessageComposer.pickNextGreetingIndex(poolSize = 5, previousIndex = prev, random = rng)
            assertTrue(next in 0 until 5)
            if (prev != null) {
                assertNotEquals(prev, next)
            }
            prev = next
        }

        val today = LocalDate.of(2026, 12, 27)
        val ana = SubscriptionEntry(
            sheetRowNumber = 3,
            clientName = "Ana María",
            phone = "55551234",
            service = "Spotify",
            startDateRaw = "27/11/2026",
            dueDateRaw = "27/12/2026",
            amountUsd = 3.0,
            durationMonths = 1,
            accountEmail = "ana@mail.test",
            kind = SubscriptionKind.CLIENT
        )
        val morningMsg = WhatsAppMessageComposer.composeReminder(
            entry = ana,
            baseRateCup = 350.0,
            paymentCardNumber = "",
            paymentPhoneNumber = "",
            greetingVariantIndex = 0,
            today = today,
            nowTime = java.time.LocalTime.of(9, 0)
        )
        val afternoonMsg = WhatsAppMessageComposer.composeReminder(
            entry = ana,
            baseRateCup = 350.0,
            paymentCardNumber = "",
            paymentPhoneNumber = "",
            greetingVariantIndex = 0,
            today = today,
            nowTime = java.time.LocalTime.of(14, 0)
        )
        val eveningMsg = WhatsAppMessageComposer.composeReminder(
            entry = ana,
            baseRateCup = 350.0,
            paymentCardNumber = "",
            paymentPhoneNumber = "",
            greetingVariantIndex = 0,
            today = today,
            nowTime = java.time.LocalTime.of(20, 0)
        )
        assertTrue(morningMsg.startsWith("¡Buenos días, Ana!"))
        assertTrue(afternoonMsg.startsWith("¡Buenas tardes, Ana!"))
        assertTrue(eveningMsg.startsWith("¡Buenas noches, Ana!"))
        assertFalse(morningMsg.contains("%s"))
        assertFalse(afternoonMsg.contains("toque", ignoreCase = true))
        assertFalse(eveningMsg.contains("+20"))
    }

    @Test
    fun subscriptionEntry_detectsDemoAndPruebaCaseInsensitively() {
        val base = SubscriptionEntry(2, "Carlos", "51112233", "Netflix", "01/12/2026", "31/12/2026", 5.0, 1, "", SubscriptionKind.CLIENT)
        assertFalse(base.isDemo)
        assertTrue(base.copy(service = "Gemini DEMO").isDemo)
        assertTrue(base.copy(clientName = "Cuenta de Prueba").isDemo)
        assertTrue(base.copy(service = "prueba-iptv").isDemo)
    }

    @Test
    fun alertEvaluator_findsAdvanceAndInvoiceWindowsAndDeduplicates() {
        val today = LocalDate.of(2026, 12, 23)
        val due4 = SubscriptionEntry(2, "Ana", "51112233", "Netflix", "27/11/2026", "27/12/2026", 5.0, 1, "", SubscriptionKind.CLIENT)
        val due3 = SubscriptionEntry(3, "Luis", "51112233", "Spotify", "26/11/2026", "26/12/2026", 3.0, 1, "", SubscriptionKind.CLIENT)
        val due2 = SubscriptionEntry(4, "Angel", "51112233", "Gemini Pro", "25/11/2026", "25/12/2026", 8.0, 1, "", SubscriptionKind.CLIENT)
        val due1 = SubscriptionEntry(5, "Marta", "51112233", "Max", "24/11/2026", "24/12/2026", 4.0, 1, "", SubscriptionKind.CLIENT)
        val dueToday = SubscriptionEntry(6, "Hoy", "51112233", "S", "23/11/2026", "23/12/2026", 4.0, 1, "", SubscriptionKind.CLIENT)
        val due5 = SubscriptionEntry(7, "Lejos", "51112233", "S", "28/11/2026", "28/12/2026", 4.0, 1, "", SubscriptionKind.CLIENT)
        val former = due2.copy(sheetRowNumber = 8, kind = SubscriptionKind.FORMER_CLIENT)
        val personal = due2.copy(sheetRowNumber = 9, kind = SubscriptionKind.PERSONAL)

        val all = listOf(due4, due3, due2, due1, dueToday, due5, former, personal)
        val alreadySent = setOf("3|2026-12-26|ADVANCE_4D")

        val alerts = com.example.worker.SubscriptionAlertEvaluator.findDueAlerts(all, today, alreadySent)
        assertEquals(3, alerts.size)
        assertEquals(listOf(1L, 2L, 4L), alerts.map { it.daysRemaining })
        assertEquals(com.example.worker.ClientAlertStage.INVOICE_2D, alerts[0].stage)
        assertEquals(com.example.worker.ClientAlertStage.INVOICE_2D, alerts[1].stage)
        assertEquals(com.example.worker.ClientAlertStage.ADVANCE_4D, alerts[2].stage)
        assertEquals("4|2026-12-25|INVOICE_2D", alerts[1].dedupKey)
    }

    @Test
    fun http3RateClient_extractsFlatNestedAndPlainRatesAndRejectsInvalid() {
        val extract = com.example.data.remote.Http3RateClient::extractRateFromResponse

        assertEquals(970.0, extract("""{"USD": 970}""")!!, 0.001)
        assertEquals(975.5, extract("""{"tasas": {"USD": "975,5"}}""")!!, 0.001)
        assertEquals(980.0, extract("""{"data": {"rate": 980}}""")!!, 0.001)
        assertEquals(965.0, extract("""{"rates": {"USD": 965.0}}""")!!, 0.001)
        assertEquals(990.0, extract("""{"USD": {"venta": 990, "compra": 960}}""")!!, 0.001)
        assertEquals(970.0, extract("  970  ")!!, 0.001)

        // Real TasasCUP /api/v1/rates informal payload fixture
        val realRatesJson = """
            {
              "success": true,
              "source": "elTOQUE",
              "status": "ok",
              "base": "CUP",
              "rates": {"USD": 970, "EUR": 1005, "MLC": 270},
              "details": [
                {"moneda": "EUR", "nombre": "Euro", "tipo": "divisa", "valor": 1005, "calculo": "mediana"},
                {"moneda": "USD", "nombre": "Dólar estadounidense", "tipo": "divisa", "valor": 970, "calculo": "mediana"}
              ]
            }
        """.trimIndent()
        assertEquals(970.0, extract(realRatesJson)!!, 0.001)

        // Details-only fallback without rates object
        val detailsOnlyJson = """
            {
              "details": [
                {"moneda": "USD", "valor": 970}
              ]
            }
        """.trimIndent()
        assertEquals(970.0, extract(detailsOnlyJson)!!, 0.001)

        // Informal / rates nested objects take priority over top-level flat USD
        assertEquals(
            970.0,
            extract("""{"USD": 25, "informal": {"USD": 970}}""")!!,
            0.001
        )
        assertEquals(
            970.0,
            extract("""{"USD": 25, "rates": {"USD": 970}}""")!!,
            0.001
        )

        // Reject HTML preview pages returned by root URL
        assertNull(extract("<!doctype html><html><body>TasasCUP API</body></html>"))
        assertNull(extract("<html><head><title>Preview</title></head></html>"))

        assertNull(extract(""))
        assertNull(extract("   "))
        assertNull(extract("""{"error": "unavailable"}"""))
        assertNull(extract("""{"USD": -50}"""))
        assertNull(extract("""{"USD": 0}"""))
        assertNull(extract("""{"USD": 999999}"""))
        assertNull(extract("{broken json"))
    }

    @Test
    fun http3RateClient_normalizesTasasApiRootAndFormalUrlsToInformalRates() {
        val normalize = com.example.data.remote.Http3RateClient::normalizeTasasApiUrl
        val expected = "https://tasascup-api.appmovilhabana.workers.dev/api/v1/rates"

        assertEquals(expected, normalize(null))
        assertEquals(expected, normalize(""))
        assertEquals(expected, normalize("https://tasascup-api.appmovilhabana.workers.dev"))
        assertEquals(expected, normalize("https://tasascup-api.appmovilhabana.workers.dev/"))
        assertEquals(expected, normalize("https://tasascup-api.appmovilhabana.workers.dev/api/v1/formal"))
        assertEquals(expected, normalize("https://tasascup-api.appmovilhabana.workers.dev/api/v1/formal/"))
        assertEquals(expected, normalize(expected))

        val custom = "https://example.org/custom-rates.json"
        assertEquals(custom, normalize(custom))
    }

    @Test
    fun serviceCostCodec_roundTripsAndRejectsInvalidEntries() {
        val entries = listOf(
            com.example.domain.model.ServiceCostEntry("Gemini Pro", 3.5),
            com.example.domain.model.ServiceCostEntry("Netflix", 2.0),
            com.example.domain.model.ServiceCostEntry("   ", 5.0),
            com.example.domain.model.ServiceCostEntry("Bad", -1.0),
            com.example.domain.model.ServiceCostEntry("netflix", 2.5) // duplicate normalized key
        )
        val encoded = com.example.domain.model.ServiceCostCodec.encode(entries)
        val decoded = com.example.domain.model.ServiceCostCodec.decode(encoded)

        assertEquals(2, decoded.size)
        assertEquals("Gemini Pro", decoded[0].serviceName)
        assertEquals(3.5, decoded[0].costUsd, 0.001)
        assertEquals("Netflix", decoded[1].serviceName)
        assertEquals(2.0, decoded[1].costUsd, 0.001)

        assertTrue(com.example.domain.model.ServiceCostCodec.decode("").isEmpty())
        assertTrue(com.example.domain.model.ServiceCostCodec.decode("{invalid").isEmpty())
    }

    @Test
    fun serviceProfitCalculator_computesExactSubstringMultiMonthAndMissingServices() {
        val clients = listOf(
            SubscriptionEntry(2, "Angel", "51112233", "Gemini Pro", "01/12/2026", "31/12/2026", 8.0, 1, "", SubscriptionKind.CLIENT),
            SubscriptionEntry(3, "Ana", "51112234", "Netflix Estándar", "01/12/2026", "31/01/2027", 10.0, 2, "", SubscriptionKind.CLIENT),
            SubscriptionEntry(4, "Luis", "51112235", "Spotify Duo", "01/12/2026", "31/12/2026", 4.0, 1, "", SubscriptionKind.CLIENT),
            SubscriptionEntry(5, "Antiguo", "51112236", "Gemini Pro", "01/10/2026", "31/10/2026", 8.0, 1, "", SubscriptionKind.FORMER_CLIENT),
            SubscriptionEntry(6, "Propio", "", "Netflix", "01/12/2026", "31/12/2026", 5.0, 1, "", SubscriptionKind.PERSONAL)
        )
        val costs = listOf(
            com.example.domain.model.ServiceCostEntry("gemini pro", 3.0),
            com.example.domain.model.ServiceCostEntry("Netflix", 2.5)
        )

        val summary = com.example.domain.model.ServiceProfitCalculator.summarize(
            entries = clients,
            serviceCosts = costs,
            baseRateCup = 970.0,
            clientSurchargeCup = 20.0
        )

        assertEquals(3, summary.totalClientsCount)
        assertEquals(22.0, summary.totalRevenueUsd!!, 0.001)
        assertEquals(22.0 * 990.0, summary.totalRevenueCup!!, 0.001)
        assertEquals(2, summary.matchedCostClientsCount)
        // Angel: 3.0 * 1 = 3.0; Ana: 2.5 * 2 = 5.0 -> total cost 8.0
        assertEquals(8.0, summary.totalCostUsd!!, 0.001)
        // Matched revenue: 8.0 + 10.0 = 18.0; profit: 18.0 - 8.0 = 10.0 USD
        assertEquals(10.0, summary.totalProfitUsd!!, 0.001)
        assertEquals(10.0 * 990.0, summary.totalProfitCup!!, 0.001)
        assertEquals(listOf("Spotify Duo"), summary.missingServices)
        assertTrue(summary.hasAnyConfiguredProfit)
    }
}
