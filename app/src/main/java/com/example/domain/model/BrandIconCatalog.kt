package com.example.domain.model

import androidx.compose.runtime.Immutable
import java.text.Normalizer
import java.util.Locale

enum class BrandIconCategory(val label: String) {
    AI("IA"),
    STREAMING("Streaming"),
    MUSIC("Música"),
    DESIGN("Diseño y video"),
    VPN("VPN y seguridad"),
    GAMING("Gaming"),
    PRODUCTIVITY("Productividad"),
    CLOUD("Nube y desarrollo"),
    SOCIAL("Social y mensajería"),
    FINANCE("Pagos y tiendas"),
    EDUCATION("Educación y lectura"),
    OTHER("Otros")
}

@Immutable
data class BrandIconDef(
    val slug: String,
    val displayName: String,
    val hexColor: String,
    val category: BrandIconCategory,
    val aliases: List<String> = emptyList()
) {
    /**
     * Returns an adjusted hex (without '#') for high contrast on dark surfaces when the
     * official brand color is very dark (e.g. OpenAI, Apple, Notion, GitHub, X).
     */
    fun effectiveHex(isDark: Boolean): String {
        if (!isDark) return hexColor.lowercase(Locale.ROOT)
        return if (BrandIconCatalog.relativeLuminance(hexColor) < 0.14) "f2f4f8" else hexColor.lowercase(Locale.ROOT)
    }

    /**
     * Simple Icons CDN URL returning an SVG colored with the official (or contrast-safe) brand hex.
     */
    fun cdnUrl(isDark: Boolean): String =
        "https://cdn.simpleicons.org/$slug/${effectiveHex(isDark)}"
}

/**
 * Curated catalog of 260+ digital service, subscription, streaming, AI, VPN, gaming,
 * cloud, social, finance, and productivity brand icons served via Simple Icons CDN.
 */
object BrandIconCatalog {

    private fun b(
        slug: String,
        name: String,
        hex: String,
        cat: BrandIconCategory,
        vararg aliases: String
    ) = BrandIconDef(slug, name, hex.removePrefix("#"), cat, aliases.toList())

