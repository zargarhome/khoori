package com.example.data.seed

import com.example.data.model.GrammarRuleItem
import com.example.data.model.GrammarSection
import com.example.data.model.PhoneticSymbol
import com.example.data.model.VerbConjugation
import com.example.data.model.VerbConjugationRow
import com.example.data.model.VerbTenseBlock

/**
 * Grammar, phonetic alphabet rules, and verb conjugation paradigms extracted directly
 * from Bahram Faravashi's "Vāže Nāme-ye Xūri" (pp. 13, 61–95).
 */
object SeedGrammar {

    val phoneticAlphabet: List<PhoneticSymbol> = listOf(
        PhoneticSymbol("a", "ـَ", "فتحه کوتاه فارسی", "badon", "تن / بدن"),
        PhoneticSymbol("ā", "آ", "الف کشیده فارسی", "nāg", "بینی"),
        PhoneticSymbol("č", "چ", "همخوان چ فارسی", "češ", "چشم"),
        PhoneticSymbol("e", "ـِ", "کسره کوتاه فارسی", "del", "قلب"),
        PhoneticSymbol("ē", "اِ بلند (یای مجهول)", "واکه کشیده بین کسره و یاء؛ یادگار فارسی کهن", "pēšin", "ظهر"),
        PhoneticSymbol("ɣ", "غ", "همخوان غ", "bāɣun", "پدربزرگ"),
        PhoneticSymbol("i", "ای", "واکه ای کوتاه", "ri", "روز"),
        PhoneticSymbol("ī", "ای بلند", "واکه کشیده ای", "pī", "پدر"),
        PhoneticSymbol("ǰ", "ج", "همخوان ج فارسی", "ǰohu~", "زیبا"),
        PhoneticSymbol("o", "ـُ", "ضمه کوتاه فارسی", "pos", "پسر"),
        PhoneticSymbol("ō", "اُ بلند (واو مجهول)", "واکه کشیده اُ", "mōg", "نخل"),
        PhoneticSymbol("š", "ش", "همخوان ش فارسی", "šeu", "شب"),
        PhoneticSymbol("u", "او", "واکه او فارسی", "guž", "گوش"),
        PhoneticSymbol("w", "و", "واو نرم دو لبی", "low", "لب"),
        PhoneticSymbol("x", "خ", "همخوان خ فارسی", "xār", "خر / خار"),
        PhoneticSymbol("ž", "ژ", "همخوان ژ فارسی", "meženg", "مژه"),
        PhoneticSymbol("~", "نون غنه", "تلفظ خیشومی و ملایم در پایان واژه", "sālā~", "سلام"),
        PhoneticSymbol("a°", "اَ / آی کوتاه ویژه خوری", "واکه مرکزی که در آوانگاری کتاب با ° مشخص شده", "fa°r", "خورشید"),
    )

    val pronunciationRules: List<GrammarRuleItem> = listOf(
        GrammarRuleItem(
            khuri = "ب ← گ (در آغاز واژه‌ها)",
            persian = "باران ← gārun | باد ← gā | بهشت ← gaheš",
            note = "یکی از کهن‌ترین ویژگی‌های آوایی گویش‌های مرکزی ایران در خور.",
        ),
        GrammarRuleItem(
            khuri = "خ ← ف (در برخی واژه‌های کهن)",
            persian = "خون ← fin | خوردن ← fārdon | خورشید ← fa°r",
            note = "بازمانده از تحولات آوایی دوره هخامنشی و اشکانی در این جزیره کویری.",
        ),
        GrammarRuleItem(
            khuri = "نون غنه (~)",
            persian = "سالا (sālā~) | چوپو (čoppu~) | دوشو (dūšow / du~)",
            note = "در پایان واژه و ضمایر، «ن» کاملاً گفته نمی‌شود و از بینی (خیشومی) ادا می‌گردد.",
        ),
        GrammarRuleItem(
            khuri = "تبدیل -ست- به -سّ-",
            persian = "استخوان ← asso | پوست ← pus | بسته ← bassage",
            note = "در بسیاری از واژگان، خوشه همخوانی «ست» به «س» یا «سّ» تبدیل می‌شود.",
        ),
    )

