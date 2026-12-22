package com.example.data

import com.example.model.Team
import com.example.model.TeamBranding
import kotlin.random.Random

data class WorldMarket(
    val city: String,
    val abbr: String,
    val country: String,
    val continentBloc: String, // "NorthAmerica" | "Europe" | "SouthAmerica" | "AsiaOceania"
    val timeZoneBelt: String,
    val currencyZone: String,
    val marketTier: Int, // 1 = Small, 2 = Medium, 3 = Big
    val stadiumName: String,
    val defaultNickname: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val badgeStyle: String
) {
    val suggestedNickname: String get() = defaultNickname

    val bidFeeMillions: Double get() = WorldMarkets.bidFeeMillions(marketTier)

    fun marketTierLabel(): String = when (marketTier) {
        3 -> "big"
        2 -> "medium"
        else -> "small"
    }

    fun toCityTemplate(): CityTemplate = CityTemplate(
        city = city,
        abbr = abbr,
        country = country,
        continentBloc = continentBloc,
        timeZoneBelt = timeZoneBelt,
        currencyZone = currencyZone,
        marketTier = marketTierLabel(),
        nickname = defaultNickname,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor,
        badgeStyle = badgeStyle
    )
}

/**
 * Curated database of 132 real-world global sports markets across
 * NorthAmerica (USA, Canada, Mexico), Europe, SouthAmerica, and AsiaOceania.
 */
object WorldMarkets {

    private fun m(
        city: String,
        abbr: String,
        country: String,
        bloc: String,
        tz: String,
        cur: String,
        tier: Int,
        stadium: String,
        nick: String,
        c1: Long,
        c2: Long,
        style: String
    ) = WorldMarket(city, abbr, country, bloc, tz, cur, tier, stadium, nick, c1, c2, style)