    val all: List<BrandIconDef> = listOf(
        // IA (26)
        b("googlegemini", "Gemini", "8E75B2", BrandIconCategory.AI, "google ia", "google ai", "google ia pro", "gemini pro", "gemini advanced", "google gemini", "bard", "ia google", "gemini 2", "inteligencia artificial"),
        b("openai", "ChatGPT / OpenAI", "10A37F", BrandIconCategory.AI, "chatgpt", "chatgpt plus", "chatgpt pro", "gpt", "gpt4", "gpt-4", "gpt4o", "gpt-4o", "gpt5", "o1", "o3", "sora", "openai api", "chat gpt", "codex"),
        b("anthropic", "Claude", "D97757", BrandIconCategory.AI, "claude", "claude pro", "claude max", "claude ai", "anthropic", "claude code"),
        b("perplexity", "Perplexity", "1FB8CD", BrandIconCategory.AI, "perplexity pro", "perplexity ai", "busqueda ia"),
        b("meta", "Meta AI", "0467DF", BrandIconCategory.AI, "meta ai", "llama"),
        b("huggingface", "Hugging Face", "FFD21E", BrandIconCategory.AI, "hugging face", "hf"),
        b("mistralai", "Mistral AI", "FA520F", BrandIconCategory.AI, "mistral", "le chat"),
        b("midjourney", "Midjourney", "1B1B1F", BrandIconCategory.AI, "mj", "mid journey"),
        b("elevenlabs", "ElevenLabs", "111111", BrandIconCategory.AI, "eleven labs", "11labs"),
        b("runway", "Runway", "18181B", BrandIconCategory.AI, "runwayml", "runway gen"),
        b("suno", "Suno", "0F172A", BrandIconCategory.AI, "suno ai"),
        b("cursor", "Cursor", "18181B", BrandIconCategory.AI, "cursor ai", "cursor pro"),
        b("windsurf", "Windsurf", "09B6A2", BrandIconCategory.AI, "codeium"),
        b("githubcopilot", "GitHub Copilot", "24292F", BrandIconCategory.AI, "copilot", "github copilot"),
        b("replit", "Replit", "F26207", BrandIconCategory.AI, "replit core"),
        b("v0", "v0", "000000", BrandIconCategory.AI, "vercel v0"),
        b("deepseek", "DeepSeek", "4D6BFE", BrandIconCategory.AI, "deep seek"),
        b("qwen", "Qwen", "615CED", BrandIconCategory.AI, "tongyi"),
        b("cohere", "Cohere", "39594D", BrandIconCategory.AI),
        b("groq", "Groq", "F55036", BrandIconCategory.AI),
        b("ollama", "Ollama", "18181B", BrandIconCategory.AI),
        b("poe", "Poe", "625DF5", BrandIconCategory.AI, "quora poe"),
        b("jasper", "Jasper AI", "FF5B5B", BrandIconCategory.AI),
        b("synthesia", "Synthesia", "3B48E6", BrandIconCategory.AI),
        b("grammarly", "Grammarly", "15C39A", BrandIconCategory.AI, "grammarly pro"),
        b("deepl", "DeepL", "0F2B46", BrandIconCategory.AI, "deepl pro"),
        b("quillbot", "QuillBot", "499557", BrandIconCategory.AI),
        b("descript", "Descript", "00B2A9", BrandIconCategory.AI),
        b("notebooklm", "NotebookLM", "4285F4", BrandIconCategory.AI, "notebook lm"),
        b("gamma", "Gamma", "6E44FF", BrandIconCategory.AI, "gamma app"),

        // Streaming y TV (30)
        b("netflix", "Netflix", "E50914", BrandIconCategory.STREAMING, "netflix 4k", "netflix uhd", "netflix standard", "netflix premium", "nf", "peliculas", "series", "pantalla netflix"),
        b("youtube", "YouTube", "FF0000", BrandIconCategory.STREAMING, "youtube premium", "yt", "yt premium", "youtube tv", "youtube fam", "sin anuncios"),
        b("disneyplus", "Disney+", "113CCF", BrandIconCategory.STREAMING, "disney", "disney plus", "disney+", "star+", "star plus", "espn disney"),
        b("max", "Max", "002BE7", BrandIconCategory.STREAMING, "hbo", "hbo max", "hbomax", "max premium", "max platino"),
        b("primevideo", "Prime Video", "00A8E1", BrandIconCategory.STREAMING, "amazon prime", "amazon prime video", "prime", "primevideo", "video prime"),
        b("appletv", "Apple TV+", "111111", BrandIconCategory.STREAMING, "apple tv", "appletv+", "tv+"),
        b("crunchyroll", "Crunchyroll", "F47521", BrandIconCategory.STREAMING, "crunchy", "anime", "mega fan"),
        b("paramountplus", "Paramount+", "0064FF", BrandIconCategory.STREAMING, "paramount", "paramount plus"),
        b("hulu", "Hulu", "1CE783", BrandIconCategory.STREAMING),
        b("peacock", "Peacock", "111111", BrandIconCategory.STREAMING, "peacock tv"),
        b("twitch", "Twitch", "9146FF", BrandIconCategory.STREAMING, "twitch turbo"),
        b("kick", "Kick", "53FC18", BrandIconCategory.STREAMING),
        b("vimeo", "Vimeo", "1AB7EA", BrandIconCategory.STREAMING),
        b("plex", "Plex", "EBAF00", BrandIconCategory.STREAMING, "plex pass"),
        b("jellyfin", "Jellyfin", "00A4DC", BrandIconCategory.STREAMING),
        b("kodi", "Kodi", "17B2E7", BrandIconCategory.STREAMING),
        b("rakuten", "Rakuten TV", "BF0000", BrandIconCategory.STREAMING),
        b("dazn", "DAZN", "0C161C", BrandIconCategory.STREAMING),
        b("espn", "ESPN", "E50914", BrandIconCategory.STREAMING, "espn+"),
        b("mubi", "MUBI", "0C0C0C", BrandIconCategory.STREAMING),
        b("nebula", "Nebula", "2A9DF4", BrandIconCategory.STREAMING),
        b("curiositystream", "Curiosity Stream", "F2A900", BrandIconCategory.STREAMING),
        b("bilibili", "Bilibili", "00A1D6", BrandIconCategory.STREAMING),
        b("dailymotion", "Dailymotion", "0066DC", BrandIconCategory.STREAMING),
        b("rumble", "Rumble", "85C742", BrandIconCategory.STREAMING),
        b("fubo", "FuboTV", "E53B24", BrandIconCategory.STREAMING, "fubo tv"),
        b("sling", "Sling TV", "14AEE5", BrandIconCategory.STREAMING),
        b("tubi", "Tubi", "FA382F", BrandIconCategory.STREAMING),
        b("pluto", "Pluto TV", "FFF200", BrandIconCategory.STREAMING),
        b("vix", "ViX", "FF5B00", BrandIconCategory.STREAMING, "vix+", "vix plus"),
        b("clarovideo", "Claro Video", "E3262E", BrandIconCategory.STREAMING, "claro"),
        b("directv", "DirecTV", "00A8E0", BrandIconCategory.STREAMING, "dgo"),

        // Música y Audio (20)
        b("spotify", "Spotify", "1DB954", BrandIconCategory.MUSIC, "spotify premium", "spotify family", "spotify duo", "spoty", "musica", "spotify individual"),
        b("youtubemusic", "YouTube Music", "FF0000", BrandIconCategory.MUSIC, "yt music", "ytmusic", "youtube music", "musica youtube"),
        b("applemusic", "Apple Music", "FA243C", BrandIconCategory.MUSIC, "apple music", "musica apple"),
        b("deezer", "Deezer", "A238FF", BrandIconCategory.MUSIC, "deezer hifi", "deezer premium"),
        b("tidal", "Tidal", "111111", BrandIconCategory.MUSIC, "tidal hifi", "tidal plus"),
        b("soundcloud", "SoundCloud", "FF5500", BrandIconCategory.MUSIC, "soundcloud go"),
        b("amazonmusic", "Amazon Music", "00A8E1", BrandIconCategory.MUSIC),
        b("pandora", "Pandora", "3668FF", BrandIconCategory.MUSIC),
        b("qobuz", "Qobuz", "2E2E2E", BrandIconCategory.MUSIC),
        b("bandcamp", "Bandcamp", "1DA0C3", BrandIconCategory.MUSIC),
        b("shazam", "Shazam", "0088FF", BrandIconCategory.MUSIC),
        b("lastdotfm", "Last.fm", "D51007", BrandIconCategory.MUSIC, "lastfm"),
        b("mixcloud", "Mixcloud", "5000FF", BrandIconCategory.MUSIC),
        b("audible", "Audible", "F8991D", BrandIconCategory.MUSIC, "audiolibros"),
        b("pocketcasts", "Pocket Casts", "F43E37", BrandIconCategory.MUSIC),
        b("castbox", "Castbox", "F55B23", BrandIconCategory.MUSIC),
        b("audiomack", "Audiomack", "FFA200", BrandIconCategory.MUSIC),
        b("beatport", "Beatport", "01FF95", BrandIconCategory.MUSIC),
        b("musixmatch", "Musixmatch", "FF6050", BrandIconCategory.MUSIC),
        b("tunein", "TuneIn", "14D8CC", BrandIconCategory.MUSIC),

        // Diseño, foto y video (30)
        b("canva", "Canva", "00C4CC", BrandIconCategory.DESIGN, "canva pro", "canva edu", "canva equipos", "diseno", "plantillas"),
        b("capcut", "CapCut", "111111", BrandIconCategory.DESIGN, "cap cut", "capcut pro", "capcut pc", "edicion video", "editor video"),
        b("adobecreativecloud", "Adobe Creative Cloud", "DA1F26", BrandIconCategory.DESIGN, "adobe", "adobe cc", "creative cloud", "paquete adobe"),
        b("adobephotoshop", "Photoshop", "31A8FF", BrandIconCategory.DESIGN, "photoshop", "ps"),
        b("adobeillustrator", "Illustrator", "FF9A00", BrandIconCategory.DESIGN, "illustrator", "ai"),
        b("adobepremierepro", "Premiere Pro", "9999FF", BrandIconCategory.DESIGN, "premiere", "premiere pro"),
        b("adobeaftereffects", "After Effects", "9999FF", BrandIconCategory.DESIGN, "after effects", "ae"),
        b("adobelightroom", "Lightroom", "31A8FF", BrandIconCategory.DESIGN, "lightroom", "lr"),
        b("adobeacrobatreader", "Adobe Acrobat", "EC1C24", BrandIconCategory.DESIGN, "acrobat", "pdf pro"),
        b("figma", "Figma", "F24E1E", BrandIconCategory.DESIGN, "figma pro"),
        b("framer", "Framer", "0055FF", BrandIconCategory.DESIGN),
        b("sketch", "Sketch", "F7B500", BrandIconCategory.DESIGN),
        b("blender", "Blender", "F5792A", BrandIconCategory.DESIGN),
        b("autodesk", "Autodesk", "0696D7", BrandIconCategory.DESIGN, "autocad", "maya"),
        b("davinciresolve", "DaVinci Resolve", "233A51", BrandIconCategory.DESIGN, "davinci"),
        b("picsart", "Picsart", "C209C1", BrandIconCategory.DESIGN, "picsart gold"),
        b("vsco", "VSCO", "111111", BrandIconCategory.DESIGN),
        b("freepik", "Freepik", "1273EB", BrandIconCategory.DESIGN, "freepik premium"),
        b("envato", "Envato Elements", "82B541", BrandIconCategory.DESIGN, "envato", "elements"),
        b("shutterstock", "Shutterstock", "EE2B24", BrandIconCategory.DESIGN),
        b("unsplash", "Unsplash", "111111", BrandIconCategory.DESIGN),
        b("pexels", "Pexels", "05A081", BrandIconCategory.DESIGN),
        b("procreate", "Procreate", "1F1F1F", BrandIconCategory.DESIGN),
        b("inshot", "InShot", "FF2E63", BrandIconCategory.DESIGN, "inshot pro"),
        b("kinemaster", "KineMaster", "F14336", BrandIconCategory.DESIGN),
        b("filmora", "Filmora", "00E5B4", BrandIconCategory.DESIGN, "wondershare"),
        b("loom", "Loom", "625DF5", BrandIconCategory.DESIGN),
        b("miro", "Miro", "FFD02F", BrandIconCategory.DESIGN),
        b("webflow", "Webflow", "146EF5", BrandIconCategory.DESIGN),
        b("wix", "Wix", "0C6EFC", BrandIconCategory.DESIGN),

        // VPN y seguridad (24)
        b("surfshark", "Surfshark", "178BF1", BrandIconCategory.VPN, "surfshark vpn", "surf shark", "ss vpn", "shark vpn"),
        b("nordvpn", "NordVPN", "4687FF", BrandIconCategory.VPN, "nord", "nord vpn", "nordpass", "nord locker"),
        b("expressvpn", "ExpressVPN", "DA3940", BrandIconCategory.VPN, "express vpn", "expres vpn"),
        b("protonvpn", "Proton VPN", "6D4AFF", BrandIconCategory.VPN, "proton", "protonvpn", "proton unlimited", "vpn proton"),
        b("mullvad", "Mullvad", "192E45", BrandIconCategory.VPN, "mullvad vpn"),
        b("cyberghost", "CyberGhost", "FFCC00", BrandIconCategory.VPN, "cyber ghost"),
        b("privateinternetaccess", "PIA VPN", "5BB950", BrandIconCategory.VPN, "pia"),
        b("windscribe", "Windscribe", "02569B", BrandIconCategory.VPN),
        b("tailscale", "Tailscale", "242424", BrandIconCategory.VPN),
        b("wireguard", "WireGuard", "88171A", BrandIconCategory.VPN),
        b("cloudflare", "Cloudflare WARP", "F38020", BrandIconCategory.VPN, "cloudflare", "warp", "1.1.1.1"),
        b("adguard", "AdGuard", "68BC71", BrandIconCategory.VPN, "adguard vpn"),
        b("1password", "1Password", "0094F5", BrandIconCategory.VPN, "onepassword"),
        b("bitwarden", "Bitwarden", "175DDC", BrandIconCategory.VPN),
        b("lastpass", "LastPass", "D32D27", BrandIconCategory.VPN),
        b("dashlane", "Dashlane", "0E353D", BrandIconCategory.VPN),
        b("protonmail", "Proton Mail", "6D4AFF", BrandIconCategory.VPN, "proton mail"),
        b("kaspersky", "Kaspersky", "006D5C", BrandIconCategory.VPN),
        b("norton", "Norton", "FFE01A", BrandIconCategory.VPN),
        b("malwarebytes", "Malwarebytes", "003299", BrandIconCategory.VPN),
        b("avast", "Avast", "FF7800", BrandIconCategory.VPN),
        b("mcafee", "McAfee", "C01818", BrandIconCategory.VPN),
        b("authy", "Authy", "EC1C24", BrandIconCategory.VPN),
        b("nextdns", "NextDNS", "0070F3", BrandIconCategory.VPN),

        // Gaming (28)
        b("playstation", "PlayStation", "003791", BrandIconCategory.GAMING, "psn", "ps plus", "psplus", "ps5", "ps4", "play station"),
        b("xbox", "Xbox Game Pass", "107C10", BrandIconCategory.GAMING, "xbox", "game pass", "gamepass", "xbox live"),
        b("nintendoswitch", "Nintendo Switch", "E60012", BrandIconCategory.GAMING, "nintendo", "ns", "ns games", "switch", "switch online", "nso"),
        b("steam", "Steam", "171A21", BrandIconCategory.GAMING, "steam wallet", "steam card"),
        b("epicgames", "Epic Games", "313131", BrandIconCategory.GAMING, "epic", "fortnite"),
        b("ea", "EA Play", "FF4747", BrandIconCategory.GAMING, "ea play", "origin", "fc25", "fifa"),
        b("ubisoft", "Ubisoft+", "0070FF", BrandIconCategory.GAMING, "ubisoft", "uplay"),
        b("battledotnet", "Battle.net", "148EFF", BrandIconCategory.GAMING, "blizzard", "battlenet"),
        b("riotgames", "Riot Games", "D32936", BrandIconCategory.GAMING, "valorant", "lol", "league of legends"),
        b("roblox", "Roblox", "000000", BrandIconCategory.GAMING, "robux"),
        b("minecraft", "Minecraft", "62B47A", BrandIconCategory.GAMING, "mojang"),
        b("unity", "Unity", "111111", BrandIconCategory.GAMING),
        b("unrealengine", "Unreal Engine", "0E1128", BrandIconCategory.GAMING, "unreal"),
        b("gogdotcom", "GOG", "86328A", BrandIconCategory.GAMING, "gog galaxy"),
        b("itchdotio", "itch.io", "FA5C5C", BrandIconCategory.GAMING),
        b("nvidia", "GeForce NOW", "76B900", BrandIconCategory.GAMING, "geforce", "geforce now"),
        b("rockstargames", "Rockstar Games", "FCAF17", BrandIconCategory.GAMING, "gta", "rockstar"),
        b("activision", "Call of Duty", "000000", BrandIconCategory.GAMING, "cod", "warzone"),
        b("supercell", "Supercell", "1C1C1C", BrandIconCategory.GAMING, "clash royale", "brawl stars"),
        b("chessdotcom", "Chess.com", "7FA650", BrandIconCategory.GAMING, "chess"),
        b("lichess", "Lichess", "111111", BrandIconCategory.GAMING),
        b("curseforge", "CurseForge", "F16436", BrandIconCategory.GAMING),
        b("retroarch", "RetroArch", "000000", BrandIconCategory.GAMING),
        b("razer", "Razer", "44D62C", BrandIconCategory.GAMING),
        b("logitechg", "Logitech G", "00B8FC", BrandIconCategory.GAMING),
        b("amd", "AMD", "ED1C24", BrandIconCategory.GAMING),
        b("intel", "Intel", "0071C5", BrandIconCategory.GAMING),
        b("corsair", "Corsair", "ECE81A", BrandIconCategory.GAMING),

        // Productividad y oficina (28)
        b("microsoft", "Microsoft 365", "0078D4", BrandIconCategory.PRODUCTIVITY, "microsoft 365", "office", "office 365", "office 2024", "m365", "windows", "word", "excel", "powerpoint", "onedrive", "oficina"),
        b("notion", "Notion", "111111", BrandIconCategory.PRODUCTIVITY, "notion plus", "notion ai"),
        b("obsidian", "Obsidian", "7C3AED", BrandIconCategory.PRODUCTIVITY),
        b("evernote", "Evernote", "00A82D", BrandIconCategory.PRODUCTIVITY),
        b("todoist", "Todoist", "E44332", BrandIconCategory.PRODUCTIVITY),
        b("ticktick", "TickTick", "4772FA", BrandIconCategory.PRODUCTIVITY),
        b("trello", "Trello", "0052CC", BrandIconCategory.PRODUCTIVITY),
        b("asana", "Asana", "F06A6A", BrandIconCategory.PRODUCTIVITY),
        b("clickup", "ClickUp", "7B68EE", BrandIconCategory.PRODUCTIVITY),
        b("linear", "Linear", "5E6AD2", BrandIconCategory.PRODUCTIVITY),
        b("jira", "Jira", "0052CC", BrandIconCategory.PRODUCTIVITY, "atlassian"),
        b("confluence", "Confluence", "172B4D", BrandIconCategory.PRODUCTIVITY),
        b("airtable", "Airtable", "18BFFF", BrandIconCategory.PRODUCTIVITY),
        b("coda", "Coda", "F46A54", BrandIconCategory.PRODUCTIVITY),
        b("slack", "Slack", "4A154B", BrandIconCategory.PRODUCTIVITY),
        b("zoom", "Zoom", "0B5CFF", BrandIconCategory.PRODUCTIVITY, "zoom pro"),
        b("googlemeet", "Google Meet", "00897B", BrandIconCategory.PRODUCTIVITY, "meet"),
        b("googlecalendar", "Google Calendar", "4285F4", BrandIconCategory.PRODUCTIVITY, "calendar"),
        b("googledocs", "Google Docs", "4285F4", BrandIconCategory.PRODUCTIVITY, "docs"),
        b("googlesheets", "Google Sheets", "34A853", BrandIconCategory.PRODUCTIVITY, "sheets", "hoja"),
        b("gmail", "Gmail", "EA4335", BrandIconCategory.PRODUCTIVITY, "correo", "google mail"),
        b("zapier", "Zapier", "FF4F00", BrandIconCategory.PRODUCTIVITY),
        b("make", "Make", "6D00CC", BrandIconCategory.PRODUCTIVITY, "integromat"),
        b("n8n", "n8n", "EA4B71", BrandIconCategory.PRODUCTIVITY),
        b("calendly", "Calendly", "006BFF", BrandIconCategory.PRODUCTIVITY),
        b("docusign", "DocuSign", "FFCC22", BrandIconCategory.PRODUCTIVITY),
        b("raycast", "Raycast", "FF6363", BrandIconCategory.PRODUCTIVITY),
        b("arc", "Arc Browser", "FF5E7E", BrandIconCategory.PRODUCTIVITY),

        // Nube y desarrollo (32)
        b("google", "Google One", "4285F4", BrandIconCategory.CLOUD, "google one", "google workspace", "gsuite", "google", "almacenamiento google", "nube google"),
        b("googledrive", "Google Drive", "4285F4", BrandIconCategory.CLOUD, "drive", "gdrive", "google drive"),
        b("icloud", "iCloud+", "3693F3", BrandIconCategory.CLOUD, "icloud", "icloud+", "apple icloud", "nube apple"),
        b("apple", "Apple", "111111", BrandIconCategory.CLOUD, "apple one", "apple store", "app store"),
        b("dropbox", "Dropbox", "0061FF", BrandIconCategory.CLOUD, "dropbox plus"),
        b("mega", "MEGA", "D9272E", BrandIconCategory.CLOUD, "mega nz"),
        b("box", "Box", "0061D5", BrandIconCategory.CLOUD),
        b("terabox", "TeraBox", "3B82F6", BrandIconCategory.CLOUD),
        b("github", "GitHub", "181717", BrandIconCategory.CLOUD, "github pro"),
        b("gitlab", "GitLab", "FC6D26", BrandIconCategory.CLOUD),
        b("bitbucket", "Bitbucket", "0052CC", BrandIconCategory.CLOUD),
        b("vercel", "Vercel", "111111", BrandIconCategory.CLOUD),
        b("netlify", "Netlify", "00C7B7", BrandIconCategory.CLOUD),
        b("firebase", "Firebase", "FFCA28", BrandIconCategory.CLOUD),
        b("supabase", "Supabase", "3FCF8E", BrandIconCategory.CLOUD),
        b("googlecloud", "Google Cloud", "4285F4", BrandIconCategory.CLOUD, "gcp"),
        b("amazonwebservices", "AWS", "FF9900", BrandIconCategory.CLOUD, "aws", "amazon web services"),
        b("digitalocean", "DigitalOcean", "0080FF", BrandIconCategory.CLOUD),
        b("railway", "Railway", "0B0D0E", BrandIconCategory.CLOUD),
        b("render", "Render", "46E3B7", BrandIconCategory.CLOUD),
        b("docker", "Docker", "2496ED", BrandIconCategory.CLOUD),
        b("kubernetes", "Kubernetes", "326CE5", BrandIconCategory.CLOUD),
        b("postman", "Postman", "FF6C37", BrandIconCategory.CLOUD),
        b("jetbrains", "JetBrains", "111111", BrandIconCategory.CLOUD, "intellij", "pycharm", "webstorm"),
        b("android", "Android", "3DDC84", BrandIconCategory.CLOUD, "google play", "play store"),
        b("linux", "Linux", "FCC624", BrandIconCategory.CLOUD),
        b("ubuntu", "Ubuntu", "E95420", BrandIconCategory.CLOUD),
        b("python", "Python", "3776AB", BrandIconCategory.CLOUD),
        b("wordpress", "WordPress", "21759B", BrandIconCategory.CLOUD),
        b("namecheap", "Namecheap", "DE3723", BrandIconCategory.CLOUD),
        b("godaddy", "GoDaddy", "1BDBDB", BrandIconCategory.CLOUD),
        b("hostinger", "Hostinger", "673DE6", BrandIconCategory.CLOUD),

        // Social y mensajería (24)
        b("telegram", "Telegram", "26A5E4", BrandIconCategory.SOCIAL, "telegram premium", "tg", "tg premium"),
        b("whatsapp", "WhatsApp", "25D366", BrandIconCategory.SOCIAL, "wa", "whats app", "whatsapp business"),
        b("discord", "Discord", "5865F2", BrandIconCategory.SOCIAL, "discord nitro", "nitro"),
        b("instagram", "Instagram", "E4405F", BrandIconCategory.SOCIAL, "ig", "insta"),
        b("tiktok", "TikTok", "111111", BrandIconCategory.SOCIAL, "tik tok"),
        b("facebook", "Facebook", "0866FF", BrandIconCategory.SOCIAL, "fb"),
        b("messenger", "Messenger", "00B2FF", BrandIconCategory.SOCIAL),
        b("x", "X / Twitter", "111111", BrandIconCategory.SOCIAL, "twitter", "x premium", "twitter blue"),
        b("threads", "Threads", "111111", BrandIconCategory.SOCIAL),
        b("bluesky", "Bluesky", "0285FF", BrandIconCategory.SOCIAL, "bsky"),
        b("reddit", "Reddit", "FF4500", BrandIconCategory.SOCIAL, "reddit premium"),
        b("snapchat", "Snapchat", "FFFC00", BrandIconCategory.SOCIAL, "snap", "snapchat+"),
        b("pinterest", "Pinterest", "BD081C", BrandIconCategory.SOCIAL),
        b("linkedin", "LinkedIn", "0A66C2", BrandIconCategory.SOCIAL, "linkedin premium"),
        b("signal", "Signal", "3A76F0", BrandIconCategory.SOCIAL),
        b("viber", "Viber", "7360F2", BrandIconCategory.SOCIAL),
        b("skype", "Skype", "00AFF0", BrandIconCategory.SOCIAL),
        b("mastodon", "Mastodon", "6364FF", BrandIconCategory.SOCIAL),
        b("tumblr", "Tumblr", "36465D", BrandIconCategory.SOCIAL),
        b("vk", "VK", "0077FF", BrandIconCategory.SOCIAL),
        b("wechat", "WeChat", "07C160", BrandIconCategory.SOCIAL),
        b("line", "LINE", "00C300", BrandIconCategory.SOCIAL),
        b("patreon", "Patreon", "FF424D", BrandIconCategory.SOCIAL),
        b("onlyfans", "OnlyFans", "00AFF0", BrandIconCategory.SOCIAL),

        // Finanzas, pagos y tiendas (24)
        b("paypal", "PayPal", "00457C", BrandIconCategory.FINANCE, "pay pal"),
        b("stripe", "Stripe", "635BFF", BrandIconCategory.FINANCE),
        b("visa", "Visa", "1A1F71", BrandIconCategory.FINANCE),
        b("mastercard", "Mastercard", "EB001B", BrandIconCategory.FINANCE),
        b("binance", "Binance", "F0B90B", BrandIconCategory.FINANCE, "usdt", "crypto"),
        b("coinbase", "Coinbase", "0052FF", BrandIconCategory.FINANCE),
        b("wise", "Wise", "9FE870", BrandIconCategory.FINANCE, "transferwise"),
        b("revolut", "Revolut", "111111", BrandIconCategory.FINANCE),
        b("cashapp", "Cash App", "00D632", BrandIconCategory.FINANCE, "cashapp"),
        b("zelle", "Zelle", "6D1ED4", BrandIconCategory.FINANCE),
        b("venmo", "Venmo", "008CFF", BrandIconCategory.FINANCE),
        b("mercadopago", "Mercado Pago", "009EE3", BrandIconCategory.FINANCE),
        b("amazon", "Amazon", "FF9900", BrandIconCategory.FINANCE, "amzn"),
        b("ebay", "eBay", "E53238", BrandIconCategory.FINANCE),
        b("aliexpress", "AliExpress", "FF4747", BrandIconCategory.FINANCE, "ali express"),
        b("shein", "SHEIN", "111111", BrandIconCategory.FINANCE),
        b("temu", "Temu", "FB7701", BrandIconCategory.FINANCE),
        b("shopify", "Shopify", "7AB55C", BrandIconCategory.FINANCE),
        b("etsy", "Etsy", "F16521", BrandIconCategory.FINANCE),
        b("walmart", "Walmart", "0071CE", BrandIconCategory.FINANCE),
        b("uber", "Uber One", "111111", BrandIconCategory.FINANCE, "uber"),
        b("airbnb", "Airbnb", "FF5A5F", BrandIconCategory.FINANCE),
        b("bookingdotcom", "Booking.com", "003580", BrandIconCategory.FINANCE, "booking"),
        b("tradingview", "TradingView", "131722", BrandIconCategory.FINANCE, "trading view"),

        // Educación y lectura (18)
        b("duolingo", "Duolingo", "58CC02", BrandIconCategory.EDUCATION, "duolingo super", "duolingo max"),
        b("coursera", "Coursera", "0056D2", BrandIconCategory.EDUCATION, "coursera plus"),
        b("udemy", "Udemy", "A435F0", BrandIconCategory.EDUCATION),
        b("platzi", "Platzi", "98CA3F", BrandIconCategory.EDUCATION),
        b("skillshare", "Skillshare", "00FF84", BrandIconCategory.EDUCATION),
        b("khanacademy", "Khan Academy", "14BF96", BrandIconCategory.EDUCATION),
        b("codecademy", "Codecademy", "1F4056", BrandIconCategory.EDUCATION),
        b("brilliant", "Brilliant", "111111", BrandIconCategory.EDUCATION),
        b("edx", "edX", "02262B", BrandIconCategory.EDUCATION),
        b("scribd", "Scribd", "1A7BBA", BrandIconCategory.EDUCATION, "everand"),
        b("medium", "Medium", "111111", BrandIconCategory.EDUCATION),
        b("substack", "Substack", "FF6719", BrandIconCategory.EDUCATION),
        b("goodreads", "Goodreads", "553B08", BrandIconCategory.EDUCATION),
        b("kindle", "Kindle", "111111", BrandIconCategory.EDUCATION, "kindle unlimited"),
        b("anki", "Anki", "0099FF", BrandIconCategory.EDUCATION),
        b("quizlet", "Quizlet", "4255FF", BrandIconCategory.EDUCATION),
        b("memrise", "Memrise", "2B3648", BrandIconCategory.EDUCATION),
        b("blinkist", "Blinkist", "2CE080", BrandIconCategory.EDUCATION),

        // Otros populares (14)
        b("samsung", "Samsung", "1428A0", BrandIconCategory.OTHER),
        b("xiaomi", "Xiaomi", "FF6900", BrandIconCategory.OTHER),
        b("huawei", "Huawei", "CF0A2C", BrandIconCategory.OTHER),
        b("sony", "Sony", "111111", BrandIconCategory.OTHER),
        b("tesla", "Tesla", "CC0000", BrandIconCategory.OTHER),
        b("strava", "Strava", "FC4C02", BrandIconCategory.OTHER),
        b("nike", "Nike", "111111", BrandIconCategory.OTHER),
        b("fitbit", "Fitbit", "00B0B9", BrandIconCategory.OTHER),
        b("myfitnesspal", "MyFitnessPal", "0066EE", BrandIconCategory.OTHER),
        b("headspace", "Headspace", "F47D31", BrandIconCategory.OTHER),
        b("calm", "Calm", "2582DE", BrandIconCategory.OTHER),
        b("tinder", "Tinder", "FF6B6B", BrandIconCategory.OTHER, "tinder gold", "tinder plus"),
        b("bumble", "Bumble", "FFC629", BrandIconCategory.OTHER),
        b("googlemaps", "Google Maps", "4285F4", BrandIconCategory.OTHER)
    ).distinctBy { it.slug }