    val grammarSections: List<GrammarSection> = listOf(
        GrammarSection(
            id = "conjunctions",
            titleFa = "پیوستارها (حروف ربط)",
            summaryFa = "کلمات ربط پرکاربرد در جمله‌سازی روزمره گویش خوری.",
            pdfPages = "ص ۶۱",
            items = listOf(
                GrammarRuleItem("o", "و", "tane deress o dele šād"),
                GrammarRuleItem("yā", "یا", "yā kiumi be āǰi ravuno karā~"),
                GrammarRuleItem("hām / ā~", "هم", "hām i~, hām ā~ (هم این هم آن)"),
                GrammarRuleItem("valey", "ولی", "vale modum qor qor dekā"),
                GrammarRuleItem("ke", "که", "vaxtī ke mog deze"),
                GrammarRuleItem("(bare in) ke", "برای اینکه", "بیان علت"),
                GrammarRuleItem("(vaxti) ke", "وقتی که", "قیود زمانی"),
                GrammarRuleItem("barkām", "بلکه", ""),
                GrammarRuleItem("tā", "تا", "tā be naguye xēez koti"),
                GrammarRuleItem("age", "اگر", "age pelām debi a tāhān hidā"),
                GrammarRuleItem("engā", "مگر", "engā benašehi be serā؟ (مگر خانه نرفته‌ای؟)"),
                GrammarRuleItem("har čē / har qedā", "هرچه / هرقدر", ""),
            ),
            quizQuestion = "معادل خوری حرف ربط «مگر» در عبارت «مگر خانه نرفته‌ای؟» کدام است؟",
            quizOptions = listOf("valey", "engā", "barkām", "yā"),
            quizCorrectIndex = 1,
            quizExplanation = "در صفحه ۶۱ کتاب آمده: engā benašehi be serā؟ (مگر خانه نرفته‌ای؟).",
        ),
        GrammarSection(
            id = "adverbs",
            titleFa = "قیدهای مکان، زمان و حالت",
            summaryFa = "واژه‌های جهت‌دهی و توصیف زمان در گفتار بومی خور.",
            pdfPages = "ص ۶۴ و ۶۵",
            items = listOf(
                GrammarRuleItem("ku / ilu / āǰi", "کجا / اینجا / آنجا", "biu ilu (بیا اینجا)"),
                GrammarRuleItem("ǰelo / pešt / bilā / tā°g", "جلو / پشت / بالا / پایین", "tag o bilā"),
                GrammarRuleItem("šiv / riv / birun", "زیر / رو / بیرون", "šiv o rīv (زیر و رو)"),
                GrammarRuleItem("hami / alānu / hayi~", "حالا / الان / هنوز", "ev hein keysugen"),
                GrammarRuleItem("duž / dušow / saba", "دیروز / دیشب / فردا", "sabage (فردایش)"),
                GrammarRuleItem("zi / dēir / xeyli / kem", "زود / دیر / زیاد / کم", "zi bu (زود باش)"),
                GrammarRuleItem("citō / ezo~ / hamāzo~", "چطور / این‌طور / همان‌طور", "havā citoren؟"),
                GrammarRuleItem("gištār / kemtār", "بیشتر / کمتر", "ama gēštār"),
                GrammarRuleItem("bar če / ga°s / šaad", "چرا / پس / شاید", "hiččige a mu benakot"),
            ),
            quizQuestion = "کدام واژه خوری به معنای «اینجا» است؟",
            quizOptions = listOf("āǰi", "ku", "ilu", "bilā"),
            quizCorrectIndex = 2,
            quizExplanation = "ilu به معنای «اینجا»، āǰi به معنای «آنجا» و ku به معنای «کجا» است.",
        ),
        GrammarSection(
            id = "plurals",
            titleFa = "ساخت جمع",
            summaryFa = "نشانه‌های جمع در گویش خوری معمولاً پسوندهای «-un» و «-gun» هستند.",
            pdfPages = "ص ۶۶",
            items = listOf(
                GrammarRuleItem("čemča ← čemčagun", "قاشق ← قاشق‌ها", "پسوند -gun برای پایان مصوت"),
                GrammarRuleItem("mardu ← mardugun", "مرد ← مردها", ""),
                GrammarRuleItem("žōn ← žōnugun", "زن ← زن‌ها", ""),
                GrammarRuleItem("ketēb ← ketēbun", "کتاب ← کتاب‌ها", "پسوند -un برای پایان صامت"),
                GrammarRuleItem("heyvun ← heyvunun", "حیوان ← حیوان‌ها", ""),
                GrammarRuleItem("češ ← češmun", "چشم ← چشم‌ها", "و همچنین: dāndunu~, gužun, sālun"),
            ),
            quizQuestion = "جمع صحیح واژه «ketēb» (کتاب) در گویش خوری چیست؟",
            quizOptions = listOf("ketēbhā", "ketēbun", "ketēbān", "ketēbu"),
            quizCorrectIndex = 1,
            quizExplanation = "طبق صفحه ۶۶ کتاب، برای اسامی مختوم به صامت پسوند -un به‌کار می‌رود: ketēbun.",
        ),
        GrammarSection(
            id = "diminutives",
            titleFa = "تصغیر (کوچک‌سازی)",
            summaryFa = "افزودن «-u» یا «-gu» به پایان اسم، حالت کوچک یا محبت‌آمیز می‌سازد.",
            pdfPages = "ص ۶۷",
            items = listOf(
                GrammarRuleItem("mard ← mardu", "مرد ← مردک", "ā~ mardu buše biē"),
                GrammarRuleItem("gara ← gara°gu", "بره ← بره کوچک", ""),
                GrammarRuleItem("gāča° ← gāča°gu", "بچه ← بچه کوچک", ""),
                GrammarRuleItem("dod ← dodu ← dodugu", "دختر ← کوچولو ← خیلی کوچک", "تصغیر مضاعف"),
                GrammarRuleItem("poss ← posu ← posugu", "پسر ← کوچک ← خیلی کوچک", ""),
                GrammarRuleItem("seg ← segu", "سگ ← سگ کوچولو", ""),
                GrammarRuleItem("nenāng ← nenāngu", "مرغ ← مرغ کوچک", ""),
                GrammarRuleItem("kerus ← kerusu", "خروس ← جوجه‌خروس", ""),
                GrammarRuleItem("dokku~ ← dokkunu", "دکان ← دکان کوچک", ""),
            ),
            quizQuestion = "صورت تصغیر مضاعف «پسر خیلی کوچک» در خوری کدام است؟",
            quizOptions = listOf("pos", "posu", "posugu", "posun"),
            quizCorrectIndex = 2,
            quizExplanation = "طبق صفحه ۶۷ کتاب: poss (پسر) ← posu (کوچک) ← posugu (خیلی کوچک).",
        ),
        GrammarSection(
            id = "comparatives",
            titleFa = "صفت تفضیلی و عالی",
            summaryFa = "مانند فارسی با «-tar» (تفضیلی) و «-tarin» (عالی) ساخته می‌شوند.",
            pdfPages = "ص ۶۸",
            items = listOf(
                GrammarRuleItem("xob ← xobtare ← xobtarin", "خوب ← خوب‌تر ← خوب‌ترین", "ev xobtarine rafiqune mane"),
                GrammarRuleItem("guzar ← guzartār ← guzartārin", "بزرگ ← بزرگ‌تر ← بزرگ‌ترین", "ev guzartārin pusse xunevādegen"),
                GrammarRuleItem("kessutār", "کوچک‌تر", ""),
                GrammarRuleItem("gētar / gētarin", "بهتر / بهترین", "gētarin šaarun esfāunen"),
                GrammarRuleItem("por-zurtar", "قوی‌تر", "ēvun por-zurtar az manen"),
            ),
            quizQuestion = "معادل خوری «بهترین» در جمله «بهترین شهرها اصفهان است» چیست؟",
            quizOptions = listOf("xobtarin", "gētarin", "guzartārin", "kessutār"),
            quizCorrectIndex = 1,
            quizExplanation = "در صفحه ۶۸ کتاب آمده: gētarin šaarun esfāunen.",
        ),
        GrammarSection(
            id = "pronouns",
            titleFa = "ضمیرها، مفعول‌ها و حالت‌ها",
            summaryFa = "ضمیرهای شخصی فاعلی، ملکی و کاربرد حرف اضافه «a» و «be» در خوری.",
            pdfPages = "ص ۶۹ و ۷۰",
            items = listOf(
                GrammarRuleItem("mo / tā / ev", "من / تو / او", "ضمیرهای مفرد"),
                GrammarRuleItem("amä / šema / ēvun", "ما / شما / آن‌ها", "ضمیرهای جمع"),
                GrammarRuleItem("tā a mana bōkot", "تو به من گفتی", "ساخت مفعولی با حرف اضافه a"),
                GrammarRuleItem("ev a tē bōkot", "او به تو گفت", ""),
                GrammarRuleItem("mu~ a evā~ bōkot", "من به او گفتم", ""),
                GrammarRuleItem("keteibe mu~ hedā", "کتاب من را بده", "اضافه ملکی"),
                GrammarRuleItem("serāye mu xoben", "خانه من خوب است", "حالت ملکی"),
                GrammarRuleItem("az serā ama beše", "از خانه ما رفت", "حالت مفعولی-مکانی"),
                GrammarRuleItem("biu be serā", "بیا به خانه", ""),
            ),
            quizQuestion = "کدام ضمیر در گویش خوری به معنای «آن‌ها» است؟",
            quizOptions = listOf("amä", "šema", "ēvun", "ev"),
            quizCorrectIndex = 2,
            quizExplanation = "طبق صفحه ۷۰ کتاب: mo (من)، tā (تو)، ev (او)، amä (ما)، šema (شما)، ēvun (آن‌ها).",
        ),
        GrammarSection(
            id = "unverified_notes",
            titleFa = "نکات تکمیلی خارج از فایل مرجع",
            summaryFa = "مواردی که در کتاب بهرام فره‌وشی به‌صورت مستقل ثبت نشده و نباید حدس زده شوند.",
            pdfPages = "خارج از فایل",
            items = listOf(
                GrammarRuleItem(
                    khuri = "جنسیت دستوری",
                    persian = "در متن کتاب نشانه جنسیت دستوری مستقل برای اسم و فعل ثبت نشده است.",
                    note = "لطفاً توسط گویشور بومی تأیید شود.",
                    needsNativeVerification = true,
                ),
                GrammarRuleItem(
                    khuri = "زمان آینده ساده (خواهم رفت)",
                    persian = "در جداول صرف فعل کتاب (ص ۷۱-۸۹)، صیغه آینده با فعل کمکی مستقل نیامده و بیشتر از مضارع/خواستن استفاده شده است.",
                    note = "نیاز به ضبط و تأیید الگوی رایج امروزی از گویشور بومی خور.",
                    needsNativeVerification = true,
                ),
                GrammarRuleItem(
                    khuri = "الگوی دقیق تکیه و آهنگ جمله",
                    persian = "در کتاب آوانگاری خطی ثبت شده، اما علامت‌گذاری دقیق نواخت و تکیه جملات پرسشی در فایل نیامده است.",
                    note = "برای آموزش دقیق نواخت، بارگذاری صدای گویشور بومی توصیه می‌شود.",
                    needsNativeVerification = true,
                ),
            ),
        ),
    )

