package com.example.domain.logic

import com.example.domain.model.SubscriptionDateParser
import com.example.domain.model.SubscriptionEntry
import com.example.domain.model.SubscriptionPricing
import com.example.domain.model.SubscriptionStatus
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import kotlin.random.Random

/**
 * Builds native WhatsApp formatted renewal messages (*bold*, _italic_, ```mono```).
 * - Includes 170+ unique warm, cordial greetings grouped by Havana time of day plus timeless options.
 * - Uses buddy/friend tone for Pavel while preserving cordiality for everyone else.
 * - Supports random selection without repeating the same greeting consecutively.
 * - NEVER mentions "El Toque" or the "+20 CUP" surcharge.
 * - Reads payment card/phone strictly from user preferences (never hardcoded).
 */
object WhatsAppMessageComposer {

    enum class GreetingPeriod {
        MORNING,
        AFTERNOON,
        EVENING
    }

    private val havanaZone: ZoneId = ZoneId.of("America/Havana")

    internal val pavelGreetings: List<String> = listOf(
        "¡Qué bola, socio! ¿Cómo va todo, hermano?",
        "¡Epa, hermano! Espero que estés bien, socio.",
        "¡Qué vuelta, Pavel! Un saludo grande, socio.",
        "¡Hola, hermano! ¿Todo tranquilo por allá, socio?",
        "¡Qué tal, socio! ¿Cómo te ha tratado el día, hermano?",
        "¡Saludos, Pavel! Espero que estés de maravilla, socio.",
        "¡Ey, hermano! Te tiro un saludo rápido, socio.",
        "¡Cómo andas, socio! Espero que todo esté en orden, hermano.",
        "¡Hola, Pavel! Ojalá estés teniendo un buen rato, socio.",
        "¡Qué cuenta, hermano! Un abrazo y saludos, socio.",
        "¡Todo bien por acá, socio! Espero que contigo igual, hermano.",
        "¡Buenas, Pavel! Te escribo rapidito, socio.",
        "¡Hola, socio querido! ¿Cómo marcha la semana, hermano?",
        "¡Qué onda, hermano! Espero que todo fluya bien, socio.",
        "¡Un saludo fuerte, Pavel! Espero que sigas muy bien, socio.",
        "¡Ey, socio! Pasaba a saludarte un momento, hermano."
    )