    // 52 NorthAmerica (USA, Canada, Mexico) + 36 Europe + 18 SouthAmerica + 26 AsiaOceania = 132 Cities
    val all132: List<WorldMarket> = listOf(
        // --- NORTH AMERICA: USA (38) ---
        m("New York", "NYK", "USA", "NorthAmerica", "UTC-5", "USD", 3, "Empire Metrodome", "Empire", 0xFF1D4ED8, 0xFFF59E0B, "shield"),
        m("Los Angeles", "LAX", "USA", "NorthAmerica", "UTC-8", "USD", 3, "Pacific Coliseum", "Solars", 0xFF5B21B6, 0xFFFBBF24, "circle"),
        m("Chicago", "CHI", "USA", "NorthAmerica", "UTC-6", "USD", 3, "Lakefront Field", "Foundry", 0xFFDC2626, 0xFF0F172A, "diamond"),
        m("Dallas", "DAL", "USA", "NorthAmerica", "UTC-6", "USD", 3, "Lone Star Arena", "Outlaws", 0xFF0369A1, 0xFFE2E8F0, "hexagon"),
        m("Boston", "BOS", "USA", "NorthAmerica", "UTC-5", "USD", 3, "Harbor Garden", "Minutemen", 0xFF047857, 0xFFFDE68A, "shield"),
        m("San Francisco", "SFO", "USA", "NorthAmerica", "UTC-8", "USD", 3, "Golden Gate Park", "Bay Hawks", 0xFFB91C1C, 0xFFF59E0B, "shield"),
        m("Houston", "HOU", "USA", "NorthAmerica", "UTC-6", "USD", 3, "Space City Stadium", "Orbit", 0xFF0F766E, 0xFFFBBF24, "diamond"),
        m("Miami", "MIA", "USA", "NorthAmerica", "UTC-5", "USD", 2, "Biscayne Sun Bowl", "Vice Tide", 0xFF06B6D4, 0xFFEC4899, "circle"),
        m("Seattle", "SEA", "USA", "NorthAmerica", "UTC-8", "USD", 2, "Emerald Sound Park", "Cascades", 0xFF0D9488, 0xFF84CC16, "hexagon"),
        m("Atlanta", "ATL", "USA", "NorthAmerica", "UTC-5", "USD", 2, "Peachtree Dome", "Phoenix", 0xFFEA580C, 0xFF1E293B, "diamond"),
        m("Denver", "DEN", "USA", "NorthAmerica", "UTC-7", "USD", 2, "Mile High Pavilion", "Summit", 0xFF1E40AF, 0xFFF97316, "hexagon"),
        m("Phoenix", "PHX", "USA", "NorthAmerica", "UTC-7", "USD", 2, "Sonoran Bowl", "Scorch", 0xFF9333EA, 0xFFFB923C, "diamond"),
        m("Philadelphia", "PHI", "USA", "NorthAmerica", "UTC-5", "USD", 3, "Liberty Bell Field", "Founders", 0xFF065F46, 0xFFE2E8F0, "shield"),
        m("Washington", "WAS", "USA", "NorthAmerica", "UTC-5", "USD", 3, "Capitol Mall Arena", "Senators", 0xFF991B1B, 0xFF1E3A8A, "shield"),
        m("Detroit", "DET", "USA", "NorthAmerica", "UTC-5", "USD", 2, "Motor Works Field", "Motors", 0xFF2563EB, 0xFF94A3B8, "shield"),
        m("Minneapolis", "MIN", "USA", "NorthAmerica", "UTC-6", "USD", 2, "Twin Lakes Bowl", "Norsemen", 0xFF4C1D95, 0xFFFACC15, "hexagon"),
        m("Las Vegas", "LAS", "USA", "NorthAmerica", "UTC-8", "USD", 3, "Neon Strip Dome", "Aces", 0xFF111827, 0xFFF59E0B, "diamond"),
        m("Austin", "AUS", "USA", "NorthAmerica", "UTC-6", "USD", 2, "Hill Country Park", "Wranglers", 0xFFEA580C, 0xFFF8FAFC, "hexagon"),
        m("Cleveland", "CLE", "USA", "NorthAmerica", "UTC-5", "USD", 1, "Erie Ironworks", "Ironclads", 0xFF9A3412, 0xFFFDE047, "circle"),
        m("Kansas City", "KCI", "USA", "NorthAmerica", "UTC-6", "USD", 1, "Heartland Bowl", "Monarchs", 0xFFB45309, 0xFFFEF08A, "diamond"),
        m("Portland", "PDX", "USA", "NorthAmerica", "UTC-8", "USD", 1, "Willamette Park", "Timbers", 0xFF15803D, 0xFF0F172A, "hexagon"),
        m("Nashville", "NSH", "USA", "NorthAmerica", "UTC-6", "USD", 2, "Cumberland Sound", "Rhythm", 0xFFD97706, 0xFF1E3A8A, "circle"),
        m("San Diego", "SDG", "USA", "NorthAmerica", "UTC-8", "USD", 2, "Coronado Bay Field", "Armada", 0xFF0284C7, 0xFFF59E0B, "shield"),
        m("Charlotte", "CLT", "USA", "NorthAmerica", "UTC-5", "USD", 2, "Queen City Arena", "Crown", 0xFF0E7490, 0xFF1E293B, "shield"),
        m("Orlando", "ORL", "USA", "NorthAmerica", "UTC-5", "USD", 2, "Citrus Kingdom Park", "Comets", 0xFF1D4ED8, 0xFF38BDF8, "diamond"),
        m("Tampa", "TPA", "USA", "NorthAmerica", "UTC-5", "USD", 2, "Bayshore Stadium", "Corsairs", 0xFFB91C1C, 0xFF475569, "hexagon"),
        m("Pittsburgh", "PIT", "USA", "NorthAmerica", "UTC-5", "USD", 1, "Three Rivers Forge", "Steelers", 0xFF111827, 0xFFFACC15, "diamond"),
        m("Baltimore", "BAL", "USA", "NorthAmerica", "UTC-5", "USD", 2, "Chesapeake Yard", "Clippers", 0xFF4338CA, 0xFFF59E0B, "shield"),
        m("St. Louis", "STL", "USA", "NorthAmerica", "UTC-6", "USD", 1, "Gateway Arch Field", "Pioneers", 0xFF1E3A8A, 0xFFEF4444, "circle"),
        m("Salt Lake City", "SLC", "USA", "NorthAmerica", "UTC-7", "USD", 1, "Wasatch Basin Arena", "Stags", 0xFF0F172A, 0xFF10B981, "hexagon"),
        m("Indianapolis", "IND", "USA", "NorthAmerica", "UTC-5", "USD", 1, "Speedway Bowl", "Racers", 0xFF1E40AF, 0xFFFFFFFF, "circle"),
        m("Cincinnati", "CIN", "USA", "NorthAmerica", "UTC-5", "USD", 1, "Ohio River Park", "Strikers", 0xFFEA580C, 0xFF0F172A, "diamond"),
        m("Milwaukee", "MIL", "USA", "NorthAmerica", "UTC-6", "USD", 1, "Brewers Commons", "Millers", 0xFF14532D, 0xFFFEF08A, "circle"),
        m("San Antonio", "SAT", "USA", "NorthAmerica", "UTC-6", "USD", 2, "Alamo Dome", "Missions", 0xFF334155, 0xFF2DD4BF, "shield"),
        m("Sacramento", "SAC", "USA", "NorthAmerica", "UTC-8", "USD", 1, "Delta Valley Arena", "Gold Rush", 0xFF581C87, 0xFFE2E8F0, "hexagon"),
        m("New Orleans", "NOL", "USA", "NorthAmerica", "UTC-6", "USD", 1, "Bayou Superdome", "Brass", 0xFF111827, 0xFFD97706, "diamond"),
        m("Columbus", "CMH", "USA", "NorthAmerica", "UTC-5", "USD", 1, "Scioto Crew Field", "Aviators", 0xFF0369A1, 0xFFFDE047, "shield"),
        m("Honolulu", "HNL", "USA", "NorthAmerica", "UTC-10", "USD", 1, "Aloha Reef Bowl", "Volcanoes", 0xFF0D9488, 0xFFF43F5E, "circle"),

        // --- NORTH AMERICA: CANADA (8) ---
        m("Toronto", "TOR", "Canada", "NorthAmerica", "UTC-5", "CAD", 3, "Maple Leaf Dome", "Northmen", 0xFFE11D48, 0xFFFFFFFF, "circle"),
        m("Montreal", "MTL", "Canada", "NorthAmerica", "UTC-5", "CAD", 2, "St. Lawrence Forum", "Voyageurs", 0xFFBE123C, 0xFF1D4ED8, "circle"),
        m("Vancouver", "VAN", "Canada", "NorthAmerica", "UTC-8", "CAD", 2, "Pacific Fjord Place", "Glaciers", 0xFF0284C7, 0xFF10B981, "shield"),
        m("Calgary", "CGY", "Canada", "NorthAmerica", "UTC-7", "CAD", 2, "Stampede Saddledome", "Blaze", 0xFFDC2626, 0xFFFBBF24, "diamond"),
        m("Edmonton", "EDM", "Canada", "NorthAmerica", "UTC-7", "CAD", 1, "Aurora Ice Bowl", "Oilers", 0xFF1E3A8A, 0xFFEA580C, "hexagon"),
        m("Ottawa", "OTT", "Canada", "NorthAmerica", "UTC-5", "CAD", 1, "Rideau Canal Arena", "Brigade", 0xFF991B1B, 0xFFEAB308, "shield"),
        m("Winnipeg", "WPG", "Canada", "NorthAmerica", "UTC-6", "CAD", 1, "Prairie Frost Rink", "Falcons", 0xFF0F172A, 0xFF38BDF8, "diamond"),
        m("Quebec City", "QBC", "Canada", "NorthAmerica", "UTC-5", "CAD", 1, "Citadelle Colisee", "Nordiques", 0xFF0EA5E9, 0xFFF8FAFC, "circle"),

        // --- NORTH AMERICA: MEXICO (6) ---
        m("Mexico City", "MEX", "Mexico", "NorthAmerica", "UTC-6", "MXN", 3, "Estadio Azteca Sur", "Aztecs", 0xFF059669, 0xFFDC2626, "diamond"),
        m("Monterrey", "MTY", "Mexico", "NorthAmerica", "UTC-6", "MXN", 2, "Cerro Gigante Arena", "Regios", 0xFF1D4ED8, 0xFFF8FAFC, "shield"),
        m("Guadalajara", "GDL", "Mexico", "NorthAmerica", "UTC-6", "MXN", 2, "Estadio Jalisco Pro", "Tapatios", 0xFFB91C1C, 0xFFFACC15, "circle"),
        m("Tijuana", "TIJ", "Mexico", "NorthAmerica", "UTC-8", "MXN", 1, "Frontera Caliente", "Xolos", 0xFF111827, 0xFFEF4444, "hexagon"),
        m("Puebla", "PUE", "Mexico", "NorthAmerica", "UTC-6", "MXN", 1, "Estadio Angelopolis", "Angeles", 0xFF0284C7, 0xFFFDE68A, "shield"),
        m("Cancun", "CUN", "Mexico", "NorthAmerica", "UTC-5", "MXN", 1, "Riviera Coral Bowl", "Sharks", 0xFF06B6D4, 0xFF0F172A, "diamond"),

        // --- EUROPE (36) ---
        m("London", "LDN", "UK", "Europe", "UTC+0", "GBP", 3, "Thames Sovereign Bowl", "Royals", 0xFF1D4ED8, 0xFFEF4444, "circle"),
        m("Manchester", "MCR", "UK", "Europe", "UTC+0", "GBP", 3, "Cotton Mill Park", "United", 0xFFB91C1C, 0xFFF59E0B, "shield"),
        m("Birmingham", "BHX", "UK", "Europe", "UTC+0", "GBP", 2, "Midlands Villa Bowl", "Forge", 0xFF7F1D1D, 0xFF38BDF8, "hexagon"),
        m("Glasgow", "GLA", "UK", "Europe", "UTC+0", "GBP", 2, "Clyde Thistle Park", "Celtics", 0xFF15803D, 0xFFFFFFFF, "circle"),
        m("Dublin", "DUB", "Ireland", "Europe", "UTC+0", "EUR", 2, "Liffey Shamrock Park", "Shamrocks", 0xFF16A34A, 0xFFFBBF24, "shield"),
        m("Paris", "PAR", "France", "Europe", "UTC+1", "EUR", 3, "Seine Parc Arena", "Eiffel", 0xFF1E3A8A, 0xFFE11D48, "shield"),
        m("Lyon", "LYS", "France", "Europe", "UTC+1", "EUR", 2, "Rhone Lumiere Bowl", "Lions", 0xFF1D4ED8, 0xFFDC2626, "diamond"),
        m("Marseille", "MRS", "France", "Europe", "UTC+1", "EUR", 2, "Velodrome Sud", "Azur", 0xFF0EA5E9, 0xFFFFFFFF, "circle"),
        m("Madrid", "MAD", "Spain", "Europe", "UTC+1", "EUR", 3, "Castilla Grand Bowl", "Conquistadors", 0xFFCA8A04, 0xFF1E293B, "hexagon"),
        m("Barcelona", "BCN", "Spain", "Europe", "UTC+1", "EUR", 3, "Catalan Nou Arena", "Blaugrana", 0xFF991B1B, 0xFF1D4ED8, "shield"),
        m("Seville", "SVQ", "Spain", "Europe", "UTC+1", "EUR", 1, "Andaluz Sun Bowl", "Toros", 0xFFDC2626, 0xFFFACC15, "diamond"),
        m("Valencia", "VLC", "Spain", "Europe", "UTC+1", "EUR", 2, "Turia Mestalla", "Bats", 0xFFEA580C, 0xFF0F172A, "circle"),
        m("Berlin", "BER", "Germany", "Europe", "UTC+1", "EUR", 3, "Brandenburg Olymp", "Eagles", 0xFF334155, 0xFFF59E0B, "shield"),
        m("Munich", "MUC", "Germany", "Europe", "UTC+1", "EUR", 3, "Bavaria Allianz Park", "Bavarians", 0xFFB91C1C, 0xFFFFFFFF, "diamond"),
        m("Hamburg", "HAM", "Germany", "Europe", "UTC+1", "EUR", 2, "Elbe Volkspark", "Mariners", 0xFF1D4ED8, 0xFF0F172A, "hexagon"),
        m("Frankfurt", "FRA", "Germany", "Europe", "UTC+1", "EUR", 2, "Main Bank Dome", "Eintracht", 0xFF111827, 0xFFEF4444, "shield"),
        m("Cologne", "CGN", "Germany", "Europe", "UTC+1", "EUR", 2, "Rhine Cathedral Bowl", "Rhine", 0xFFDC2626, 0xFFE2E8F0, "circle"),
        m("Rome", "ROM", "Italy", "Europe", "UTC+1", "EUR", 3, "Colosseum Olimpico", "Gladiators", 0xFF7F1D1D, 0xFFF59E0B, "shield"),
        m("Milan", "MIL", "Italy", "Europe", "UTC+1", "EUR", 3, "Lombardy San Arena", "Rosso", 0xFFDC2626, 0xFF090D16, "diamond"),
        m("Turin", "TRN", "Italy", "Europe", "UTC+1", "EUR", 2, "Piedmont Alps Bowl", "Zebras", 0xFF0F172A, 0xFFF8FAFC, "shield"),
        m("Naples", "NAP", "Italy", "Europe", "UTC+1", "EUR", 2, "Vesuvio Azure Park", "Partenope", 0xFF0284C7, 0xFFFFFFFF, "circle"),
        m("Amsterdam", "AMS", "Netherlands", "Europe", "UTC+1", "EUR", 2, "Canal Johan Arena", "Oranje", 0xFFEA580C, 0xFFFFFFFF, "hexagon"),
        m("Rotterdam", "RTM", "Netherlands", "Europe", "UTC+1", "EUR", 1, "Maas Harbor De Kuip", "Dockers", 0xFFB91C1C, 0xFF0F172A, "shield"),
        m("Brussels", "BRU", "Belgium", "Europe", "UTC+1", "EUR", 2, "Atomium Grand Park", "Devils", 0xFFDC2626, 0xFFFACC15, "diamond"),
        m("Lisbon", "LIS", "Portugal", "Europe", "UTC+0", "EUR", 2, "Tagus Luz Bowl", "Navigators", 0xFF047857, 0xFFFDE68A, "circle"),
        m("Porto", "OPO", "Portugal", "Europe", "UTC+0", "EUR", 1, "Douro Dragao Field", "Dragons", 0xFF1D4ED8, 0xFFFFFFFF, "shield"),
        m("Zurich", "ZRH", "Switzerland", "Europe", "UTC+1", "CHF", 2, "Limmat Alpine Bowl", "Helvetia", 0xFFE11D48, 0xFFFFFFFF, "hexagon"),
        m("Vienna", "VIE", "Austria", "Europe", "UTC+1", "EUR", 2, "Danube Prater Park", "Imperials", 0xFF5B21B6, 0xFFF59E0B, "shield"),
        m("Stockholm", "STO", "Sweden", "Europe", "UTC+1", "SEK", 2, "Baltic Crown Arena", "Crowns", 0xFF1E40AF, 0xFFFACC15, "circle"),
        m("Copenhagen", "CPH", "Denmark", "Europe", "UTC+1", "DKK", 2, "Oresund Parken", "Vikings", 0xFFDC2626, 0xFFF8FAFC, "diamond"),
        m("Oslo", "OSL", "Norway", "Europe", "UTC+1", "NOK", 1, "Fjord Ullevaal", "Fjords", 0xFF1E3A8A, 0xFFEF4444, "hexagon"),
        m("Helsinki", "HEL", "Finland", "Europe", "UTC+2", "EUR", 1, "Nordic Ice Bowl", "Huskies", 0xFF0284C7, 0xFFFFFFFF, "shield"),
        m("Warsaw", "WAW", "Poland", "Europe", "UTC+1", "PLN", 2, "Vistula Narodowy", "Legia", 0xFF15803D, 0xFFE11D48, "circle"),
        m("Prague", "PRG", "Czechia", "Europe", "UTC+1", "CZK", 2, "Bohemia Vltava Dome", "Bohemians", 0xFF991B1B, 0xFF1E3A8A, "diamond"),
        m("Athens", "ATH", "Greece", "Europe", "UTC+2", "EUR", 2, "Acropolis Olymp", "Titans", 0xFF0284C7, 0xFFFFFFFF, "shield"),
        m("Istanbul", "IST", "Turkey", "Europe", "UTC+3", "TRY", 3, "Bosphorus Crescent", "Sultans", 0xFFB91C1C, 0xFFFBBF24, "hexagon"),

        // --- SOUTH AMERICA (18) ---
        m("Sao Paulo", "SAO", "Brazil", "SouthAmerica", "UTC-3", "BRL", 3, "Paulista Morumbi", "Samba", 0xFF16A34A, 0xFFFACC15, "circle"),
        m("Rio de Janeiro", "RIO", "Brazil", "SouthAmerica", "UTC-3", "BRL", 3, "Maracana Carioca", "Cariocas", 0xFFB91C1C, 0xFF0F172A, "diamond"),
        m("Belo Horizonte", "BHZ", "Brazil", "SouthAmerica", "UTC-3", "BRL", 2, "Mineirao Arena", "Miners", 0xFF111827, 0xFFF8FAFC, "shield"),
        m("Porto Alegre", "POA", "Brazil", "SouthAmerica", "UTC-3", "BRL", 2, "Gaucho Beira-Rio", "Gauchos", 0xFF0284C7, 0xFF0F172A, "hexagon"),
        m("Curitiba", "CWB", "Brazil", "SouthAmerica", "UTC-3", "BRL", 1, "Parana Pine Bowl", "Hurricanes", 0xFFDC2626, 0xFF1E293B, "circle"),
        m("Brasilia", "BSB", "Brazil", "SouthAmerica", "UTC-3", "BRL", 2, "Planalto Nacional", "Capitals", 0xFF047857, 0xFFFDE047, "shield"),
        m("Buenos Aires", "BUE", "Argentina", "SouthAmerica", "UTC-3", "ARS", 3, "La Bombonera Pro", "Albiceleste", 0xFF38BDF8, 0xFFFFFFFF, "shield"),
        m("Cordoba", "COR", "Argentina", "SouthAmerica", "UTC-3", "ARS", 1, "Kempes Sierras Park", "Condors", 0xFF1E40AF, 0xFFE2E8F0, "diamond"),
        m("Rosario", "ROS", "Argentina", "SouthAmerica", "UTC-3", "ARS", 1, "Parana Gigante", "Central", 0xFFFACC15, 0xFF1E3A8A, "circle"),
        m("Bogota", "BOG", "Colombia", "SouthAmerica", "UTC-5", "COP", 3, "El Campin Andes", "Andes", 0xFFCA8A04, 0xFF1D4ED8, "hexagon"),
        m("Medellin", "MDE", "Colombia", "SouthAmerica", "UTC-5", "COP", 2, "Atanasio Girardot", "Verdolaga", 0xFF15803D, 0xFFFFFFFF, "shield"),
        m("Santiago", "SCL", "Chile", "SouthAmerica", "UTC-4", "CLP", 2, "Cordillera Nacional", "Araucanos", 0xFFDC2626, 0xFF1E3A8A, "diamond"),
        m("Lima", "LIM", "Peru", "SouthAmerica", "UTC-5", "PEN", 2, "Pacifico Monumental", "Incas", 0xFF991B1B, 0xFFF8FAFC, "shield"),
        m("Montevideo", "MVD", "Uruguay", "SouthAmerica", "UTC-3", "UYU", 1, "Centenario Celeste", "Celeste", 0xFF0EA5E9, 0xFF0F172A, "circle"),
        m("Quito", "UIO", "Ecuador", "SouthAmerica", "UTC-5", "USD", 1, "Atahualpa Equator", "Altitude", 0xFFFACC15, 0xFF1D4ED8, "hexagon"),
        m("Asuncion", "ASU", "Paraguay", "SouthAmerica", "UTC-4", "PYG", 1, "Defensores del Chaco", "Guarani", 0xFFB91C1C, 0xFFFFFFFF, "diamond"),
        m("Caracas", "CCS", "Venezuela", "SouthAmerica", "UTC-4", "VES", 2, "Avila Olimpico", "Vinotinto", 0xFF7F1D1D, 0xFFF59E0B, "shield"),
        m("La Paz", "LPB", "Bolivia", "SouthAmerica", "UTC-4", "BOB", 1, "Siles Sky Stadium", "Altiplano", 0xFF047857, 0xFFEF4444, "circle"),

        // --- ASIA & OCEANIA (26) ---
        m("Tokyo", "TYO", "Japan", "AsiaOceania", "UTC+9", "JPY", 3, "Shibuya Meiji Dome", "Shoguns", 0xFFDC2626, 0xFFF8FAFC, "diamond"),
        m("Osaka", "OSA", "Japan", "AsiaOceania", "UTC+9", "JPY", 3, "Kansai Nagai Dome", "Tigers", 0xFFFACC15, 0xFF111827, "hexagon"),
        m("Yokohama", "YOK", "Japan", "AsiaOceania", "UTC+9", "JPY", 2, "Minato Bay Bowl", "Mariners", 0xFF1D4ED8, 0xFFEF4444, "circle"),
        m("Nagoya", "NGO", "Japan", "AsiaOceania", "UTC+9", "JPY", 2, "Aichi Castle Park", "Grampus", 0xFFEA580C, 0xFF0F172A, "shield"),
        m("Fukuoka", "FUK", "Japan", "AsiaOceania", "UTC+9", "JPY", 1, "Hakata PayPay Dome", "Hawks", 0xFFCA8A04, 0xFF111827, "diamond"),
        m("Seoul", "SEL", "South Korea", "AsiaOceania", "UTC+9", "KRW", 3, "Han River Jamsil", "Dragons", 0xFF0284C7, 0xFFF43F5E, "hexagon"),
        m("Busan", "PUS", "South Korea", "AsiaOceania", "UTC+9", "KRW", 2, "Haeundae Asiad Bowl", "Giants", 0xFF1E3A8A, 0xFFEA580C, "shield"),
        m("Incheon", "ICN", "South Korea", "AsiaOceania", "UTC+9", "KRW", 2, "Yellow Sea Arena", "Waves", 0xFF0EA5E9, 0xFF1E293B, "circle"),
        m("Taipei", "TPE", "Taiwan", "AsiaOceania", "UTC+8", "TWD", 2, "Taipei 101 Dome", "Formosa", 0xFF1D4ED8, 0xFFE2E8F0, "diamond"),
        m("Singapore", "SIN", "Singapore", "AsiaOceania", "UTC+8", "SGD", 3, "Marina Bay National", "Merlions", 0xFFE11D48, 0xFFF8FAFC, "shield"),
        m("Bangkok", "BKK", "Thailand", "AsiaOceania", "UTC+7", "THB", 2, "Rajamangala Royal", "Elephants", 0xFF1E40AF, 0xFFF59E0B, "circle"),
        m("Kuala Lumpur", "KUL", "Malaysia", "AsiaOceania", "UTC+8", "MYR", 2, "Bukit Jalil Towers", "Harimau", 0xFFFACC15, 0xFF111827, "hexagon"),
        m("Jakarta", "JKT", "Indonesia", "AsiaOceania", "UTC+7", "IDR", 3, "Gelora Bung Karno", "Garuda", 0xFFB91C1C, 0xFFFFFFFF, "shield"),
        m("Manila", "MNL", "Philippines", "AsiaOceania", "UTC+8", "PHP", 2, "Bayshore Mall Arena", "Azkals", 0xFF1D4ED8, 0xFFFACC15, "diamond"),
        m("Hong Kong", "HKG", "Hong Kong", "AsiaOceania", "UTC+8", "HKD", 3, "Kai Tak Harbour Park", "Phoenix", 0xFFBE123C, 0xFF38BDF8, "circle"),
        m("Shanghai", "PVG", "China", "AsiaOceania", "UTC+8", "CNY", 3, "Pudong Oriental", "Port", 0xFFDC2626, 0xFFF59E0B, "hexagon"),
        m("Beijing", "PEK", "China", "AsiaOceania", "UTC+8", "CNY", 3, "Forbidden Bird Nest", "Dynasty", 0xFF991B1B, 0xFFFDE047, "shield"),
        m("Mumbai", "BOM", "India", "AsiaOceania", "UTC+5:30", "INR", 3, "Marine Drive Oval", "Monsoon", 0xFF1D4ED8, 0xFFF59E0B, "diamond"),
        m("New Delhi", "DEL", "India", "AsiaOceania", "UTC+5:30", "INR", 3, "Yamuna Capital Bowl", "Tigers", 0xFFEA580C, 0xFF047857, "shield"),
        m("Bengaluru", "BLR", "India", "AsiaOceania", "UTC+5:30", "INR", 2, "Silicon Garden Field", "Challengers", 0xFFB91C1C, 0xFF111827, "hexagon"),
        m("Dubai", "DXB", "UAE", "AsiaOceania", "UTC+4", "AED", 3, "Palm Crescent Dome", "Falcons", 0xFFCA8A04, 0xFF0F172A, "diamond"),
        m("Riyadh", "RUH", "Saudi Arabia", "AsiaOceania", "UTC+3", "SAR", 3, "King Fahd Oasis", "Crescent", 0xFF047857, 0xFFFFFFFF, "shield"),
        m("Sydney", "SYD", "Australia", "AsiaOceania", "UTC+10", "AUD", 3, "Harbour Sails Park", "Harbor", 0xFF0D9488, 0xFFFBBF24, "shield"),
        m("Melbourne", "MEL", "Australia", "AsiaOceania", "UTC+10", "AUD", 3, "Yarra Cricket Bowl", "Southern", 0xFF1E3A8A, 0xFFE2E8F0, "circle"),
        m("Brisbane", "BNE", "Australia", "AsiaOceania", "UTC+10", "AUD", 2, "Suncorp River Stadium", "Roar", 0xFFEA580C, 0xFF7C2D12, "hexagon"),
        m("Auckland", "AKL", "New Zealand", "AsiaOceania", "UTC+12", "NZD", 2, "Eden Tasman Park", "Kiwis", 0xFF111827, 0xFF10B981, "diamond")
    )

