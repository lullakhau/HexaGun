package dev.lelonio.square.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.concurrent.ConcurrentHashMap

/**
 * Port of `darshanseenivasakumar/theaestheticslyrics` word → icon dictionary
 * (1,059 upstream words + curated additions = 1,936 unique lyric words → 116 Fluent UI System Icons [MIT] + colour emoji).
 *
 * Returns `null` when a word has no real match — never injects placeholder symbols.
 */
internal sealed interface WordIconRef {
    val cacheKey: String

    data class Emoji(val char: String) : WordIconRef {
        override val cacheKey: String get() = "e:$char"
    }

    data class Fluent(val name: String) : WordIconRef {
        override val cacheKey: String get() = "f:$name"
    }
}

private val UNDOUBLE_REGEX = Regex("([^aeiou])\\1$")
private val KEEP_DOUBLE_REGEX = Regex("(ss|ll|ff|zz)$")
private val DROPPED_G_APOS = Regex("in'$")
private val DROPPED_G_BARE = Regex("[^aeiou]in$")
private val NON_ALPHA_APOS = Regex("[^a-z']")

/**
 * Likely dictionary forms of a lyric word, most specific first:
 * "running" → running, runn, runne, run; "cries" → cries, cry; "lovin'" → loving, love.
 */
private fun lemmaCandidates(word: String): List<String> {
    val out = ArrayList<String>(8)
    fun add(s: String) {
        if (s.length >= 2 && s !in out) out.add(s)
    }

    val w = word
        .lowercase()
        .replace('’', '\'')
        .replace('`', '\'')
        .removeSuffix("'s")
        .replace(NON_ALPHA_APOS, "")
    add(w.replace("'", ""))

    val base = when {
        DROPPED_G_APOS.containsMatchIn(w) -> w.dropLast(1) + "g"
        DROPPED_G_BARE.containsMatchIn(w) && w.length >= 5 -> w + "g"
        else -> w.replace("'", "")
    }
    add(base)

    fun undouble(s: String): String =
        if (UNDOUBLE_REGEX.containsMatchIn(s) && !KEEP_DOUBLE_REGEX.containsMatchIn(s)) s.dropLast(1) else s

    if (base.endsWith("ies")) add(base.dropLast(3) + "y")
    if (base.endsWith("es")) add(base.dropLast(2))
    if (base.endsWith("s") && !base.endsWith("ss")) add(base.dropLast(1))
    if (base.endsWith("ied")) add(base.dropLast(3) + "y")
    if (base.endsWith("ed")) {
        val stem = base.dropLast(2)
        add(stem + "e")
        add(stem)
        add(undouble(stem))
    }
    if (base.endsWith("ing")) {
        val stem = base.dropLast(3)
        add(stem)
        add(stem + "e")
        add(undouble(stem))
    }
    if (base.endsWith("ly")) add(base.dropLast(2))
    if (base.endsWith("er") && base.length > 4) add(base.dropLast(2))
    return out
}

internal object AestheticWordIcons {
    private val wordMap: Map<String, String> by lazy {
        HashMap<String, String>(2226).apply {
            for ((icon, words) in WORD_ICON_GROUPS) {
                for (w in words.split(' ')) {
                    if (w.isNotEmpty() && !containsKey(w)) put(w, icon)
                }
            }
        }
    }

    private val resolveCache = ConcurrentHashMap<String, Any>()
    private val vectorCache = ConcurrentHashMap<String, ImageVector>()
    private val NULL_SENTINEL = Any()

    /** The real icon/emoji for a sung word, or `null` when it has none. */
    fun resolve(word: String): WordIconRef? {
        val key = word.lowercase()
        val cached = resolveCache[key]
        if (cached != null) return if (cached === NULL_SENTINEL) null else cached as WordIconRef

        var found: WordIconRef? = null
        for (candidate in lemmaCandidates(word)) {
            val value = wordMap[candidate] ?: continue
            if (value.startsWith("e:")) {
                found = WordIconRef.Emoji(value.substring(2))
                break
            }
            if (value.startsWith("f:")) {
                val name = value.substring(2)
                if (FLUENT_ICON_PATHS.containsKey(name)) {
                    found = WordIconRef.Fluent(name)
                    break
                }
            }
        }
        resolveCache[key] = found ?: NULL_SENTINEL
        return found
    }

    fun vectorFor(name: String): ImageVector? {
        vectorCache[name]?.let { return it }
        val paths = FLUENT_ICON_PATHS[name] ?: return null
        val vec = runCatching {
            val builder = ImageVector.Builder(
                name = "Fluent_$name",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            )
            for (d in paths) {
                builder.addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    fill = SolidColor(Color.White),
                )
            }
            builder.build()
        }.getOrNull() ?: return null
        vectorCache[name] = vec
        return vec
    }
}

