package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SkinSprinkleStyle {
  RAINBOW_SPRINKLES,
  WHITE_DRIZZLE,
  PEARL_DOTS,
  STAR_CONFETTI,
  SALT_CRUNCH,
  GALAXY_STARS,
  PISTACHIO_CROWN,
  GOLDEN_SPARKLE,
}

enum class DonutSkin(
  val id: String,
  val displayName: String,
  val description: String,
  val price: Int,
  val doughColor: Color,
  val doughShadow: Color,
  val icingColor: Color,
  val icingHighlight: Color,
  val sprinkleStyle: SkinSprinkleStyle,
  val accentColor: Color,
  val hasCrown: Boolean = false,
  val hasHalo: Boolean = false,
) {
  STRAWBERRY(
    id = "strawberry",
    displayName = "Truskawkowy Klasyk",
    description = "Klasyczny pączek z różowym lukrem i tęczową posypką.",
    price = 0,
    doughColor = Color(0xFFF3B363),
    doughShadow = Color(0xFFD98B38),
    icingColor = Color(0xFFFF4D8D),
    icingHighlight = Color(0xFFFF9CC2),
    sprinkleStyle = SkinSprinkleStyle.RAINBOW_SPRINKLES,
    accentColor = Color(0xFFFFD12E),
  ),
  CHOCOLATE(
    id = "chocolate",
    displayName = "Czekoladowy Król",
    description = "Głęboka belgijska czekolada z białą polewą.",
    price = 60,
    doughColor = Color(0xFFE7A458),
    doughShadow = Color(0xFFC2792E),
    icingColor = Color(0xFF4A2518),
    icingHighlight = Color(0xFF7A4430),
    sprinkleStyle = SkinSprinkleStyle.WHITE_DRIZZLE,
    accentColor = Color(0xFFFFF3E0),
  ),
  MATCHA(
    id = "matcha",
    displayName = "Matcha Zen",
    description = "Jedwabisty zielony lukier herbaciany i cukrowe perły.",
    price = 120,
    doughColor = Color(0xFFF4C07A),
    doughShadow = Color(0xFFD19345),
    icingColor = Color(0xFF4CAF50),
    icingHighlight = Color(0xFF81C784),
    sprinkleStyle = SkinSprinkleStyle.PEARL_DOTS,
    accentColor = Color(0xFFFFFDE7),
  ),
  BLUE_CLOUD(
    id = "blue_cloud",
    displayName = "Błękitna Chmurka",
    description = "Wata cukrowa w kolorze nieba z gwiezdnym konfetti.",
    price = 180,
    doughColor = Color(0xFFF6C27D),
    doughShadow = Color(0xFFD59646),
    icingColor = Color(0xFF29B6F6),
    icingHighlight = Color(0xFF81D4FA),
    sprinkleStyle = SkinSprinkleStyle.STAR_CONFETTI,
    accentColor = Color(0xFFFFEB3B),
  ),
  CARAMEL(
    id = "caramel",
    displayName = "Słony Karmel",
    description = "Złocisty karmelowy lukier z kryształkami soli morskiej.",
    price = 260,
    doughColor = Color(0xFFE49E4B),
    doughShadow = Color(0xFFBD7223),
    icingColor = Color(0xFFD97706),
    icingHighlight = Color(0xFFFBBF24),
    sprinkleStyle = SkinSprinkleStyle.SALT_CRUNCH,
    accentColor = Color(0xFFFFF8E1),
  ),
  GALAXY(
    id = "galaxy",
    displayName = "Jagodowy Galaktyk",
    description = "Kosmiczna polewa jagodowa z gwiezdnym pyłem.",
    price = 350,
    doughColor = Color(0xFFDDB382),
    doughShadow = Color(0xFFB4814C),
    icingColor = Color(0xFF6D28D9),
    icingHighlight = Color(0xFFA78BFA),
    sprinkleStyle = SkinSprinkleStyle.GALAXY_STARS,
    accentColor = Color(0xFF22D3EE),
  ),
  PISTACHIO(
    id = "pistachio",
    displayName = "Pistacjowy Szef",
    description = "Krem pistacjowy, chrupki czekoladowe i mała korona.",
    price = 450,
    doughColor = Color(0xFFF0B76A),
    doughShadow = Color(0xFFCA8C3D),
    icingColor = Color(0xFF8BC34A),
    icingHighlight = Color(0xFFC5E1A5),
    sprinkleStyle = SkinSprinkleStyle.PISTACHIO_CROWN,
    accentColor = Color(0xFFFFD54F),
    hasCrown = true,
  ),
  GOLDEN(
    id = "golden",
    displayName = "Złoty Mistrz",
    description = "24-karatowy królewski lukier z lśniącą aureolą.",
    price = 700,
    doughColor = Color(0xFFF59E0B),
    doughShadow = Color(0xFFB45309),
    icingColor = Color(0xFFFFD700),
    icingHighlight = Color(0xFFFFF59D),
    sprinkleStyle = SkinSprinkleStyle.GOLDEN_SPARKLE,
    accentColor = Color(0xFFFFFFFF),
    hasCrown = true,
    hasHalo = true,
  );

  companion object {
    fun fromId(id: String): DonutSkin = entries.firstOrNull { it.id == id } ?: STRAWBERRY
  }
}