    fun findByCity(city: String): WorldMarket? =
        all132.find { it.city.equals(city.trim(), ignoreCase = true) }

    /**
     * Refreshes an active 10-market open pool of available cities not yet hosting a franchise.
     */
    fun bidFeeMillions(tier: Int): Double = when (tier) {
        3 -> 60.0
        2 -> 40.0
        else -> 25.0
    }

    fun refreshOpenMarkets(
        state: com.example.model.LeagueState,
        rng: Random = Random.Default
    ): List<String> = refreshOpenMarketPool(state.teams, rng)

    fun refreshOpenMarketPool(
        existingTeams: List<Team>,
        rng: Random = Random.Default
    ): List<String> {
        val taken = existingTeams.map { it.city.trim().lowercase() }.toSet()
        val available = all132.filter { it.city.lowercase() !in taken }
        val pool = available.shuffled(rng).take(10).map { it.city }
        return if (pool.isNotEmpty()) pool else all132.shuffled(rng).take(10).map { it.city }
    }

    const val NORTH_AMERICA_MIN_TEAMS = 10
    const val NORTH_AMERICA_UNLOCK_COST = 15.0
    const val OVERSEAS_UNLOCK_COST = 25.0
    val OVERSEAS_CONTINENTS: List<String> = listOf("Europe", "SouthAmerica", "AsiaOceania")
    val ALL_REGIONS: List<String> = listOf("USA", "NorthAmerica", "Europe", "SouthAmerica", "AsiaOceania")