@Composable
internal fun WordIconGlyph(
    ref: WordIconRef,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    emojiSp: TextUnit = (size.value * 0.88f).sp,
) {
    when (ref) {
        is WordIconRef.Emoji -> {
            Box(modifier.size(size), contentAlignment = Alignment.Center) {
                Text(
                    text = ref.char,
                    fontSize = emojiSp,
                    lineHeight = emojiSp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        is WordIconRef.Fluent -> {
            val vec = AestheticWordIcons.vectorFor(ref.name)
            if (vec != null) {
                Icon(
                    imageVector = vec,
                    contentDescription = null,
                    tint = tint,
                    modifier = modifier.size(size),
                )
            }
        }
    }
}

/** Creates an [InlineTextContent] entry for a word icon tinted with [tint] at [emSize]. */
internal fun inlineWordIconContent(
    ref: WordIconRef,
    tint: Color,
    emSize: TextUnit,
): InlineTextContent = InlineTextContent(
    placeholder = Placeholder(
        width = emSize * 1.12f,
        height = emSize * 1.05f,
        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
    ),
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (ref) {
            is WordIconRef.Emoji -> Text(
                text = ref.char,
                fontSize = emSize * 0.90f,
                lineHeight = emSize * 0.90f,
                maxLines = 1,
                softWrap = false,
                modifier = if (tint.alpha < 0.99f) Modifier.alpha(tint.alpha) else Modifier,
            )
            is WordIconRef.Fluent -> {
                val vec = AestheticWordIcons.vectorFor(ref.name)
                if (vec != null) {
                    Icon(
                        imageVector = vec,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.fillMaxSize(0.90f),
                    )
                }
            }
        }
    }
}

private val WORD_ICON_GROUPS: List<Pair<String, String>> = listOf(
    "f:heart" to "love lover lovers beloved heart darling sweetheart valentine adore romance romantic passion affection crush babe baby honey sweetie forever",
    "f:heart-broken" to "heartbreak heartbroken broken breakup shattered heartache",
    "e:😘" to "kiss smooch",
    "e:😊" to "smile happy happiness joy joyful glad delight cheerful",
    "e:😂" to "laugh laughter funny joke lol hilarious",
    "e:😍" to "beautiful gorgeous pretty lovely cute stunning",
    "e:😢" to "cry weep sob sobbing tearful",
    "e:😔" to "sad sadness sorrow unhappy lonely loneliness alone lonesome miserable misery regret",
    "e:😡" to "angry anger mad rage hate furious hatred",
    "e:😱" to "scared scary fear afraid terrified horror panic nightmare",
    "e:🥺" to "please beg sorry apologize",
    "e:🤔" to "wonder maybe perhaps question doubt curious",
    "e:😏" to "flirt tease wink",
    "e:🤯" to "crazy insane wild madness",
    "e:🥳" to "fun party celebrate celebration birthday",
    "e:😇" to "angel angels halo innocent",
    "e:😈" to "devil evil sin sinner wicked demon",
    "e:💀" to "dead death die dying kill killer skull grave funeral",
    "e:👻" to "ghost haunt haunted spooky",
    "e:🙏" to "pray prayer bless blessed blessing grateful thankful thank thanks grace",
    "e:🤞" to "hope hopeful wish luck lucky",
    "e:✌️" to "peace peaceful calm",
    "e:💪" to "strong strength muscle power powerful tough",
    "e:⚔️" to "fight battle war warrior enemy soldier army",
    "e:🗣️" to "shout scream yell loud",
    "e:😴" to "tired exhausted yawn",
    "e:🤡" to "clown fool foolish joker",
    "e:🤫" to "shh hush whisper",
    "e:😎" to "swag chill fresh",
    "f:eye" to "eye see saw seen look watch stare gaze glance sight vision view witness notice",
    "f:eye-off" to "blind unseen invisible hidden hide",
    "f:hand-left" to "hand touch hold held grab reach palm grip",
    "f:hand-wave" to "hello hi hey goodbye bye farewell wave",
    "f:handshake" to "deal promise trust partner agreement",
    "f:thumb-like" to "yes okay ok good great fine nice cool",
    "f:thumb-dislike" to "bad worse worst wrong",
    "f:person" to "man boy guy stranger somebody someone anybody anyone nobody person gentleman",
    "f:people" to "people crowd friend friendship everybody everyone together family squad crew gang neighbors",
    "f:accessibility" to "human soul spirit",
    "f:brain" to "mind brain think thought remember memory smart genius wise",
    "f:heart-pulse" to "alive life living heartbeat pulse breath breathe breathless",
    "f:fingerprint" to "identity trace",
    "e:👄" to "lips mouth tongue",
    "e:👂" to "ear ears",
    "e:💇" to "hair",
    "e:🦶" to "feet foot barefoot",
    "e:👶" to "child children kid kids young youth newborn infant",
    "e:👩" to "woman women girl girls lady ladies",
    "e:🚶" to "walk step steps wander stroll",
    "e:💃" to "dance dancer dancefloor",
    "e:🩸" to "blood bleed wound",
    "e:🦴" to "bone bones",
    "f:weather-moon" to "moon moonlight lunar night tonight midnight nighttime evening dark darkness",
    "f:weather-sunny" to "sun sunny sunshine sunlight sunrise sunset summer day daylight morning dawn bright shine noon",
    "f:star" to "star starry starlight twinkle famous fame superstar",
    "f:weather-rain" to "rain rainy downpour shower monsoon umbrella",
    "f:weather-thunderstorm" to "storm stormy thunder",
    "f:weather-snow" to "snow snowflake winter frozen freeze ice icy cold chill frost",
    "f:cloud" to "cloud sky skies heaven",
    "f:weather-fog" to "fog foggy mist misty haze hazy",
    "f:weather-cloudy" to "cloudy grey gray gloomy",
    "f:weather-drizzle" to "drizzle",
    "f:weather-partly-cloudy-day" to "weather forecast",
    "f:flash" to "lightning electric electricity energy shock flash",
    "e:🌈" to "rainbow",
    "e:🌪️" to "tornado hurricane whirlwind",
    "e:🌬️" to "wind breeze blow gust",
    "e:☄️" to "comet meteor",
    "e:🌅" to "horizon",
    "e:🎆" to "fireworks firework",
    "f:fire" to "fire burn flame blaze hot heat ignite inferno lit smoke ember spark",
    "f:water" to "water ocean sea tide river lake flood swim wet",
    "f:drop" to "tear tears teardrop drop drip",
    "e:🌊" to "surf splash",
    "e:🌋" to "volcano erupt lava",
    "f:home" to "home house household hometown roof",
    "f:building" to "building tower skyscraper office apartment hotel",
    "f:city" to "city town downtown street avenue boulevard neighborhood urban metropolis",
    "f:road" to "road highway freeway lane path route journey trip travel",
    "f:vehicle-car" to "car drive driver ride cruise taxi cab wheel engine speed",
    "f:airplane" to "plane airplane flight fly airport jet takeoff",
    "f:rocket" to "rocket launch space astronaut liftoff",
    "f:planet" to "planet galaxy universe cosmos cosmic orbit saturn mars venus",
    "f:earth" to "earth world globe global",
    "f:globe" to "international worldwide country nation",
    "f:map" to "map atlas",
    "f:location" to "place location somewhere anywhere nowhere destination address",
    "f:compass-northwest" to "north south east west direction lost compass",
    "f:mountain-trail" to "mountain hill climb peak valley summit",
    "f:vehicle-bicycle" to "bike bicycle cycle",
    "f:building-bank" to "bank vault",
    "f:door" to "door gate exit entrance enter",
    "f:window" to "window glass",
    "f:bed" to "bed pillow sheets bedroom mattress",
    "e:🏝️" to "island paradise beach shore coast",
    "e:🏖️" to "vacation holiday",
    "e:⛵" to "boat sail sailor ship harbor harbour",
    "e:⚓" to "anchor",
    "e:🚂" to "train railway",
    "e:🚌" to "bus",
    "e:🏍️" to "motorcycle motorbike",
    "e:🌉" to "bridge",
    "e:🧱" to "wall brick",
    "e:⛪" to "church chapel",
    "e:🏜️" to "desert dune",
    "e:🎡" to "ferris carnival fair",
    "e:🎢" to "rollercoaster",
    "e:🧳" to "suitcase luggage",
    "f:clock" to "time clock hour minute second oclock late early moment",
    "f:hourglass" to "eternity eternal endless waiting wait patience",
    "f:calendar" to "date week weekend month year anniversary tomorrow yesterday today calendar",
    "f:clock-alarm" to "alarm wake woke awake",
    "f:phone" to "phone cellphone mobile text message screen",
    "f:call" to "call ring dial hotline",
    "f:chat" to "talk say said speak spoke tell told conversation word chat",
    "f:mail" to "letter mail mailbox envelope postcard",
    "f:mic" to "sing sang singer song voice karaoke microphone mic",
    "f:music-note-2" to "music melody tune rhythm beat harmony chorus verse lyric record radio playlist album",
    "f:headphones" to "headphones listen hear heard",
    "f:speaker-2" to "sound noise volume bass",
    "f:speaker-mute" to "quiet silence silent mute",
    "f:guitar" to "guitar band rock strum",
    "f:video" to "movie film cinema tv television scene",
    "f:camera" to "camera photo picture photograph selfie pose",
    "e:🥁" to "drum drums drummer",
    "e:🎹" to "piano",
    "e:🎺" to "trumpet horn",
    "e:🎻" to "violin cello",
    "e:🪩" to "disco club",
    "f:lightbulb" to "idea light bulb glow",
    "f:flashlight" to "torch flashlight",
    "f:sparkle" to "magic magical sparkle glitter shiny shimmer miracle glory",
    "f:wand" to "spell wizard witch",
    "f:crown" to "king queen crown royal royalty prince princess throne kingdom empire",
    "f:diamond" to "diamond gem jewel precious bling",
    "f:money" to "money cash dollar paid pay rich wealth wealthy bill price rent",
    "f:wallet" to "wallet purse poor",
    "f:cart" to "shop shopping buy bought sell sold store market",
    "f:gift" to "gift present surprise",
    "f:trophy" to "win winning won winner champion trophy victory prize gold medal",
    "f:target" to "goal aim target focus",
    "f:shield" to "protect protection safe safety shield guard armor",
    "f:lock-closed" to "lock locked secret private prison jail cage trapped",
    "f:lock-open" to "free freedom release liberty unchain",
    "f:key" to "key unlock answer",
    "f:ribbon" to "award honor",
    "f:puzzle-piece" to "puzzle piece missing",
    "f:chess" to "chess strategy",
    "f:games" to "gamer gaming arcade",
    "f:alert" to "warning danger dangerous emergency siren",
    "f:gavel" to "judge judgment law justice court guilty",
    "f:scales" to "balance fair equal",
    "f:box" to "box package parcel",
    "f:service-bell" to "bell",
    "f:pulse" to "vibe vibes frequency",
    "e:💍" to "wedding marry married bride groom",
    "e:💐" to "bouquet",
    "e:🎲" to "dice gamble gambling chance",
    "e:🃏" to "card cards poker",
    "e:🎭" to "mask masks drama",
    "e:🕯️" to "candle candles",
    "e:🧸" to "teddy toy",
    "e:🪞" to "mirror reflection",
    "e:♾️" to "infinity infinite",
    "e:💯" to "real hundred percent",
    "e:🏁" to "finish finale",
    "e:⛓️" to "chain chains",
    "e:🔫" to "gun shoot shooting shot bullet trigger",
    "e:🗡️" to "knife blade sword",
    "e:💣" to "bomb explode explosion boom",
    "e:💊" to "pill medicine drug high",
    "f:book" to "book story page chapter novel read poem poetry",
    "f:pen" to "write wrote written pen pencil sign signature",
    "f:paint-brush" to "paint painting art artist canvas color colour",
    "f:video" to "show",
    "f:run" to "run ran runner race chase escape",
    "f:sport" to "game play ball team",
    "e:💨" to "fast faster quick quickly rush hurry",
    "f:animal-turtle" to "turtle slow",
    "f:sleep" to "sleep slept asleep dream dreamer nap sleepy",
    "f:food" to "food eat ate hungry dinner lunch breakfast feast meal kitchen cook",
    "f:drink-wine" to "wine champagne toast cheers bottle",
    "f:drink-beer" to "beer bar drunk drink pub",
    "f:drink-coffee" to "coffee tea cafe caffeine cup mug",
    "f:food-cake" to "cake dessert",
    "f:food-apple" to "apple fruit",
    "f:food-pizza" to "pizza",
    "f:food-fish" to "fish fishing",
    "f:balloon" to "balloon festival",
    "f:ticket" to "ticket concert",
    "e:🍒" to "cherry cherries",
    "e:🍓" to "strawberry strawberries",
    "e:🍑" to "peach",
    "e:🍋" to "lemon lemonade",
    "e:🍫" to "chocolate",
    "e:🍬" to "candy sugar sweet",
    "e:🍦" to "icecream",
    "e:🍭" to "lollipop",
    "e:🍔" to "burger",
    "e:🍟" to "fries",
    "e:🌮" to "taco tacos",
    "e:🍜" to "noodles ramen",
    "e:🍣" to "sushi",
    "e:🍩" to "donut doughnut",
    "e:🍪" to "cookie",
    "e:🍞" to "bread",
    "e:🧀" to "cheese",
    "e:🥑" to "avocado",
    "e:🌶️" to "spicy pepper",
    "e:🥛" to "milk",
    "e:🧃" to "juice",
    "e:🍹" to "cocktail",
    "e:🍸" to "martini",
    "e:🍯" to "syrup",
    "e:🚬" to "cigarette",
    "f:leaf" to "leaf leaves green nature spring autumn garden grass",
    "f:tree-deciduous" to "tree forest woods jungle",
    "f:earth-leaf" to "environment planetary",
    "e:🌹" to "rose roses",
    "e:🌸" to "flower blossom bloom petal",
    "e:🥀" to "wilted withered",
    "e:🌻" to "sunflower",
    "e:🍀" to "clover",
    "e:🌾" to "field wheat",
    "e:🌵" to "cactus",
    "f:animal-cat" to "cat kitten kitty",
    "f:animal-dog" to "dog puppy",
    "f:animal-rabbit" to "rabbit bunny",
    "f:bug" to "bug insect",
    "e:🦋" to "butterfly butterflies",
    "e:🐦" to "bird wing wings feather",
    "e:🕊️" to "dove",
    "e:🦅" to "eagle hawk",
    "e:🐍" to "snake serpent",
    "e:🐺" to "wolf wolves",
    "e:🦁" to "lion",
    "e:🐯" to "tiger",
    "e:🐎" to "horse pony",
    "e:🐝" to "bee bees",
    "e:🐉" to "dragon",
    "e:🦄" to "unicorn",
    "e:🐻" to "bear",
    "e:🦊" to "fox",
    "e:🐒" to "monkey",
    "e:🦈" to "shark",
    "e:🐬" to "dolphin",
    "e:🐙" to "octopus",
    "e:🕷️" to "spider",
    "e:🦇" to "bat vampire",
    "e:🦉" to "owl",
    "e:🐑" to "sheep lamb",
    "e:🐷" to "pig",
    "e:🐄" to "cow",
    "e:👽" to "alien aliens",
    "e:🤖" to "robot machine",
    "e:🧜" to "mermaid",
    "e:🧚" to "fairy",
    "e:🧟" to "zombie",
    "e:🧥" to "coat jacket",
    "e:👗" to "dress",
    "e:👠" to "heels",
    "e:👟" to "shoes sneakers kicks",
    "f:glasses" to "glasses shades sunglasses",
    "e:👔" to "suit tie",
    "e:💄" to "lipstick makeup",
    "e:💅" to "nails manicure",
    "e:🧢" to "hat cap",
    // Expanded curated literal lyric vocabulary (English + Hindi/Hinglish)
    "e:✨" to "glisten glowing gleam gleaming aura",
    "e:💫" to "dizzy hypnotic hypnotize trance astral",
    "e:🦋" to "flutter transform",
    "e:🌹" to "petals blooming",
    "e:🥂" to "prosecco bubbly",
    "e:🍸" to "vodka tequila hennessy henny whiskey bourbon gin rum",
    "e:🍷" to "cabernet merlot pinot vintage",
    "e:💎" to "vvs baguette flawless bezel carat",
    "e:👑" to "monarch reign dynasty",
    "e:💸" to "flex stack racks guap cheddar hunnid bands",
    "e:🚗" to "coupe lambo ferrari porsche benz bmw tesla rari whip sedan cruising",
    "e:🏍️" to "ducati harley biker",
    "e:🌙" to "raat chand chaand moonlit crescent",
    "e:⭐" to "taare tara sitara",
    "e:🌧️" to "baarish barish barsaat",
    "e:❤️" to "dil pyaar pyar ishq mohabbat chahat",
    "e:💔" to "tuta toota bewafa dard judai",
    "e:👁️" to "aankhein aankhen nazar nigaah nigahen",
    "e:☁️" to "sapne sapna khwaab khwab baadal",
    "e:💨" to "hawa toofan",
    "e:💡" to "roshni ujala",
    "e:🌑" to "andhera andheri",
    "e:🌍" to "duniya jahan jahaan",
    "e:💓" to "dhadkan dhadkane racing",
    "e:🔥" to "aag jalna shola blazing scorching",
    "e:❄️" to "barf frostbite shiver shivering numb",
    "e:🪩" to "rave strobe nightlife afterparty",
    "e:🎤" to "freestyle encore",
    "e:🎧" to "stereo treble",
    "e:⏳" to "timeless centuries",
    "e:🕊️" to "serene tranquil",
    "e:🌊" to "riptide shoreline crashing tidal",
    "e:⚡" to "voltage overdrive surge",
    "e:🎭" to "spotlight stage theater",
    "e:💋" to "smooches",
    "e:🫠" to "melt melting",
    "e:🫀" to "artery",
    "e:🫂" to "embrace cuddle holding",
    "e:🕰️" to "pendulum ticking",
    // Expanded clothes, fashion, food, drinks, desserts, fruits, veggies & tinted Fluent icons (v1.6.1)
    "f:glasses" to "eyewear spectacles bifocals aviators wayfarers frames lenses optic",
    "f:crown" to "tiara diadem regal sovereign empress",
    "f:diamond" to "jewels jewelry jewellery gemstone emerald ruby sapphire crystal rhinestones",
    "f:ribbon" to "bow bows sash lace satin silk ribboned",
    "f:cart" to "boutique mall checkout thrift haul",
    "f:wallet" to "billfold pocketbook coins clutch pouch",
    "f:food" to "meals brunch supper snack snacks banquet buffet dish menu eating",
    "f:food-pizza" to "slice slices pepperoni margherita crust pizzeria",
    "f:food-apple" to "orchard crisp cider bite bites",
    "f:food-cake" to "pastry pastries bakery baking baked desserts frosting icing sponge",
    "f:food-fish" to "seafood fillet sashimi trout cod tuna salmon",
    "f:drink-coffee" to "espresso latte cappuccino mocha macchiato americano roast brew",
    "f:drink-beer" to "pint pints lager ipa ale stout keg tavern brewski",
    "f:drink-wine" to "winery cellar vineyard glassfuls cork sommelier",
    "f:gift" to "presents wrapped unboxing souvenir",
    "f:camera" to "shutter lens polaroid kodak snapshot photos pic pics",
    "f:headphones" to "earbuds airpods beats headset audio",
    "f:mic" to "vocals vocal singing hook",
    "f:guitar" to "acoustic riff chords strumming strings",
    "f:ticket" to "pass backstage vip admission entry",
    "f:trophy" to "champ",
    "f:airplane" to "flying runway boarding",
    "f:vehicle-car" to "suv jeep truck convertible mustang camaro civic corolla driving",
    "f:vehicle-bicycle" to "bikes cyclist pedal cycling",
    "f:home" to "mansion villa condo crib penthouse porch balcony",
    "f:bed" to "blanket duvet snooze",
    "e:👕" to "shirt tshirt tee tees polo jersey crewneck turtleneck top tops",
    "e:👖" to "jeans denim pants trousers slacks joggers sweatpants cargo chinos leggings",
    "e:👗" to "gown sundress maxi mini frock slip outfit outfits attire wardrobe closet",
    "e:🧥" to "hoodie parka trench windbreaker blazer cardigan jacketed bomber puffer fleece vest",
    "e:👔" to "tux tuxedo bowtie collar cufflinks formalwear menswear",
    "e:🩳" to "shorts trunks boxer boxers",
    "e:🧦" to "sock socks tights stockings",
    "e:🧤" to "glove gloves mitten mittens",
    "e:🧣" to "scarf scarves shawl muffler dupatta",
    "e:👙" to "bikini swimsuit swimwear",
    "e:👘" to "kimono robe bathrobe",
    "e:🥻" to "saree sari lehenga kurta sherwani salwar",
    "e:🧶" to "sweater knit knitted jumper wool yarn pullover",
    "e:👗" to "fashion vogue couture style stylish",
    "e:🧥" to "overcoat leather suede fur",
    "e:🧵" to "thread stitch sew sewing tailor seam fabric cotton linen velvet",
    "e:🥿" to "flats ballet loafer loafers",
    "e:👠" to "stiletto stilettos pumps platform platforms",
    "e:👡" to "sandal sandals flipflop flipflops slides chappal",
    "e:👢" to "boot boots combat timberland timbs chelsea",
    "e:👟" to "sneaker jordans nikes vans adidas yeezy trainers footwear",
    "e:🧢" to "snapback baseball trucker fitted",
    "e:🎩" to "tophat fedora bowler",
    "e:👒" to "sunhat brim bonnet",
    "e:🧣" to "bandana headscarf turban",
    "e:👜" to "handbag tote birkin gucci prada chanel fendi lv",
    "e:🎒" to "backpack bookbag rucksack satchel",
    "e:🧳" to "carryon baggage duffel",
    "e:💍" to "engagement bangle bangles bracelet anklet earring earrings necklace pendant locket choker brooch",
    "e:⌚" to "rolex timepiece wristwatch watches cartier patek ap",
    "e:🕶️" to "sunglass",
    "e:💄" to "gloss lipgloss eyeliner mascara blush concealer foundation eyeshadow",
    "e:💅" to "pedicure polish acrylics",
    "e:🧴" to "perfume cologne scent fragrance lotion serum skincare",
    "e:🛍️" to "bags designer",
    "e:🍕" to "pizzas",
    "e:🍔" to "burgers cheeseburger hamburger slider",
    "e:🍟" to "fry crispy",
    "e:🌭" to "hotdog corndog sausage frank",
    "e:🌯" to "burrito burritos wrap wraps quesadilla",
    "e:🥪" to "sandwich sandwiches sub panini grilled",
    "e:🍿" to "popcorn",
    "e:🥐" to "croissant",
    "e:🍞" to "loaf sourdough",
    "e:🥨" to "pretzel pretzels",
    "e:🥯" to "bagel bagels",
    "e:🥞" to "pancake pancakes flapjack",
    "e:🧇" to "waffle waffles",
    "e:🧈" to "butter margarine ghee",
    "e:🧀" to "mozzarella parmesan gouda feta brie",
    "e:🥚" to "egg eggs omelet omelette yolk scrambled",
    "e:🥓" to "bacon ham",
    "e:🥩" to "steak beef rib ribs brisket sirloin ribeye",
    "e:🍗" to "chicken drumstick fried",
    "e:🍖" to "meat pork mutton bbq barbecue",
    "e:🍣" to "nigiri maki roll rolls wasabi",
    "e:🍤" to "shrimp prawn prawns tempura",
    "e:🦞" to "lobster crab",
    "e:🦪" to "oyster oysters clam clams",
    "e:🍜" to "noodle pho udon broth maggi",
    "e:🍝" to "pasta spaghetti fettuccine penne macaroni lasagna alfredo",
    "e:🍚" to "rice jasmine risotto friedrice",
    "e:🍛" to "curry biryani masala paneer dal rajma",
    "e:🥟" to "dumpling dumplings momo momos gyoza dimsum samosa",
    "e:🍲" to "soup stew chowder chili",
    "e:🥗" to "salad greens caesar vinaigrette",
    "e:🍱" to "bento platter",
    "e:🥙" to "kebab shawarma gyro falafel pita naan roti paratha",
    "e:🥘" to "dosa idli chaat tadka korma tikka",
    "e:🧂" to "salt spice spices seasoning",
    "e:🍯" to "maple nectar",
    "e:🥜" to "peanut peanuts almond almonds cashew cashews walnut pecan pistachio nut nuts",
    "e:👨‍🍳" to "chef cooking recipe",
    "e:🍴" to "fork spoon plate bowl chopsticks",
    "e:😋" to "yummy delicious tasty savory",
    "e:🍩" to "donuts doughnuts glazed",
    "e:🍪" to "cookies biscuit biscuits oreo",
    "e:🎂" to "birthdaycake",
    "e:🍰" to "cheesecake shortcake slicecake",
    "e:🧁" to "cupcake cupcakes muffin muffins",
    "e:🥧" to "pie pies tart cobbler",
    "e:🍫" to "choco brownie brownies fudge cocoa truffle",
    "e:🍬" to "candies sweets sugary taffy gummy",
    "e:🍭" to "sucker",
    "e:🍮" to "pudding custard flan caramel toffee tiramisu",
    "e:🍦" to "gelato sundae sorbet cone scoop kulfi",
    "e:🍧" to "popsicle slushie shaved",
    "e:🍡" to "jalebi gulab laddu mithai macaron churro",
    "e:☕" to "chai",
    "e:🍵" to "matcha greentea chamomile oolong",
    "e:🧋" to "boba bubbletea milktea",
    "e:🥤" to "soda cola coke pepsi sprite fanta milkshake smoothie punch",
    "e:🥛" to "cream lassi shake",
    "e:🧃" to "orangejuice applejuice",
    "e:🥃" to "whisky scotch rye cognac",
    "e:🍹" to "mojito margarita daiquiri sangria tropical",
    "e:🍸" to "negroni gimlet",
    "e:🍾" to "bottles",
    "e:🍻" to "clink",
    "e:🍺" to "beers booze",
    "e:🍷" to "redwine whitewine rosewine",
    "e:🧊" to "icecube iced",
    "e:🍶" to "sake",
    "e:🫗" to "pour pouring sip sipping gulp",
    "e:🍎" to "seb",
    "e:🍏" to "granny",
    "e:🍐" to "pear pears",
    "e:🍊" to "orange oranges tangerine mandarin clementine",
    "e:🍋" to "lemons citrus sour nimbu",
    "e:🍌" to "banana bananas kela",
    "e:🍉" to "watermelon melon",
    "e:🍇" to "grape grapes angoor",
    "e:🍓" to "berry berries",
    "e:🫐" to "blueberry blueberries",
    "e:🍑" to "peaches",
    "e:🥭" to "mango mangoes aam",
    "e:🍍" to "pineapple",
    "e:🥥" to "coconut coco",
    "e:🥝" to "kiwi kiwis",
    "e:🍅" to "tomato tomatoes ketchup",
    "e:🥑" to "guac guacamole",
    "e:🥦" to "broccoli",
    "e:🥬" to "lettuce spinach kale cabbage",
    "e:🥒" to "cucumber pickle pickles",
    "e:🌶️" to "chilli jalapeno mirch habanero",
    "e:🌽" to "corn maize",
    "e:🥕" to "carrot carrots",
    "e:🧅" to "onion onions pyaaz",
    "e:🧄" to "garlic",
    "e:🥔" to "potato potatoes spud",
    "e:🍆" to "eggplant aubergine",
    "e:🍄" to "mushroom mushrooms shroom shrooms",
    "e:🫒" to "olive olives",
    "e:🎃" to "pumpkin",
    "e:🪔" to "diya lamp lantern",
    "e:💐" to "floral",
    "e:🌷" to "tulip tuliped",
    "e:🌻" to "daisy",
    "e:🌸" to "sakura",
    "e:🌺" to "hibiscus",
    "e:🚗" to "hatchback",
    "e:⚽" to "soccer football",
    "e:🏀" to "basketball hoops dunk",
    "e:🏏" to "cricket wicket",
    "e:🎮" to "xbox playstation nintendo",
    "e:💻" to "laptop macbook coding",
    "e:📱" to "iphone android texting",
    "e:🛋️" to "couch sofa lounge",
    "e:🛁" to "bath bathtub bubblebath",
    "e:🕯️" to "wax",
    "e:🔑" to "keys keychain",
    "e:💰" to "millionaire billionaire fortune",
    "e:🚀" to "spaceship",
    "e:🪐" to "jupiter",
    "e:🌈" to "prism",
    "e:🔥" to "wildfire flames",
    "e:🫶" to "cherish",
)

// Fluent UI System Icons (MIT License) — 116 referenced 24x24 vector paths.
private val FLUENT_ICON_PATHS: Map<String, List<String>> = mapOf(
    "accessibility" to listOf("M12 6.5A2.25 2.25 0 1 0 12 2a2.25 2.25 0 0 0 0 4.5M6.15 4.178a2.266 2.266 0 0 0-2.962 1.184A2.24 2.24 0 0 0 4.37 8.316L7.393 9.6a1 1 0 0 1 .61.92v3.04l-1.88 5.457a2.25 2.25 0 1 0 4.255 1.465l1.386-4.024a.25.25 0 0 1 .472 0l1.386 4.024a2.25 2.25 0 1 0 4.255-1.465l-1.875-5.457v-3.042a1 1 0 0 1 .61-.92l3.018-1.282a2.24 2.24 0 0 0 1.181-2.954a2.266 2.266 0 0 0-2.961-1.184l-1.606.682c-.34.144-.578.423-.695.73a3.794 3.794 0 0 1-7.098 0a1.28 1.28 0 0 0-.695-.73z"),
    "airplane" to listOf("M21.989 11.946a1.99 1.99 0 0 1-2.05 1.99l-4.738-.139l-3.454 7.143c-.277.574-.86.94-1.498.94a.926.926 0 0 1-.92-1.037l.863-7.193l-3.765-.11l-.49 1.341a1.29 1.29 0 0 1-1.211.847a.9.9 0 0 1-.901-.902V13.35l-.81-.169a1.261 1.261 0 0 1 0-2.469l.81-.168V9.066a.9.9 0 0 1 .788-.894l.113-.007a1.29 1.29 0 0 1 1.21.846l.492 1.34l3.751-.11l-.85-7.084l-.004-.055l-.002-.055c0-.511.415-.926.926-.926c.585 0 1.123.307 1.423.8l.075.14l3.403 7.035l4.79-.14a1.99 1.99 0 0 1 2.048 1.932z"),
    "alert" to listOf("M9.042 19.003h5.916a3 3 0 0 1-5.916 0m2.958-17a7.5 7.5 0 0 1 7.5 7.5v4l1.418 3.16A.95.95 0 0 1 20.052 18h-16.1a.95.95 0 0 1-.867-1.338l1.415-3.16V9.49l.005-.25A7.5 7.5 0 0 1 12 2.004"),
    "animal-cat" to listOf("M7.247 22H5.796a3.797 3.797 0 0 1-2.775-6.39l1.135-1.217a3.06 3.06 0 0 0-.073-4.248L2.969 9.03a.75.75 0 0 1 1.06-1.06l1.114 1.114a4.56 4.56 0 0 1 .11 6.332l-1.136 1.217a2.3 2.3 0 0 0 1.68 3.867h.677c-.003-.285-.001-.634.012-1.033c.036-1.083.157-2.542.5-4.012c.34-1.462.915-2.996 1.899-4.177c.872-1.047 2.055-1.801 3.61-1.985V5.15A3.15 3.15 0 0 1 15.641 2c.746 0 1.35.604 1.35 1.35V4h1.636c.95 0 1.834.492 2.335 1.3l.62 1c1.092 1.763-.084 4.02-2.093 4.19v9.26A2.25 2.25 0 0 1 17.242 22h-.75v-2.25A3.75 3.75 0 0 0 12.744 16h-1.25a.75.75 0 0 0 0 1.5h1.25a2.25 2.25 0 0 1 2.249 2.25V22z"),
    "animal-dog" to listOf("M10.876 8.661c.387.216.848.339 1.37.339c.847 0 1.555-.307 2.047-.844c.481-.526.703-1.216.703-1.906a.75.75 0 0 0-1.5 0c0 .377-.12.686-.31.894c-.18.196-.472.356-.94.356c-.449 0-.73-.162-.914-.37A1.46 1.46 0 0 1 11 6.29V4.25A2.25 2.25 0 0 1 13.25 2h3.185c.509 0 1.007.141 1.44.408l2.768 1.703A.75.75 0 0 1 21 4.75v1.5a2.25 2.25 0 0 1-2.25 2.25h-.25v9.533c.92.088 1.618.366 2.047.964c.257.359.36.76.408 1.129c.045.352.045.736.045 1.09v.034a.75.75 0 0 1-.75.75h-3.252v-.774c0-.572.002-2.208-1.5-3.169v-2.804a.75.75 0 0 0-1.5 0v2.266a5 5 0 0 0-.697-.022q-.04 0-.064.003h-.025l-.003.001a.75.75 0 1 0 .082 1.498h.003l.013-.001l.05-.002c.041-.002.093-.003.141-.003c.432 0 .715.073.901.17l.033.017c1.039.484 1.066 1.439 1.066 2.07V22H5.833a3.833 3.833 0 0 1-1.97-7.123a.75.75 0 0 1 .772 1.287A2.333 2.333 0 0 0 5.833 20.5c.319 0 .517-.083.649-.176c.139-.098.248-.238.331-.407a1.9 1.9 0 0 0 .187-.69v-.035l.004-.143a14 14 0 0 1 .26-2.187c.26-1.291.797-2.968 1.952-4.139c.848-.86 1.309-2.119 1.547-3.364q.069-.358.113-.698"),
    "animal-rabbit" to listOf("m15.53 5.437l5.426 5.437a3.576 3.576 0 0 1 0 5.049a3.56 3.56 0 0 1-3.342.95v.124a2 2 0 0 1-2 2.003h-2.11l.001-.748l-.005-.168a2.75 2.75 0 0 0-2.57-2.58l-.174-.006h-1l-.101.007a.751.751 0 0 0 0 1.488l.102.007h1l.127.007a1.25 1.25 0 0 1 1.115 1.117l.007.128l-.001.748h-5a2 2 0 0 1-1.998-2.003v-2.504q0-.286.034-.562q-.261.06-.542.06A2.5 2.5 0 0 1 2 11.489a2.5 2.5 0 0 1 2.499-2.504a2.5 2.5 0 0 1 2.407 1.83a4.46 4.46 0 0 1 2.599-.829h3.611c.603 0 1.179.12 1.705.335a4.2 4.2 0 0 1 .597-.779l-1.992-1.995a1.494 1.494 0 0 1 0-2.11a1.486 1.486 0 0 1 2.105 0"),
    "animal-turtle" to listOf("M10.997 5.998a6.14 6.14 0 0 1 5.8 4.126l.075.233l.044.144h2.33a2.75 2.75 0 0 1 2.744 2.582l.005.167v1a1.75 1.75 0 0 1-1.606 1.743l-.143.005H18.62l.241.584a1.75 1.75 0 0 1-.813 2.22l-.137.064a1.8 1.8 0 0 1-.496.124l-.171.008h-1.787a1.75 1.75 0 0 1-1.51-.867l-.072-.137l-.539-1.143l.054-.007c-1.4.186-2.817.208-4.221.066l-.497-.057l-.535 1.136a1.75 1.75 0 0 1-1.583 1.005H4.75a1.75 1.75 0 0 1-1.618-2.415l.433-1.05a3.24 3.24 0 0 1-1.57-2.78a.75.75 0 0 1 .648-.742L2.745 12h1.88l.497-1.643a6.14 6.14 0 0 1 5.875-4.359m6.777 9.693q-1.158.465-2.356.765l-.549.129l.362.77a.25.25 0 0 0 .117.119l.053.018l.056.007h1.787a.25.25 0 0 0 .248-.28l-.017-.065l-.478-1.156h-.043l.411-.148zm-13.552 0l.39.152l.388.141l-.482 1.166a.25.25 0 0 0 .232.345h1.804l.057-.007a.25.25 0 0 0 .17-.137l.359-.763l.044.01a18 18 0 0 1-2.962-.906m-.202-1.694l.151-.5l-.507.002l.025.052q.13.25.33.446M17.37 12l.756 2.498l2.12.001a.25.25 0 0 0 .243-.192l.007-.058v-.999a1.25 1.25 0 0 0-1.122-1.243l-.128-.006z"),
    "balloon" to listOf("M5 9a7 7 0 0 1 14 0c0 2.025-.67 4.236-1.85 5.956c-1.042 1.52-2.543 2.731-4.4 2.992v.302c0 .414.336.75.75.75h3.25A2.25 2.25 0 0 1 19 21.25v1a.75.75 0 0 1-1.5 0v-1a.75.75 0 0 0-.75-.75H13.5a2.25 2.25 0 0 1-2.25-2.25v-.302c-1.857-.261-3.358-1.473-4.4-2.992C5.67 13.236 5 11.025 5 9m7.92-3.894a.75.75 0 0 0-.344 1.46a2.5 2.5 0 0 1 1.856 1.853a.75.75 0 1 0 1.46-.347a4 4 0 0 0-2.972-2.966"),
    "bed" to listOf("M19.25 11a2.75 2.75 0 0 1 2.745 2.582l.005.168v6.5a.75.75 0 0 1-1.493.102l-.007-.102V18h-17v2.25a.75.75 0 0 1-.648.743L2.75 21a.75.75 0 0 1-.743-.648L2 20.25v-6.5a2.75 2.75 0 0 1 2.582-2.745L4.75 11zM6.75 4h10.5a2.75 2.75 0 0 1 2.745 2.582L20 6.75V10h-3l-.007-.117a1 1 0 0 0-.876-.876L16 9h-2a1 1 0 0 0-.993.883L13 10h-2l-.007-.117a1 1 0 0 0-.876-.876L10 9H8a1 1 0 0 0-.993.883L7 10H4V6.75a2.75 2.75 0 0 1 2.582-2.745z"),
    "book" to listOf("M6.5 2A2.5 2.5 0 0 0 4 4.5v15A2.5 2.5 0 0 0 6.5 22h13.25a.75.75 0 0 0 0-1.5H6.5a1 1 0 0 1-1-1h14.25a.75.75 0 0 0 .75-.75V4.5A2.5 2.5 0 0 0 18 2zM8 5h8a1 1 0 0 1 1 1v1a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1"),
    "box" to listOf("M13.409 2.513a3.75 3.75 0 0 0-2.818 0l-2.19.888l9.592 3.73l3.374-1.303a1.8 1.8 0 0 0-.46-.275zM22 7.191l-9.25 3.574v10.923q.336-.068.659-.199l7.498-3.04A1.75 1.75 0 0 0 22 16.827zM11.25 21.688V10.765L2 7.191v9.637a1.75 1.75 0 0 0 1.093 1.621l7.498 3.04q.323.13.659.2M2.633 5.828L12 9.447l3.917-1.514l-9.543-3.71l-3.281 1.33q-.256.104-.46.275"),
    "brain" to listOf("M9.5 2c.645 0 1.245.188 1.75.512v18.733A3.74 3.74 0 0 1 8.994 22c-1.726 0-3.195-1.187-3.627-2.8A4 4 0 0 1 2 15.25V15c0-1.562.896-2.914 2.201-3.572a3.876 3.876 0 0 1 2.081-6.633A3.25 3.25 0 0 1 9.5 2m5 0a3.25 3.25 0 0 1 3.218 2.795a3.876 3.876 0 0 1 2.08 6.633A4 4 0 0 1 22 15v.25a4 4 0 0 1-3.367 3.95c-.431 1.613-1.901 2.8-3.627 2.8a3.74 3.74 0 0 1-2.256-.755V2.512A3.23 3.23 0 0 1 14.5 2"),
    "bug" to listOf("M14.25 2.002a.75.75 0 0 1 .743.648l.007.102v.752a3 3 0 0 1-.53 1.704a3.75 3.75 0 0 1 2.521 3.29h.256a2.25 2.25 0 0 0 2.24-2.259l-.006-1.485a.75.75 0 0 1 1.5-.007l.007 1.486a3.75 3.75 0 0 1-3.536 3.76l-.214.006L17 9.998V11.5h4.253a.75.75 0 0 1 .743.649l.007.102a.75.75 0 0 1-.648.743l-.102.007H17V15h.238l.214.007a3.75 3.75 0 0 1 3.531 3.56l.005.2l-.007 1.485a.75.75 0 0 1-1.493.095l-.007-.102l.007-1.485a2.25 2.25 0 0 0-2.087-2.254l-.154-.005h-.476a5.002 5.002 0 0 1-9.542 0H6.74A2.25 2.25 0 0 0 4.5 18.76l.005 1.485a.75.75 0 1 1-1.5.007L3 18.766a3.75 3.75 0 0 1 3.535-3.76l.215-.005L7 15v-2H2.75a.75.75 0 0 1-.743-.648L2 12.251a.75.75 0 0 1 .648-.744l.102-.006L7 11.5V9.998h-.25l-.215-.005a3.75 3.75 0 0 1-3.53-3.56L3 6.232l.006-1.486A.75.75 0 0 1 4.5 4.652l.006.102L4.5 6.239a2.25 2.25 0 0 0 2.087 2.254l.154.006h.268A3.75 3.75 0 0 1 9.53 5.206a2.97 2.97 0 0 1-.524-1.494L9 3.504v-.752a.75.75 0 0 1 1.493-.102l.007.102v.752a1.5 1.5 0 0 0 2.993.145l.007-.145v-.752a.75.75 0 0 1 .75-.75"),
    "building" to listOf("M4 4.25A2.25 2.25 0 0 1 6.25 2h8a2.25 2.25 0 0 1 2.25 2.25V9.5h1.25A2.25 2.25 0 0 1 20 11.75v9.5a.75.75 0 0 1-.75.75H16.5v-3.75c0-.69-.56-1.25-1.25-1.25h-6.5c-.69 0-1.25.56-1.25 1.25V22H4.75a.75.75 0 0 1-.75-.75zM15 18.5V22h-2.25v-3.5zm-3.75 0V22H9v-3.5zM7.5 6.5a1 1 0 1 0 2 0a1 1 0 0 0-2 0m1 6a1 1 0 1 0 0 2a1 1 0 0 0 0-2m0-3.5a1 1 0 1 0 0 2a1 1 0 0 0 0-2M12 5.5a1 1 0 1 0 0 2a1 1 0 0 0 0-2m0 7a1 1 0 1 0 0 2a1 1 0 0 0 0-2m3.5 0a1 1 0 1 0 0 2a1 1 0 0 0 0-2M12 9a1 1 0 1 0 0 2a1 1 0 0 0 0-2"),
    "building-bank" to listOf("M10.968 2.325a1.75 1.75 0 0 1 2.064 0l7.421 5.416c.977.712.474 2.257-.734 2.26H4.28c-1.208-.003-1.71-1.548-.734-2.26zM13 6.25a1 1 0 1 0-2 0a1 1 0 0 0 2 0M11.25 16h-2v-5h2zm3.5 0h-2v-5h2zm3.75 0h-2.25v-5h2.25zm.25 1H5.25A2.25 2.25 0 0 0 3 19.25v.5c0 .415.336.75.75.75h16.5a.75.75 0 0 0 .75-.75v-.5A2.25 2.25 0 0 0 18.75 17m-11-1H5.5v-5h2.25z"),
    "calendar" to listOf("M21 8.5v9.25A3.25 3.25 0 0 1 17.75 21H6.25A3.25 3.25 0 0 1 3 17.75V8.5zM7.25 15a1.25 1.25 0 1 0 0 2.5a1.25 1.25 0 0 0 0-2.5M12 15a1.25 1.25 0 1 0 0 2.5a1.25 1.25 0 0 0 0-2.5m-4.75-4.5a1.25 1.25 0 1 0 0 2.5a1.25 1.25 0 0 0 0-2.5m4.75 0a1.25 1.25 0 1 0 0 2.5a1.25 1.25 0 0 0 0-2.5m4.75 0a1.25 1.25 0 1 0 0 2.5a1.25 1.25 0 0 0 0-2.5m1-7.5A3.25 3.25 0 0 1 21 6.25V7H3v-.75A3.25 3.25 0 0 1 6.25 3z"),
    "call" to listOf("m7.772 2.439l1.077-.344c1.008-.322 2.086.199 2.518 1.217l.86 2.028c.375.883.167 1.922-.514 2.568L9.82 9.706q.175 1.614 1.084 3.177a8.7 8.7 0 0 0 2.271 2.595l2.276-.76c.862-.287 1.801.044 2.33.821l1.232 1.81c.616.904.505 2.15-.258 2.916l-.818.821c-.814.817-1.976 1.114-3.052.778q-3.808-1.188-7.003-7.053q-3.199-5.875-2.258-9.968c.264-1.148 1.082-2.063 2.15-2.404"),
    "camera" to listOf("M13.925 2.504a2.25 2.25 0 0 1 1.94 1.11l.814 1.387h2.071A3.25 3.25 0 0 1 22 8.25v9.5A3.25 3.25 0 0 1 18.75 21H5.25A3.25 3.25 0 0 1 2 17.75v-9.5A3.25 3.25 0 0 1 5.25 5h2.08l.875-1.424a2.25 2.25 0 0 1 1.917-1.073zM12 8a4.5 4.5 0 1 0 0 9a4.5 4.5 0 0 0 0-9m0 1.5a3 3 0 1 1 0 6a3 3 0 0 1 0-6"),
    "cart" to listOf("M2.5 4.25a.75.75 0 0 1 .75-.75h.558c.95 0 1.52.639 1.845 1.233c.217.396.374.855.497 1.271L6.25 6h12.498c.83 0 1.43.794 1.202 1.593l-1.828 6.409a2.75 2.75 0 0 1-2.644 1.996H9.53a2.75 2.75 0 0 1-2.652-2.022l-.76-2.772l-1.26-4.248l-.001-.008c-.156-.567-.302-1.098-.52-1.494C4.128 5.069 3.96 5 3.809 5H3.25a.75.75 0 0 1-.75-.75M9 21a2 2 0 1 0 0-4a2 2 0 0 0 0 4m7 0a2 2 0 1 0 0-4a2 2 0 0 0 0 4"),
    "chat" to listOf("M12 2c5.523 0 10 4.477 10 10s-4.477 10-10 10a9.96 9.96 0 0 1-4.644-1.142l-4.29 1.117a.85.85 0 0 1-1.037-1.036l1.116-4.289A9.96 9.96 0 0 1 2 12C2 6.477 6.477 2 12 2m1.252 11H8.75l-.102.007a.75.75 0 0 0 0 1.486l.102.007h4.502l.101-.007a.75.75 0 0 0 0-1.486zm1.998-3.5h-6.5l-.102.007a.75.75 0 0 0 0 1.486L8.75 11h6.5l.102-.007a.75.75 0 0 0 0-1.486z"),
    "chess" to listOf("M7.5 6a3.5 3.5 0 0 1 2.448 6h.552a1.5 1.5 0 0 1 0 3h-.37c.38 1.791 1.498 2.996 2.138 3.558c.417.366.732.917.732 1.552A1.89 1.89 0 0 1 11.11 22H3.89A1.89 1.89 0 0 1 2 20.11c0-.635.315-1.186.732-1.552c.64-.562 1.758-1.767 2.137-3.558H4.5a1.5 1.5 0 0 1 0-3h.552A3.5 3.5 0 0 1 7.5 6M13 2a1 1 0 0 1 1 1v1.25a.75.75 0 0 0 1.5 0V3a1 1 0 1 1 2 0v1.25a.75.75 0 0 0 1.5 0V3a1 1 0 0 1 1-1h.25a.75.75 0 0 1 .75.75V7a2 2 0 0 1-2 2h-.22c.26 5.454 2.163 8.726 2.826 9.712c.236.35.394.78.394 1.247c0 1.127-.914 2.04-2.041 2.041h-6.666c.44-.507.707-1.166.707-1.89c0-.973-.48-1.783-1.073-2.303a6 6 0 0 1-.647-.665c.797-1.651 1.76-4.377 1.94-8.142H14a2 2 0 0 1-2-2V2.75a.75.75 0 0 1 .75-.75z"),
    "city" to listOf("M12.75 2.746a.75.75 0 0 0-1.5 0V4h-2A1.75 1.75 0 0 0 7.5 5.75v2.155c1.52-.138 3 1.036 3 2.743V21.25q0 .04-.002.078V22h3v-1.25h.002v-7.5a2.75 2.75 0 0 1 2.75-2.75h.25V5.75A1.75 1.75 0 0 0 14.75 4h-2zM14.498 22h4.252a1.75 1.75 0 0 0 1.75-1.75v-7a1.75 1.75 0 0 0-1.75-1.75h-2.5a1.75 1.75 0 0 0-1.75 1.75v7.5h-.002zM9.5 20.75h-.002V22H5.25a1.75 1.75 0 0 1-1.75-1.75v-7.96c0-.59.297-1.14.79-1.463l2.5-1.641c1.163-.765 2.71.07 2.71 1.462z"),
    "clock" to listOf("M15.25 13.5h-4a.75.75 0 0 1-.75-.75v-6a.75.75 0 0 1 1.5 0V12h3.25a.75.75 0 0 1 0 1.5M12 2C6.478 2 2 6.478 2 12s4.478 10 10 10s10-4.478 10-10S17.522 2 12 2"),
    "clock-alarm" to listOf("M9.103 3.476a4 4 0 1 0-5.627 5.627A9 9 0 0 0 3 12c0 2.215.8 4.244 2.128 5.812L3.22 19.72a.75.75 0 1 0 1.06 1.06l1.908-1.908A8.96 8.96 0 0 0 12 21c2.215 0 4.244-.8 5.812-2.128l1.908 1.908a.75.75 0 1 0 1.06-1.06l-1.908-1.908A8.96 8.96 0 0 0 21 12a9 9 0 0 0-.476-2.897a4 4 0 1 0-5.627-5.627A9 9 0 0 0 12 3a9 9 0 0 0-2.897.476M6 3.5a2.5 2.5 0 0 1 1.648.62A9.04 9.04 0 0 0 4.12 7.648A2.5 2.5 0 0 1 6 3.5m10.352.62a2.5 2.5 0 0 1 3.528 3.528a9.04 9.04 0 0 0-3.528-3.528M11.25 7a.75.75 0 0 1 .75.75V12h2.75a.75.75 0 0 1 0 1.5h-3.5a.75.75 0 0 1-.75-.75v-5a.75.75 0 0 1 .75-.75"),
    "cloud" to listOf("M6.08 9.02a6.001 6.001 0 0 1 11.84 0A4.5 4.5 0 0 1 17.5 18h-11a4.5 4.5 0 0 1-.42-8.98"),
    "compass-northwest" to listOf("M12 2c5.523 0 10 4.477 10 10s-4.477 10-10 10S2 17.523 2 12S6.477 2 12 2M8.562 7.435a.875.875 0 0 0-1.13 1.128l1.507 3.964a4.38 4.38 0 0 0 2.536 2.537l3.963 1.505a.875.875 0 0 0 1.128-1.129l-1.505-3.963a4.38 4.38 0 0 0-2.536-2.536z"),
    "crown" to listOf("M14 5c0 .53-.206 1.012-.543 1.37l2.624 3.28a.25.25 0 0 0 .307.068l2.65-1.326A2.004 2.004 0 0 1 21 6a2 2 0 0 1 .444 3.95l-1.804 9.623A1.75 1.75 0 0 1 17.92 21H6.08a1.75 1.75 0 0 1-1.72-1.427L2.556 9.95a2 2 0 1 1 2.406-1.559l2.65 1.326a.25.25 0 0 0 .307-.068l2.624-3.28A2 2 0 1 1 14 5m-2 12a2 2 0 1 0 0-4a2 2 0 0 0 0 4"),
    "diamond" to listOf("M9.713 1.962a3.25 3.25 0 0 1 4.596 0l7.75 7.75a3.25 3.25 0 0 1 0 4.597l-7.75 7.75a3.25 3.25 0 0 1-4.596 0l-7.75-7.75a3.25 3.25 0 0 1 0-4.597z"),
    "door" to listOf("M17.75 2A2.25 2.25 0 0 1 20 4.25v15.5A2.25 2.25 0 0 1 17.75 22H6.25A2.25 2.25 0 0 1 4 19.75V4.25A2.25 2.25 0 0 1 6.25 2zM8.5 10.25a1.5 1.5 0 1 0 0 3a1.5 1.5 0 0 0 0-3"),
    "drink-beer" to listOf("M7.25 2A3.25 3.25 0 0 0 4 5.25v14.5A2.25 2.25 0 0 0 6.25 22h9a2.25 2.25 0 0 0 2.25-2.25V18h1.25A3.25 3.25 0 0 0 22 14.75v-5.5A3.25 3.25 0 0 0 18.75 6H17.5v-.75A3.25 3.25 0 0 0 14.25 2zm11.5 14.5H17.5v-9h1.25c.966 0 1.75.784 1.75 1.75v5.5a1.75 1.75 0 0 1-1.75 1.75M16 6H5.5v-.75c0-.966.784-1.75 1.75-1.75h7c.966 0 1.75.784 1.75 1.75zm-7.5 4v7A.75.75 0 0 1 7 17v-7a.75.75 0 0 1 1.5 0m3 0v7a.75.75 0 0 1-1.5 0v-7a.75.75 0 0 1 1.5 0m3 0v7a.75.75 0 0 1-1.5 0v-7a.75.75 0 0 1 1.5 0"),
    "drink-coffee" to listOf("M5.5 2.75a.75.75 0 0 0-1.5 0c0 1.27.928 1.917 1.506 2.32l.064.044c.68.476.93.705.93 1.136a.75.75 0 0 0 1.5 0c0-1.27-.928-1.917-1.506-2.32l-.064-.044C5.75 3.41 5.5 3.18 5.5 2.75M4.821 8A1.82 1.82 0 0 0 3 9.821V14a8 8 0 0 0 15.419 3h1.331a3.25 3.25 0 0 0 0-6.5H19v-.679A1.82 1.82 0 0 0 17.179 8zm14.929 7.5h-.89A8 8 0 0 0 19 14v-2h.75a1.75 1.75 0 1 1 0 3.5M8.75 2a.75.75 0 0 1 .75.75c0 .431.25.66.93 1.136l.064.044C11.072 4.333 12 4.98 12 6.25a.75.75 0 0 1-1.5 0c0-.431-.25-.66-.93-1.136l-.064-.044C8.928 4.667 8 4.02 8 2.75A.75.75 0 0 1 8.75 2m4.75.75a.75.75 0 0 0-1.5 0c0 1.27.928 1.917 1.506 2.32l.064.044c.68.476.93.705.93 1.136a.75.75 0 0 0 1.5 0c0-1.27-.928-1.917-1.506-2.32l-.064-.044c-.68-.476-.93-.705-.93-1.136"),
    "drink-wine" to listOf("M6.75 2a.75.75 0 0 0-.75.75v7a5.75 5.75 0 0 0 5 5.701v5.057L8.753 20.5a.75.75 0 0 0-.006 1.5l3 .011h.005l3.5-.011a.75.75 0 0 0-.004-1.5l-2.748.009v-5.053A6.25 6.25 0 0 0 18 9.25v-6.5a.75.75 0 0 0-.75-.75zm.75 5V3.5h9V7zm8.183 2.707a3.73 3.73 0 0 1-1.159 2.066a3.75 3.75 0 0 1-1.754.898a.5.5 0 0 1-.205-.979a2.74 2.74 0 0 0 1.286-.658a2.76 2.76 0 0 0 .85-1.515a.5.5 0 0 1 .982.188"),
    "drop" to listOf("M11.47 2.22a.75.75 0 0 1 1.06 0c.403.403 1.999 2.127 3.499 4.362C17.509 8.785 19 11.635 19 14.25c0 2.524-.746 4.479-2.044 5.806C15.659 21.38 13.889 22 12 22s-3.659-.619-4.956-1.944C5.746 18.729 5 16.774 5 14.25c0-2.615 1.492-5.465 2.971-7.668c1.5-2.235 3.096-3.96 3.499-4.362"),
    "earth" to listOf("m10.946 2.047l.005.007Q11.469 2 12 2c5.522 0 10 4.477 10 10s-4.478 10-10 10a9.98 9.98 0 0 1-7.896-3.862h-.003v-.003A9.96 9.96 0 0 1 2 12c0-5.162 3.911-9.41 8.932-9.944zM12 3.5l-.16.001c.123.245.255.533.374.85c.347.923.666 2.282.1 3.487c-.522 1.113-1.424 1.4-2.09 1.573l-.084.021c-.657.17-.91.235-1.093.514c-.17.257-.144.582.061 1.25l.046.148c.082.258.18.57.23.863c.064.364.082.827-.152 1.275a2.2 2.2 0 0 1-.9.945c-.341.185-.694.256-.958.302l-.093.017c-.515.09-.761.134-1 .39c-.187.2-.307.553-.377 1.079c-.029.214-.046.427-.064.646l-.01.117c-.02.242-.044.521-.099.76v.002a8.48 8.48 0 0 0 6.27 2.76c1.576 0 3.053-.43 4.319-1.178a5 5 0 0 1-.31-.35c-.34-.428-.786-1.164-.631-2.033c.074-.418.298-.768.515-1.036a7 7 0 0 1 .72-.74l.158-.146c.179-.163.33-.301.46-.437c.172-.18.21-.262.212-.267c.068-.224-.015-.384-.106-.454a.3.3 0 0 0-.19-.061c-.084 0-.22.024-.401.14a.91.91 0 0 1-.836.085a1.02 1.02 0 0 1-.486-.432c-.144-.237-.225-.546-.278-.772c-.04-.174-.08-.372-.115-.553l-.04-.206a4 4 0 0 0-.134-.54l-.02-.037l-.064-.105a6 6 0 0 0-.227-.317l-.11-.143a13 13 0 0 1-.516-.712c-.196-.298-.417-.688-.487-1.104a1.46 1.46 0 0 1 .055-.734c.094-.264.265-.482.487-.649c.483-.362 1.193-1.172 1.823-1.959c.288-.359.544-.695.736-.95A8.46 8.46 0 0 0 12 3.5"),
    "earth-leaf" to listOf("m10.945 2.047l.005.007Q11.468 2 12 2c5.439 0 9.864 4.342 9.997 9.75c-1.166-.242-2.848-.393-5.228-.077a6.4 6.4 0 0 0-1.756.494l-.021-.107a4 4 0 0 0-.135-.54l-.019-.037l-.064-.105a6 6 0 0 0-.227-.317l-.11-.143c-.16-.212-.353-.463-.516-.712c-.196-.298-.417-.688-.487-1.104a1.46 1.46 0 0 1 .055-.734c.093-.264.264-.482.486-.649c.484-.362 1.194-1.172 1.824-1.959c.287-.359.544-.695.736-.95A8.46 8.46 0 0 0 11.84 3.5c.122.245.254.533.373.85c.347.923.666 2.282.1 3.487c-.522 1.113-1.424 1.4-2.09 1.573l-.085.021c-.656.17-.908.235-1.092.514c-.17.257-.144.582.061 1.25l.046.148c.081.258.18.57.23.863c.064.364.081.827-.152 1.275a2.2 2.2 0 0 1-.9.945c-.341.185-.694.256-.958.302l-.093.017c-.515.09-.761.134-1 .39c-.187.2-.307.553-.378 1.079c-.028.214-.045.427-.063.646l-.01.117c-.02.242-.044.521-.099.76v.002a8.48 8.48 0 0 0 5.63 2.736c-.175.503-.29 1-.338 1.477a10 10 0 0 1-6.918-3.815h-.003v-.003A9.96 9.96 0 0 1 2 12c0-5.162 3.911-9.41 8.932-9.944zm1.06 20.159c.06-.966.495-2.142 1.233-3.252a8 8 0 0 1 .886-1.217a8.9 8.9 0 0 1 4.496-2.751a.5.5 0 0 0-.243-.97a9.9 9.9 0 0 0-5.004 3.061a9 9 0 0 0-.727.943a3.6 3.6 0 0 1-.148-1.02c0-.916.467-1.913 1.207-2.702a5.33 5.33 0 0 1 3.195-1.634c2.8-.37 4.538-.06 5.563.227a.75.75 0 0 1 .211 1.347c-.057.038-.149.13-.26.34a5 5 0 0 0-.32.825c-.087.285-.17.592-.26.926l-.058.212c-.111.41-.234.85-.382 1.286c-.292.862-.704 1.781-1.397 2.488c-.719.733-1.695 1.19-2.999 1.19c-1.329 0-2.257-.539-2.85-1.159c-.404.74-.614 1.437-.646 1.951a.75.75 0 1 1-1.497-.091"),
    "eye" to listOf("M12 9.005a4 4 0 1 1 0 8a4 4 0 0 1 0-8M12 5.5c4.613 0 8.596 3.15 9.701 7.564a.75.75 0 1 1-1.455.365a8.504 8.504 0 0 0-16.493.004a.75.75 0 0 1-1.456-.363A10 10 0 0 1 12 5.5"),
    "eye-off" to listOf("M2.22 2.22a.75.75 0 0 0-.073.976l.073.084l4.034 4.035a10 10 0 0 0-3.955 5.75a.75.75 0 0 0 1.455.364a8.5 8.5 0 0 1 3.58-5.034l1.81 1.81A4 4 0 0 0 14.8 15.86l5.919 5.92a.75.75 0 0 0 1.133-.977l-.073-.084l-6.113-6.114l.001-.002l-6.95-6.946l.002-.002l-1.133-1.13L3.28 2.22a.75.75 0 0 0-1.06 0M12 5.5c-1 0-1.97.148-2.889.425l1.237 1.236a8.503 8.503 0 0 1 9.899 6.272a.75.75 0 0 0 1.455-.363A10 10 0 0 0 12 5.5m.195 3.51l3.801 3.8a4.003 4.003 0 0 0-3.801-3.8"),
    "fingerprint" to listOf("M14.976 11.975c.596.607.93 1.332 1.168 2.324l.115.53l.096.509c.124.667.198.972.308 1.215q.425.955 1.535 1.97c.407.37.435.998.061 1.402a1.005 1.005 0 0 1-1.412.061c-.931-.847-1.605-1.719-2.01-2.623c-.158-.35-.252-.677-.362-1.216l-.189-.99l-.035-.167c-.171-.802-.378-1.293-.707-1.627c-.598-.61-2.052-.44-2.406.117c-.521.818-.658 2.241-.232 3.685q.51 1.727 1.356 3.4a.99.99 0 0 1-.446 1.333a1.003 1.003 0 0 1-1.342-.442a22.3 22.3 0 0 1-1.487-3.731c-.58-1.964-.387-3.976.46-5.306c1.04-1.63 4.02-1.979 5.529-.444M12.473 14.1a1 1 0 0 1 1.033.966a7.7 7.7 0 0 0 1.398 4.168l.19.259l.3.39a1 1 0 0 1-1.502 1.314l-.082-.095l-.3-.39a9.68 9.68 0 0 1-2.003-5.58a1 1 0 0 1 .966-1.032m-3.9-4.912c2.201-1.63 5.076-1.541 7.017-.294c.961.618 1.693 1.343 2.183 2.178a1 1 0 0 1-1.726 1.011c-.32-.547-.829-1.05-1.539-1.506c-1.28-.823-3.256-.884-4.745.219c-1.559 1.154-2.22 3.146-2.022 5.257q.167 1.792 1.087 3.635a1 1 0 0 1-1.788.895q-1.086-2.169-1.29-4.343c-.258-2.75.631-5.429 2.823-7.052m10.574 5.16c.029.56.165 1.01.4 1.367c.222.337.399.496.488.523a1 1 0 1 1-.579 1.915c-.611-.186-1.123-.646-1.579-1.337c-.441-.67-.681-1.464-.728-2.366a1 1 0 1 1 1.998-.103m-8.682-8.395a1 1 0 0 1-.501 1.322c-1.794.808-3.108 1.953-3.97 3.446c-1.082 1.874-1.376 4.074-1.133 5.923a1 1 0 1 1-1.983.26c-.295-2.251.055-4.882 1.384-7.183c1.079-1.868 2.716-3.295 4.88-4.27a1 1 0 0 1 1.323.502m2.464-1.032c1.895.039 3.77.905 5.62 2.55c1.869 1.663 2.995 3.923 3.375 6.733a1 1 0 1 1-1.982.268c-.319-2.354-1.226-4.175-2.723-5.507c-1.518-1.35-2.96-2.016-4.331-2.044a1 1 0 1 1 .04-2m-7.318.23a1 1 0 0 1-.082 1.412q-.39.348-.822.834A7.2 7.2 0 0 0 3.89 8.57a1 1 0 1 1-1.732-1a9 9 0 0 1 1.052-1.5q.506-.57.989-1a1 1 0 0 1 1.412.081m6.885-3.134c2.242.105 4.322.595 5.865 1.787a1 1 0 1 1-1.223 1.582c-1.202-.928-2.887-1.285-4.735-1.371c-1.856-.087-3.365.242-4.551.97a1 1 0 0 1-1.047-1.704c1.552-.953 3.457-1.369 5.692-1.264"),
    "fire" to listOf("m6.156 9.323l-.002.002l-.004.003l-.01.008a2 2 0 0 0-.126.104a5 5 0 0 0-.302.291c-.24.253-.548.629-.837 1.132c-.582 1.015-1.071 2.528-.796 4.551c.271 1.997 1.11 3.666 2.528 4.83C8.021 21.404 9.935 22 12.25 22c2.387 0 4.293-.895 5.554-2.43c1.25-1.521 1.808-3.596 1.675-5.864c-.128-2.176-1.313-3.827-2.36-5.285l-.299-.417c-1.142-1.612-2.043-3.097-1.824-5.175A.75.75 0 0 0 14.25 2c-.382 0-.82.118-1.242.296a6.5 6.5 0 0 0-1.373.8c-.925.698-1.85 1.75-2.343 3.156C8.8 7.654 9.05 8.99 9.41 9.963c.237.639-.02 1.27-.407 1.454a.706.706 0 0 1-.927-.31L7.27 9.576a.75.75 0 0 0-1.113-.252"),
    "flash" to listOf("M7.425 2.83A1.25 1.25 0 0 1 8.603 2h6.453a1.25 1.25 0 0 1 1.186 1.645L14.79 8h3.96c1.103 0 1.665 1.327.897 2.12L8.586 21.536c-1.054 1.088-2.872.106-2.541-1.372l1.27-5.668l-1.57-.006a1.75 1.75 0 0 1-1.641-2.337z"),
    "flashlight" to listOf("M16.75 1.25a.75.75 0 0 1 .75.75v1A.75.75 0 0 1 16 3V2a.75.75 0 0 1 .75-.75m3.72 1.22a.75.75 0 0 1 1.06 1.06l-2 2a.75.75 0 0 1-1.06-1.06zM8.25 6.31v2.88l6.56 6.56h2.879zM19.06 15l1.41-1.409a2.25 2.25 0 0 0 0-3.182L13.59 3.53a2.25 2.25 0 0 0-3.181 0l-1.41 1.41zM13 16.06L7.94 11l-4.91 4.909a2.25 2.25 0 0 0 0 3.182l1.88 1.879a2.25 2.25 0 0 0 3.182 0zm-3.47-1.59a.75.75 0 0 1 0 1.06l-1.5 1.5a.75.75 0 1 1-1.06-1.06l1.5-1.5a.75.75 0 0 1 1.06 0M22 8h-1a.75.75 0 0 1 0-1.5h1A.75.75 0 0 1 22 8"),
    "food" to listOf("M3.743 2.816A.88.88 0 0 1 5.5 2.88v4.494a.625.625 0 1 0 1.25 0V2.75a.75.75 0 0 1 1.5 0v4.624a.625.625 0 1 0 1.25 0V2.88a.88.88 0 0 1 1.757-.064C11.3 3.428 11.5 6.37 11.5 8c0 1.35-.67 2.544-1.692 3.267c-.216.153-.268.315-.263.397c.123 1.878.455 7.018.455 7.833a2.5 2.5 0 0 1-5 0c0-.816.332-5.955.455-7.833c.005-.082-.047-.244-.263-.397A4 4 0 0 1 3.5 8c0-1.63.2-4.572.243-5.184M13 7.75A5.75 5.75 0 0 1 18.75 2a.75.75 0 0 1 .75.75v8.5c0 .318.106 1.895.225 3.642l.005.083c.13 1.908.27 3.983.27 4.522a2.5 2.5 0 0 1-5 0c0-.514.128-2.611.252-4.534c.062-.971.125-1.912.172-2.61l.023-.353h-.697A1.75 1.75 0 0 1 13 10.25z"),
    "food-apple" to listOf("M5.471 3.42A5.18 5.18 0 0 0 6.89 7.301a5.12 5.12 0 0 0-3.66 4.216a10.46 10.46 0 0 0 1.37 6.797l.35.59l.043.063l1.416 1.906a3.462 3.462 0 0 0 5.275.336a.437.437 0 0 1 .63 0a3.462 3.462 0 0 0 5.275-.336l1.416-1.907l.042-.063l.351-.59a10.46 10.46 0 0 0 1.373-6.795a5.12 5.12 0 0 0-6.11-4.306l-1.901.394h-.003c.03-.78.152-1.62.391-2.338c.29-.868.692-1.39 1.14-1.576a.75.75 0 1 0-.578-1.385c-1.052.439-1.65 1.48-1.985 2.486l-.046.142a5.2 5.2 0 0 0-.943-1.29a5.18 5.18 0 0 0-3.98-1.51A1.367 1.367 0 0 0 5.47 3.418m2.926 7.815c-.347.069-.665.313-.864.778c-.203.474-.275 1.177-.056 2.054a.75.75 0 0 1-1.455.364c-.28-1.122-.227-2.17.132-3.009c.363-.847 1.045-1.478 1.949-1.658a.75.75 0 1 1 .294 1.47"),
    "food-cake" to listOf("M12 7c1.714 0 2-1.34 2-2.444C14 3.45 13.262 1.5 12 1.5s-2 1.951-2 3.056S10.286 7 12 7m-8.5 3.25A2.25 2.25 0 0 1 5.75 8h12.5a2.25 2.25 0 0 1 2.25 2.25v.875l-3.634 2.726a1.25 1.25 0 0 1-1.384.077l-2.04-1.2a2.75 2.75 0 0 0-2.884.06l-1.761 1.136a1.25 1.25 0 0 1-1.35.003L3.5 11.408zm0 2.938V18.5h-.75a.75.75 0 0 0 0 1.5h18.5a.75.75 0 0 0 0-1.5h-.75V13l-2.734 2.05a2.75 2.75 0 0 1-3.044.171l-2.04-1.2a1.25 1.25 0 0 0-1.311.027l-1.76 1.136a2.75 2.75 0 0 1-2.971.008z"),
    "food-fish" to listOf("M10.357 4.103c-1.001 1.001-1.58 2.335-1.912 3.673c-.333 1.344-.431 2.747-.43 3.95a.327.327 0 0 1-.322.323c-1.771.007-4.016.22-5.832 1.087c-.682.326-.967.998-.826 1.635c.133.596.615 1.085 1.267 1.244c.795.194 1.717.445 2.519.73c.401.142.76.288 1.052.434c.302.152.487.28.578.372c.091.09.22.275.371.577c.146.292.292.65.434 1.051c.284.801.534 1.723.728 2.517c.159.652.648 1.135 1.245 1.267c.637.142 1.309-.143 1.635-.825c.867-1.813 1.08-4.054 1.09-5.823c0-.174.147-.321.323-.321c1.202 0 2.606-.098 3.95-.431c1.34-.333 2.674-.912 3.676-1.914c1.12-1.12 1.668-2.609 1.917-4.056c.25-1.451.209-2.926.095-4.092a3.77 3.77 0 0 0-3.41-3.41c-1.166-.113-2.64-.154-4.092.095c-1.447.25-2.936.798-4.056 1.917M16 5a1 1 0 1 1 0 2a1 1 0 0 1 0-2"),
    "food-pizza" to listOf("M5.003 4.66c0-1.496 1.231-2.804 2.821-2.647A20.78 20.78 0 0 1 21.266 8.84c1.07 1.193.737 2.964-.479 3.845l-.423.307l-.363-.54l-.008-.011c-3.19-4.407-8.38-7.275-14.24-7.275h-.75zm13.768 8.65l.378.563l-3.947 2.865l-.202.15v2.102a1 1 0 0 1-2 0v-.06a.5.5 0 0 0-.996.06v1.501a1 1 0 0 1-1.995.1l-1.44 1.04c-1.489 1.074-3.57.011-3.569-1.826l.003-13.14h.75c5.354 0 10.096 2.617 13.018 6.645m-9.767-2.32a1 1 0 1 0 0-2a1 1 0 0 0 0 2m4 2.998a1 1 0 1 0 0-2a1 1 0 0 0 0 2m-4 2.998a1 1 0 1 0 0-2a1 1 0 0 0 0 2"),
    "games" to listOf("M14.998 5a7 7 0 0 1 .24 13.996l-.24.004H9.002a7 7 0 0 1-.24-13.996L9.001 5zm-.248 7.5a1.25 1.25 0 1 0 0 2.5a1.25 1.25 0 0 0 0-2.5M8 9a.75.75 0 0 0-.743.648l-.007.102v1.498h-1.5a.75.75 0 0 0-.102 1.494l.102.007l1.5-.001v1.502a.75.75 0 0 0 1.493.102l.007-.102v-1.502h1.5a.75.75 0 0 0 .102-1.492l-.102-.007l-1.5-.001V9.75A.75.75 0 0 0 8 9m8.75 0a1.25 1.25 0 1 0 0 2.5a1.25 1.25 0 0 0 0-2.5"),
    "gavel" to listOf("M10.729 2.712a2.25 2.25 0 0 1 3.41.267l.32.44l-6.473 6.474l-.38-.253a2.25 2.25 0 0 1-.342-3.463zm-1.47 8.03l2.562 1.707q.131.088.216.222l1.234 1.938l6.011-6.012l-2.15-1.563a.8.8 0 0 1-.165-.166l-1.614-2.22zm5.105 5.584l-.268-.42L20.51 9.49l.51.372a2.25 2.25 0 0 1 .268 3.41l-3.436 3.437a2.25 2.25 0 0 1-3.49-.383M9.34 12.299l-6.073 5.958a1.76 1.76 0 1 0 2.476 2.5l6.085-6.085l-.79-1.241zM14.75 19a.75.75 0 1 0 0 1.5h-2a.75.75 0 1 0 0 1.5h8.5a.75.75 0 0 0 0-1.5h-2a.75.75 0 0 0 0-1.5z"),
    "gift" to listOf("M11.25 13v9h-4A3.25 3.25 0 0 1 4 18.75V13zM20 13v5.75A3.25 3.25 0 0 1 16.75 22h-4v-9zM14.5 2a3.25 3.25 0 0 1 2.738 5.002L19.75 7c.69 0 1.25.466 1.25 1.042v2.916c0 .576-.56 1.042-1.25 1.042l-7-.001V7h-1.5v4.999l-7 .001C3.56 12 3 11.534 3 10.958V8.042C3 7.466 3.56 7 4.25 7l2.512.002A3.25 3.25 0 0 1 12 3.174A3.24 3.24 0 0 1 14.5 2m-5 1.5a1.75 1.75 0 0 0-.144 3.494L9.5 7h1.75V5.25l-.006-.144A1.75 1.75 0 0 0 9.5 3.5m5 0a1.75 1.75 0 0 0-1.75 1.75V7h1.75a1.75 1.75 0 1 0 0-3.5"),
    "glasses" to listOf("M7.909 5h.841a.75.75 0 0 1 .102 1.493L8.75 6.5h-.841a.75.75 0 0 0-.477.17l-.075.073l-2.074 2.256h3.466a2.25 2.25 0 0 1 2.237 2.005h2.027A2.25 2.25 0 0 1 15.25 9l3.477-.001l-2.083-2.258a.75.75 0 0 0-.448-.234l-.104-.007h-.842a.75.75 0 0 1-.102-1.493L15.25 5h.843a2.25 2.25 0 0 1 1.52.592l.133.132l3.642 3.947q.075.083.122.178c.306.384.489.871.489 1.4v3.497a3.25 3.25 0 0 1-3.25 3.25H16.25a3.25 3.25 0 0 1-3.25-3.25l-.001-2.242h-2.001v2.242a3.25 3.25 0 0 1-3.25 3.25H5.25A3.25 3.25 0 0 1 2 14.746V11.25c0-.562.206-1.076.546-1.47l.038-.055l.044-.052l3.624-3.945a2.25 2.25 0 0 1 1.469-.72zh.841z"),
    "globe" to listOf("M8.904 16.5h6.192C14.476 19.773 13.235 22 12 22c-1.197 0-2.4-2.094-3.038-5.204zh6.192zm-5.838.001h4.306c.364 2.082.983 3.854 1.792 5.093a10.03 10.03 0 0 1-5.952-4.814zm13.563 0h4.305a10.03 10.03 0 0 1-6.097 5.093c.755-1.158 1.344-2.778 1.715-4.681zh4.305zm.302-6.5h4.87a10.05 10.05 0 0 1-.257 5H16.84a29 29 0 0 0 .13-4.344zh4.87zM2.2 10h4.87a28 28 0 0 0 .033 4.42l.057.58H2.456a10.05 10.05 0 0 1-.258-5m6.377 0h6.849a26 26 0 0 1-.037 4.425l-.062.575H8.674a26 26 0 0 1-.132-4.512zh6.849zm6.368-7.424l-.108-.17A10.03 10.03 0 0 1 21.373 8.5h-4.59c-.316-2.416-.957-4.492-1.838-5.923l-.108-.17zm-5.902-.133l.122-.037c-.88 1.351-1.535 3.33-1.883 5.654l-.062.44H2.63a10.03 10.03 0 0 1 6.413-6.057l.122-.037zM12 2.002c1.319 0 2.646 2.542 3.214 6.183l.047.315H8.739C9.28 4.691 10.644 2.002 12 2.002"),
    "guitar" to listOf("m18.492 3.43l1.185-1.184a1 1 0 0 1 1.414 0l.707.707a1 1 0 0 1 0 1.414l-1.185 1.185zm-1.06 1.061l-3.821 3.82l-.16-.158a2.75 2.75 0 0 0-4.404.714l-.416.833a.61.61 0 0 1-.664.325l-.072-.015a4.71 4.71 0 0 0-4.69 1.792a6.03 6.03 0 0 0 .56 7.878l.599.598a6.03 6.03 0 0 0 7.878.56a4.71 4.71 0 0 0 1.792-4.69l-.015-.072a.61.61 0 0 1 .325-.663l.832-.416a2.75 2.75 0 0 0 .715-4.405l-.16-.159l3.821-3.82zm-7.993 10.07a1.5 1.5 0 1 1 2.122-2.122a1.5 1.5 0 0 1-2.122 2.121"),
    "hand-left" to listOf("M14 4.253a1 1 0 0 1 2 0v6.746a.5.5 0 0 0 1 0V6a1 1 0 0 1 2 0v8.755c0 2.179-1.168 4.508-1.914 5.788c-.556.954-1.58 1.458-2.623 1.458h-2.168a3.25 3.25 0 0 1-2.907-1.797l-.133-.266A11.3 11.3 0 0 0 7.693 17.6l-2.212-2.552l-2.191-1.704A.75.75 0 0 1 3 12.75c0-.485.26-.845.592-1.06c.296-.191.65-.273.962-.31c.636-.075 1.41.002 2.089.134A4.7 4.7 0 0 1 8 12.019V4.253a1 1 0 0 1 2 0V10.5a.5.5 0 0 0 1 0V3a1 1 0 0 1 2 0v7.5a.5.5 0 0 0 1 0z"),
    "hand-wave" to listOf("M7.94 2.66a1 1 0 1 0-1.88.68l2.25 6.233a.68.68 0 0 1-1.273.478L4.932 4.638a1 1 0 0 0-1.864.725l3.159 8.122c-1.702-.184-2.917.25-3.65.668a1.12 1.12 0 0 0-.565 1.136c.059.417.339.767.727.937c1.336.585 4.386 2.088 6.998 4.58c1.026.978 2.522 1.471 3.963 1.04l2.799-.838c.83-.249 1.524-.886 1.775-1.762c.3-1.047.726-2.82.726-4.496c0-1.15-.403-2.585-.77-3.67c-.728-2.145-1.542-4.265-2.285-6.407a1 1 0 0 0-1.89.655l.994 2.864a.701.701 0 0 1-1.323.466l-1.784-4.994a1 1 0 0 0-1.883.673l1.618 4.53a.703.703 0 0 1-1.323.475zm10.694-.337a.75.75 0 0 1 1.044-.189c.808.561 1.478 1.544 1.898 2.627c.424 1.094.63 2.384.413 3.619a.75.75 0 1 1-1.478-.26c.16-.912.013-1.923-.334-2.817c-.35-.906-.869-1.6-1.355-1.937a.75.75 0 0 1-.188-1.043m-.335 1.916A.75.75 0 0 0 17.2 5.262c.418.448.799.99.799 1.988a.75.75 0 0 0 1.5 0c0-1.5-.623-2.39-1.201-3.011"),
    "handshake" to listOf("M12.835 3.161a.8.8 0 0 0 .147-.148h2.562l.035-.001a5 5 0 0 1 .545 0h.038a3.8 3.8 0 0 1 1.646.369a5.23 5.23 0 0 1 2.34 1.822a5.2 5.2 0 0 1 .804 4.348l-3.281-3.237a.75.75 0 0 0-.527-.216h-4.775a.75.75 0 0 0-.423.152l-1.884 1.428a.97.97 0 0 1-1.358-.184a.95.95 0 0 1 .181-1.34zM7.899 14.235l-.014.013l-.974.968l-.013.012a.906.906 0 0 1-1.261-.012a.89.89 0 0 1 0-1.267l.974-.968a.906.906 0 0 1 1.275 0a.89.89 0 0 1 .013 1.254m-.291 1.698a.89.89 0 0 0 .013 1.254c.352.35.923.35 1.275 0l.974-.968a.892.892 0 0 0-.14-1.38a.906.906 0 0 0-1.122.1l-.013.014l-.974.967zM5.5 11.407a.89.89 0 0 1 0 1.267l-.974.968a.906.906 0 0 1-1.275 0a.89.89 0 0 1 0-1.267l.974-.968a.906.906 0 0 1 1.275 0m6.353 5.517a.89.89 0 0 1 0 1.267l-.974.968a.906.906 0 0 1-1.275 0a.89.89 0 0 1-.172-1.028l.001-.002a.9.9 0 0 1 .171-.237l.974-.968a.906.906 0 0 1 1.275 0M5.344 4.83a6.18 6.18 0 0 1 5.112-1.749L7.98 4.958a2.45 2.45 0 0 0-.466 3.448a2.473 2.473 0 0 0 3.454.467l1.684-1.275h4.185l3.507 3.46l.036.04l1.15 1.15a1.439 1.439 0 0 1-1.936 2.124l-.096-.096l-.06-.052l-1.093-1.092a.5.5 0 1 0-.707.707l1.15 1.15q.063.062.128.119l.044.044a1.019 1.019 0 1 1-1.441 1.441l-.17-.169a.5.5 0 0 0-.853.363a.5.5 0 0 0 .147.365l.223.223a.943.943 0 1 1-1.333 1.333h-.001l-.012-.013l-.21-.21a.497.497 0 0 0-.707 0a.5.5 0 0 0 0 .707l.218.219a.96.96 0 0 1-1.35 1.367l-1.431-1.36l.525-.522a1.884 1.884 0 0 0 0-2.677a1.9 1.9 0 0 0-1.429-.552a1.88 1.88 0 0 0-.556-1.42a1.9 1.9 0 0 0-1.428-.552a1.88 1.88 0 0 0-.556-1.419a1.91 1.91 0 0 0-1.844-.489a1.88 1.88 0 0 0-.541-1.085a1.914 1.914 0 0 0-2.514-.158A6.1 6.1 0 0 1 5.344 4.83"),
    "headphones" to listOf("M12 2c5.523 0 10 4.477 10 10v7a3 3 0 0 1-3 3h-3a1 1 0 0 1-1-1v-6a1 1 0 0 1 1-1h4.5v-2a8.5 8.5 0 0 0-17 0v2H8a1 1 0 0 1 1 1v6a1 1 0 0 1-1 1H5a3 3 0 0 1-3-3v-7C2 6.477 6.477 2 12 2"),
    "heart" to listOf("m12.82 5.58l-.82.822l-.824-.824a5.375 5.375 0 1 0-7.601 7.602l7.895 7.895a.75.75 0 0 0 1.06 0l7.902-7.897a5.376 5.376 0 0 0-.001-7.599a5.38 5.38 0 0 0-7.611 0"),
    "heart-broken" to listOf("m11.28 5.034l-.104-.104a5.375 5.375 0 1 0-7.601 7.601l7.895 7.896a.75.75 0 0 0 1.06 0l7.902-7.897a5.376 5.376 0 0 0-.001-7.6a5.38 5.38 0 0 0-7.611 0l-.789.791l-1.882 3.033l3.68 3.22a.5.5 0 0 1 .025.73l-2.5 2.5a.5.5 0 0 1-.708-.707l2.122-2.122l-3.597-3.148a.5.5 0 0 1-.096-.64z"),
    "heart-pulse" to listOf("m12.82 5.58l-.821.822l-.823-.823a5.375 5.375 0 0 0-8.922 5.438Q2.374 11 2.5 11h3.244l1.425-3a1.75 1.75 0 0 1 3.146-.033l1.958 3.916l1.558-2.158a1.75 1.75 0 0 1 2.736-.127L17.794 11H21.5q.126 0 .248.017A5.38 5.38 0 0 0 12.82 5.58m-1.35 15.496L4.894 14.5H6.85a1.75 1.75 0 0 0 1.58-1l.36-.756l1.645 3.289a1.75 1.75 0 0 0 2.984.242l1.962-2.718l.302.345c.332.38.812.598 1.317.598h2.11l-6.58 6.576a.75.75 0 0 1-1.06 0M8.742 8a.75.75 0 0 1 .679.415l2.696 5.392l2.525-3.496a.75.75 0 0 1 1.172-.055L17.34 12h3.91a.75.75 0 0 1 0 1.5H17a.75.75 0 0 1-.564-.256l-1.13-1.29l-2.698 3.735a.75.75 0 0 1-1.279-.104l-2.56-5.12l-1.234 2.606a.75.75 0 0 1-.678.429H2.75a.75.75 0 0 1 0-1.5h3.632l1.69-3.57a.75.75 0 0 1 .67-.43"),
    "home" to listOf("M13.45 2.533a2.25 2.25 0 0 0-2.9 0L3.8 8.228a2.25 2.25 0 0 0-.8 1.72v9.305c0 .966.784 1.75 1.75 1.75h3a1.75 1.75 0 0 0 1.75-1.75V15.25c0-.68.542-1.232 1.217-1.25h2.566a1.25 1.25 0 0 1 1.217 1.25v4.003c0 .966.784 1.75 1.75 1.75h3a1.75 1.75 0 0 0 1.75-1.75V9.947a2.25 2.25 0 0 0-.8-1.72z"),
    "hourglass" to listOf("M17.25 4.5H6.75a.25.25 0 0 0-.25.25v.6A3.24 3.24 0 0 0 7.92 8L10 9.48c.42.278.77.65 1.02 1.089a2.8 2.8 0 0 1 0 2.862c-.25.438-.6.811-1.02 1.089L7.92 16a3.24 3.24 0 0 0-1.42 2.65v.6a.25.25 0 0 0 .25.25h10.5a.25.25 0 0 0 .25-.25v-.6A3.24 3.24 0 0 0 16.08 16L14 14.52a3.2 3.2 0 0 1-1.02-1.089a2.8 2.8 0 0 1 0-2.862c.25-.438.6-.811 1.02-1.089L16.08 8a3.24 3.24 0 0 0 1.42-2.65v-.6a.25.25 0 0 0-.25-.25"),
    "key" to listOf("M8.95 8.6a6.554 6.554 0 0 1 6.55-6.55c3.596 0 6.55 2.819 6.55 6.45a6.554 6.554 0 0 1-6.55 6.55a6.2 6.2 0 0 1-1.552-.204A1.25 1.25 0 0 1 12.7 16.05h-1.75v1.75c0 .69-.56 1.25-1.25 1.25H7.95v1.25a1.75 1.75 0 0 1-1.75 1.75H3.7a1.75 1.75 0 0 1-1.75-1.75v-2.172c0-.73.29-1.429.806-1.944L8.99 9.948a.28.28 0 0 0 .07-.244A6.4 6.4 0 0 1 8.95 8.6m9.3-1.6a1.25 1.25 0 1 0-2.5 0a1.25 1.25 0 0 0 2.5 0"),
    "leaf" to listOf("M11.037 3.048a1.75 1.75 0 0 1 2.2.225l3.712 3.711a6.999 6.999 0 0 1-4.2 11.908v2.358a.75.75 0 0 1-1.5 0v-2.358A6.999 6.999 0 0 1 7.05 6.985l3.712-3.712a1.76 1.76 0 0 1 .275-.225zM12 11a.75.75 0 0 0-.75.75v5.63a5.532 5.532 0 0 0 1.5 0v-5.63A.75.75 0 0 0 12 11z"),
    "lightbulb" to listOf("m15.538 18.999l-.29 1.259a2.25 2.25 0 0 1-2.02 1.735l-.173.007h-2.111a2.25 2.25 0 0 1-2.147-1.577l-.046-.167l-.29-1.257zM12 2.001a7.25 7.25 0 0 1 7.25 7.25c0 2.137-.936 4.093-2.765 5.84a.25.25 0 0 0-.071.125l-.528 2.283H8.114l-.526-2.283a.25.25 0 0 0-.071-.124C5.687 13.344 4.75 11.387 4.75 9.25A7.25 7.25 0 0 1 12 2.001"),
    "location" to listOf("M5.843 4.57c3.4-3.401 8.913-3.401 12.314 0s3.4 8.912 0 12.313l-1.187 1.173a657 657 0 0 1-3.406 3.313a2.25 2.25 0 0 1-3.128 0l-3.491-3.397q-.658-.646-1.102-1.09a8.707 8.707 0 0 1 0-12.313M12 8a3 3 0 1 0 0 6a3 3 0 0 0 0-6"),
    "lock-closed" to listOf("M12 1a5 5 0 0 1 5 5v2.01a3.25 3.25 0 0 1 3 3.24v7.5A3.25 3.25 0 0 1 16.75 22h-9.5A3.25 3.25 0 0 1 4 18.75v-7.5a3.25 3.25 0 0 1 3-3.24V6a5 5 0 0 1 5-5m0 12.75a1.25 1.25 0 1 0 0 2.5a1.25 1.25 0 0 0 0-2.5M12 2.5A3.5 3.5 0 0 0 8.5 6v2h7V6A3.5 3.5 0 0 0 12 2.5"),
    "lock-open" to listOf("M18.75 1a4.75 4.75 0 0 1 4.75 4.75v.5a.75.75 0 0 1-1.5 0v-.5a3.25 3.25 0 0 0-6.5 0V8h1.25A3.25 3.25 0 0 1 20 11.25v7.5A3.25 3.25 0 0 1 16.75 22h-9.5A3.25 3.25 0 0 1 4 18.75v-7.5A3.25 3.25 0 0 1 7.25 8H14V5.75A4.75 4.75 0 0 1 18.75 1M12 13.75a1.25 1.25 0 1 0 0 2.5a1.25 1.25 0 0 0 0-2.5"),
    "mail" to listOf("M22 8.608v8.142a3.25 3.25 0 0 1-3.066 3.245L18.75 20H5.25a3.25 3.25 0 0 1-3.245-3.066L2 16.75V8.608l9.652 5.056a.75.75 0 0 0 .696 0zM5.25 4h13.5a3.25 3.25 0 0 1 3.234 2.924L12 12.154l-9.984-5.23a3.25 3.25 0 0 1 3.048-2.919zh13.5z"),
    "map" to listOf("M8.5 4.358v12.465l-4.32 3.038a.75.75 0 0 1-1.174-.509l-.007-.104V8.615a.75.75 0 0 1 .238-.548l.08-.065zm12.494.29l.007.104v10.633a.75.75 0 0 1-.238.548l-.08.065L15.5 19.64V7.174l4.32-3.035a.75.75 0 0 1 1.174.509M10 4.359l4 2.812v12.467l-4-2.814z"),
    "mic" to listOf("M18.25 11a.75.75 0 0 1 .743.648l.007.102v.5a6.75 6.75 0 0 1-6.249 6.732l-.001 2.268a.75.75 0 0 1-1.493.102l-.007-.102v-2.268a6.75 6.75 0 0 1-6.246-6.496L5 12.25v-.5a.75.75 0 0 1 1.493-.102l.007.102v.5a5.25 5.25 0 0 0 5.034 5.246l.216.004h.5a5.25 5.25 0 0 0 5.246-5.034l.004-.216v-.5a.75.75 0 0 1 .75-.75M12 2a4 4 0 0 1 4 4v6a4 4 0 0 1-8 0V6a4 4 0 0 1 4-4"),
    "money" to listOf("M2 6.75C2 5.784 2.784 5 3.75 5h13.5c.966 0 1.75.784 1.75 1.75v8.5A1.75 1.75 0 0 1 17.25 17H3.75A1.75 1.75 0 0 1 2 15.25zm3-.5v1a.75.75 0 0 1-.75.75h-1v1.5h1A2.25 2.25 0 0 0 6.5 7.25v-1zm5.5 7.25a2.25 2.25 0 1 0 0-4.5a2.25 2.25 0 0 0 0 4.5m-7.25.5h1a.75.75 0 0 1 .75.75v1h1.5v-1a2.25 2.25 0 0 0-2.25-2.25h-1zm12.75.75a.75.75 0 0 1 .75-.75h1v-1.5h-1a2.25 2.25 0 0 0-2.25 2.25v1H16zm0-7.5v-1h-1.5v1a2.25 2.25 0 0 0 2.25 2.25h1V8h-1a.75.75 0 0 1-.75-.75M4.401 18.5A3 3 0 0 0 7 20h10.25A4.75 4.75 0 0 0 22 15.25V10a3 3 0 0 0-1.5-2.599v7.849a3.25 3.25 0 0 1-3.25 3.25z"),
    "mountain-trail" to listOf("M10.087 2.854a2.75 2.75 0 0 1 3.826 0l7.097 6.87A3.25 3.25 0 0 1 22 12.06v6.69A2.25 2.25 0 0 1 19.75 21h-1.064l-.056-.014l-.402-.098a70 70 0 0 1-1.44-.378a63 63 0 0 1-4.363-1.356c-1.59-.565-3.14-1.215-4.28-1.901c-.572-.344-1.006-.677-1.29-.987c-.287-.314-.355-.533-.355-.666c0-.312.2-.647 1.02-.986c.8-.33 1.913-.539 3.138-.73l.695-.105c.975-.146 1.974-.296 2.79-.508c.508-.133 1.002-.302 1.403-.541c.4-.24.795-.602.932-1.148c.154-.617-.091-1.151-.411-1.547c-.313-.386-.761-.728-1.233-1.031c-.676-.435-1.539-.877-2.383-1.309a84 84 0 0 1-.956-.494c-1.17-.618-2.132-1.202-2.643-1.784c-.244-.279-.326-.492-.335-.65c-.009-.143.033-.362.305-.681l.023-.03zm-2.872 2.78L2.99 9.724A3.25 3.25 0 0 0 2 12.06v6.69A2.25 2.25 0 0 0 4.25 21h8.942a53 53 0 0 1-1.27-.432c-1.62-.577-3.282-1.267-4.551-2.03c-.633-.381-1.203-.8-1.622-1.26C5.333 16.824 5 16.258 5 15.6c0-1.269.981-1.973 1.949-2.373c.988-.408 2.272-.637 3.478-.824q.378-.06.745-.114c.967-.145 1.862-.28 2.594-.47q.681-.179 1.011-.377c.222-.133.244-.217.245-.224s.005-.018-.004-.045a.6.6 0 0 0-.118-.194c-.16-.2-.449-.438-.878-.714c-.61-.392-1.365-.779-2.18-1.196a90 90 0 0 1-1.048-.542c-1.141-.603-2.35-1.3-3.069-2.12a3.1 3.1 0 0 1-.51-.773"),
    "music-note-2" to listOf("M20 2.75a.75.75 0 0 0-.965-.718l-10 3a.75.75 0 0 0-.535.718v9.877a3.5 3.5 0 1 0 1.496 2.702L10 18.25v-7.942l8.5-2.55v5.87a3.5 3.5 0 1 0 1.496 2.702l.004-.08z"),
    "paint-brush" to listOf("M12.5 2v3.252a.75.75 0 0 0 1.5 0V2h1v4.251a.75.75 0 0 0 1.5 0V2h1.75a.75.75 0 0 1 .75.75V11H5V2.75A.75.75 0 0 1 5.75 2zM5 12.5v1.752a2.25 2.25 0 0 0 2.25 2.25H10V20a2 2 0 1 0 4 0v-3.498h2.75a2.25 2.25 0 0 0 2.25-2.25V12.5z"),
    "pen" to listOf("M15.891 3.047a3.578 3.578 0 1 1 5.061 5.06L20.061 9a3.25 3.25 0 0 1-.005 4.592l-1.783 1.783a.75.75 0 1 1-1.061-1.06l1.783-1.784A1.75 1.75 0 0 0 19 10.06l-9.998 10a3.1 3.1 0 0 1-1.477.825L2.924 21.98a.75.75 0 0 1-.904-.903l1.096-4.602c.133-.559.419-1.07.825-1.476z"),
    "people" to listOf("M8 12a4 4 0 1 0 0-8a4 4 0 0 0 0 8m9 0a3 3 0 1 0 0-6a3 3 0 0 0 0 6M4.25 14A2.25 2.25 0 0 0 2 16.25v.25S2 21 8 21s6-4.5 6-4.5v-.25A2.25 2.25 0 0 0 11.75 14zM17 19.5c-1.171 0-2.068-.181-2.755-.458a5.5 5.5 0 0 0 .736-2.207A4 4 0 0 0 15 16.55v-.3a3.24 3.24 0 0 0-.902-2.248L14.2 14h5.6a2.2 2.2 0 0 1 2.2 2.2s0 3.3-5 3.3"),
    "person" to listOf("M17.755 14a2.25 2.25 0 0 1 2.248 2.25v.918a2.75 2.75 0 0 1-.512 1.598c-1.546 2.164-4.07 3.235-7.49 3.235c-3.422 0-5.945-1.072-7.487-3.236a2.75 2.75 0 0 1-.51-1.596v-.92A2.25 2.25 0 0 1 6.253 14zM12 2.005a5 5 0 1 1 0 10a5 5 0 0 1 0-10"),
    "phone" to listOf("M15.75 2A2.25 2.25 0 0 1 18 4.25v15.5A2.25 2.25 0 0 1 15.75 22h-7.5A2.25 2.25 0 0 1 6 19.75V4.25A2.25 2.25 0 0 1 8.25 2zm-2.5 16h-2.5a.75.75 0 0 0 0 1.5h2.5a.75.75 0 0 0 0-1.5"),
    "planet" to listOf("M3.282 9.754a9.004 9.004 0 0 1 16.63-2.048q-.401.005-.817.044c-2.055.192-4.669 1.011-7.91 2.697c-3.007 1.564-5.171 2.183-6.62 2.318c-.735.07-1.224.012-1.539-.071a9 9 0 0 1 .002-1.41c-.691.105-1.119.437-1.318.759c-.233.377-.205.792.115 1.122c.208.214.585.435 1.194.55c.426.08.967.109 1.642.046q.153-.015.315-.035c1.6-.207 3.793-.895 6.67-2.391c2.97-1.545 5.337-2.312 7.171-2.548q.19-.025.375-.042c.758-.071 1.438-.048 2.031.06l.066.013c.835.162 1.495.495 1.958.972c.835.857.886 2.036.317 2.956c-.532.861-1.554 1.441-2.846 1.5a9.004 9.004 0 0 1-16.63 2.048q.394-.006.802-.044c2.055-.192 4.669-1.011 7.91-2.698c3.006-1.563 5.171-2.182 6.621-2.317c.745-.07 1.239-.01 1.553.075a9 9 0 0 1-.002 1.405c.69-.105 1.116-.437 1.314-.758c.233-.377.205-.792-.116-1.122c-.208-.214-.586-.435-1.194-.55l-.144-.025a5 5 0 0 0-.824-.056a8 8 0 0 0-.675.035c-1.623.152-3.916.827-6.99 2.426c-3.173 1.652-5.659 2.413-7.54 2.59a9 9 0 0 1-1.184.033a6 6 0 0 1-.885-.1c-.848-.161-1.518-.496-1.986-.978c-.834-.858-.885-2.037-.316-2.957c.533-.86 1.557-1.442 2.85-1.499"),
    "pulse" to listOf("m8.471 7.237l3.056 12.992c.233.993 1.63 1.04 1.929.065l2.945-9.58l.384 1.527a1 1 0 0 0 .97.756H21a1 1 0 1 0 0-2h-2.466l-1.069-4.241c-.247-.981-1.628-1.017-1.925-.05l-2.912 9.472L9.475 2.771c-.24-1.02-1.688-1.03-1.943-.014l-2.065 8.24H3a1 1 0 0 0 0 2h3.247a1 1 0 0 0 .97-.757z"),
    "puzzle-piece" to listOf("M13 2a2.47 2.47 0 0 1 2.47 2.47l-.001.53H19a1 1 0 0 1 1 1l-.001 3.499l-1.53.001a2.47 2.47 0 0 0-2.464 2.307L16 11.97v.06a2.47 2.47 0 0 0 2.307 2.465l.163.005l1.529-.001l.001 3.504a1 1 0 0 1-1 1l-3.531-.001v.528a2.47 2.47 0 1 1-4.939 0v-.528H7a1 1 0 0 1-1-1l-.001-3.531h-.53a2.47 2.47 0 0 1 0-4.94H6V6a1 1 0 0 1 1-1h3.53v-.53A2.47 2.47 0 0 1 13 2"),
    "ribbon" to listOf("M17.002 15.244L17 21.245a.75.75 0 0 1-1.182.613L12 19.171l-3.817 2.687a.75.75 0 0 1-1.181-.613l-.002-6A7.97 7.97 0 0 0 12 17a7.97 7.97 0 0 0 5.002-1.756M12 2a7 7 0 1 1 0 14a7 7 0 0 1 0-14"),
    "road" to listOf("M6 3a1 1 0 0 0-2 0v18a1 1 0 1 0 2 0zm14 0a1 1 0 1 0-2 0v18a1 1 0 1 0 2 0zm-7 0a1 1 0 1 0-2 0v3a1 1 0 1 0 2 0zm-2 10.5a1 1 0 1 0 2 0v-3a1 1 0 1 0-2 0zm0 4.5a1 1 0 1 1 2 0v3a1 1 0 1 1-2 0z"),
    "rocket" to listOf("M13.057 7.43a2.5 2.5 0 1 1 3.536 3.536a2.5 2.5 0 0 1-3.536-3.535m2.475 1.061a1 1 0 1 0-1.414 1.415a1 1 0 0 0 1.414-1.415m4.166-5.98a2.75 2.75 0 0 1 1.81 1.811l.207.664a6.75 6.75 0 0 1-1.673 6.777l-.998.998a3.5 3.5 0 0 1-.328 4.567l-1.242 1.243a.75.75 0 0 1-1.06 0l-1.59-1.59l-.177.177a1.75 1.75 0 0 1-2.475 0l-.487-.487l-.811 1.39a.75.75 0 0 1-1.178.153l-3.89-3.89a.75.75 0 0 1 .146-1.173l1.384-.829l-.47-.47a1.75 1.75 0 0 1 0-2.476l.18-.18l-1.592-1.59a.75.75 0 0 1 0-1.06l1.243-1.243a3.5 3.5 0 0 1 4.569-.327l.996-.996a6.75 6.75 0 0 1 6.773-1.674zm.378 2.256a1.25 1.25 0 0 0-.823-.823l-.662-.205a5.25 5.25 0 0 0-5.269 1.302l-5.396 5.396a.25.25 0 0 0 0 .354l5.307 5.306a.25.25 0 0 0 .353 0l5.396-5.395a5.25 5.25 0 0 0 1.3-5.27zM6.69 18.394a.75.75 0 0 0-1.06-1.06l-2.476 2.474a.75.75 0 0 0 1.061 1.061zM4.745 15.39a.75.75 0 0 1 0 1.06l-1.06 1.061a.75.75 0 0 1-1.061-1.06l1.06-1.061a.75.75 0 0 1 1.061 0m3.887 4.952a.75.75 0 1 0-1.06-1.06L6.513 20.34a.75.75 0 0 0 1.06 1.06z"),
    "run" to listOf("M8.976 3.56a.75.75 0 0 0-1.475.146c-1.82.595-2.951 1.517-3.624 2.589c-.708 1.126-.849 2.324-.873 3.246l-.002.093l-.507.633a2.25 2.25 0 0 0 .497 3.27l9.067 6.131a7.75 7.75 0 0 0 4.342 1.33h2.208a3.392 3.392 0 0 0 3.36-3.858c-.238-1.66-1.673-2.81-2.952-3.427c-.415-.2-.758-.46-.986-.796l-2.583-4.444a.75.75 0 0 0-.26-1.47q-.496.038-.984.018c-2.36-.098-4.365-1.2-5.074-2.987a4 4 0 0 1-.154-.474m-2.583 2.3L7.98 8.605a1.5 1.5 0 0 1-.55 2.049l-.385.222l-2.52-1.7c.052-.697.207-1.421.623-2.084c.266-.424.658-.85 1.247-1.232m2.042 5.954l2.793-1.613a1.5 1.5 0 0 1 2.049.55l.524.907a1.5 1.5 0 0 1-.55 2.049l-1.083.626zm7.934 6.183h4.092a1.89 1.89 0 0 1-1.852 1.501h-2.208a6.25 6.25 0 0 1-3.501-1.072l-9.068-6.132a.75.75 0 0 1-.166-1.09l.415-.518l9.632 6.498a4.75 4.75 0 0 0 2.656.813"),
    "scales" to listOf("M3.75 3a.75.75 0 0 0 0 1.5h1.042l-2.737 6.717A.8.8 0 0 0 2 11.5a3.5 3.5 0 1 0 7 0a.8.8 0 0 0-.055-.283L6.208 4.5h5.042v12H7.253a2.25 2.25 0 0 0 0 4.5h9.497a2.25 2.25 0 0 0 0-4.5h-4v-12h5.042l-2.737 6.717A.8.8 0 0 0 15 11.5a3.5 3.5 0 1 0 7 0a.8.8 0 0 0-.055-.283L19.208 4.5h1.042a.75.75 0 0 0 0-1.5zM5.5 6.738l1.635 4.012h-3.27zm11.365 4.012L18.5 6.738l1.635 4.012z"),
    "service-bell" to listOf("M10 4a2 2 0 1 1 4 0v1.24a8.24 8.24 0 0 1 6.25 8.008a.75.75 0 0 1-.75.75h-15a.75.75 0 0 1-.75-.75c0-3.86 2.668-7.098 6.25-7.999zm3.25 3.5a.75.75 0 0 0 0 1.5c1.253 0 2.143.618 2.886 1.68a.75.75 0 0 0 1.229-.86c-.93-1.33-2.229-2.32-4.115-2.32M2 17a2 2 0 0 1 2-2h16a2 2 0 1 1 0 4H4a2 2 0 0 1-2-2"),
    "shield" to listOf("M3 5.75A.75.75 0 0 1 3.75 5c2.663 0 5.258-.943 7.8-2.85a.75.75 0 0 1 .9 0C14.992 4.057 17.587 5 20.25 5a.75.75 0 0 1 .75.75V11c0 5.001-2.958 8.676-8.725 10.948a.75.75 0 0 1-.55 0C5.958 19.676 3 16 3 11z"),
    "sleep" to listOf("M13.378 3.026A9.004 9.004 0 1 1 5.475 17.13a.675.675 0 0 1 .329-1.019c3.391-1.214 5.208-2.62 6.262-4.633c1.11-2.118 1.396-4.438.62-7.619a.675.675 0 0 1 .692-.834m-2.384.627L11 3.75V9a2 2 0 1 1-1.499-1.937l-.001-2.3L6 5.829V10a2 2 0 1 1-1.499-1.937L4.5 5.273a.75.75 0 0 1 .43-.679l.102-.039l5-1.521a.75.75 0 0 1 .962.619"),
    "sparkle" to listOf("M8.665 15.735c.245.173.537.265.836.264v-.004a1.44 1.44 0 0 0 1.327-.872l.613-1.864a2.87 2.87 0 0 1 1.817-1.812l1.778-.578a1.442 1.442 0 0 0-.052-2.74l-1.755-.57a2.88 2.88 0 0 1-1.822-1.823l-.578-1.777a1.446 1.446 0 0 0-2.732.022l-.583 1.792a2.88 2.88 0 0 1-1.77 1.786l-1.777.57a1.444 1.444 0 0 0 .017 2.735l1.754.569a2.89 2.89 0 0 1 1.822 1.826l.578 1.775c.099.283.283.527.527.7m7.667 5.047a1.12 1.12 0 0 1-.41-.55l-.328-1.006a1.3 1.3 0 0 0-.821-.823l-.991-.323a1.15 1.15 0 0 1-.781-1.083a1.14 1.14 0 0 1 .771-1.08l1.006-.326a1.3 1.3 0 0 0 .8-.82l.324-.991a1.143 1.143 0 0 1 2.157-.021l.329 1.014a1.3 1.3 0 0 0 .82.816l.992.323a1.141 1.141 0 0 1 .039 2.165l-1.014.329a1.3 1.3 0 0 0-.818.822l-.322.989c-.078.23-.226.43-.425.57a1.14 1.14 0 0 1-1.328-.005"),
    "speaker-2" to listOf("M15 4.25v15.496c0 1.079-1.274 1.651-2.08.934l-4.492-3.994a.75.75 0 0 0-.498-.189H4.25A2.25 2.25 0 0 1 2 14.247V9.749A2.25 2.25 0 0 1 4.25 7.5h3.68a.75.75 0 0 0 .498-.19l4.491-3.993C13.726 2.6 15 3.172 15 4.25m3.992 1.648a.75.75 0 0 1 1.049.156A9.96 9.96 0 0 1 22 12.001a9.96 9.96 0 0 1-1.96 5.946a.75.75 0 0 1-1.205-.893a8.46 8.46 0 0 0 1.665-5.053a8.46 8.46 0 0 0-1.665-5.054a.75.75 0 0 1 .157-1.05M17.143 8.37a.75.75 0 0 1 1.017.302c.536.99.84 2.125.84 3.329a7 7 0 0 1-.84 3.328a.75.75 0 0 1-1.32-.714a5.5 5.5 0 0 0 .66-2.614c0-.948-.24-1.838-.66-2.615a.75.75 0 0 1 .303-1.016"),
    "speaker-mute" to listOf("M15 4.25c0-1.078-1.274-1.65-2.08-.934L8.427 7.31a.75.75 0 0 1-.498.19H4.25A2.25 2.25 0 0 0 2 9.75v4.497a2.25 2.25 0 0 0 2.25 2.25h3.68a.75.75 0 0 1 .498.19l4.491 3.993c.806.717 2.081.145 2.081-.934zm1.22 4.97a.75.75 0 0 1 1.06 0L19 10.94l1.72-1.72a.75.75 0 1 1 1.06 1.06L20.06 12l1.72 1.72a.75.75 0 1 1-1.06 1.06L19 13.062l-1.72 1.72a.75.75 0 1 1-1.06-1.06L17.94 12l-1.72-1.72a.75.75 0 0 1 0-1.06"),
    "sport" to listOf("M20.162 4.898c.406.49.755 1.029 1.036 1.606a2.75 2.75 0 0 1-3.789 1.148zm-1.06-1.06L16.348 6.59a2.75 2.75 0 0 1 1.147-3.789a8 8 0 0 1 1.607 1.036M22 10c0-.615-.07-1.214-.201-1.79a4.24 4.24 0 0 1-3.05 1.29a4.23 4.23 0 0 1-2.427-.761l-.761.761l5.032 5.032A7.96 7.96 0 0 0 22 10m-7.5-4.75c0-1.196.494-2.277 1.29-3.05a8.03 8.03 0 0 0-6.323 1.207L14.5 8.439l.761-.761A4.23 4.23 0 0 1 14.5 5.25m0 5.31l5.126 5.127A8 8 0 0 1 16 17.748a9.7 9.7 0 0 0-2.346-6.342zm-1.906-.214A9.7 9.7 0 0 0 6.252 8a8 8 0 0 1 2.06-3.626L13.44 9.5zM4.25 9A2.25 2.25 0 0 0 2 11.25v2A8.75 8.75 0 0 0 10.75 22h2A2.25 2.25 0 0 0 15 19.75v-2A8.75 8.75 0 0 0 6.25 9zm2.47 4.72a.75.75 0 0 1 1.06 0l2.5 2.5a.75.75 0 1 1-1.06 1.06l-2.5-2.5a.75.75 0 0 1 0-1.06"),
    "star" to listOf("M10.788 3.102c.495-1.003 1.926-1.003 2.421 0l2.358 4.778l5.273.766c1.107.16 1.549 1.522.748 2.303l-3.816 3.719l.901 5.25c.19 1.104-.968 1.945-1.959 1.424l-4.716-2.48l-4.715 2.48c-.99.52-2.148-.32-1.96-1.423l.901-5.251l-3.815-3.72c-.801-.78-.359-2.141.748-2.302L8.43 7.88z"),
    "target" to listOf("M12 14a2 2 0 1 0 0-4a2 2 0 0 0 0 4m-6-2a6 6 0 1 1 12 0a6 6 0 0 1-12 0m6-4a4 4 0 1 0 0 8a4 4 0 0 0 0-8M2 12C2 6.477 6.477 2 12 2s10 4.477 10 10s-4.477 10-10 10S2 17.523 2 12m10-8a8 8 0 1 0 0 16a8 8 0 0 0 0-16"),
    "thumb-dislike" to listOf("M15.056 14.183q.692 2.139.693 3.753c0 2.398-.939 4.247-2.5 4.247c-.8 0-1.078-.45-1.383-1.546l-.27-1.022q-.15-.538-.526-1.83a.3.3 0 0 0-.03-.066l-2.866-4.485a5.9 5.9 0 0 0-2.855-2.327l-1.257-.481A1.75 1.75 0 0 1 2.97 8.458l.686-3.538a2.25 2.25 0 0 1 1.673-1.758l8.25-2.021a4.75 4.75 0 0 1 5.733 3.44l1.574 6.172a2.75 2.75 0 0 1-2.665 3.43z"),
    "thumb-like" to listOf("M15.056 9.004q.692-2.14.693-3.754c0-2.398-.939-4.247-2.5-4.247c-.847 0-1.109.504-1.437 1.747c.018-.065-.163.634-.215.821q-.152.539-.527 1.831a.3.3 0 0 1-.03.065L8.174 9.953a5.9 5.9 0 0 1-2.855 2.326l-1.257.482a1.75 1.75 0 0 0-1.092 1.967l.686 3.539a2.25 2.25 0 0 0 1.673 1.757l8.25 2.022a4.75 4.75 0 0 0 5.733-3.44l1.574-6.173a2.75 2.75 0 0 0-2.665-3.43z"),
    "ticket" to listOf("M20.75 5c.69 0 1.25.56 1.25 1.25v2.259a.75.75 0 0 1-.697.748a2.75 2.75 0 0 0 0 5.486a.75.75 0 0 1 .697.748v2.259c0 .69-.56 1.25-1.25 1.25H3.25C2.56 19 2 18.44 2 17.75v-2.259a.75.75 0 0 1 .697-.748a2.75 2.75 0 0 0 0-5.486A.75.75 0 0 1 2 8.509V6.25C2 5.56 2.56 5 3.25 5h17.5z"),
    "tree-deciduous" to listOf("M7.998 4.816a4.251 4.251 0 0 1 8.004 0a4.25 4.25 0 0 1 3.364 5.247a4.25 4.25 0 0 1-1.687 7.915a.8.8 0 0 1-.179.022h-3v2.25A1.75 1.75 0 0 1 12.75 22h-1.5a1.75 1.75 0 0 1-1.75-1.75V18h-3a.8.8 0 0 1-.179-.021a4.25 4.25 0 0 1-1.687-7.916a4.256 4.256 0 0 1 3.364-5.247M11 18v2.25c0 .138.112.25.25.25h1.5a.25.25 0 0 0 .25-.25V18z"),
    "trophy" to listOf("M15.254 2a2.25 2.25 0 0 1 2.236 2h1.268a1.75 1.75 0 0 1 1.744 1.606l.006.144v3a3.25 3.25 0 0 1-3.066 3.245l-.21.006a5.76 5.76 0 0 1-4.731 3.95V17.5h1.753a3.25 3.25 0 0 1 3.244 3.066l.006.184v.5a.75.75 0 0 1-.649.743l-.101.007H6.75a.75.75 0 0 1-.744-.648L6 21.25v-.5a3.25 3.25 0 0 1 3.065-3.245l.185-.005H11v-1.549a5.76 5.76 0 0 1-4.729-3.95L6.246 12a3.25 3.25 0 0 1-3.25-3.25v-3c0-.966.784-1.75 1.75-1.75h1.268a2.25 2.25 0 0 1 2.237-2zm3.504 3.5h-1.254v4.983A1.75 1.75 0 0 0 19 8.904l.007-.154v-3a.25.25 0 0 0-.193-.243zM6 5.5H4.746a.25.25 0 0 0-.25.25v3a1.75 1.75 0 0 0 1.505 1.733z"),
    "vehicle-bicycle" to listOf("M13 2a1 1 0 1 0 0 2h1.187l.625 3H9V6a1 1 0 0 0-1.001-1H5a1 1 0 0 0 0 2h2v.86l-.902 3.158a4.5 4.5 0 1 0 4.9 4.354l4.471-5.216l.252 1.21a4.501 4.501 0 1 0 1.968-.362l-1.71-8.208A1 1 0 0 0 15 2zm3.145 11.399l.376 1.805a1 1 0 0 0 1.958-.408l-.358-1.718a2.501 2.501 0 1 1-1.976.32m-5.836-.296a4.5 4.5 0 0 0-2.21-1.81L8.754 9h5.072zm-2.763.126a2.5 2.5 0 0 1 .954.771H7.326zm-2.078-.007l-.43 1.503A1 1 0 0 0 6 16h2.95a2.5 2.5 0 1 1-3.482-2.778"),
    "vehicle-car" to listOf("M15.8 3a3.25 3.25 0 0 1 3.152 2.46L19.337 7h.913a.75.75 0 0 1 .743.648L21 7.75a.75.75 0 0 1-.648.743l-.102.007h-.536l.208.826a2.25 2.25 0 0 1 1.082 1.924v8.497a1.75 1.75 0 0 1-1.75 1.75H17.75a1.75 1.75 0 0 1-1.75-1.75l-.001-1.247H8.004v1.247a1.75 1.75 0 0 1-1.75 1.75H4.75A1.75 1.75 0 0 1 3 19.747V11.25c0-.815.433-1.529 1.082-1.923l.207-.827H3.75a.75.75 0 0 1-.743-.648L3 7.75a.75.75 0 0 1 .648-.743L3.75 7h.913l.386-1.538A3.25 3.25 0 0 1 8.202 3zM6.503 18.5H4.499l.001 1.247c0 .138.112.25.25.25h1.504a.25.25 0 0 0 .25-.25zm13 0h-2.005l.001 1.247c0 .138.112.25.25.25h1.504a.25.25 0 0 0 .25-.25zM13.751 14h-3.502l-.102.007a.75.75 0 0 0 0 1.486l.102.007h3.502l.101-.007A.75.75 0 0 0 13.751 14M17 12a1 1 0 1 0 0 2a1 1 0 0 0 0-2M7 12a1 1 0 1 0 0 2a1 1 0 0 0 0-2m8.8-7.5H8.201a1.75 1.75 0 0 0-1.698 1.326L5.711 9h12.582l-.796-3.176A1.75 1.75 0 0 0 15.799 4.5"),
    "video" to listOf("M2 8.25A3.25 3.25 0 0 1 5.25 5h6.5A3.25 3.25 0 0 1 15 8.25v7.5A3.25 3.25 0 0 1 11.75 19h-6.5A3.25 3.25 0 0 1 2 15.75zm17.257 9.438L16 15.44V8.562l3.257-2.249c1.161-.802 2.745.03 2.745 1.44v8.495c0 1.41-1.584 2.242-2.745 1.44"),
    "wallet" to listOf("M3 5v12.75A3.25 3.25 0 0 0 6.25 21h12a3.25 3.25 0 0 0 3.25-3.25v-8.5A3.25 3.25 0 0 0 19 6.087V5.25A2.25 2.25 0 0 0 16.75 3H5.25a2.25 2.25 0 0 0-2.236 2zm2.25 1a.75.75 0 0 1 0-1.5h11.5a.75.75 0 0 1 .75.75V6zm11 7h2a.75.75 0 0 1 0 1.5h-2a.75.75 0 0 1 0-1.5"),
    "wand" to listOf("m11.405 9.465l-8.707 8.714a2.27 2.27 0 0 0 3.211 3.208l8.706-8.712zm5.447 5.542L16.75 15a.75.75 0 0 0-.743.648L16 15.75v.75h-.75a.75.75 0 0 0-.743.648l-.007.102c0 .38.282.694.648.743l.102.007H16v.75c0 .38.282.694.648.743l.102.007a.75.75 0 0 0 .743-.648l.007-.102V18h.75a.75.75 0 0 0 .743-.648L19 17.25a.75.75 0 0 0-.648-.743l-.102-.007h-.75v-.75a.75.75 0 0 0-.648-.743L16.75 15zm-3.538-7.442l-.136.126l-.712.713l3.21 3.21l.712-.714a2.25 2.25 0 0 0-.001-3.182l-.157-.146a2.25 2.25 0 0 0-2.916-.007M6.852 5.007L6.75 5a.75.75 0 0 0-.743.648L6 5.75v.75h-.75a.75.75 0 0 0-.743.648L4.5 7.25c0 .38.282.693.648.743L5.25 8H6v.75c0 .38.282.693.648.743l.102.007a.75.75 0 0 0 .743-.648L7.5 8.75V8h.75a.75.75 0 0 0 .743-.648L9 7.25a.75.75 0 0 0-.648-.743L8.25 6.5H7.5v-.75a.75.75 0 0 0-.648-.743L6.75 5zm12-2L18.75 3a.75.75 0 0 0-.743.648L18 3.75v.75h-.75a.75.75 0 0 0-.743.648l-.007.102c0 .38.282.693.648.743L17.25 6H18v.75c0 .38.282.693.648.743l.102.007a.75.75 0 0 0 .743-.648l.007-.102V6h.75a.75.75 0 0 0 .743-.648L21 5.25a.75.75 0 0 0-.648-.743L20.25 4.5h-.75v-.75a.75.75 0 0 0-.648-.743L18.75 3z"),
    "water" to listOf("M18.456 3.501a1 1 0 0 1 .939.552c.422.845.94 1.353 1.33 1.645c.196.147.362.24.471.295q.082.04.115.052l.015.006a1 1 0 0 1-.64 1.895h-.002l-.002-.001l-.005-.002l-.01-.004l-.029-.01l-.081-.031a4 4 0 0 1-.252-.115a5 5 0 0 1-.779-.484a6 6 0 0 1-.976-.919c-.864 1.045-2.05 1.617-3.3 1.617c-1.226 0-2.39-.55-3.25-1.558c-.859 1.007-2.023 1.558-3.25 1.558c-1.25 0-2.435-.572-3.299-1.616a6 6 0 0 1-.976.92a5 5 0 0 1-.778.484a4 4 0 0 1-.333.147l-.028.01l-.01.004l-.006.001l-.002.001a1 1 0 0 1-.646-1.893l.016-.006q.032-.013.115-.053c.109-.054.276-.148.472-.296c.391-.293.908-.802 1.33-1.647a1 1 0 0 1 1.826.081c.525 1.334 1.486 1.863 2.32 1.863c.832 0 1.794-.529 2.319-1.863a1 1 0 0 1 1.86 0c.526 1.334 1.487 1.863 2.32 1.863s1.794-.529 2.32-1.863a1 1 0 0 1 .886-.633m0 6a1 1 0 0 1 .939.552c.422.845.94 1.353 1.33 1.645c.196.147.362.24.471.295q.082.04.115.052l.015.006a1 1 0 0 1-.64 1.895h-.002l-.002-.001l-.005-.002l-.01-.004l-.029-.01l-.081-.031a4 4 0 0 1-.252-.115a5 5 0 0 1-.779-.484a6 6 0 0 1-.976-.919c-.864 1.045-2.05 1.617-3.3 1.617c-1.226 0-2.39-.55-3.25-1.558c-.859 1.007-2.023 1.558-3.25 1.558c-1.25 0-2.435-.572-3.299-1.616a6 6 0 0 1-.976.92a5 5 0 0 1-.778.484a4 4 0 0 1-.333.147l-.028.01l-.01.004l-.006.001l-.002.001a1 1 0 0 1-.646-1.893l.016-.006q.032-.013.115-.053c.109-.054.276-.148.472-.296c.391-.293.908-.802 1.33-1.647a1 1 0 0 1 1.826.081c.525 1.334 1.486 1.863 2.32 1.863c.832 0 1.794-.529 2.319-1.863a1 1 0 0 1 1.86 0c.526 1.334 1.487 1.863 2.32 1.863s1.794-.529 2.32-1.863a1 1 0 0 1 .886-.633m.939 6.552a1 1 0 0 0-1.825.08c-.526 1.335-1.487 1.864-2.32 1.864s-1.794-.529-2.32-1.863a1 1 0 0 0-1.86 0c-.525 1.334-1.487 1.863-2.32 1.863s-1.794-.529-2.32-1.863a1 1 0 0 0-1.824-.08c-.423.844-.94 1.353-1.33 1.646a3 3 0 0 1-.473.296a2 2 0 0 1-.115.053l-.016.006a1 1 0 0 0 .645 1.893h.003l.005-.002l.01-.004l.029-.01l.081-.032q.098-.039.252-.115c.204-.102.475-.258.778-.485c.306-.23.643-.53.976-.92c.864 1.045 2.05 1.617 3.3 1.617c1.226 0 2.39-.55 3.25-1.558c.859 1.007 2.023 1.558 3.25 1.558c1.25 0 2.435-.572 3.299-1.617c.333.389.67.69.976.919c.303.227.575.382.779.484a4 4 0 0 0 .333.146l.028.01l.011.004l.005.002l.004.001a1 1 0 0 0 .64-1.895l-.015-.006l-.115-.052a3 3 0 0 1-.472-.295c-.39-.292-.907-.8-1.33-1.645"),
    "weather-cloudy" to listOf("M13.002 7.009c3.168 0 4.966 2.097 5.227 4.63h.08a3.687 3.687 0 0 1 3.692 3.683a3.687 3.687 0 0 1-3.692 3.682H7.694a3.687 3.687 0 0 1-3.692-3.682a3.687 3.687 0 0 1 3.692-3.683h.08c.263-2.55 2.06-4.63 5.228-4.63M10 4c1.617 0 3.05.815 3.9 2.062a8 8 0 0 0-.898-.053c-2.994 0-5.171 1.677-5.937 4.213l-.068.24l-.058.238l-.206.039a4.68 4.68 0 0 0-3.449 3.045a3.282 3.282 0 0 1 1.812-5.881l.257-.006A4.72 4.72 0 0 1 10 4"),
    "weather-drizzle" to listOf("M12 3.001c3.169 0 4.966 2.097 5.227 4.63h.08A3.687 3.687 0 0 1 21 11.314a3.687 3.687 0 0 1-3.692 3.682h-.582l-.003.004h-.264a.8.8 0 0 1-.083.167l-1 1.5a.75.75 0 0 1-1.248-.832l.559-.839h-1.83l-.002.004h-.397a.8.8 0 0 1-.083.166l-1 1.5a.75.75 0 1 1-1.248-.831l.56-.839H8.986L8.985 15h-.527a.8.8 0 0 1-.084.167l-1 1.5a.75.75 0 0 1-1.248-.832l.56-.839A3.687 3.687 0 0 1 3 11.314A3.687 3.687 0 0 1 6.693 7.63h.08C7.035 5.08 8.831 3 12 3M7.126 18.834a.75.75 0 1 0 1.248.832l1-1.5a.75.75 0 1 0-1.248-.832zm4.208 1.04a.75.75 0 0 1-.208-1.04l1-1.5a.75.75 0 1 1 1.248.832l-1 1.5a.75.75 0 0 1-1.04.208"),
    "weather-fog" to listOf("M7.745 19.5h8.501a.75.75 0 0 1 .102 1.493l-.102.007H7.745a.75.75 0 0 1-.102-1.493zh8.501zM4.75 16.52h14.5a.75.75 0 0 1 .102 1.492l-.102.007H4.75a.75.75 0 0 1-.102-1.493zM12 3.004c3.169 0 4.966 2.097 5.227 4.63h.08A3.687 3.687 0 0 1 21 11.318A3.687 3.687 0 0 1 17.307 15H6.693A3.687 3.687 0 0 1 3 11.318a3.687 3.687 0 0 1 3.693-3.683h.08c.262-2.55 2.058-4.63 5.227-4.63"),
    "weather-moon" to listOf("M20.026 17.001c-2.762 4.784-8.879 6.423-13.663 3.661A10 10 0 0 1 3.13 17.68a.75.75 0 0 1 .365-1.132c3.767-1.348 5.785-2.91 6.956-5.146c1.233-2.353 1.551-4.93.689-8.463a.75.75 0 0 1 .769-.927a9.96 9.96 0 0 1 4.457 1.327c4.784 2.762 6.423 8.879 3.66 13.662"),
    "weather-partly-cloudy-day" to listOf("M13.002 8.007c3.169 0 4.966 2.097 5.227 4.63h.08a3.687 3.687 0 0 1 3.692 3.683a3.687 3.687 0 0 1-3.692 3.682H7.695a3.687 3.687 0 0 1-3.692-3.682a3.687 3.687 0 0 1 3.692-3.683h.08c.263-2.55 2.059-4.63 5.227-4.63m-8.634 4.155a.75.75 0 0 1-.315.935l-.091.045l-.927.384a.75.75 0 0 1-.665-1.34l.091-.046l.927-.383a.75.75 0 0 1 .98.405m6.487-4.833l-.172.058c-1.784.63-3.062 2.005-3.615 3.823l-.07.25l-.058.238l-.206.039a4.6 4.6 0 0 0-1.67.714a3.942 3.942 0 0 1 5.791-5.122M2.94 7.36l.105.035l.927.384a.75.75 0 0 1-.469 1.42L3.4 9.166l-.927-.384a.75.75 0 0 1 .469-1.42m3.815-2.986l.045.091l.384.927a.75.75 0 0 1-1.34.665L5.8 5.968l-.383-.927a.75.75 0 0 1 1.34-.665m4.354-.319a.75.75 0 0 1 .44.875l-.035.105l-.383.927a.75.75 0 0 1-1.421-.469l.035-.106l.384-.926a.75.75 0 0 1 .98-.406"),
    "weather-rain" to listOf("M12 4.001c3.169 0 4.966 2.097 5.227 4.63h.08A3.687 3.687 0 0 1 21 12.314a3.687 3.687 0 0 1-3.692 3.682h-.582l-1.583 2.637a.75.75 0 0 1-1.344-.659l.045-.091l1.15-1.887h-2.136l-1.583 2.637a.75.75 0 0 1-1.344-.659l.045-.091l1.15-1.887H8.987l-1.581 2.637a.75.75 0 0 1-1.344-.659l.045-.091l1.148-1.887h-.562A3.687 3.687 0 0 1 3 12.314A3.687 3.687 0 0 1 6.693 8.63h.08C7.035 6.08 8.831 4 12 4"),
    "weather-snow" to listOf("M9.75 18.152a.75.75 0 1 1 0 1.5a.75.75 0 0 1 0-1.5m4.5 0a.75.75 0 1 1 0 1.5a.75.75 0 0 1 0-1.5m-6.75-1a.75.75 0 1 1 0 1.5a.75.75 0 0 1 0-1.5m4.5 0a.75.75 0 1 1 0 1.5a.75.75 0 0 1 0-1.5m4.5 0a.75.75 0 1 1 0 1.5a.75.75 0 0 1 0-1.5M12 4c3.169 0 4.966 2.097 5.227 4.63h.08A3.687 3.687 0 0 1 21 12.314a3.687 3.687 0 0 1-3.692 3.682H6.693A3.687 3.687 0 0 1 3 12.314A3.687 3.687 0 0 1 6.693 8.63h.08C7.035 6.08 8.831 4 12 4"),
    "weather-sunny" to listOf("M12 2a.75.75 0 0 1 .75.75v1.5a.75.75 0 0 1-1.5 0v-1.5A.75.75 0 0 1 12 2m5 10a5 5 0 1 1-10 0a5 5 0 0 1 10 0m4.25.75a.75.75 0 0 0 0-1.5h-1.5a.75.75 0 0 0 0 1.5zM12 19a.75.75 0 0 1 .75.75v1.5a.75.75 0 0 1-1.5 0v-1.5A.75.75 0 0 1 12 19m-7.75-6.25a.75.75 0 0 0 0-1.5h-1.5a.75.75 0 0 0 0 1.5zm-.03-8.53a.75.75 0 0 1 1.06 0l1.5 1.5a.75.75 0 0 1-1.06 1.06l-1.5-1.5a.75.75 0 0 1 0-1.06m1.06 15.56a.75.75 0 1 1-1.06-1.06l1.5-1.5a.75.75 0 1 1 1.06 1.06zm14.5-15.56a.75.75 0 0 0-1.06 0l-1.5 1.5a.75.75 0 0 0 1.06 1.06l1.5-1.5a.75.75 0 0 0 0-1.06m-1.06 15.56a.75.75 0 1 0 1.06-1.06l-1.5-1.5a.75.75 0 1 0-1.06 1.06z"),
    "weather-thunderstorm" to listOf("M13.76 13.204a.75.75 0 0 1 .056 1.059l-1.111 1.236h2.276a.75.75 0 0 1 .587 1.218l-3.212 4.031a.75.75 0 0 1-1.173-.934l2.242-2.815h-2.403a.75.75 0 0 1-.558-1.251L12.7 13.26a.75.75 0 0 1 1.06-.056m-.758-8.195c3.168 0 4.966 2.097 5.227 4.63h.08a3.687 3.687 0 0 1 3.692 3.683a3.687 3.687 0 0 1-3.692 3.682h-1.747c.543-1.113-.252-2.505-1.58-2.505h-.136a1.75 1.75 0 0 0-2.89-1.907l-2.235 2.487a1.73 1.73 0 0 0-.277 1.926h-1.75a3.687 3.687 0 0 1-3.692-3.683a3.687 3.687 0 0 1 3.692-3.683h.08c.263-2.55 2.06-4.63 5.228-4.63M10 2c1.617 0 3.05.815 3.9 2.062a8 8 0 0 0-.898-.053c-2.994 0-5.171 1.677-5.937 4.213l-.068.24l-.058.238l-.206.039a4.68 4.68 0 0 0-3.449 3.045a3.282 3.282 0 0 1 1.812-5.881l.257-.006A4.72 4.72 0 0 1 10 2"),
    "window" to listOf("M3 6.25A3.25 3.25 0 0 1 6.25 3h11.5A3.25 3.25 0 0 1 21 6.25v11.5A3.25 3.25 0 0 1 17.75 21H6.25A3.25 3.25 0 0 1 3 17.75zm1.5 11.5c0 .966.784 1.75 1.75 1.75h11.5a1.75 1.75 0 0 0 1.75-1.75V8.5h-15z"),
)