    internal val morningGreetings: List<String> = listOf(
        "¡Buenos días, %s! Espero que hayas amanecido con mucha energía.",
        "Muy buenos días, %s. Te deseo una jornada excelente.",
        "¡Buen día, %s! Ojalá tu mañana comience de la mejor manera.",
        "Hola %s, ¡feliz mañana! Espero que estés muy bien.",
        "¡Buenos días, %s! Qué gusto saludarte temprano.",
        "Muy buen día, %s. Te mando un cordial saludo esta mañana.",
        "¡Hola, %s! Que tengas un comienzo de día súper positivo.",
        "Buenos días, %s. Deseo que hoy todo te salga de maravilla.",
        "¡Feliz mañana, %s! Espero que estés teniendo un día tranquilo.",
        "Hola %s, ¡muy buenos días! Te escribo con un saludo cordial.",
        "¡Excelente mañana, %s! Espero que el día te sonría.",
        "Buenos días, %s. Ojalá estés disfrutando un buen café esta mañana.",
        "¡Buen comienzo de día, %s! Un saludo bien cordial.",
        "Hola %s, te deseo una mañana productiva y llena de buen ánimo.",
        "¡Muy buenos días, %s! Qué agradable poder saludarte hoy.",
        "Buen día, %s. Espero que tu semana esté marchando genial.",
        "¡Saludos matutinos, %s! Te deseo un día extraordinario.",
        "Hola %s, ¡linda mañana! Espero que te encuentres muy bien.",
        "¡Buenos días, %s! Que esta jornada venga cargada de cosas buenas.",
        "Muy buen día, %s. Te envío mis mejores deseos para hoy.",
        "¡Hola, %s! Espero que hayas descansado bien y tengas gran día.",
        "Buenos días, %s. Con mucho gusto te saludo esta mañana.",
        "¡Que tengas un día brillante, %s! Muy buenos días.",
        "Hola %s, empezando el día con un saludo especial para ti.",
        "¡Buenos días, %s! Deseo que tu mañana sea ligera y amena.",
        "Buen día, %s. Espero que todo marche sobre ruedas hoy.",
        "¡Feliz inicio de jornada, %s! Te mando un cordial saludo.",
        "Hola %s, qué gusto desearte una mañana excelente.",
        "¡Muy buenos días, %s! Ojalá estés teniendo una mañana tranquila.",
        "Buenos días, %s. Espero que hoy sea un día muy provechoso.",
        "¡Hola, %s! Te deseo una mañana espléndida y muy alegre.",
        "Buen día, %s. Un gusto escribirte en esta mañana.",
        "¡Saludos de buenos días, %s! Que todo te vaya excelente hoy.",
        "Hola %s, ¡feliz día! Espero que hayas amanecido muy bien.",
        "¡Buenos días, %s! Te mando buena vibra para toda la jornada.",
        "Muy buen día, %s. Espero que hoy cumplas todo lo que te propongas.",
        "¡Lindo día, %s! Un saludo cálido para comenzar la mañana.",
        "Hola %s, ¡buenos días! Paso a saludarte brevemente.",
        "¡Excelente inicio de día, %s! Espero que todo esté de diez.",
        "Buenos días, %s. Te agradezco de antemano tu atención hoy."
    )

    internal val afternoonGreetings: List<String> = listOf(
        "¡Buenas tardes, %s! Espero que tu día esté marchando muy bien.",
        "Muy buenas tardes, %s. Qué gusto saludarte.",
        "¡Hola, %s! Feliz tarde, espero que estés de maravilla.",
        "Buenas tardes, %s. Te deseo un excelente resto del día.",
        "¡Excelente tarde, %s! Ojalá todo vaya sobre ruedas.",
        "Hola %s, ¡muy buenas tardes! Un saludo muy cordial.",
        "¡Linda tarde, %s! Espero que la jornada esté siendo amena.",
        "Buenas tardes, %s. Paso a dejarte un saludo cálido.",
        "¡Hola, %s! Espero que estés teniendo una tarde tranquila.",
        "Muy buenas tardes, %s. Te mando mis mejores deseos.",
        "¡Feliz tarde, %s! Qué agradable poder saludarte.",
        "Buenas tardes, %s. Ojalá te encuentres muy bien hoy.",
        "¡Qué tal tu tarde, %s! Espero que vaya excelente.",
        "Hola %s, te deseo una tarde relajada y muy positiva.",
        "¡Buenas tardes, %s! Gracias por estar siempre pendiente.",
        "Muy buena tarde, %s. Espero que el día te esté rindiendo mucho.",
        "¡Saludos cordiales esta tarde, %s! Deseo que estés genial.",
        "Hola %s, ¡espléndida tarde! Te escribo con un breve mensaje.",
        "¡Buenas tardes, %s! Ojalá estés disfrutando de un buen respiro.",
        "Buenas tardes, %s. Un gusto escribirte en este momento.",
        "¡Hola, %s! Que lo que resta de tu tarde sea excelente.",
        "Muy buenas tardes, %s. Espero que todo siga marchando de diez.",
        "¡Tarde agradable, %s! Te envío un saludo cordial.",
        "Hola %s, ¡buenas tardes! Espero que estés teniendo un gran día.",
        "¡Buenas tardes, %s! Deseo que tu semana continúe muy bien.",
        "Buenas tardes, %s. Paso por aquí con un saludo amistoso.",
        "¡Hola, %s! Qué bueno desearte una muy buena tarde.",
        "Muy buenas tardes, %s. Espero que estés teniendo momentos tranquilos.",
        "¡Excelente resto del día, %s! Buenas tardes.",
        "Hola %s, ¡muy buena tarde! Ojalá todo esté fluyendo perfecto.",
        "¡Buenas tardes, %s! Te deseo un cierre de jornada genial.",
        "Buenas tardes, %s. Con mucho gusto te saludo por aquí.",
        "¡Feliz mitad de día, %s! Espero que estés muy bien.",
        "Hola %s, un cordial saludo para esta tarde.",
        "¡Buenas tardes, %s! Qué gusto poder conversar contigo hoy.",
        "Muy buenas tardes, %s. Ojalá todo esté saliendo según tus planes.",
        "¡Hola, %s! Deseo que tengas una tarde muy llevadera.",
        "Buenas tardes, %s. Te escribo brevemente con un saludo cordial.",
        "¡Qué bonita tarde, %s! Espero que te encuentres de lo mejor.",
        "Hola %s, ¡buenas tardes! Un saludo amable a estas horas."
    )