enum class UpgradeType(
  val id: String,
  val title: String,
  val subtitle: String,
  val baseCost: Int,
  val costStep: Int,
  val maxLevel: Int = 5,
) {
  JUMP_POWER(
    id = "jump_power",
    title = "Sprężyste Ciasto",
    subtitle = "Wyższy i dynamiczniejszy skok z chmurki.",
    baseCost = 35,
    costStep = 40,
  ),
  DOUBLE_JUMP(
    id = "double_jump",
    title = "Podwójny Skok",
    subtitle = "Poz. 1 odblokowuje skok w powietrzu, kolejne go wzmacniają.",
    baseCost = 50,
    costStep = 55,
  ),
  COIN_MAGNET(
    id = "coin_magnet",
    title = "Słodki Magnes",
    subtitle = "Przyciąga pobliskie monety prosto do pączusia.",
    baseCost = 40,
    costStep = 45,
  ),
  EXTRA_HEARTS(
    id = "extra_hearts",
    title = "Gruby Lukier",
    subtitle = "Zwiększa liczbę serduszek i czas ochrony po trafieniu.",
    baseCost = 60,
    costStep = 65,
  ),
  COIN_MULTIPLIER(
    id = "coin_multiplier",
    title = "Złota Posypka",
    subtitle = "Zwiększa szansę na monety warte x2!",
    baseCost = 45,
    costStep = 50,
  );

  fun nextCost(currentLevel: Int): Int? =
    if (currentLevel >= maxLevel) null else baseCost + currentLevel * costStep

  fun bonusDescription(level: Int): String =
    when (this) {
      JUMP_POWER -> "+${level * 6}% wysokości skoku"
      DOUBLE_JUMP ->
        if (level == 0) "Zablokowany (kup Poz. 1)" else "Moc w powietrzu: ${85 + level * 5}%"
      COIN_MAGNET ->
        if (level == 0) "Brak przyciągania" else "Zasięg: ${45 + level * 22} jedn."
      EXTRA_HEARTS -> "Serduszka: ${3 + ((level + 1) / 2).coerceAtMost(2)} | Tarcza: +${level * 0.2f}s"
      COIN_MULTIPLIER -> "${level * 18}% szans na monetę x2"
    }
}

data class PlayerProgress(
  val displayName: String = "Lukrowy Pączek",
  val coins: Int = 0,
  val bestEndlessScore: Int = 0,
  val bestEndlessDistance: Int = 0,
  val totalCoinsCollected: Int = 0,
  val highestUnlockedLevel: Int = 1,
  val unlockedSkins: Set<String> = setOf(DonutSkin.STRAWBERRY.id),
  val equippedSkinId: String = DonutSkin.STRAWBERRY.id,
  val jumpLevel: Int = 0,
  val doubleJumpLevel: Int = 1,
  val magnetLevel: Int = 0,
  val heartLevel: Int = 0,
  val coinMultiplierLevel: Int = 0,
  val soundEnabled: Boolean = true,
  val leftHandedControls: Boolean = false,
  val tapToJump: Boolean = false,
) {
  val equippedSkin: DonutSkin
    get() = DonutSkin.fromId(equippedSkinId)

  val maxHearts: Int
    get() = 3 + ((heartLevel + 1) / 2).coerceAtMost(2)

  fun upgradeLevel(type: UpgradeType): Int =
    when (type) {
      UpgradeType.JUMP_POWER -> jumpLevel
      UpgradeType.DOUBLE_JUMP -> doubleJumpLevel
      UpgradeType.COIN_MAGNET -> magnetLevel
      UpgradeType.EXTRA_HEARTS -> heartLevel
      UpgradeType.COIN_MULTIPLIER -> coinMultiplierLevel
    }
}

data class LevelRecord(
  val levelId: Int,
  val completed: Boolean = false,
  val stars: Int = 0,
  val bestScore: Int = 0,
)