    val bySlug: Map<String, BrandIconDef> = all.associateBy { it.slug }

    private val searchEntries: List<Pair<String, BrandIconDef>> by lazy {
        val list = mutableListOf<Pair<String, BrandIconDef>>()
        for (def in all) {
            list.add(normalize(def.displayName) to def)
            list.add(normalize(def.slug) to def)
            for (alias in def.aliases) {
                val n = normalize(alias)
                if (n.isNotEmpty()) list.add(n to def)
            }
        }
        // Longer normalized keys match first so "youtube music" wins over "youtube".
        list.distinctBy { it.first to it.second.slug }.sortedByDescending { it.first.length }
    }

    private val fillerTokens = setOf(
        "cuenta", "cuentas", "suscripcion", "suscripciones", "plan", "mensual", "anual",
        "trimestral", "semestral", "combo", "paquete", "perfil", "perfiles", "pantalla",
        "pantallas", "personal", "individual", "compartida", "compartido", "familiar",
        "familia", "estandar", "standard", "basico", "basica", "mes", "meses", "ano",
        "anos", "de", "del", "la", "el", "los", "las", "para", "con", "por", "sin",
        "1mes", "2meses", "3meses", "6meses", "12meses", "1m", "3m", "6m", "12m",
        "4k", "uhd", "hd", "fhd", "renovar", "renovacion", "activa", "activo", "original",
        "privada", "privado", "completa", "completo", "full", "vip"
    )

