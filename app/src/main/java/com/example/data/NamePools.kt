package com.example.data

import com.example.model.TeamBranding

data class CityTemplate(
    val city: String,
    val abbr: String,
    val country: String,
    val continentBloc: String,
    val timeZoneBelt: String,
    val currencyZone: String,
    val marketTier: String,
    val nickname: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val badgeStyle: String
)

object NamePools {
    val northAmericaCities = listOf(
        CityTemplate("New York", "NYK", "USA", "NorthAmerica", "UTC-5", "USD", "big", "Empire", 0xFF1D4ED8, 0xFFF59E0B, "shield"),
        CityTemplate("Los Angeles", "LAX", "USA", "NorthAmerica", "UTC-8", "USD", "big", "Solars", 0xFF7C3AED, 0xFFFBBF24, "circle"),
        CityTemplate("Chicago", "CHI", "USA", "NorthAmerica", "UTC-6", "USD", "big", "Foundry", 0xFFDC2626, 0xFF0F172A, "diamond"),
        CityTemplate("Dallas", "DAL", "USA", "NorthAmerica", "UTC-6", "USD", "big", "Outlaws", 0xFF0369A1, 0xFFE2E8F0, "hexagon"),
        CityTemplate("Boston", "BOS", "USA", "NorthAmerica", "UTC-5", "USD", "big", "Minutemen", 0xFF047857, 0xFFFDE68A, "shield"),
        CityTemplate("Miami", "MIA", "USA", "NorthAmerica", "UTC-5", "USD", "medium", "Vice Tide", 0xFF06B6D4, 0xFFEC4899, "circle"),
        CityTemplate("San Francisco", "SFO", "USA", "NorthAmerica", "UTC-8", "USD", "big", "Bay Hawks", 0xFFB91C1C, 0xFFF59E0B, "shield"),
        CityTemplate("Seattle", "SEA", "USA", "NorthAmerica", "UTC-8", "USD", "medium", "Cascades", 0xFF0D9488, 0xFF1E293B, "hexagon"),
        CityTemplate("Toronto", "TOR", "Canada", "NorthAmerica", "UTC-5", "CAD", "big", "Northmen", 0xFFE11D48, 0xFFFFFFFF, "circle"),
        CityTemplate("Atlanta", "ATL", "USA", "NorthAmerica", "UTC-5", "USD", "medium", "Phoenix", 0xFFEA580C, 0xFF1E293B, "diamond"),
        CityTemplate("Denver", "DEN", "USA", "NorthAmerica", "UTC-7", "USD", "medium", "Summit", 0xFF1E40AF, 0xFFF97316, "hexagon"),
        CityTemplate("Houston", "HOU", "USA", "NorthAmerica", "UTC-6", "USD", "big", "Orbit", 0xFF0F766E, 0xFFFBBF24, "diamond"),
        CityTemplate("Detroit", "DET", "USA", "NorthAmerica", "UTC-5", "USD", "small", "Motors", 0xFF2563EB, 0xFF94A3B8, "shield"),
        CityTemplate("Cleveland", "CLE", "USA", "NorthAmerica", "UTC-5", "USD", "small", "Ironclads", 0xFF9A3412, 0xFFFDE047, "circle"),
        CityTemplate("Kansas City", "KCI", "USA", "NorthAmerica", "UTC-6", "USD", "small", "Monarchs", 0xFFB45309, 0xFFFEF08A, "diamond"),
        CityTemplate("Portland", "PDX", "USA", "NorthAmerica", "UTC-8", "USD", "small", "Timbers", 0xFF15803D, 0xFF0F172A, "hexagon"),
        CityTemplate("Nashville", "NSH", "USA", "NorthAmerica", "UTC-6", "USD", "small", "Rhythm", 0xFFD97706, 0xFF1E3A8A, "circle"),
        CityTemplate("San Diego", "SDG", "USA", "NorthAmerica", "UTC-8", "USD", "small", "Armada", 0xFF0284C7, 0xFFF59E0B, "shield"),
        CityTemplate("Montreal", "MTL", "Canada", "NorthAmerica", "UTC-5", "CAD", "medium", "Voyageurs", 0xFFBE123C, 0xFF1D4ED8, "circle"),
        CityTemplate("Phoenix", "PHX", "USA", "NorthAmerica", "UTC-7", "USD", "medium", "Scorch", 0xFF9333EA, 0xFFFB923C, "diamond")
    )

    val globalCities = listOf(
        CityTemplate("London", "LDN", "UK", "Europe", "UTC+0", "GBP", "big", "Royals", 0xFF1D4ED8, 0xFFEF4444, "circle"),
        CityTemplate("Tokyo", "TYO", "Japan", "AsiaOceania", "UTC+9", "JPY", "big", "Shoguns", 0xFFDC2626, 0xFFF8FAFC, "diamond"),
        CityTemplate("Berlin", "BER", "Germany", "Europe", "UTC+1", "EUR", "medium", "Eagles", 0xFF334155, 0xFFF59E0B, "shield"),
        CityTemplate("Madrid", "MAD", "Spain", "Europe", "UTC+1", "EUR", "big", "Conquistadors", 0xFFCA8A04, 0xFF1E293B, "hexagon"),
        CityTemplate("Seoul", "SEL", "South Korea", "AsiaOceania", "UTC+9", "KRW", "big", "Dragons", 0xFF0284C7, 0xFFF43F5E, "hexagon"),
        CityTemplate("Sydney", "SYD", "Australia", "AsiaOceania", "UTC+10", "AUD", "medium", "Harbor", 0xFF0D9488, 0xFFFBBF24, "shield"),
        CityTemplate("Mexico City", "MEX", "Mexico", "NorthAmerica", "UTC-6", "MXN", "big", "Aztecs", 0xFF059669, 0xFFDC2626, "diamond"),
        CityTemplate("Sao Paulo", "SAO", "Brazil", "SouthAmerica", "UTC-3", "BRL", "big", "Samba", 0xFF16A34A, 0xFFFACC15, "circle")
    )