    internal val eveningGreetings: List<String> = listOf(
        "¡Buenas noches, %s! Espero que hayas tenido un día excelente.",
        "Muy buenas noches, %s. Te deseo un descanso tranquilo.",
        "¡Hola, %s! Feliz noche, espero que te encuentres muy bien.",
        "Buenas noches, %s. Qué gusto saludarte al cerrar el día.",
        "¡Excelente noche, %s! Ojalá estés disfrutando de un buen descanso.",
        "Hola %s, ¡muy buenas noches! Un saludo cordial.",
        "¡Linda noche, %s! Espero que todo haya salido muy bien hoy.",
        "Buenas noches, %s. Te mando un saludo cálido y amigable.",
        "¡Hola, %s! Deseo que estés cerrando una jornada muy positiva.",
        "Muy buenas noches, %s. Gracias por tu tiempo a estas horas.",
        "¡Feliz noche, %s! Espero que estés relajándote un poco.",
        "Buenas noches, %s. Ojalá hayas tenido un día provechoso.",
        "¡Qué tal tu noche, %s! Espero que todo esté en calma.",
        "Hola %s, te deseo una noche serena y muy agradable.",
        "¡Buenas noches, %s! Disculpa el mensaje a esta hora, un saludo.",
        "Muy buena noche, %s. Espero que mañana sea un día estupendo.",
        "¡Saludos nocturnos, %s! Te envío un fuerte saludo cordial.",
        "Hola %s, ¡bonita noche! Paso brevemente a saludarte.",
        "¡Buenas noches, %s! Ojalá puedas descansar muy bien hoy.",
        "Buenas noches, %s. Un gusto escribirte antes de terminar el día.",
        "¡Hola, %s! Que tengas una velada tranquila y agradable.",
        "Muy buenas noches, %s. Espero que sigas muy bien.",
        "¡Noche tranquila, %s! Te envío mis mejores deseos.",
        "Hola %s, ¡buenas noches! Espero que tu semana marche de maravilla.",
        "¡Buenas noches, %s! Con mucho gusto te saludo por aquí.",
        "Buenas noches, %s. Ojalá estés compartiendo un buen rato.",
        "¡Hola, %s! Qué gusto desearte una feliz noche.",
        "Muy buenas noches, %s. Espero que tu día haya sido excelente.",
        "¡Excelente descanso, %s! Muy buenas noches.",
        "Hola %s, ¡muy buena noche! Un mensaje rápido y cordial.",
        "¡Buenas noches, %s! Te deseo un cierre de día muy ameno.",
        "Buenas noches, %s. Espero que todo te esté yendo genial.",
        "¡Feliz velada, %s! Te mando un cordial saludo.",
        "Hola %s, gracias por tu atención esta noche.",
        "¡Buenas noches, %s! Qué agradable poder escribirte.",
        "Muy buenas noches, %s. Ojalá te encuentres de maravilla.",
        "¡Hola, %s! Deseo que descanses y recargues energías.",
        "Buenas noches, %s. Paso con un breve saludo muy cordial.",
        "¡Qué linda noche, %s! Espero que todo esté muy bien.",
        "Hola %s, ¡buenas noches! Te escribo con aprecio y cordialidad."
    )