    fun continentLabel(region: String): String = when (region) {
        "USA" -> "USA (Domestic)"
        "NorthAmerica" -> "Canada & Mexico"
        "Europe" -> "Europe"
        "SouthAmerica" -> "South America"
        "AsiaOceania" -> "Asia-Oceania"
        else -> region
    }

    fun isMarketUnlocked(market: WorldMarket, unlockedRegions: List<String>): Boolean {
        val regions = unlockedRegions.ifEmpty { listOf("USA") }
        return when {
            market.country.equals("USA", ignoreCase = true) -> "USA" in regions || "NorthAmerica" in regions
            market.continentBloc == "NorthAmerica" -> "NorthAmerica" in regions
            else -> market.continentBloc in regions
        }
    }

    fun unlockedMarkets(unlockedRegions: List<String>): List<WorldMarket> =
        all132.filter { isMarketUnlocked(it, unlockedRegions) }

    fun marketsByTier(unlockedRegions: List<String>, tier: Int): List<WorldMarket> =
        unlockedMarkets(unlockedRegions)
            .filter { it.marketTier == tier }
            .sortedWith(compareBy({ it.continentBloc }, { it.country }, { it.city }))

    fun maxTeamsForCity(market: WorldMarket): Int = if (market.marketTier == 3) 2 else 1

