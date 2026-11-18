package com.backend.receiptservice.ocr;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.backend.receiptservice.ocr.ItemCategory.*;

final class CategoryRules {

    private CategoryRules() {
    }

    static final List<Rule> ORDERED = List.of(

            // ---- Non-food first: flavour words (SITRON, LAKS, KYLLING) occur inside them ----
            new Rule(PETS)
                    .heads("KATTEMAT", "HUNDEMAT", "KATTESAND", "KATTEGODT", "HUNDEGODT",
                            "HUNDEKJEKS", "DYREMAT")
                    .stems("KATTE", "HUNDE", "WHISKAS", "PEDIGREE", "SHEBA", "FRISKIES",
                            "FUGLEFRØ", "FUGLEFRO"),

            // BABY alone is not a stem: BABYSPINAT is produce.
            new Rule(BABY_PRODUCTS)
                    .heads("BLEIE", "BLEIER", "BABYMAT", "BABYGRØT", "BABYGROT", "BABYSJAMPO",
                            "BABYOLJE", "BABYKREM", "BARNEMAT", "MORSMELK")
                    .stems("BLEIE", "SMÅBARN", "SMABARN", "MORSMELK", "PAMPERS", "LIBERO", "HUGGIES"),

            // Household heads that would otherwise lose to a broader head below
            // (OPPVASKSÅPE vs the personal-care head SÅPE, KAFFEFILTER vs the beverage word KAFFE).
            new Rule(HOUSEHOLD)
                    .heads("TOALETTPAPIR", "TØRKEPAPIR", "TORKEPAPIR", "BAKEPAPIR", "KJØKKENRULL",
                            "KJOKKENRULL", "OPPVASKMIDDEL", "OPPVASKSÅPE", "OPPVASKSAPE",
                            "VASKEMIDDEL", "VASKEPULVER", "KLESVASK", "GULVSÅPE", "GULVSAPE",
                            "SKYLLEMIDDEL", "FILTER", "SERVIETT", "SERVIETTER", "SØPPELPOSE",
                            "SØPPELPOSER", "SOPPELPOSE", "SOPPELPOSER", "FRYSEPOSE", "FRYSEPOSER",
                            "ALUFOLIE", "ALUMINIUMSFOLIE", "PLASTFOLIE", "TØRKERULL", "TORKERULL")
                    .exact("OMO", "ZALO")
                    .stems("TOALETT", "OPPVASK", "VASKEMIDDEL", "VASKEKLUT", "RENGJØR", "RENGJOR",
                            "BATTERI", "TENNSTIKK"),

            // BALSAM is a head, not a stem, so BALSAMICO is not personal care.
            new Rule(PERSONAL_CARE)
                    .heads("SJAMPO", "SHAMPOO", "SHAMPO", "BALSAM", "SÅPE", "SAPE", "TANNKREM",
                            "TANNBØRSTE", "TANNBORSTE", "TANNTRÅD", "TANNTRAD", "MUNNSKYLL",
                            "DEODORANT", "LOTION", "HÅNDKREM", "HANDKREM", "ANSIKTSKREM",
                            "HUDKREM", "SOLKREM", "PARFYME", "MASKARA", "LEPPESTIFT", "NEGLELAKK",
                            "ØREPINNER", "TAMPONG", "TAMPONGER", "BARBERHØVEL", "BARBERBLAD")
                    .exact("DEO")
                    .stems("DUSJ", "PANTENE", "NIVEA", "COLGATE", "ELMEX", "BOMULL", "HÅRSPRAY",
                            "HÅRFARGE"),

            // ---- Food: product-type words that must beat the ingredient they are made of ----

            // Sauces, soups, canned goods: TOMATSAUS is pantry, not produce; HERMETISKE TOMATER too.
            new Rule(PANTRY)
                    .heads("SAUS", "SUPPE", "KETCHUP", "MAJONES", "DRESSING", "PURE", "PURÉ",
                            "PESTO", "BULJONG", "BOUILLON", "KRYDDER", "PULVER", "OLJE", "EDDIK",
                            "SENNEP", "MARINADE", "KOKOSMELK", "HERMETISK", "HERMETISKE",
                            "KNEKKEDE", "KNUSTE", "SYLTETØY", "SYLTETOY", "MARMELADE",
                            "PEANØTTSMØR", "PEANUTSMØR"),

            new Rule(FROZEN_FOOD)
                    .heads("FROSNE", "FROSSEN", "DYPFROSNE", "DYPFROSSEN", "DYPFRYST", "PIZZA",
                            "GRANDIOSA", "ISKREM", "FLØTEIS", "FLOTEIS", "DIPLOMIS")
                    .exact("IS")
                    .stems("CORNETTO"),

            // POTETGULL and CHIPS are heads so they beat POTET (produce); SJOKOLADE beats MELK.
            new Rule(SNACKS_AND_SWEETS)
                    .heads("SJOKOLADE", "CHIPS", "KJEKS", "KEKS", "POTETGULL", "POPCORN",
                            "GODTERI", "LAKRIS", "DROPS")
                    .stems("SJOKO", "KARAMELL", "DROPS", "TYGGIS", "TYGGEGUMMI", "NOUGAT",
                            "MARSIPAN", "SMÅGODT", "SMAGODT", "SNACK", "NACHO", "PEPPERKAKE",
                            "PASTILL", "OSTEPOPP", "NUGATTI", "FREIA", "MARABOU", "TOBLERONE",
                            "DAIM", "OREO", "KVIKK", "SMASH"),

            // ALKOHOLFRI is a head here so that "ALKOHOLFRI ØL" is a beverage, not alcohol.
            new Rule(BEVERAGES)
                    .heads("JUICE", "SAFT", "BRUS", "DRIKK", "COLA", "SMOOTHIE", "MINERALVANN",
                            "KILDEVANN", "SPRUDLEVANN", "ALKOHOLFRI", "ALKOHOLFRITT", "HAVREMELK",
                            "MANDELMELK", "SOYAMELK", "SOJAMELK", "KOMBUCHA")
                    .exact("VANN", "TE", "SOLO", "REDBULL")
                    .stems("KAFFE", "COCA", "PEPSI", "FANTA", "SPRITE", "MIRINDA", "TONIC", "ISTE",
                            "LIMONADE", "ENERGY", "CAPPUCCINO", "ESPRESSO", "LATTE", "KAKAO",
                            "FARRIS", "EVERGOOD", "NESCAFE", "NESCAFÉ"),

            // VIN is a head/exact only: VINDRUER (grapes) and VINEDDIK (vinegar) must not match.
            new Rule(ALCOHOL)
                    .heads("SIDER", "VIN", "LIKØR", "LIKOR", "VODKA", "WHISKY", "WHISKEY",
                            "AKEVITT", "SNAPS", "BRANDY", "CHAMPAGNE", "PROSECCO", "JULEØL",
                            "HVETEØL", "LYSØL", "PILSNER")
                    .exact("ØL", "GIN", "RUM", "IPA", "PILS", "LAGER", "STOUT", "CIDER", "CAVA")
                    .stems("PILSNER", "MUSSERENDE", "CARLSBERG", "HEINEKEN", "TUBORG", "CORONA", "AASS", "HANSA",
                            "MACK", "ØLBRYGG"),

            // EGG and OST are exact only: PÅLEGG ends in EGG, KOST/FROST end in OST.
            new Rule(DAIRY_AND_EGGS)
                    .heads("MELK", "YOGHURT", "YOGURT", "FLØTE", "FLOTE", "RØMME", "ROMME",
                            "KREMOST", "SMØREOST", "SMOREOST", "BRUNOST", "GEITOST", "HVITOST",
                            "PIZZAOST", "TACOOST", "SKIVEOST", "RIVEOST", "FERSKOST", "SALATOST",
                            "CREAMCHEESE")
                    .exact("OST", "EGG", "CHEESE")
                    .stems("NORVEGIA", "JARLSBERG", "PARMESAN", "MOZZARELLA", "FETA", "CHEDDAR",
                            "GOUDA", "BRIE", "CAMEMBERT", "PHILADELPHIA", "HALLOUMI", "MASCARPONE",
                            "RICOTTA", "KESAM", "SKYR", "KEFIR", "SMØR", "SMOR", "MARGARIN",
                            "SURKREM", "SOURCREAM", "FRAÎCHE", "FRAICHE",
                            // abbreviations seen on receipts
                            "LETTM", "YOGH", "YOGU"),

            // BRØD and BUNS are heads so HAMBURGERBRØD and HAMBURGERBUNS are bread, not meat.
            new Rule(BAKERY)
                    .heads("BRØD", "BROD", "BUNS", "LEFSE", "LEFSER", "LOMPE", "LOMPER",
                            "KANELBOLLE", "KANELBOLLER", "KARDEMOMMEBOLLE", "KARDEMOMMEBOLLER",
                            "SKOLEBOLLE", "SKOLEBOLLER", "RULLEKAKE", "GULROTKAKE", "LAGKAKE",
                            "SJOKOLADEKAKE")
                    .exact("LOFF")
                    .stems("BRØD", "BROD", "BOLLE", "SOLBOLL", "RUNDSTYKK", "BAGUETT", "CROISSANT",
                            "TORTILLA", "WRAPS", "PITA", "KANELSNURR", "MUFFINS", "DONUT", "BAKERI",
                            "PIZZABUNN"),

            new Rule(MEAT_AND_POULTRY)
                    .heads("KJØTT", "KJOTT", "PØLSE", "POLSE", "PØLSER", "POLSER", "SKINKE", "SALAMI",
                            "KOTELETT")
                    .stems("KJØTT", "KJOTT", "KYLLING", "KALKUN", "BACON", "SVINE", "OKSE", "LAMME",
                            "BIFF", "HAMBURGER", "PØLSE", "POLSE", "SKINKE", "LEVERPOSTEI",
                            "MEDISTER", "RIBBE", "SPEKE", "KARBONADE", "ENTREKOTE", "FLESK",
                            "FÅRIKÅL", "FARIKAL", "PANCETTA", "CHORIZO", "MORTADELLA"),

            // MUSLING (mussel) is fish, MUSLI (cereal) is pantry: MUSLI is exact-only in PANTRY.
            new Rule(FISH_AND_SEAFOOD)
                    .heads("FISK", "LAKS", "SILD")
                    .exact("SEI")
                    .stems("FISK", "LAKS", "TORSK", "SEIFILET", "MAKRELL", "SILD", "SARDIN", "REKE",
                            "KREPS", "KRABBE", "HUMMER", "MUSLING", "BLÅMUSLING", "BLAMUSLING",
                            "KAVIAR", "ØSTERS", "OSTERS", "ØRRET", "ORRET", "FLYNDRE", "HYSE",
                            "KLIPPFISK", "STEINBIT", "SKALLDYR", "SJØMAT", "SJOMAT"),

            // Produce: stems only, never heads. GULR covers GULROT, GULRØT and GULRØTTER.
            new Rule(FRUIT_AND_VEGETABLES)
                    .exact("MAIS", "SOPP")
                    .stems("BANAN", "EPLE", "APPELSIN", "KLEMENTIN", "CLEMENTIN", "MANDARIN",
                            "SITRON", "LIME", "PÆRE", "DRUE", "VINDRUE", "JORDBÆR", "JORDBAER",
                            "BLÅBÆR", "BLABAER", "BRINGEBÆR", "BRINGEBAER", "HINDBÆR", "MELON",
                            "VANNMELON", "ANANAS", "MANGO", "AVOKADO", "KIWI", "PLOMME", "FERSKEN",
                            "NEKTARIN", "GRAPEFRUKT", "FRUKT", "GULR", "POTET", "TOMAT",
                            "CHERRYTOMAT", "AGURK", "SLANGEAGURK", "PAPRIKA", "BROKKOLI",
                            "BLOMKÅL", "BLOMKAL", "KÅL", "SALAT", "ISBERGSALAT", "RUCOLA",
                            "SPINAT", "BABYSPINAT", "SELLERI", "LØK", "HVITLØK", "HVITLOK",
                            "RØDLØK", "RODLOK", "PURRLØK", "SNITTLØK", "ASPARGES", "SQUASH",
                            "AUBERGINE", "EGGPLANT", "SJAMPINJONG", "CHAMPIGNON", "KANTARELL",
                            "SUKKERERT", "ERTER", "GRØNNSAK", "GRONNSAK", "RØDBETE", "INGEFÆR",
                            "INGEFAER", "PERSILLE", "KORIANDER", "BASILIKUM", "MYNTE", "CHILI",
                            "RABARBRA"),

            // General pantry words last. RIS, MEL, SALT and MUSLI are exact-only (LAKRIS, KARAMEL,
            // MUSLING would otherwise match).
            new Rule(PANTRY)
                    .exact("RIS", "MEL", "SUKKER", "SALT", "PEPPER", "MUSLI", "MÜSLI", "GRANOLA",
                            "GJÆR")
                    .stems("SPAGHETTI", "SPAGETTI", "PASTA", "MAKRONI", "MAKARONI", "PENNE",
                            "FUSILLI", "TAGLIATELLE", "LASAGNE", "NUDLER", "NUDDEL", "BASMATI",
                            "JASMINRIS", "RISOTTO", "SUSHIRIS", "LANGKORNRIS", "HAVRE",
                            "KORNFLAKES", "CORNFLAKES", "FROKOSTBLANDING", "HVETEMEL", "SIGTEMEL",
                            "RUGMEL", "STRØSUKKER", "FARISSUKKER", "MELIS", "LINSER", "KIKERTER",
                            "OLIVEN", "HONNING", "MAISENA", "VANILJE", "KANEL", "TACO")
    );

    /** One category's vocabulary. See the class comment for what heads, exact and stems mean. */
    static final class Rule {

        private final ItemCategory category;
        private final List<String> heads = new ArrayList<>();
        private final Set<String> exact = new HashSet<>();
        private final List<String> stems = new ArrayList<>();

        Rule(ItemCategory category) {
            this.category = category;
        }

        Rule heads(String... terms) {
            heads.addAll(List.of(terms));
            return this;
        }

        Rule exact(String... terms) {
            exact.addAll(List.of(terms));
            return this;
        }

        Rule stems(String... terms) {
            stems.addAll(List.of(terms));
            return this;
        }

        ItemCategory category() {
            return category;
        }

        boolean matchesHead(List<String> tokens) {
            for (String token : tokens) {
                for (String head : heads) {
                    if (token.endsWith(head)) {
                        return true;
                    }
                }
            }
            return false;
        }

        boolean matchesWord(List<String> tokens) {
            for (String token : tokens) {
                if (exact.contains(token)) {
                    return true;
                }
                for (String stem : stems) {
                    if (token.startsWith(stem)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }
}