    internal val timelessGreetings: List<String> = listOf(
        "Hola %s, espero que estés muy bien.",
        "Saludos, %s. Un gusto escribirte.",
        "¡Hola, %s! Espero que todo te vaya excelente.",
        "Qué tal, %s. Te mando un cordial saludo.",
        "Hola %s, qué gusto poder saludarte.",
        "Un saludo muy cordial, %s. Espero que te encuentres de maravilla.",
        "¡Hola, %s! Deseo que estés teniendo una gran semana.",
        "Saludos afectuosos, %s. Espero que todo marche bien.",
        "Hola %s, pasaba a dejarte un saludo amigable.",
        "¡Qué alegría saludarte, %s! Espero que estés muy bien.",
        "Hola %s, te envío mis mejores deseos.",
        "¡Saludos, %s! Ojalá estés teniendo unos días tranquilos.",
        "Hola %s, espero que todo esté fluyendo perfecto.",
        "Qué gusto escribirte hoy, %s. ¡Saludos!",
        "¡Hola, %s! Espero que te encuentres con excelente ánimo.",
        "Un saludo cordial, %s. Gracias por confiar en mí.",
        "Hola %s, te contacto con mucho gusto y cariño.",
        "¡Cómo has estado, %s! Espero que todo marche genial.",
        "Hola %s, qué bueno poder escribirte nuevamente.",
        "Saludos, %s. Espero que tus proyectos vayan de maravilla.",
        "¡Hola, %s! Te deseo una semana llena de éxitos.",
        "Hola %s, aquí pasaba a saludarte con aprecio.",
        "¡Qué tal todo, %s! Un saludo bien cordial.",
        "Hola %s, ojalá estés disfrutando de una excelente semana.",
        "Un cálido saludo, %s. Espero que todo esté en orden.",
        "¡Hola, %s! Espero que tú y los tuyos estén muy bien.",
        "Hola %s, un placer poder saludarte por aquí.",
        "¡Saludos grandes, %s! Espero que todo vaya de diez.",
        "Hola %s, qué agradable retomar contacto contigo.",
        "¡Hola, %s! Deseo que todo te esté saliendo estupendo.",
        "Hola %s, te escribo con un saludo cercano y cordial.",
        "Saludos, %s. Ojalá estés teniendo muy buenos momentos.",
        "¡Hola, %s! Gracias por ser siempre tan amable.",
        "Hola %s, paso rapidito para saludarte.",
        "¡Qué bueno saber de ti, %s! Espero que estés genial.",
        "Hola %s, te mando buena energía y un saludo cordial.",
        "Saludos cordiales, %s. Siempre es un gusto atenderte.",
        "¡Hola, %s! Ojalá tu día esté siendo súper agradable.",
        "Hola %s, aquí te dejo un saludo amistoso.",
        "¡Qué tal, %s! Deseo que estés pasando una excelente semana.",
        "Hola %s, te saludo con la mejor de las vibras.",
        "Un saludo amable, %s. Espero que sigas muy bien.",
        "¡Hola, %s! Qué gusto desearte lo mejor hoy.",
        "Hola %s, espero que todo marche a las mil maravillas.",
        "Saludos, %s. Te escribo brevemente con mucha cordialidad.",
        "¡Hola, %s! Ojalá todo esté tranquilo y positivo por allá.",
        "Hola %s, siempre es un placer escribirte.",
        "¡Hola, %s! Te deseo un excelente día lleno de tranquilidad.",
        "Un saludo especial para ti, %s. Espero que estés muy bien.",
        "Hola %s, qué gusto contar contigo."
    )