    fun existingTeamCountForCity(market: WorldMarket, teams: List<Team>): Int =
        teams.count { it.city.equals(market.city, ignoreCase = true) }

    fun projectedRevenueMultiplier(market: WorldMarket): Double = when (market.marketTier) {
        3 -> 1.65
        2 -> 1.25
        else -> 0.95
    }

    fun tierLabel(tier: Int): String = when (tier) {
        3 -> "Tier 3: Mega-Markets (\$60M)"
        2 -> "Tier 2: Major Markets (\$40M)"
        else -> "Tier 1: Small/Emerging (\$25M)"
    }

    fun unlockCostFor(region: String): Double = when (region) {
        "NorthAmerica" -> NORTH_AMERICA_UNLOCK_COST
        "Europe", "SouthAmerica", "AsiaOceania" -> OVERSEAS_UNLOCK_COST
        else -> 0.0
    }

    fun canUnlockRegion(region: String, state: com.example.model.LeagueState): Boolean {
        val unlocked = state.alignment.unlockedRegions.ifEmpty { listOf("USA") }
        if (region in unlocked || region == "USA") return false
        if (region == "NorthAmerica") {
            return state.teams.size >= NORTH_AMERICA_MIN_TEAMS && state.leagueCash >= NORTH_AMERICA_UNLOCK_COST
        }
        if (region in OVERSEAS_CONTINENTS) {
            return state.leagueCash >= OVERSEAS_UNLOCK_COST
        }
        return false
    }

    fun toTeamBranding(market: WorldMarket): TeamBranding = TeamBranding(
        primaryColor = market.primaryColor,
        secondaryColor = market.secondaryColor,
        badgeStyle = market.badgeStyle
    )
}