    val verbs: List<VerbConjugation> = listOf(
        VerbConjugation(
            infinitiveFa = "رفتن (šion)",
            summaryNote = "نشانه استمرار در زمان حال «de-» و پیشوند گذشته ساده «be-» است.",
            pdfPages = "ص ۷۱ تا ۷۳",
            tenses = listOf(
                VerbTenseBlock(
                    tenseTitle = "حال اخباری",
                    persianBase = "می‌روم",
                    negativeHint = "منفی: nešām (نمی‌روم)",
                    rows = listOf(
                        VerbConjugationRow("من (mo)", "dešām"),
                        VerbConjugationRow("تو (tā)", "deši"),
                        VerbConjugationRow("او (ev)", "dešu"),
                        VerbConjugationRow("ما (amä)", "deše~"),
                        VerbConjugationRow("شما (šema)", "deši"),
                        VerbConjugationRow("آن‌ها (ēvun)", "dešan"),
                    ),
                ),
                VerbTenseBlock(
                    tenseTitle = "گذشته ساده",
                    persianBase = "رفتم",
                    negativeHint = "منفی: benašaha~ (نرفتم)",
                    rows = listOf(
                        VerbConjugationRow("من", "bešeha~"),
                        VerbConjugationRow("تو", "bešehi"),
                        VerbConjugationRow("او", "beše"),
                        VerbConjugationRow("ما", "bešehe~"),
                        VerbConjugationRow("شما", "bešehī"),
                        VerbConjugationRow("آن‌ها", "bešehan"),
                    ),
                ),
                VerbTenseBlock(
                    tenseTitle = "امر و حال ملموس",
                    persianBase = "برو / دارم می‌روم",
                    negativeHint = "نهی: maša° (مرو)",
                    rows = listOf(
                        VerbConjugationRow("برو", "beša°"),
                        VerbConjugationRow("برویم", "bešem"),
                        VerbConjugationRow("بروید", "bešan"),
                        VerbConjugationRow("دارم می‌روم", "derān dešān"),
                        VerbConjugationRow("داشته می‌رفتم", "dāštā~ dešehā~"),
                    ),
                ),
            ),
        ),
        VerbConjugation(
            infinitiveFa = "بودن (hā~)",
            summaryNote = "فعل ربطی پایه در جملات اسمی گویش خوری.",
            pdfPages = "ص ۷۴ و ۷۵",
            tenses = listOf(
                VerbTenseBlock(
                    tenseTitle = "زمان حال",
                    persianBase = "هستم",
                    negativeHint = "منفی: nehā~ (نیستم)",
                    rows = listOf(
                        VerbConjugationRow("من", "hā~"),
                        VerbConjugationRow("تو", "hi"),
                        VerbConjugationRow("او", "ha"),
                        VerbConjugationRow("ما", "hen"),
                        VerbConjugationRow("شما", "hi"),
                        VerbConjugationRow("آن‌ها", "han"),
                    ),
                ),
                VerbTenseBlock(
                    tenseTitle = "گذشته ساده",
                    persianBase = "بودم",
                    negativeHint = "منفی: nebehā~ (نبودم)",
                    rows = listOf(
                        VerbConjugationRow("من", "behā~"),
                        VerbConjugationRow("تو", "behi"),
                        VerbConjugationRow("او", "bi"),
                        VerbConjugationRow("ما", "behen"),
                        VerbConjugationRow("شما", "behi"),
                        VerbConjugationRow("آن‌ها", "behan"),
                    ),
                ),
                VerbTenseBlock(
                    tenseTitle = "امر",
                    persianBase = "باش",
                    negativeHint = "نهی: mabu (مباش)",
                    rows = listOf(
                        VerbConjugationRow("باش", "bu"),
                        VerbConjugationRow("باشیم", "behe~"),
                        VerbConjugationRow("باشید", "bē (behid)"),
                    ),
                ),
            ),
        ),
        VerbConjugation(
            infinitiveFa = "آمدن (āvion)",
            summaryNote = "در زمان حال پیشوند «t-» می‌گیرد (tiān / te).",
            pdfPages = "ص ۷۶ و ۷۷",
            tenses = listOf(
                VerbTenseBlock(
                    tenseTitle = "حال اخباری",
                    persianBase = "می‌آیم",
                    negativeHint = "منفی: natiāvohān (نمی‌آیم)",
                    rows = listOf(
                        VerbConjugationRow("من", "tiān"),
                        VerbConjugationRow("تو", "tiāyi"),
                        VerbConjugationRow("او", "te"),
                        VerbConjugationRow("ما", "tiāyem"),
                        VerbConjugationRow("شما", "tiāyi"),
                        VerbConjugationRow("آن‌ها", "tian"),
                    ),
                ),
                VerbTenseBlock(
                    tenseTitle = "گذشته ساده و امر",
                    persianBase = "آمدم / بیا",
                    negativeHint = "او نیامد: ev benāvo",
                    rows = listOf(
                        VerbConjugationRow("آمدم", "biāvohān"),
                        VerbConjugationRow("آمد", "biāvo"),
                        VerbConjugationRow("بیا", "biu"),
                        VerbConjugationRow("بیایید", "bian"),
                        VerbConjugationRow("دارم می‌آیم", "derām tiām"),
                    ),
                ),
            ),
        ),
        VerbConjugation(
            infinitiveFa = "دیدن (dion)",
            summaryNote = "دارای دو ستاک کهن: gen- (حال) و di- (گذشته).",
            pdfPages = "ص ۷۸ تا ۸۰",
            tenses = listOf(
                VerbTenseBlock(
                    tenseTitle = "حال و گذشته",
                    persianBase = "می‌بینم / دیدم",
                    negativeHint = "منفی: negenā~ / benadiyām",
                    rows = listOf(
                        VerbConjugationRow("می‌بینم", "degenā~"),
                        VerbConjugationRow("می‌بیند", "degeni"),
                        VerbConjugationRow("دیدم", "bediā~"),
                        VerbConjugationRow("دید", "bedie"),
                        VerbConjugationRow("دیده‌ام", "bediagā~"),
                        VerbConjugationRow("ببین / نبین", "benge / benange"),
                    ),
                ),
            ),
        ),
        VerbConjugation(
            infinitiveFa = "گفتن (goton)",
            summaryNote = "در زمان حال ستاک ویژه duš- و در گذشته kot-/got- دارد.",
            pdfPages = "ص ۸۳ و ۸۴",
            tenses = listOf(
                VerbTenseBlock(
                    tenseTitle = "حال، گذشته و امر",
                    persianBase = "می‌گویم / گفتم / بگو",
                    negativeHint = "منفی: nēgušām / benakotā~",
                    rows = listOf(
                        VerbConjugationRow("می‌گویم", "dušām"),
                        VerbConjugationRow("می‌گوید", "duši"),
                        VerbConjugationRow("گفتم", "bokotā~"),
                        VerbConjugationRow("گفت", "bokote"),
                        VerbConjugationRow("گفته‌ام", "bokotagā~"),
                        VerbConjugationRow("بگو / بگوئیم", "buš / būšim"),
                    ),
                ),
            ),
        ),
        VerbConjugation(
            infinitiveFa = "داشتن و کردن",
            summaryNote = "پرکاربردترین فعل‌های کمکی در گویش خوری.",
            pdfPages = "ص ۸۵ تا ۸۸",
            tenses = listOf(
                VerbTenseBlock(
                    tenseTitle = "داشتن",
                    persianBase = "دارم / داشتم",
                    negativeHint = "منفی: nē dirā~ / na biā~",
                    rows = listOf(
                        VerbConjugationRow("می‌دارم (دارم)", "dirā~"),
                        VerbConjugationRow("داشتم", "biā~"),
                        VerbConjugationRow("داشته‌ام", "biagā~"),
                        VerbConjugationRow("داشته باش", "dire bu"),
                    ),
                ),
                VerbTenseBlock(
                    tenseTitle = "کردن",
                    persianBase = "می‌کنم / کردم / بکن",
                    negativeHint = "نهی: makkā (مکن)",
                    rows = listOf(
                        VerbConjugationRow("می‌کنم", "dekarā~"),
                        VerbConjugationRow("می‌کند", "deka"),
                        VerbConjugationRow("کردم", "bekardām"),
                        VerbConjugationRow("بکن / بکنیم", "bekā / bekarem"),
                    ),
                ),
            ),
        ),
        VerbConjugation(
            infinitiveFa = "فعل‌های گوناگون (خلاصه مرجع)",
            summaryNote = "نمونه‌های برگزیده از صفحات ۹۰ تا ۹۵ کتاب واژه‌نامه خوری.",
            pdfPages = "ص ۹۰ تا ۹۵",
            tenses = listOf(
                VerbTenseBlock(
                    tenseTitle = "حال / گذشته (اول شخص)",
                    persianBase = "ساخت فعل‌های رایج",
                    rows = listOf(
                        VerbConjugationRow("می‌خورم / خوردم", "deferām / befardām"),
                        VerbConjugationRow("می‌آورم / آوردم", "tiārām / biārdām"),
                        VerbConjugationRow("می‌افتَم / افتادم", "dekahām / bekāftām"),
                        VerbConjugationRow("می‌دهم / دادم", "hidehām / hedāyām"),
                        VerbConjugationRow("می‌شنوم / شنیدم", "tiašnām / biašnoyām"),
                        VerbConjugationRow("می‌سازم / ساختم", "desižām / besāxtām"),
                        VerbConjugationRow("می‌فروشم / فروختم", "deravešām / beravedām"),
                        VerbConjugationRow("می‌نویسم / نوشتم", "denevesām / beneveštām"),
                        VerbConjugationRow("می‌دانم / دانستم", "dezunān / dezunyān"),
                        VerbConjugationRow("می‌توانم / توانستم", "debuyān / debiyān"),
                        VerbConjugationRow("می‌گیرم / گرفتم", "higerān / hegeraftān"),
                        VerbConjugationRow("می‌خوابم / خوابیدم", "dehosān / befāftān"),
                    ),
                ),
            ),
        ),
    )
}