    private val tierTokens = setOf(
        "pro", "plus", "ultra", "lite", "mini", "duo", "premium", "edu", "estudiante",
        "student", "team", "teams", "business", "empresa", "enterprise", "starter",
        "basic", "creator", "studio", "advanced", "extra", "gold", "silver",
        "platinum", "diamond", "super", "mega", "max", "cloud", "storage",
        "almacenamiento", "tb", "gb", "mb", "1tb", "2tb", "4tb", "50gb", "100gb",
        "200gb", "500gb", "x1", "x2", "x3", "x4", "x5", "x6", "x8", "x10",
        "2024", "2025", "2026", "2027", "cc"
    )

    private val gluedTierSuffixes = listOf(
        "enterprise", "business", "premium", "student", "creator", "studio",
        "ultra", "plus", "lite", "mini", "team", "gold", "mega", "pro", "duo",
        "edu", "vip", "hd", "4k", "ai", "ia"
    )

    private fun peelGluedTier(token: String): String {
        var current = token
        repeat(2) {
            val match = gluedTierSuffixes.firstOrNull { suffix ->
                current.length >= suffix.length + 3 && current.endsWith(suffix)
            } ?: return current
            current = current.dropLast(match.length)
        }
        return current
    }

    private fun stripFillers(normalized: String): String {
        val noFillers = normalized.split(' ').filter { it.isNotBlank() && it !in fillerTokens }
        val base = if (noFillers.isEmpty()) normalized.split(' ').filter { it.isNotBlank() } else noFillers
        // Drop tier words only if at least one core brand token survives (keeps standalone "Max").
        val core = base.filter { it !in tierTokens }
        val chosen = if (core.isNotEmpty()) core else base
        return if (chosen.isEmpty()) normalized else chosen.joinToString(" ")
    }