@Keep
@IgnoreExtraProperties
data class UserSaveDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Lukrowy Pączek",
  val coins: Long = 0L,
  val bestEndlessScore: Long = 0L,
  val bestEndlessDistance: Long = 0L,
  val totalCoinsCollected: Long = 0L,
  val highestUnlockedLevel: Long = 1L,
  val unlockedSkins: List<String> = listOf(DonutSkin.STRAWBERRY.id),
  val equippedSkinId: String = DonutSkin.STRAWBERRY.id,
  val jumpLevel: Long = 0L,
  val doubleJumpLevel: Long = 1L,
  val magnetLevel: Long = 0L,
  val heartLevel: Long = 0L,
  val coinMultiplierLevel: Long = 0L,
  val soundEnabled: Boolean = true,
  val leftHandedControls: Boolean = false,
  val tapToJump: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LevelRecordDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val levelId: Long = 1L,
  val completed: Boolean = false,
  val stars: Long = 0L,
  val bestScore: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Lukrowy Pączek",
  val skinId: String = DonutSkin.STRAWBERRY.id,
  val bestScore: Long = 0L,
  val bestDistance: Long = 0L,
  val totalStars: Long = 0L,
  val totalCoins: Long = 0L,
  val visibility: String = "public",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val skin: DonutSkin
    get() = DonutSkin.fromId(skinId)
}

enum class LeaderboardCategory(val label: String) {
  SCORE("Wynik"),
  DISTANCE("Dystans"),
  STARS("Gwiazdki"),
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class SkyTheme(
  val topColor: Color,
  val midColor: Color,
  val bottomColor: Color,
  val hillBackColor: Color,
  val hillFrontColor: Color,
) {
  SUNNY_MORNING(
    topColor = Color(0xFF38BDF8),
    midColor = Color(0xFF7DD3FC),
    bottomColor = Color(0xFFE0F7FA),
    hillBackColor = Color(0xFFA7F3D0),
    hillFrontColor = Color(0xFF6EE7B7),
  ),
  CARAMEL_BREEZE(
    topColor = Color(0xFFFB923C),
    midColor = Color(0xFFFDBA74),
    bottomColor = Color(0xFFFEF3C7),
    hillBackColor = Color(0xFFFDE68A),
    hillFrontColor = Color(0xFFFBBF24),
  ),
  STORM_TWILIGHT(
    topColor = Color(0xFF312E81),
    midColor = Color(0xFF4F46E5),
    bottomColor = Color(0xFFA5B4FC),
    hillBackColor = Color(0xFF6366F1),
    hillFrontColor = Color(0xFF4338CA),
  ),
  COTTON_CANDY(
    topColor = Color(0xFFEC4899),
    midColor = Color(0xFFF472B6),
    bottomColor = Color(0xFFFCE7F3),
    hillBackColor = Color(0xFFF9A8D4),
    hillFrontColor = Color(0xFFF472B6),
  ),
  RAINBOW_SUMMIT(
    topColor = Color(0xFF0EA5E9),
    midColor = Color(0xFF34D399),
    bottomColor = Color(0xFFFEF08A),
    hillBackColor = Color(0xFFC4B5FD),
    hillFrontColor = Color(0xFFA78BFA),
  ),
}

data class LevelDefinition(
  val id: Int,
  val name: String,
  val subtitle: String,
  val targetDistanceMeters: Int,
  val skyTheme: SkyTheme,
  val difficultyLabel: String,
)

object GameCatalog {
  val levels: List<LevelDefinition> =
    listOf(
      LevelDefinition(
        id = 1,
        name = "Słoneczne Chmurki",
        subtitle = "Rozgrzewka z łukami monet i pierwszymi rogalikami",
        targetDistanceMeters = 180,
        skyTheme = SkyTheme.SUNNY_MORNING,
        difficultyLabel = "Łatwy",
      ),
      LevelDefinition(
        id = 2,
        name = "Karmelowy Wiatr",
        subtitle = "Ruchome chmury, sprężyste pianki i bloki niespodzianki",
        targetDistanceMeters = 240,
        skyTheme = SkyTheme.CARAMEL_BREEZE,
        difficultyLabel = "Średni",
      ),
      LevelDefinition(
        id = 3,
        name = "Burzowe Niebo",
        subtitle = "Chmury burzowe, kruche bezy i latające precelki",
        targetDistanceMeters = 300,
        skyTheme = SkyTheme.STORM_TWILIGHT,
        difficultyLabel = "Trudny",
      ),
      LevelDefinition(
        id = 4,
        name = "Podniebna Cukiernia",
        subtitle = "Podwójne ścieżki w przestworzach i dużo złota",
        targetDistanceMeters = 360,
        skyTheme = SkyTheme.COTTON_CANDY,
        difficultyLabel = "Ekspert",
      ),
      LevelDefinition(
        id = 5,
        name = "Tęczowy Szczyt",
        subtitle = "Wielki finał na drodze do Złotej Piekarni!",
        targetDistanceMeters = 440,
        skyTheme = SkyTheme.RAINBOW_SUMMIT,
        difficultyLabel = "Mistrz",
      ),
    )

  fun getLevel(id: Int): LevelDefinition =
    levels.firstOrNull { it.id == id }
      ?: LevelDefinition(
        id = 0,
        name = "Niekończące Niebo",
        subtitle = "Leć tak daleko, jak zdołasz i bij rekordy!",
        targetDistanceMeters = Int.MAX_VALUE,
        skyTheme = SkyTheme.SUNNY_MORNING,
        difficultyLabel = "Arcade",
      )
}