    val expansionPool = listOf(
        CityTemplate("Las Vegas", "LAS", "USA", "NorthAmerica", "UTC-8", "USD", "big", "Aces", 0xFF111827, 0xFFF59E0B, "diamond"),
        CityTemplate("Austin", "AUS", "USA", "NorthAmerica", "UTC-6", "USD", "medium", "Wranglers", 0xFFEA580C, 0xFFF8FAFC, "hexagon"),
        CityTemplate("Vancouver", "VAN", "Canada", "NorthAmerica", "UTC-8", "CAD", "medium", "Glaciers", 0xFF0284C7, 0xFF10B981, "shield"),
        CityTemplate("Mexico City", "MEX", "Mexico", "NorthAmerica", "UTC-6", "MXN", "big", "Aztecs", 0xFF059669, 0xFFDC2626, "diamond"),
        CityTemplate("London", "LDN", "UK", "Europe", "UTC+0", "GBP", "big", "Monarchs", 0xFF1D4ED8, 0xFFEF4444, "circle"),
        CityTemplate("Dublin", "DUB", "Ireland", "Europe", "UTC+0", "EUR", "medium", "Shamrocks", 0xFF16A34A, 0xFFFBBF24, "shield"),
        CityTemplate("Tokyo", "TYO", "Japan", "AsiaOceania", "UTC+9", "JPY", "big", "Shoguns", 0xFFDC2626, 0xFFF8FAFC, "diamond"),
        CityTemplate("Sao Paulo", "SAO", "Brazil", "SouthAmerica", "UTC-3", "BRL", "big", "Samba", 0xFF16A34A, 0xFFFACC15, "circle"),
        CityTemplate("New York", "NYB", "USA", "NorthAmerica", "UTC-5", "USD", "big", "Metros", 0xFF0EA5E9, 0xFFF97316, "hexagon"),
        CityTemplate("Los Angeles", "LAC", "USA", "NorthAmerica", "UTC-8", "USD", "big", "Condors", 0xFFB91C1C, 0xFF38BDF8, "shield")
    )

    val expansionCandidates = expansionPool.map { it.city }

    val menFirstNames = listOf(
        "Marcus", "Jalen", "Liam", "Darius", "Caleb", "Mateo", "Devon", "Cole",
        "Tariq", "Ethan", "Noah", "Julian", "Xavier", "Connor", "Luka", "Isaiah",
        "Kenji", "Rafael", "Malik", "Trevor", "Sebastian", "Garrett", "Kieran", "Andre"
    )

    val womenFirstNames = listOf(
        "Maya", "Elena", "Aaliyah", "Chloe", "Nadia", "Sofia", "Kelsey", "Tessa",
        "Brianna", "Hannah", "Zoe", "Camille", "Sienna", "Yuna", "Simone", "Lauren",
        "Gabriela", "Piper", "Morgan", "Naomi", "Harper", "Kendall", "Rhea", "Claire"
    )

    val lastNames = listOf(
        "Mercer", "Vance", "Sterling", "Thorne", "Kovacs", "Castillo", "Brooks", "Okafor",
        "Nakamura", "Callahan", "Delgado", "Harrington", "Moreau", "Whitaker", "Sato", "Bauer",
        "Alvarez", "Cross", "Henderson", "Sinclair", "Donovan", "Gallagher", "Tavares", "Reyes",
        "Mercier", "Kessler", "Ramirez", "Holloway", "Vega", "Dalton", "Lindqvist", "Grayson"
    )

    val coachFirstNames = listOf("Arthur", "Sandra", "Vic", "Elena", "Dan", "Pat", "Bill", "Carla", "Greg", "Meredith")
    val coachLastNames = listOf("Kerrigan", "Diaz", "Walsh", "Saban", "Popovich", "Trotz", "Belichick", "Summit", "Galloway", "Rinaldi")

    val playerArchetypes = listOf(
        "Franchise Icon", "Two-Way Anchor", "Clutch Closer", "Analytics Darling",
        "Ironman Veteran", "Speed Demon", "Physical Enforcer", "Rising Phenom"
    )

    fun toBranding(template: CityTemplate) = TeamBranding(
        primaryColor = template.primaryColor,
        secondaryColor = template.secondaryColor,
        badgeStyle = template.badgeStyle
    )

    fun findMarketTemplate(city: String): CityTemplate? {
        return WorldMarkets.findByCity(city)?.toCityTemplate()
            ?: expansionPool.find { it.city.equals(city.trim(), ignoreCase = true) }
    }
}