    val totalUniqueStandardGreetings: Int
        get() = (morningGreetings + afternoonGreetings + eveningGreetings + timelessGreetings).distinct().size

    fun greetingPeriodFor(time: LocalTime): GreetingPeriod = when (time.hour) {
        in 5..11 -> GreetingPeriod.MORNING
        in 12..18 -> GreetingPeriod.AFTERNOON
        else -> GreetingPeriod.EVENING
    }

    fun greetingsPoolFor(isPavel: Boolean, time: LocalTime): List<String> {
        if (isPavel) return pavelGreetings
        val timeSpecific = when (greetingPeriodFor(time)) {
            GreetingPeriod.MORNING -> morningGreetings
            GreetingPeriod.AFTERNOON -> afternoonGreetings
            GreetingPeriod.EVENING -> eveningGreetings
        }
        return timeSpecific + timelessGreetings
    }

    /**
     * Picks a random greeting index from [poolSize] without repeating [previousIndex]
     * consecutively whenever more than one option is available.
     */
    fun pickNextGreetingIndex(
        poolSize: Int,
        previousIndex: Int?,
        random: Random = Random.Default
    ): Int {
        if (poolSize <= 1) return 0
        if (previousIndex == null || previousIndex !in 0 until poolSize) {
            return random.nextInt(poolSize)
        }
        val raw = random.nextInt(poolSize - 1)
        return if (raw >= previousIndex) raw + 1 else raw
    }

    enum class ReminderKind {
        AUTO,
        ADVANCE_4D,
        INVOICE_2D
    }

    private fun spanishDayOfWeek(date: LocalDate): String = when (date.dayOfWeek.value) {
        1 -> "lunes"
        2 -> "martes"
        3 -> "miércoles"
        4 -> "jueves"
        5 -> "viernes"
        6 -> "sábado"
        else -> "domingo"
    }