    private fun buildUnpeeled(cleaned: String): String {
        val tokens = cleaned.split(' ').filter { it.isNotBlank() }.map { tok ->
            val peeled = peelGluedTier(tok)
            if (peeled.length >= 3) peeled else tok
        }
        return tokens.joinToString(" ")
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev2 = IntArray(b.length + 1)
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            val ca = a[i - 1]
            for (j in 1..b.length) {
                val cb = b[j - 1]
                val cost = if (ca == cb) 0 else 1
                var d = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
                // Adjacent transposition (e.g. "chatgtp" -> "chatgpt") counts as 1 edit.
                if (i > 1 && j > 1 && ca == b[j - 2] && a[i - 2] == cb) {
                    d = minOf(d, prev2[j - 2] + 1)
                }
                curr[j] = d
            }
            val tmp = prev2
            prev2 = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    private fun scoreMatch(
        norm: String,
        cleaned: String,
        compact: String,
        unpeeled: String,
        unpeeledCompact: String,
        key: String
    ): Int {
        if (key.isEmpty()) return 0
        if (key == norm) return 1000
        if (cleaned.isNotEmpty() && key == cleaned) return 960
        if (unpeeled.isNotEmpty() && key == unpeeled) return 940
        val keyCompact = key.replace(" ", "")
        if (compact.isNotEmpty() && keyCompact == compact && keyCompact.length >= 3) return 900
        if (unpeeledCompact.isNotEmpty() && keyCompact == unpeeledCompact && keyCompact.length >= 3) return 880

        val padded = " $norm "
        if (key.length >= 3 && padded.contains(" $key ")) {
            return 720 + (key.length * 4).coerceAtMost(120)
        }
        val cleanedPadded = " $cleaned "
        if (key.length >= 3 && cleaned.isNotEmpty() && cleanedPadded.contains(" $key ")) {
            return 700 + (key.length * 4).coerceAtMost(120)
        }
        val unpeeledPadded = " $unpeeled "
        if (key.length >= 3 && unpeeled.isNotEmpty() && unpeeledPadded.contains(" $key ")) {
            return 680 + (key.length * 4).coerceAtMost(120)
        }
        if (keyCompact.length >= 4 && (compact.contains(keyCompact) || unpeeledCompact.contains(keyCompact))) {
            return 620 + (keyCompact.length * 3).coerceAtMost(90)
        }
        if (key.length >= 4 && norm.contains(key)) {
            return 520 + (key.length * 2).coerceAtMost(80)
        }

        // Token-level prefix & mild typo tolerance (e.g. "netflx", "spotifi", "chatgtp")
        val queryTokens = (cleaned.split(' ') + unpeeled.split(' '))
            .filter { it.length >= 4 }
            .distinct()
        val keyTokens = key.split(' ').filter { it.length >= 4 }
        var best = 0
        for (qt in queryTokens) {
            for (kt in keyTokens) {
                if (qt.startsWith(kt) || kt.startsWith(qt)) {
                    val ratio = minOf(qt.length, kt.length).toFloat() / maxOf(qt.length, kt.length).toFloat()
                    if (ratio >= 0.65f) best = maxOf(best, 380 + (ratio * 80).toInt())
                } else {
                    val maxDist = if (minOf(qt.length, kt.length) >= 8) 2 else 1
                    if (kotlin.math.abs(qt.length - kt.length) <= maxDist && minOf(qt.length, kt.length) >= 5) {
                        val d = levenshtein(qt, kt)
                        if (d <= maxDist) {
                            best = maxOf(best, 440 - d * 55 + kt.length.coerceAtMost(10))
                        }
                    }
                }
            }
        }
        return best
    }

    private fun rankedMatches(name: String?, minScore: Int): List<Pair<BrandIconDef, Int>> {
        val norm = normalize(name.orEmpty())
        if (norm.isEmpty()) return emptyList()
        val cleaned = stripFillers(norm)
        val unpeeled = buildUnpeeled(cleaned)
        val compact = cleaned.replace(" ", "")
        val unpeeledCompact = unpeeled.replace(" ", "")
        val bestBySlug = mutableMapOf<String, Pair<BrandIconDef, Int>>()
        for ((key, def) in searchEntries) {
            val s = scoreMatch(norm, cleaned, compact, unpeeled, unpeeledCompact, key)
            if (s >= minScore) {
                val prev = bestBySlug[def.slug]
                if (prev == null || s > prev.second) {
                    bestBySlug[def.slug] = def to s
                }
            }
        }
        return bestBySlug.values.sortedWith(
            compareByDescending<Pair<BrandIconDef, Int>> { it.second }
                .thenBy { it.first.displayName.lowercase(Locale.ROOT) }
        )
    }

    /**
     * Resolves a brand icon deterministically:
     * 1. Manual override by exact key (`product:<id>`, normalized name, or `service:<norm>`)
     * 2. Scored match across display names, slugs, Spanish/English aliases, compact forms, and mild typos
     */
    fun resolve(
        name: String?,
        overrides: Map<String, String> = emptyMap(),
        productId: String? = null
    ): BrandIconDef? {
        if (!productId.isNullOrBlank()) {
            overrides["product:$productId"]?.let(bySlug::get)?.let { return it }
        }
        val norm = normalize(name.orEmpty())
        if (norm.isNotEmpty()) {
            overrides[norm]?.let(bySlug::get)?.let { return it }
            overrides["service:$norm"]?.let(bySlug::get)?.let { return it }
        }
        if (norm.isEmpty()) return null
        return rankedMatches(norm, minScore = 380).firstOrNull()?.first
    }

    /**
     * Returns top similar brand candidates for a service/product title, useful in the picker UI.
     */
    fun suggest(name: String?, limit: Int = 6): List<BrandIconDef> {
        if (name.isNullOrBlank()) return emptyList()
        return rankedMatches(name, minScore = 360).take(limit).map { it.first }
    }

    fun filter(
        query: String,
        category: BrandIconCategory?,
        overrides: Map<String, String> = emptyMap(),
        onlyManual: Boolean = false
    ): List<BrandIconDef> {
        val manualSlugs = if (onlyManual) overrides.values.toSet() else emptySet()
        val base = all.filter { def ->
            val catOk = category == null || def.category == category
            val manualOk = !onlyManual || def.slug in manualSlugs
            catOk && manualOk
        }
        val q = normalize(query)
        if (q.isEmpty()) return base
        val ranked = rankedMatches(query, minScore = 360).map { it.first }.filter { it in base }.toMutableList()
        val seen = ranked.map { it.slug }.toHashSet()
        val direct = base.filter { def ->
            def.slug !in seen && (
                normalize(def.displayName).contains(q) ||
                    def.slug.contains(q) ||
                    def.aliases.any { normalize(it).contains(q) }
                )
        }
        ranked.addAll(direct)
        return ranked
    }

    fun overrideKeyForService(name: String): String = "service:${normalize(name)}"

    fun overrideKeyForProduct(productId: String): String = "product:$productId"

    fun normalize(raw: String): String {
        if (raw.isBlank()) return ""
        val decomposed = Normalizer.normalize(raw.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9+]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun relativeLuminance(hex: String): Double {
        val clean = hex.removePrefix("#").trim()
        if (clean.length != 6) return 0.5
        val r = clean.substring(0, 2).toIntOrNull(16) ?: return 0.5
        val g = clean.substring(2, 4).toIntOrNull(16) ?: return 0.5
        val b = clean.substring(4, 6).toIntOrNull(16) ?: return 0.5
        fun chan(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * chan(r) + 0.7152 * chan(g) + 0.0722 * chan(b)
    }
}