    fun composeReminder(
        entry: SubscriptionEntry,
        baseRateCup: Double?,
        paymentCardNumber: String,
        paymentPhoneNumber: String,
        greetingVariantIndex: Int = 0,
        today: LocalDate = SubscriptionDateParser.todayInHavana(),
        nowTime: LocalTime = LocalTime.now(havanaZone),
        clientSurchargeCup: Double = SubscriptionPricing.DEFAULT_CLIENT_SURCHARGE_CUP,
        reminderKind: ReminderKind = ReminderKind.AUTO
    ): String {
        val isPavel = entry.clientName.contains("pavel", ignoreCase = true)
        val pool = greetingsPoolFor(isPavel = isPavel, time = nowTime)
        val idx = Math.floorMod(greetingVariantIndex, pool.size)
        val baseGreeting = if (isPavel) {
            pool[idx]
        } else {
            val firstName = entry.clientName.trim().substringBefore(" ").ifBlank { "amigo/a" }
            String.format(Locale.ROOT, pool[idx], firstName)
        }
        val weekday = spanishDayOfWeek(today)
        val greeting = "$baseGreeting Feliz $weekday. 😊"

        val status = entry.status(today)
        val days = entry.daysUntilDue(today)
        val dueLabel = entry.dueDateRaw.ifBlank { "por confirmar" }
        val serviceName = entry.service.ifBlank { "Suscripción" }
        val effectiveKind = when (reminderKind) {
            ReminderKind.ADVANCE_4D -> ReminderKind.ADVANCE_4D
            ReminderKind.INVOICE_2D -> ReminderKind.INVOICE_2D
            ReminderKind.AUTO -> when {
                days != null && days in 3L..4L -> ReminderKind.ADVANCE_4D
                days != null && days in 1L..2L -> ReminderKind.INVOICE_2D
                else -> ReminderKind.AUTO
            }
        }

        val introSentence = when {
            effectiveKind == ReminderKind.ADVANCE_4D ->
                "Te escribo para recordarte con tiempo que tu suscripción de *$serviceName* vence el próximo *$dueLabel*. Si deseas dejarla renovada desde hoy, aquí tienes el detalle del pago:"
            effectiveKind == ReminderKind.INVOICE_2D ->
                "Te envío el detalle de pago para renovar tu suscripción de *$serviceName*, que vence muy pronto (*$dueLabel*):"
            status == SubscriptionStatus.OVERDUE_OR_TODAY && days != null && days < 0L ->
                "Te escribo para recordarte que tu suscripción de *$serviceName* venció el *$dueLabel* (_hace ${-days} día${if (days == -1L) "" else "s"}_). Aquí tienes el detalle del pago para reactivarla:"
            status == SubscriptionStatus.OVERDUE_OR_TODAY ->
                "Te escribo para recordarte que tu suscripción de *$serviceName* vence *hoy* (*$dueLabel*). Aquí tienes el detalle del pago:"
            else ->
                "Te escribo para recordarte que tu suscripción de *$serviceName* vence el próximo *$dueLabel*. Si deseas dejarla renovada desde hoy, aquí tienes el detalle del pago:"
        }

        val rateApplied = SubscriptionPricing.applicableRateCup(entry.kind, baseRateCup, clientSurchargeCup)
        val totalCup = SubscriptionPricing.totalCup(entry.amountUsd, entry.kind, baseRateCup, clientSurchargeCup)
        val usdText = SubscriptionPricing.formatUsd(entry.amountUsd)
        val rateText = SubscriptionPricing.formatRate(rateApplied)
        val totalText = SubscriptionPricing.formatCupSpaceSeparated(totalCup)

        // NEVER include entry.accountEmail or account username in client messages.
        return buildString {
            appendLine(greeting)
            appendLine()
            appendLine(introSentence)
            appendLine()
            appendLine("• *Servicio:* $serviceName")
            if (entry.durationMonths != null && entry.durationMonths > 1) {
                appendLine("• *Duración:* ${entry.durationMonths} meses")
            }
            appendLine("• *Monto:* ```$usdText```")
            if (rateApplied != null && totalCup != null) {
                appendLine("• *Cambio:* ```$rateText CUP```")
                appendLine("• *Cálculo:* ${SubscriptionPricing.formatRate(entry.amountUsd)} × $rateText = *$totalText*")
            }
            val cleanCard = paymentCardNumber.trim()
            val cleanPayPhone = paymentPhoneNumber.trim()
            if (cleanCard.isNotEmpty() || cleanPayPhone.isNotEmpty()) {
                appendLine()
                appendLine("*Datos de pago:*")
                if (cleanCard.isNotEmpty()) {
                    appendLine("💳: ```$cleanCard```")
                }
                if (cleanPayPhone.isNotEmpty()) {
                    appendLine("📞: ```$cleanPayPhone```")
                }
            }
            appendLine()
            appendLine("_Siempre enviar captura de la transferencia._")
            appendLine()
            if (isPavel) {
                append("Avísame apenas realices la transferencia para mantenerte todo al día, hermano. ¡Un abrazo!")
            } else {
                append("Quedo atento para confirmar tu renovación apenas realices la transferencia. ¡Un cordial saludo!")
            }
        }.trim()
    }

    fun normalizeCubaPhoneDigits(rawPhone: String): String? {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.isEmpty()) return null
        return when {
            digits.startsWith("53") && digits.length >= 10 -> digits.removePrefix("53")
            digits.length == 8 -> digits
            else -> digits
        }
    }

    fun buildWhatsAppUriString(rawPhone: String, message: String): String? {
        val localDigits = normalizeCubaPhoneDigits(rawPhone) ?: return null
        val encodedText = URLEncoder.encode(message, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
        return "https://wa.me/53$localDigits?text=$encodedText"
    }
}
